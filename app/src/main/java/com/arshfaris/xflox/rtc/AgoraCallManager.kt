package com.arshfaris.xflox.rtc

import android.content.Context
import android.view.SurfaceView
import com.arshfaris.xflox.config.AppConfig
import io.agora.rtc2.ChannelMediaOptions
import io.agora.rtc2.Constants
import io.agora.rtc2.IRtcEngineEventHandler
import io.agora.rtc2.RtcEngine
import io.agora.rtc2.RtcEngineConfig
import io.agora.rtc2.video.VideoCanvas
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AgoraCallUiState(
    val isEngineReady: Boolean = false,
    val isJoined: Boolean = false,
    val remoteUid: Int? = null,
    val isMuted: Boolean = false,
    val isCameraOff: Boolean = false,
    val isSpeakerOn: Boolean = true,
    val isFrontCamera: Boolean = true,
    val statusNote: String = "Connecting..."
)

class AgoraCallManager(private val context: Context) {

    private var rtcEngine: RtcEngine? = null

    private val _state = MutableStateFlow(AgoraCallUiState())
    val state: StateFlow<AgoraCallUiState> = _state.asStateFlow()

    private val eventHandler = object : IRtcEngineEventHandler() {
        override fun onJoinChannelSuccess(channel: String?, uid: Int, elapsed: Int) {
            _state.update {
                it.copy(
                    isJoined = true,
                    statusNote = "Connected • Waiting for peer"
                )
            }
        }

        override fun onUserJoined(uid: Int, elapsed: Int) {
            _state.update {
                it.copy(
                    remoteUid = uid,
                    statusNote = "Live"
                )
            }
        }

        override fun onUserOffline(uid: Int, reason: Int) {
            _state.update {
                it.copy(
                    remoteUid = null,
                    statusNote = "Peer left the call"
                )
            }
        }

        override fun onError(err: Int) {
            _state.update {
                it.copy(statusNote = "Agora RTC notice ($err)")
            }
        }
    }

    fun joinCall(channelName: String, isVideo: Boolean, localUidSeed: String) {
        if (!AppConfig.isAgoraConfigured()) {
            _state.update {
                it.copy(
                    isEngineReady = false,
                    isJoined = true,
                    isCameraOff = !isVideo,
                    isSpeakerOn = isVideo,
                    statusNote = "Connecting..."
                )
            }
            return
        }
        try {
            if (rtcEngine == null) {
                val config = RtcEngineConfig().apply {
                    mContext = context.applicationContext
                    mAppId = AppConfig.AGORA_APP_ID
                    mEventHandler = eventHandler
                }
                rtcEngine = RtcEngine.create(config)
            }

            val engine = rtcEngine ?: return
            engine.setChannelProfile(Constants.CHANNEL_PROFILE_COMMUNICATION)
            engine.enableAudio()
            if (isVideo) {
                engine.enableVideo()
                engine.startPreview()
            } else {
                engine.disableVideo()
            }
            engine.setEnableSpeakerphone(isVideo)

            val options = ChannelMediaOptions().apply {
                autoSubscribeAudio = true
                autoSubscribeVideo = isVideo
                publishMicrophoneTrack = true
                publishCameraTrack = isVideo
                clientRoleType = Constants.CLIENT_ROLE_BROADCASTER
            }
            val uidInt = (kotlin.math.abs(localUidSeed.hashCode()) % 900_000) + 100_000
            engine.joinChannel(null, channelName, uidInt, options)

            _state.update {
                it.copy(
                    isEngineReady = true,
                    isCameraOff = !isVideo,
                    isSpeakerOn = isVideo,
                    statusNote = "Joining channel..."
                )
            }
        } catch (e: Exception) {
            _state.update {
                it.copy(statusNote = e.localizedMessage ?: "Failed to start Agora RTC")
            }
        }
    }

    fun attachLocalView(surfaceView: SurfaceView) {
        val engine = rtcEngine ?: return
        surfaceView.setZOrderMediaOverlay(true)
        engine.setupLocalVideo(VideoCanvas(surfaceView, VideoCanvas.RENDER_MODE_HIDDEN, 0))
    }

    fun attachRemoteView(surfaceView: SurfaceView, remoteUid: Int) {
        val engine = rtcEngine ?: return
        engine.setupRemoteVideo(VideoCanvas(surfaceView, VideoCanvas.RENDER_MODE_HIDDEN, remoteUid))
    }

    fun toggleMute() {
        val next = !_state.value.isMuted
        rtcEngine?.muteLocalAudioStream(next)
        _state.update { it.copy(isMuted = next) }
    }

    fun toggleCamera() {
        val next = !_state.value.isCameraOff
        rtcEngine?.muteLocalVideoStream(next)
        _state.update { it.copy(isCameraOff = next) }
    }

    fun switchCamera() {
        rtcEngine?.switchCamera()
        _state.update { it.copy(isFrontCamera = !it.isFrontCamera) }
    }

    fun toggleSpeaker() {
        val next = !_state.value.isSpeakerOn
        rtcEngine?.setEnableSpeakerphone(next)
        _state.update { it.copy(isSpeakerOn = next) }
    }

    fun leaveAndDestroy() {
        try {
            rtcEngine?.stopPreview()
            rtcEngine?.leaveChannel()
            RtcEngine.destroy()
        } catch (_: Exception) {
        } finally {
            rtcEngine = null
            _state.value = AgoraCallUiState()
        }
    }
}
