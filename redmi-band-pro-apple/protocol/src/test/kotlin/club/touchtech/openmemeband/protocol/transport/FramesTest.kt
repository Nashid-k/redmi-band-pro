package club.touchtech.openmemeband.protocol.transport

import club.touchtech.openmemeband.protocol.hex
import club.touchtech.openmemeband.protocol.toHex
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FramesTest {

    @Test
    fun `crc16 matches the CRC-16 ARC check value`() {
        assertEquals(0xBB3D, Crc16.arc("123456789".toByteArray()))
        assertEquals(0, Crc16.arc(ByteArray(0)))
    }

    @Test
    fun `version request is the expected v1 frame`() {
        assertEquals("badcfe00c00300000000ef", SppV1.versionRequest().toHex())
    }

    @Test
    fun `reads a v1 version reply and waits for partial ones`() {
        val reply = hex("badcfe 00 80 0600 00 00 00 020000 ef")
        assertNull(SppV1.read(reply.copyOf(5)))
        assertNull(SppV1.read(reply.copyOf(reply.size - 1)))
        val read = SppV1.read(reply + hex("a5a5"))!!
        assertEquals(0, read.channel)
        assertEquals("020000", read.payload.toHex())
        assertEquals(reply.size, read.consumed)
        assertFailsWith<FrameException> { SppV1.read(hex("a5a5010000000000")) }
    }

    @Test
    fun `encodes ack and data frames`() {
        assertEquals("a5a50105" + "0000" + "0000", SppV2Frame.ack(5).encode().toHex())
        val payload = "123456789".toByteArray()
        assertEquals(
            "a5a5032a" + "0900" + "3dbb" + payload.toHex(),
            SppV2Frame(FrameType.DATA, 42, payload).encode().toHex(),
        )
    }

    @Test
    fun `session start announces version, packet size, window and timeout`() {
        val frame = SppV2Frame.startSession()
        assertEquals(FrameType.SESSION_CONFIG, frame.type)
        assertEquals(0, frame.sequence)
        assertEquals("01" + "010300010000" + "020200" + "00fc" + "0302002000" + "0402001027", frame.payload.toHex())
    }

    @Test
    fun `reader reassembles split frames and skips garbage and bad checksums`() {
        val a = SppV2Frame(FrameType.DATA, 1, "hello".toByteArray()).encode()
        val b = SppV2Frame(FrameType.ACK, 7, ByteArray(0)).encode()
        val corrupt = SppV2Frame(FrameType.DATA, 2, "oops".toByteArray()).encode().also { it[it.size - 1] = 0 }
        val stream = hex("00ff13a5") + a + corrupt + b

        val reader = SppV2Reader()
        val frames = stream.toList().chunked(3).flatMap { reader.feed(it.toByteArray()) }

        assertEquals(listOf(FrameType.DATA to 1, FrameType.ACK to 7), frames.map { it.type to it.sequence })
        assertEquals("hello", frames[0].payload.decodeToString())
        assertTrue(reader.dropped >= 1)
    }

    @Test
    fun `ble v1 frames distinguish chunk slices from control messages`() {
        // A slice starts with its 1-based u16 index, so its first two bytes are nonzero.
        val slice = parseV1BleFrame(hex("0100 aabbcc"))!!
        assertIs<V1BleFrame.Slice>(slice)
        assertEquals(1, slice.index)
        assertEquals("aabbcc", slice.data.toHex())

        val control = parseV1BleFrame(hex("0000 00 01 0200"))!!
        assertIs<V1BleFrame.Control>(control)
        assertEquals(0, control.type)
        assertEquals("010200", control.body.toHex())

        val single = parseV1BleFrame(hex("0000 02 01 1234"))!!
        assertIs<V1BleFrame.Control>(single)
        assertEquals(2, single.type)
        assertEquals("011234", single.body.toHex())

        assertNull(parseV1BleFrame(hex("0100")))
    }

    @Test
    fun `chunk receiver joins slices in any order and ignores out of range ones`() {
        val rx = V1ChunkReceiver()
        rx.start(encrypted = true, total = 3)
        assertNull(rx.slice(2, hex("bb")))
        assertNull(rx.slice(0, hex("ff")))
        assertNull(rx.slice(4, hex("ff")))
        assertNull(rx.slice(1, hex("aa")))
        val done = rx.slice(3, hex("cc"))
        assertEquals("aabbcc", done?.toHex())
        assertTrue(rx.encrypted)
    }

    @Test
    fun `data payload carries channel and encryption opcode`() {
        val p = DataPayload(DataPayload.CHANNEL_COMMAND, encrypted = true, body = hex("0102"))
        assertEquals("01020102", p.encode().toHex())
        val back = DataPayload.decode(hex("0101ff"))
        assertEquals(1, back.channel)
        assertEquals(false, back.encrypted)
        assertEquals("ff", back.body.toHex())
    }
}
