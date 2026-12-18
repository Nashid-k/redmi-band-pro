package com.redmibandpro.apple.band

/** Device-specific support evidence. Unknown means the UI must not promise the feature. */
internal enum class CapabilityStatus { VERIFIED, UNSUPPORTED, UNVERIFIED, NOT_IMPLEMENTED }

internal enum class BandFeature {
    FIND_PHONE,
    FIND_BAND,
    WATCH_FACE_LIST_AND_SELECT,
    WATCH_FACE_UPLOAD,
    WATCH_FACE_PREVIEW_FROM_BAND,
    HRV_FROM_RR_INTERVALS,
    GPS_ROUTES,
    BLOOD_PRESSURE,
}

internal object RedmiBandCapabilities {
    private val status = mapOf(
        BandFeature.FIND_PHONE to CapabilityStatus.VERIFIED,
        BandFeature.FIND_BAND to CapabilityStatus.UNSUPPORTED,
        BandFeature.WATCH_FACE_LIST_AND_SELECT to CapabilityStatus.VERIFIED,
        BandFeature.WATCH_FACE_UPLOAD to CapabilityStatus.NOT_IMPLEMENTED,
        BandFeature.WATCH_FACE_PREVIEW_FROM_BAND to CapabilityStatus.NOT_IMPLEMENTED,
        BandFeature.HRV_FROM_RR_INTERVALS to CapabilityStatus.UNVERIFIED,
        BandFeature.GPS_ROUTES to CapabilityStatus.UNSUPPORTED,
        BandFeature.BLOOD_PRESSURE to CapabilityStatus.UNSUPPORTED,
    )

    fun status(feature: BandFeature): CapabilityStatus = status.getValue(feature)
}
