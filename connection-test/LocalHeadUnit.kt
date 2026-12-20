package com.simoneluconi.betterauto

import aap_protobuf.service.ServiceOuterClass.Service
import aap_protobuf.service.control.message.AuthResponseOuterClass.AuthResponse
import aap_protobuf.service.control.message.ChannelOpenResponseOuterClass.ChannelOpenResponse
import aap_protobuf.service.control.message.ChannelOpenRequestOuterClass.ChannelOpenRequest
import aap_protobuf.service.control.message.HeadUnitInfoOuterClass.HeadUnitInfo
import aap_protobuf.service.control.message.ServiceDiscoveryResponseOuterClass.ServiceDiscoveryResponse
import aap_protobuf.service.control.message.PingRequestOuterClass.PingRequest
import aap_protobuf.service.control.message.PingResponseOuterClass.PingResponse
import aap_protobuf.service.inputsource.InputSourceServiceOuterClass.InputSourceService
import aap_protobuf.service.inputsource.message.InputReportOuterClass.InputReport
import aap_protobuf.service.inputsource.message.TouchEventOuterClass.TouchEvent
import aap_protobuf.service.inputsource.message.PointerActionOuterClass.PointerAction
import aap_protobuf.service.inputsource.message.TouchScreenTypeOuterClass.TouchScreenType
import aap_protobuf.service.media.shared.message.ConfigOuterClass.Config
import aap_protobuf.service.media.shared.message.MediaCodecTypeOuterClass.MediaCodecType
import aap_protobuf.service.media.shared.message.StartOuterClass.Start
import aap_protobuf.service.media.sink.MediaSinkServiceOuterClass.MediaSinkService
import aap_protobuf.service.media.sink.message.VideoConfigurationOuterClass.VideoConfiguration
import aap_protobuf.service.media.sink.message.VideoCodecResolutionTypeOuterClass.VideoCodecResolutionType
import aap_protobuf.service.media.sink.message.VideoFrameRateTypeOuterClass.VideoFrameRateType
import aap_protobuf.service.media.sink.message.KeyBindingResponseOuterClass.KeyBindingResponse
import aap_protobuf.service.media.source.message.AckOuterClass.Ack
import aap_protobuf.service.media.video.message.VideoFocusNotificationOuterClass.VideoFocusNotification
import aap_protobuf.service.media.video.message.VideoFocusModeOuterClass.VideoFocusMode
import aap_protobuf.shared.MessageStatusOuterClass.MessageStatus
import android.content.Context
import android.media.MediaCodec
import android.media.MediaFormat
import android.view.Surface
import com.simoneluconi.betterauto.aap.*
import com.simoneluconi.betterauto.transport.TcpTransport
import com.google.protobuf.MessageLite
import java.io.Closeable
import java.net.InetSocketAddress
import java.net.Socket
import java.nio.ByteBuffer
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

/** Experimental receiver. No network listener, accounts, audio, sensors or microphone. */
internal class LocalHeadUnit(private val context: Context, private val surface: Surface,
    private val alias: String?, private val report: (String, Boolean) -> Unit) : Closeable {
    private val socket = Socket()
    private val closed = AtomicBoolean()
    private val input = Executors.newSingleThreadExecutor()
    private lateinit var codec: FrameCodec
    private var decoder: MediaCodec? = null
    private var stream: Int? = null
    @Volatile private var rendered = false
    @Volatile private var touchReady = false
    private var phase = "Connecting"
    private fun status(value: String) {
        phase = value
        if (!closed.get()) report(value, true)
    }

    fun start() = thread(name = "carauto-local-receiver") {
        try {
            require(!ownListener) { "Stop CarAuto’s desktop listener first" }
            status("Loading receiver certificate")
            val tls = AapTls.localReceiver(context, alias)
            status("Connecting")
            socket.connect(InetSocketAddress("127.0.0.1", 5277), 2500)
            socket.soTimeout = 10000
            socket.tcpNoDelay = true
            codec = FrameCodec(TcpTransport(socket), tls)
            status("Negotiating version")
            codec.write(AapMessage(0, 1, byteArrayOf(0, 1, 0, 7), false))
            val version = codec.read()
            check(version.channel == 0 && version.id == 2 && version.payload.size >= 6 &&
                version.payload.sliceArray(4..5).contentEquals(byteArrayOf(0, 0)))
            status("Negotiating local session")
            var incoming = ByteArray(0)
            var rounds = 0
            while (!tls.handshakeComplete) {
                check(++rounds <= 24)
                val out = tls.handshake(incoming)
                if (out.isNotEmpty()) codec.write(AapMessage(0, 3, out, false))
                if (!tls.handshakeComplete) {
                    val next = codec.read()
                    check(next.channel == 0 && next.id == 3 && !next.encrypted)
                    incoming = next.payload
                }
            }
            codec.write(AapMessage(0, 4, AuthResponse.newBuilder().setStatus(0).build().toByteArray(), false))
            status("Waiting for service discovery")
            var discovered = false
            while (!closed.get()) {
                val m = codec.read()
                check(m.encrypted && m.channel in 0..2)
                when {
                    m.channel == 0 && m.id == 11 -> send(0, 12, PingResponse.newBuilder()
                        .setTimestamp(PingRequest.parseFrom(m.payload).timestamp).build())
                    m.channel == 0 && m.id == 15 -> {
                        codec.write(AapMessage(0, 16, byteArrayOf(), true))
                        status("Server ended the session")
                        break
                    }
                    m.channel == 0 && m.id == 5 && !discovered -> {
                        send(0, 6, capabilities())
                        discovered = true
                        status("Waiting for video")
                    }
                    !discovered -> error("Expected discovery")
                    m.controlType && m.id == 7 -> {
                        check(m.channel in 1..2 && ChannelOpenRequest.parseFrom(m.payload).serviceId == m.channel)
                        send(m.channel, 8, ChannelOpenResponse.newBuilder().setStatus(MessageStatus.STATUS_SUCCESS).build(), true)
                        if (m.channel == 2) touchReady = true
                    }
                    m.channel == 2 && m.id == 32770 -> send(2, 32771, KeyBindingResponse.newBuilder().setStatus(0).build())
                    m.channel == 1 -> video(m)
                }
            }
        } catch (e: Exception) {
            if (!closed.get()) {
                EventLog.log("Virtual receiver: $phase · ${e.javaClass.simpleName}")
                status(when {
                    phase == "Loading receiver certificate" -> "Certificate unavailable or invalid. Choose a client certificate."
                    e is javax.net.ssl.SSLHandshakeException -> "Secure connection failed. Check the receiver certificate and server trust."
                    e is java.io.EOFException && phase == "Negotiating local session" -> "Server closed the connection. Check the receiver certificate."
                    ownListener -> "Stop CarAuto’s desktop listener first"
                    e is java.net.ConnectException -> "No local server. Start Android Auto’s head unit server."
                    e is java.net.SocketTimeoutException -> "Timed out · $phase"
                    else -> "Stopped · $phase · ${e.javaClass.simpleName}"
                })
            }
        } finally {
            if (!closed.get()) report(phase, false)
            close()
            runCatching { decoder?.release() }
        }
    }

    private fun send(channel: Int, id: Int, body: MessageLite, control: Boolean = false) =
        codec.write(AapMessage(channel, id, body.toByteArray(), true, control))

    private fun video(m: AapMessage) {
        when (m.id) {
            32768, 32775 -> {
                if (m.id == 32768) send(1, 32771, Config.newBuilder().setStatus(Config.Status.STATUS_READY)
                    .setMaxUnacked(4).addConfigurationIndices(0).build())
                send(1, 32776, VideoFocusNotification.newBuilder().setFocus(VideoFocusMode.VIDEO_FOCUS_PROJECTED)
                    .setUnsolicited(m.id == 32768).build())
            }
            32769 -> {
                stream = Start.parseFrom(m.payload).sessionId
                decoder?.release()
                rendered = false
                status("Starting decoder")
                decoder = MediaCodec.createDecoderByType("video/avc")
                decoder!!.configure(MediaFormat.createVideoFormat("video/avc", 800, 480), surface, null, 0)
                decoder!!.start()
            }
            32770 -> {
                stream = null
                decoder?.release()
                decoder = null
                rendered = false
                status("Video paused")
            }
            0, 1 -> {
                val id = stream ?: return
                val dec = decoder ?: return
                val offset = if (m.id == 0) 8 else 0
                require(m.payload.size > offset)
                val index = dec.dequeueInputBuffer(100000)
                check(index >= 0)
                dec.getInputBuffer(index)!!.apply { clear(); put(m.payload, offset, m.payload.size - offset) }
                dec.queueInputBuffer(index, 0, m.payload.size - offset,
                    if (offset == 0) 0L else ByteBuffer.wrap(m.payload).long,
                    if (offset == 0) MediaCodec.BUFFER_FLAG_CODEC_CONFIG else 0)
                send(1, 32772, Ack.newBuilder().setSessionId(id).setAck(1).build())
                val info = MediaCodec.BufferInfo()
                while (true) {
                    val out = dec.dequeueOutputBuffer(info, if (rendered) 0L else 12000L)
                    if (out == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) continue
                    if (out < 0) break
                    dec.releaseOutputBuffer(out, true)
                    if (!rendered) { rendered = true; status("Video connected") }
                }
            }
        }
    }

    fun tap(x: Int, y: Int) {
        if (closed.get() || !touchReady || !rendered || x !in 0..799 || y !in 0..479) return
        runCatching {
            input.execute {
                runCatching {
                    for (action in listOf(PointerAction.ACTION_DOWN, PointerAction.ACTION_UP)) {
                        val event = TouchEvent.newBuilder().setAction(action).setActionIndex(0)
                            .addPointerData(TouchEvent.Pointer.newBuilder().setX(x).setY(y).setPointerId(0))
                        send(2, 32769, InputReport.newBuilder().setTimestamp(System.nanoTime()).setTouchEvent(event).build())
                    }
                }.onFailure { runCatching { socket.close() } }
            }
        }
    }

    override fun close() {
        closed.set(true)
        runCatching { socket.close() }
        input.shutdownNow()
    }

    companion object {
        @Volatile var ownListener = false
        fun capabilities(): ServiceDiscoveryResponse {
            val h264 = MediaCodecType.MEDIA_CODEC_VIDEO_H264_BP
            val format = VideoConfiguration.newBuilder().setCodecResolution(VideoCodecResolutionType.VIDEO_800x480)
                .setFrameRate(VideoFrameRateType.VIDEO_FPS_30).setDensity(160).setVideoCodecType(h264)
            val video = MediaSinkService.newBuilder().setAvailableType(h264).addVideoConfigs(format)
            val touch = InputSourceService.newBuilder().addTouchscreen(InputSourceService.TouchScreen.newBuilder()
                .setWidth(800).setHeight(480).setType(TouchScreenType.CAPACITIVE))
            return ServiceDiscoveryResponse.newBuilder().setDisplayName("CarAuto")
                .setHeadunitInfo(HeadUnitInfo.newBuilder().setHeadUnitMake("CarAuto").setHeadUnitModel("Local receiver"))
                .addChannels(Service.newBuilder().setId(1).setMediaSinkService(video))
                .addChannels(Service.newBuilder().setId(2).setInputSourceService(touch)).build()
        }
    }
}
