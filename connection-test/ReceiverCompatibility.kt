package com.simoneluconi.betterauto.aap

import aap_protobuf.service.media.shared.message.MediaCodecTypeOuterClass.MediaCodecType
import aap_protobuf.service.media.sink.message.VideoConfigurationOuterClass.VideoConfiguration

enum class DiscoveryProfile(val title: String, val iconCount: Int) {
    COMPACT("Compact · no icons", 0),
    SMALL("Small · one icon", 1),
    FULL("Full · three icons", 3);

    companion object {
        fun load(value: String?) = values().firstOrNull { it.name == value } ?: COMPACT
    }
}

// CONFIG indices always refer to the original list, even after filtering.
internal fun compatibleVideoIndex(configs: List<VideoConfiguration>, accepted: List<Int>, forced: Int?, lowBandwidth: Boolean = false): Int? {
    val candidates = if (accepted.isEmpty()) configs.indices.toList() else accepted
    fun supported(index: Int): Boolean {
        val config = configs.getOrNull(index) ?: return false
        return !config.hasVideoCodecType() ||
            config.videoCodecType == MediaCodecType.MEDIA_CODEC_VIDEO_H264_BP
    }
    forced?.takeIf { it in candidates && supported(it) }?.let { return it }
    if (!lowBandwidth) return candidates.firstOrNull(::supported)
    return candidates.filter(::supported).minByOrNull {
        val (width, height) = configs[it].size()
        width.toLong() * height * configs[it].fps()
    }
}
