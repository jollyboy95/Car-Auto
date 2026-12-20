package com.simoneluconi.betterauto.aap

import aap_protobuf.service.media.shared.message.MediaCodecTypeOuterClass.MediaCodecType
import aap_protobuf.service.media.sink.message.VideoConfigurationOuterClass.VideoConfiguration
import aap_protobuf.service.media.sink.message.VideoCodecResolutionTypeOuterClass.VideoCodecResolutionType
import aap_protobuf.service.media.sink.message.VideoFrameRateTypeOuterClass.VideoFrameRateType
import org.junit.Assert.*
import org.junit.Test

class ReceiverCompatibilityTest {
    private fun video(codec: MediaCodecType) = VideoConfiguration.newBuilder().setVideoCodecType(codec).build()
    private val configs = listOf(video(MediaCodecType.MEDIA_CODEC_VIDEO_H265),
        VideoConfiguration.getDefaultInstance(), video(MediaCodecType.MEDIA_CODEC_VIDEO_H264_BP))

    @Test fun compactByDefault() {
        assertEquals(0, DiscoveryProfile.load(null).iconCount)
        assertEquals(0, DiscoveryProfile.load("unknown").iconCount)
        assertEquals(1, DiscoveryProfile.load("SMALL").iconCount)
        assertEquals(3, DiscoveryProfile.load("FULL").iconCount)
    }
    @Test fun preserveReceiverOrderAndIndices() {
        assertEquals(2, compatibleVideoIndex(configs, listOf(9, 0, 2, 1), null))
        assertEquals(1, compatibleVideoIndex(configs, emptyList(), null))
    }
    @Test fun respectReceiverAndEncoderLimits() {
        assertNull(compatibleVideoIndex(configs, listOf(0, -1), 2))
        assertEquals(2, compatibleVideoIndex(configs, listOf(2), 1))
        assertEquals(1, compatibleVideoIndex(configs, emptyList(), 0))
        assertEquals(2, compatibleVideoIndex(configs, emptyList(), 2))
    }
    @Test fun wiredPreferenceOnlyUsesAcceptedModes() {
        val hd = VideoConfiguration.newBuilder().setCodecResolution(VideoCodecResolutionType.VIDEO_1280x720)
            .setFrameRate(VideoFrameRateType.VIDEO_FPS_60).build()
        val sd = hd.toBuilder().setCodecResolution(VideoCodecResolutionType.VIDEO_800x480).build()
        val modes = listOf(hd, sd, sd.toBuilder().setFrameRate(VideoFrameRateType.VIDEO_FPS_30).build())
        assertEquals(0, compatibleVideoIndex(modes, emptyList(), null))
        assertEquals(2, compatibleVideoIndex(modes, emptyList(), null, true))
        assertEquals(1, compatibleVideoIndex(modes, listOf(0, 1), null, true))
        assertEquals(0, compatibleVideoIndex(modes, listOf(0), null, true))
    }
}
