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

    private val saved = mutableMapOf<String, String>()
    private val timers = mutableListOf<() -> Unit>()
    private fun start(id: String, usb: Boolean = false, manual: DiscoveryProfile? = null, peer: String = "") =
        ReceiverTrial(usb, id, manual, false, { saved[it] }, { k, v -> saved[k] = v }, { timers.add(it) })
            .also { it.begin(peer) }

    @Test fun discoveryLearnsPerReceiverAndKeepsWorkingChoice() {
        start("car A")
        timers.last()()
        val second = start("car A")
        assertEquals(DiscoveryProfile.SMALL, second.profile)
        second.discovered()
        second.frame()
        repeat(3) { second.acknowledged() }
        timers.toList().forEach { it() }
        second.dropped()
        assertEquals(DiscoveryProfile.SMALL, start("car A").profile)
        assertEquals(DiscoveryProfile.COMPACT, start("car B").profile)
        assertFalse(saved.keys.any { it.contains("car A") })
    }

    @Test fun usbTriesLowerRateBeforeSwitchingAndDistinguishesPeers() {
        val trial = start("usb", true, peer = "one")
        trial.discovered()
        trial.frame()
        timers.last()()
        assertTrue(start("usb", true, peer = "one").lowUsb)
        assertFalse(start("usb", true, peer = "two").lowUsb)
        assertFalse(start("wireless").lowUsb)
    }

    @Test fun manualAndFocusLossDoNotChangeLearnedSettings() {
        val manual = start("car", manual = DiscoveryProfile.FULL)
        manual.dropped()
        val auto = start("car")
        auto.discovered()
        auto.frame()
        auto.pause()
        timers.toList().forEach { it() }
        assertTrue(saved.isEmpty())
    }

    @Test fun lateSuccessOverridesTimeoutAndEarlyDropAdvances() {
        val trial = start("car")
        timers.last()()
        trial.discovered()
        trial.frame()
        timers.last()()
        repeat(3) { trial.acknowledged() }
        assertEquals(DiscoveryProfile.COMPACT, start("car").profile)
        start("car").dropped()
        assertEquals(DiscoveryProfile.SMALL, start("car").profile)
        start("car").dropped()
        assertEquals(DiscoveryProfile.FULL, start("car").profile)
        start("car").dropped()
        assertEquals(DiscoveryProfile.COMPACT, start("car").profile)
    }
}

class GitHubUpdateTest {
    @Test fun acceptsOnlyTheExpectedSignedReleaseAsset() {
        val url = "https://github.com/jollyboy95/Car-Auto/releases/download/car-auto-430/Car-Auto-connection-test.apk"
        val asset = org.json.JSONObject().put("name", "Car-Auto-connection-test.apk")
            .put("size", 29000000).put("digest", "sha256:" + "a".repeat(64)).put("browser_download_url", url)
        val data = org.json.JSONObject().put("draft", false).put("prerelease", false)
            .put("tag_name", "car-auto-430").put("assets", org.json.JSONArray().put(asset))
        val updater = com.simoneluconi.betterauto.GitHubUpdate
        assertEquals(430L, updater.parse(data).build)
        asset.put("browser_download_url", "https://example.com/app.apk")
        assertTrue(runCatching { updater.parse(data) }.isFailure)
        asset.put("browser_download_url", url).put("digest", "missing")
        assertTrue(runCatching { updater.parse(data) }.isFailure)
        asset.put("digest", "sha256:" + "b".repeat(64))
        data.put("prerelease", true)
        assertTrue(runCatching { updater.parse(data) }.isFailure)
    }
}
