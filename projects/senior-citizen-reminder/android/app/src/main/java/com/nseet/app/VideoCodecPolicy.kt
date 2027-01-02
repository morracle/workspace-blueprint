package com.nseet.app

import android.media.MediaCodecList
import android.media.MediaFormat
import android.media.MediaRecorder

/**
 * Codec, resolution and orientation selection for Nseet's built-in Camera2 video recorder.
 * Prefers HEVC (H.265) at 720p ~2.2 Mbps for ~50% smaller files at equal clarity, and falls
 * back to H.264 at 4 Mbps on devices without an HEVC encoder.
 */
object VideoCodecPolicy {
    const val TARGET_WIDTH = 1280
    const val TARGET_HEIGHT = 720
    const val FRAME_RATE = 30
    const val HEVC_BITRATE = 2_200_000
    const val H264_BITRATE = 4_000_000
    const val AUDIO_BITRATE = 128_000
    const val AUDIO_SAMPLE_RATE = 44_100
    const val AUDIO_CHANNELS = 1

    data class Config(
        val videoEncoder: Int,
        val videoBitRate: Int,
        val codecName: String,
        val audioBitRate: Int = AUDIO_BITRATE,
        val audioSampleRate: Int = AUDIO_SAMPLE_RATE,
        val audioChannels: Int = AUDIO_CHANNELS,
        val frameRate: Int = FRAME_RATE,
        val maxDurationSec: Int = MAX_VIDEO_SECONDS,
    )

    fun chooseConfig(hasHevcEncoder: Boolean): Config =
        if (hasHevcEncoder) {
            Config(
                videoEncoder = MediaRecorder.VideoEncoder.HEVC,
                videoBitRate = HEVC_BITRATE,
                codecName = "hevc",
            )
        } else {
            Config(
                videoEncoder = MediaRecorder.VideoEncoder.H264,
                videoBitRate = H264_BITRATE,
                codecName = "h264",
            )
        }

    fun deviceSupportsHevcEncoder(): Boolean {
        return try {
            val list = MediaCodecList(MediaCodecList.REGULAR_CODECS)
            list.codecInfos.any { info ->
                info.isEncoder && info.supportedTypes.any {
                    it.equals(MediaFormat.MIMETYPE_VIDEO_HEVC, ignoreCase = true)
                }
            }
        } catch (_: Exception) {
            false
        }
    }

    /** Pick 1280x720 if supported, else largest <= 1280x720 preferring 16:9, else smallest. */
    fun chooseVideoSize(
        supported: List<Pair<Int, Int>>,
        targetW: Int = TARGET_WIDTH,
        targetH: Int = TARGET_HEIGHT,
    ): Pair<Int, Int> {
        if (supported.isEmpty()) return targetW to targetH
        supported.firstOrNull { it.first == targetW && it.second == targetH }?.let { return it }
        val fitting = supported.filter { it.first <= targetW && it.second <= targetH && it.first > 0 && it.second > 0 }
        val pool = if (fitting.isNotEmpty()) fitting else supported.filter { it.first > 0 && it.second > 0 }
        if (pool.isEmpty()) return targetW to targetH
        val targetRatio = targetW.toDouble() / targetH.toDouble()
        return pool.minWith(
            compareBy<Pair<Int, Int>>(
                { kotlin.math.abs((it.first.toDouble() / it.second.toDouble()) - targetRatio) > 0.08 },
                { if (fitting.isNotEmpty()) -(it.first * it.second) else (it.first * it.second) },
            ),
        )
    }

    /** Compute MediaRecorder orientation hint in degrees (0, 90, 180, 270). */
    fun orientationHint(sensorOrientation: Int, displayRotationDegrees: Int, isFront: Boolean): Int {
        val raw = if (isFront) {
            (sensorOrientation + displayRotationDegrees) % 360
        } else {
            (sensorOrientation - displayRotationDegrees + 360) % 360
        }
        return ((raw % 360) + 360) % 360
    }
}
