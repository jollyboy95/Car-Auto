package com.simoneluconi.betterauto.aap

import java.security.MessageDigest

internal fun receiverKey(identity: String): String =
    MessageDigest.getInstance("SHA-256").digest(identity.toByteArray()).joinToString("") { "%02x".format(it) }

class ReceiverTrial(
    private val usb: Boolean,
    private val identity: String,
    private val manual: DiscoveryProfile?,
    private val manualLow: Boolean,
    private val read: (String) -> String?,
    private val save: (String, String) -> Unit,
    private val later: (() -> Unit) -> Unit,
) {
    private var key = ""
    private var phase = "idle"
    private var acks = 0
    private var generation = 0
    var profile = manual ?: DiscoveryProfile.COMPACT
        private set
    var lowUsb = usb && manualLow && manual != null
        private set

    @Synchronized fun begin(peer: String) {
        if (phase != "idle" || manual != null) return
        key = receiverKey(identity + if (usb) "|$peer" else "")
        val parts = read(key).orEmpty().split(":")
        profile = DiscoveryProfile.load(parts.first())
        lowUsb = usb && parts.getOrNull(1) == "low"
        phase = "discovery"
        later { stalled("discovery") }
    }

    @Synchronized fun discovered() {
        if (phase == "discovery" || phase == "lateDiscovery") phase = "ready"
    }

    @Synchronized fun frame() {
        if (phase != "ready") return
        phase = "video"
        val token = ++generation
        later { videoTimeout(token) }
    }

    @Synchronized private fun videoTimeout(token: Int) {
        if (token == generation) stalled("video")
    }

    @Synchronized fun dropped() {
        if (phase == "discovery" || phase == "video") stalled(phase)
    }

    @Synchronized fun pause() {
        if (phase == "video") phase = "ready"
    }

    @Synchronized fun acknowledged() {
        if (phase != "video" && phase != "lateVideo") return
        if (++acks < 3) return
        phase = "confirmed"
        persist(profile, lowUsb)
    }

    @Synchronized fun stalled(stage: String) {
        if (phase != stage || stage !in listOf("discovery", "video", "ready")) return
        phase = when (stage) {
            "discovery" -> "lateDiscovery"
            "video" -> "lateVideo"
            else -> "fallback"
        }
        if (stage == "video" && usb && !lowUsb) persist(profile, true)
        else {
            val options = DiscoveryProfile.values()
            persist(options[(profile.ordinal + 1) % options.size], false)
        }
    }

    private fun persist(choice: DiscoveryProfile, low: Boolean) {
        save(key, choice.name + if (low) ":low" else ":normal")
    }
}
