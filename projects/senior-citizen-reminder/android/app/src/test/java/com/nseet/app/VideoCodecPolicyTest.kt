package com.nseet.app

import android.media.MediaRecorder
import org.junit.Assert.assertEquals
import org.junit.Test

class VideoCodecPolicyTest {
    @Test
    fun selectsHevcWhenSupported() {
        val cfg = VideoCodecPolicy.chooseConfig(hasHevcEncoder = true)
        assertEquals(MediaRecorder.VideoEncoder.HEVC, cfg.videoEncoder)
        assertEquals(2_200_000, cfg.videoBitRate)
        assertEquals("hevc", cfg.codecName)
        assertEquals(128_000, cfg.audioBitRate)
        assertEquals(44_100, cfg.audioSampleRate)
        assertEquals(1, cfg.audioChannels)
        assertEquals(60, cfg.maxDurationSec)
    }

    @Test
    fun fallsBackToH264WhenHevcMissing() {
        val cfg = VideoCodecPolicy.chooseConfig(hasHevcEncoder = false)
        assertEquals(MediaRecorder.VideoEncoder.H264, cfg.videoEncoder)
        assertEquals(4_000_000, cfg.videoBitRate)
        assertEquals("h264", cfg.codecName)
    }

    @Test
    fun choosesExact720pWhenAvailable() {
        val size = VideoCodecPolicy.chooseVideoSize(
            listOf(1920 to 1080, 1280 to 720, 640 to 480, 320 to 240),
        )
        assertEquals(1280 to 720, size)
    }

    @Test
    fun choosesBestFitting16By9WhenExact720pMissing() {
        val size = VideoCodecPolicy.chooseVideoSize(
            listOf(1920 to 1080, 960 to 540, 640 to 480),
        )
        assertEquals(960 to 540, size)
    }

    @Test
    fun computesOrientationHintForBackAndFront() {
        assertEquals(90, VideoCodecPolicy.orientationHint(90, 0, isFront = false))
        assertEquals(0, VideoCodecPolicy.orientationHint(90, 90, isFront = false))
        assertEquals(270, VideoCodecPolicy.orientationHint(270, 0, isFront = true))
        assertEquals(0, VideoCodecPolicy.orientationHint(270, 90, isFront = true))
    }
}
