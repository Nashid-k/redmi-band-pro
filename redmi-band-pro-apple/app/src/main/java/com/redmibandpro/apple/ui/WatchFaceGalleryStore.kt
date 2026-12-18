package com.redmibandpro.apple.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import club.touchtech.openmemeband.protocol.features.BandFilesFormat
import club.touchtech.openmemeband.protocol.features.FaceImage
import club.touchtech.openmemeband.protocol.features.FacePreview
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Base64
import java.util.UUID
import java.util.zip.ZipInputStream
import org.json.JSONObject

internal data class SavedFacePreview(val key: String, val title: String, val faceId: String?, val file: File)

/** One face from the official Redmi Smart Band Pro catalog captured from the owner's Mi Fitness logs. */
internal data class CatalogFace(
    val id: String,
    val name: String,
    val category: String,
    val builtIn: Boolean,
    val iconAsset: String,
    val packageAsset: String?,
    val packageSize: Int?,
    val packageMd5: String?,
) {
    val hasPackage: Boolean get() = packageAsset != null
}

/** Local catalog/preview library. The bundled catalog is static data; nothing here contacts a server. */
internal object WatchFaceGalleryStore {
    private const val MAX_IMPORT_BYTES = 32 * 1024 * 1024
    private const val MAX_ENTRY_BYTES = 8 * 1024 * 1024
    private const val MAX_ZIP_ENTRIES = 256
    private const val CATALOG_ASSET = "rsbp_faces/catalog.json"

    fun catalog(context: Context): List<CatalogFace> = runCatching {
        val text = context.assets.open(CATALOG_ASSET).bufferedReader(Charsets.UTF_8).use { it.readText() }
        val array = JSONObject(text).getJSONArray("faces")
        (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            val pkg = item.optJSONObject("package")
            CatalogFace(
                id = item.getString("id"),
                name = item.getString("name"),
                category = item.optString("category"),
                builtIn = item.optBoolean("builtIn", false),
                iconAsset = item.getString("icon"),
                packageAsset = pkg?.optString("asset")?.takeIf { it.isNotBlank() },
                packageSize = pkg?.optInt("size")?.takeIf { it > 0 },
                packageMd5 = pkg?.optString("md5")?.takeIf { it.isNotBlank() },
            )
        }
    }.getOrDefault(emptyList())

    /**
     * Official artwork for [face]. When a real package is bundled, its embedded preview is decoded
     * first so the gallery reflects the face file itself; otherwise the official catalog icon is used.
     */
    fun catalogImage(context: Context, face: CatalogFace): Bitmap? {
        face.packageAsset?.let { path ->
            val bytes = runCatching { context.assets.open(path).use { readLimited(it, MAX_IMPORT_BYTES) } }.getOrNull()
            val preview = bytes?.let { FacePreview.decode(it) }
            if (preview != null) return bitmap(preview)
        }
        return runCatching { context.assets.open(face.iconAsset).use { BitmapFactory.decodeStream(it) } }.getOrNull()
    }

    fun load(directory: File): List<SavedFacePreview> = directory.listFiles()
        .orEmpty()
        .filter { it.extension == "meta" }
        .mapNotNull { meta -> runCatching {
            val lines = meta.readLines(Charsets.UTF_8)
            val key = meta.nameWithoutExtension
            val png = File(directory, "$key.png")
            if (!png.isFile || lines.size < 2) return@runCatching null
            SavedFacePreview(key, decodeText(lines[0]).ifBlank { "Watch face" }, decodeText(lines.getOrElse(1) { "" }).takeIf { it.isNotBlank() }, png)
        }.getOrNull() }
        .sortedByDescending { it.key }

    fun import(context: Context, directory: File, uri: android.net.Uri): List<SavedFacePreview> {
        val bytes = context.contentResolver.openInputStream(uri)?.use { readLimited(it, MAX_IMPORT_BYTES) }
            ?: error("Couldn't read the selected file")
        val candidates = mutableListOf<Candidate>()
        decodeBitmap(bytes)?.let { candidates += Candidate("Imported image", null, it, true) }
        readFace(bytes)?.let { candidates += it }
        if (candidates.isEmpty() && isZip(bytes)) {
            ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
                var count = 0
                var total = 0
                while (count++ < MAX_ZIP_ENTRIES) {
                    val entry = zip.nextEntry ?: break
                    if (entry.isDirectory) continue
                    val name = entry.name.substringAfterLast('/').take(100)
                    if (name.isBlank() || name.contains("..")) continue
                    val data = runCatching { readLimited(zip, MAX_ENTRY_BYTES) }.getOrNull() ?: continue
                    total += data.size
                    if (total > MAX_IMPORT_BYTES) break
                    val face = readFace(data)
                    if (face != null) candidates += face.copy(title = face.title.ifBlank { name.substringBeforeLast('.') })
                    else decodeBitmap(data)?.let { bitmap -> candidates += Candidate(name.substringBeforeLast('.'), null, bitmap, isPreviewName(name)) }
                }
            }
        }
        if (candidates.isEmpty()) error("No supported face preview or image was found in that file")

        // Prefer thumbnails explicitly named as previews. For packages with only embedded artwork,
        // retain each face's own preview; otherwise use the largest image as the likely cover.
        val facePreviews = candidates.filter { it.faceId != null }
        val chosen = if (facePreviews.isNotEmpty()) facePreviews else {
            val named = candidates.filter { it.namedPreview }
            listOf((named.ifEmpty { candidates }).maxBy { it.bitmap.width.toLong() * it.bitmap.height })
        }
        return chosen.map { candidate ->
            val key = UUID.randomUUID().toString()
            val png = File(directory, "$key.png")
            png.outputStream().use { out -> candidate.bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
            val meta = File(directory, "$key.meta")
            meta.writeText("${encodeText(candidate.title)}\n${encodeText(candidate.faceId.orEmpty())}\n", Charsets.UTF_8)
            SavedFacePreview(key, candidate.title, candidate.faceId, png)
        }
    }

    fun remove(item: SavedFacePreview) {
        item.file.delete()
        File(item.file.parentFile, "${item.key}.meta").delete()
    }

    private data class Candidate(val title: String, val faceId: String?, val bitmap: Bitmap, val namedPreview: Boolean)

    private fun readFace(data: ByteArray): Candidate? {
        val face = BandFilesFormat.face(data) ?: return null
        val image = FacePreview.decode(data) ?: return null
        return Candidate(face.name?.takeIf { it.isNotBlank() } ?: "Watch face ${face.id.orEmpty()}", face.id, bitmap(image), true)
    }

    private fun bitmap(image: FaceImage): Bitmap = Bitmap.createBitmap(image.width, image.height, Bitmap.Config.ARGB_8888).also {
        it.setPixels(image.argb, 0, image.width, 0, 0, image.width, image.height)
    }

    private fun decodeBitmap(bytes: ByteArray): Bitmap? = runCatching {
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.takeIf { it.width in 64..1024 && it.height in 64..2048 }
    }.getOrNull()

    private fun isZip(bytes: ByteArray): Boolean = bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()
    private fun isPreviewName(name: String): Boolean = name.contains("preview", true) || name.contains("thumb", true) || name.contains("cover", true)

    private fun readLimited(input: java.io.InputStream, cap: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            require(out.size() + n <= cap) { "Selected file is larger than the ${cap / (1024 * 1024)} MB import limit" }
            out.write(buffer, 0, n)
        }
        return out.toByteArray()
    }

    private fun encodeText(value: String): String = Base64.getEncoder().encodeToString(value.toByteArray(Charsets.UTF_8))
    private fun decodeText(value: String): String = runCatching { String(Base64.getDecoder().decode(value), Charsets.UTF_8) }.getOrDefault("")
}
