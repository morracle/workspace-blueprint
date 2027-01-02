package com.nseet.app

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.RectF
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.util.Size
import android.view.Gravity
import android.view.Surface
import android.view.TextureView
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Built-in Camera2 + MediaRecorder video recorder (zero AndroidX, zero CameraX).
 * Records H.265/HEVC at 720p (~2.2 Mbps) with AAC-LC 44.1 kHz mono audio, falling back
 * to H.264 (~4 Mbps) if no HEVC encoder is available. Capped at 60 s with a large visible
 * timer, rear camera by default with a switch button, and saves directly to
 * [Store.pendingVideoFile] so existing playback and deletion flows work unchanged.
 */
class VideoRecorderActivity : BaseActivity() {
    private lateinit var previewWrap: FrameLayout
    private lateinit var textureView: TextureView
    private lateinit var timerText: TextView
    private lateinit var statusText: TextView
    private lateinit var recordBtn: TextView
    private lateinit var switchBtn: TextView
    private lateinit var cancelBtn: TextView
    private lateinit var permCard: LinearLayout

    private var cameraManager: CameraManager? = null
    private var cameraThread: HandlerThread? = null
    private var cameraHandler: Handler? = null
    private var cameraDevice: CameraDevice? = null
    private var captureSession: CameraCaptureSession? = null
    private var mediaRecorder: MediaRecorder? = null

    private var backCameraId: String? = null
    private var frontCameraId: String? = null
    private var currentCameraId: String? = null
    private var sensorOrientation: Int = 90
    private var videoSize: Size = Size(VideoCodecPolicy.TARGET_WIDTH, VideoCodecPolicy.TARGET_HEIGHT)
    private var previewSize: Size = Size(VideoCodecPolicy.TARGET_WIDTH, VideoCodecPolicy.TARGET_HEIGHT)

    private var isRecording = false
    private var isStopping = false
    private var recordStartedAt = 0L
    private val uiHandler = Handler(Looper.getMainLooper())
    private val timerTick = object : Runnable {
        override fun run() {
            if (!isRecording) return
            val elapsedSec = ((System.currentTimeMillis() - recordStartedAt) / 1000L).toInt().coerceAtLeast(0)
            val leftSec = (MAX_VIDEO_SECONDS - elapsedSec).coerceAtLeast(0)
            timerText.text = formatClock(elapsedSec) + "  /  " + formatClock(MAX_VIDEO_SECONDS)
            statusText.text = s(R.string.camera_recording, leftSec.toString())
            if (elapsedSec >= MAX_VIDEO_SECONDS) {
                stopRecording(save = true)
            } else {
                uiHandler.postDelayed(this, 250L)
            }
        }
    }

    private val surfaceListener = object : TextureView.SurfaceTextureListener {
        override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
            if (hasPermissions()) openCameraDevice()
        }
        override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
            configurePreviewTransform(width, height)
        }
        override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean = true
        override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        cameraManager = getSystemService(Context.CAMERA_SERVICE) as CameraManager
        discoverCameras()
        buildUi()
        if (!hasPermissions()) {
            showPermissionCard(true)
        } else {
            showPermissionCard(false)
        }
    }

    override fun onResume() {
        super.onResume()
        startCameraThread()
        if (hasPermissions()) {
            showPermissionCard(false)
            if (textureView.isAvailable) {
                openCameraDevice()
            } else {
                textureView.surfaceTextureListener = surfaceListener
            }
        }
    }

    override fun onPause() {
        if (isRecording) {
            stopRecording(save = false)
        }
        closeCamera()
        stopCameraThread()
        super.onPause()
    }

    private fun hasPermissions(): Boolean =
        checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED &&
            checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    private fun discoverCameras() {
        val mgr = cameraManager ?: return
        try {
            for (id in mgr.cameraIdList) {
                val chars = mgr.getCameraCharacteristics(id)
                val facing = chars.get(CameraCharacteristics.LENS_FACING)
                if (facing == CameraCharacteristics.LENS_FACING_BACK && backCameraId == null) {
                    backCameraId = id
                } else if (facing == CameraCharacteristics.LENS_FACING_FRONT && frontCameraId == null) {
                    frontCameraId = id
                }
            }
            currentCameraId = backCameraId ?: frontCameraId ?: mgr.cameraIdList.firstOrNull()
        } catch (e: Exception) {
            AppLog.e("Recorder", "discoverCameras failed", e)
        }
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GlowDrawable(palette)
            fitsSystemWindows = true
            setPadding(dp(14f), dp(18f), dp(14f), dp(18f))
        }
        setContentView(root)

        // Header + large countdown timer
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            layoutParams = lp(bottom = 10f)
        }
        header.addView(tv(s(R.string.camera_title), 1.3f, true, palette.ink, Gravity.CENTER))
        timerText = tv("00:00  /  01:00", 1.65f, true, palette.gold, Gravity.CENTER).apply {
            layoutParams = lp(top = 6f)
            setPadding(dp(18f), dp(6f), dp(18f), dp(6f))
            background = Ui.solid(this@VideoRecorderActivity, palette.goldSoft, 999f, 2f, palette.gold)
        }
        header.addView(timerText)
        statusText = tv(s(R.string.camera_maxNotice), 0.95f, false, palette.inkSoft, Gravity.CENTER).apply {
            layoutParams = lp(top = 6f)
        }
        header.addView(statusText)
        root.addView(header)

        // Preview container (takes remaining vertical space)
        previewWrap = FrameLayout(this).apply {
            background = Ui.solid(this@VideoRecorderActivity, Color.BLACK, 24f, 2f, palette.glassBorder)
            clipToOutline = true
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f).apply {
                bottomMargin = dp(12f)
            }
        }
        textureView = TextureView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
                Gravity.CENTER,
            )
            surfaceTextureListener = surfaceListener
        }
        previewWrap.addView(textureView)

        // Permission explanation overlay
        permCard = card(radiusDp = 24f, borderColor = palette.accent).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER,
            ).apply {
                marginStart = dp(14f)
                marginEnd = dp(14f)
            }
            visibility = View.GONE
        }
        permCard.addView(tv(s(R.string.camera_permTitle), 1.25f, true, palette.ink, Gravity.CENTER))
        permCard.addView(tv(s(R.string.camera_permBody), 1.0f, false, palette.inkSoft, Gravity.CENTER).apply {
            layoutParams = lp(top = 10f, bottom = 16f)
        })
        permCard.addView(hugeButton(s(R.string.camera_permAllow), Btn.PRIMARY) {
            requestPermissions(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO), REQ_CAM_MIC)
        }, lp(bottom = 10f))
        permCard.addView(hugeButton(s(R.string.camera_cancel), Btn.GLASS) {
            setResult(RESULT_CANCELED)
            finish()
        })
        previewWrap.addView(permCard)
        root.addView(previewWrap)

        // Primary Record / Stop button
        recordBtn = hugeButton(s(R.string.camera_record), Btn.PRIMARY) {
            if (isRecording) stopRecording(save = true) else startRecording()
        }
        recordBtn.minimumHeight = dp(tapDp + 18f)
        root.addView(recordBtn, lp(bottom = 10f))

        // Secondary row: Switch camera + Cancel
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = lp()
        }
        switchBtn = hugeButton(s(R.string.camera_switch), Btn.PERI) {
            switchCamera()
        }
        val canSwitch = backCameraId != null && frontCameraId != null
        switchBtn.visibility = if (canSwitch) View.VISIBLE else View.GONE
        row.addView(switchBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginEnd = dp(10f)
        })
        cancelBtn = hugeButton(s(R.string.camera_cancel), Btn.GLASS) {
            if (isRecording) stopRecording(save = false)
            setResult(RESULT_CANCELED)
            finish()
        }
        row.addView(cancelBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(row)
    }

    private fun showPermissionCard(show: Boolean) {
        permCard.visibility = if (show) View.VISIBLE else View.GONE
        recordBtn.isEnabled = !show
        recordBtn.alpha = if (show) 0.45f else 1f
        switchBtn.isEnabled = !show
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQ_CAM_MIC) return
        if (hasPermissions()) {
            showPermissionCard(false)
            if (textureView.isAvailable) openCameraDevice() else textureView.surfaceTextureListener = surfaceListener
        } else {
            toast(s(R.string.composer_cameraDenied))
            setResult(RESULT_CANCELED)
            finish()
        }
    }

    private fun startCameraThread() {
        if (cameraThread != null) return
        cameraThread = HandlerThread("NseetCamera").apply { start() }
        cameraHandler = Handler(cameraThread!!.looper)
    }

    private fun stopCameraThread() {
        try {
            cameraThread?.quitSafely()
            cameraThread?.join(1000L)
        } catch (_: Exception) {
        }
        cameraThread = null
        cameraHandler = null
    }

    private fun openCameraDevice() {
        val mgr = cameraManager ?: return
        val camId = currentCameraId
        if (camId == null) {
            toast(s(R.string.composer_cameraUnsupported))
            setResult(RESULT_CANCELED)
            finish()
            return
        }
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) return
        closeCamera()
        try {
            val chars = mgr.getCameraCharacteristics(camId)
            sensorOrientation = chars.get(CameraCharacteristics.SENSOR_ORIENTATION) ?: 90
            val map = chars.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
            val recSizes = map?.getOutputSizes(MediaRecorder::class.java)?.map { it.width to it.height } ?: emptyList()
            val chosen = VideoCodecPolicy.chooseVideoSize(recSizes)
            videoSize = Size(chosen.first, chosen.second)
            val prevSizes = map?.getOutputSizes(SurfaceTexture::class.java)?.map { it.width to it.height } ?: emptyList()
            val chosenPrev = VideoCodecPolicy.chooseVideoSize(prevSizes, videoSize.width, videoSize.height)
            previewSize = Size(chosenPrev.first, chosenPrev.second)
            runOnUiThread { configurePreviewTransform(textureView.width, textureView.height) }

            mgr.openCamera(camId, object : CameraDevice.StateCallback() {
                override fun onOpened(camera: CameraDevice) {
                    cameraDevice = camera
                    startPreviewSession()
                }
                override fun onDisconnected(camera: CameraDevice) {
                    camera.close()
                    if (cameraDevice == camera) cameraDevice = null
                }
                override fun onError(camera: CameraDevice, error: Int) {
                    AppLog.e("Recorder", "camera error code=$error")
                    camera.close()
                    if (cameraDevice == camera) cameraDevice = null
                    runOnUiThread {
                        statusText.text = s(R.string.composer_cameraError)
                    }
                }
            }, cameraHandler)
        } catch (e: Exception) {
            AppLog.e("Recorder", "openCameraDevice failed", e)
            statusText.text = s(R.string.composer_cameraError)
        }
    }

    private fun startPreviewSession() {
        val cam = cameraDevice ?: return
        val st = textureView.surfaceTexture ?: return
        closeSession()
        try {
            st.setDefaultBufferSize(previewSize.width, previewSize.height)
            val previewSurface = Surface(st)
            val builder = cam.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                addTarget(previewSurface)
                set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
            }
            @Suppress("DEPRECATION")
            cam.createCaptureSession(listOf(previewSurface), object : CameraCaptureSession.StateCallback() {
                override fun onConfigured(session: CameraCaptureSession) {
                    if (cameraDevice == null) return
                    captureSession = session
                    try {
                        session.setRepeatingRequest(builder.build(), null, cameraHandler)
                        runOnUiThread {
                            statusText.text = s(R.string.camera_ready)
                            recordBtn.isEnabled = true
                            recordBtn.alpha = 1f
                        }
                    } catch (e: Exception) {
                        AppLog.e("Recorder", "preview repeating failed", e)
                    }
                }
                override fun onConfigureFailed(session: CameraCaptureSession) {
                    AppLog.e("Recorder", "preview configure failed")
                }
            }, cameraHandler)
        } catch (e: Exception) {
            AppLog.e("Recorder", "startPreviewSession failed", e)
        }
    }

    private fun startRecording() {
        if (isRecording || isStopping) return
        val cam = cameraDevice ?: return
        val st = textureView.surfaceTexture ?: return

        // Play soft haptic before opening MediaRecorder so the mic doesn't capture it.
        tapFeedback()

        val outFile = store.pendingVideoFile()
        try {
            if (outFile.exists()) outFile.delete()
        } catch (_: Exception) {
        }

        val hasHevc = VideoCodecPolicy.deviceSupportsHevcEncoder()
        val cfg = VideoCodecPolicy.chooseConfig(hasHevc)
        val isFront = currentCameraId != null && currentCameraId == frontCameraId
        val hint = VideoCodecPolicy.orientationHint(sensorOrientation, displayRotationDegrees(), isFront)

        val rec = try {
            prepareRecorder(outFile.absolutePath, cfg, hint)
        } catch (e: Exception) {
            AppLog.w("Recorder", "prepare failed for " + cfg.codecName + ", trying H.264 fallback", e)
            val fallback = VideoCodecPolicy.chooseConfig(hasHevcEncoder = false)
            try {
                prepareRecorder(outFile.absolutePath, fallback, hint)
            } catch (e2: Exception) {
                AppLog.e("Recorder", "MediaRecorder prepare failed", e2)
                toast(s(R.string.composer_cameraError))
                return
            }
        }
        mediaRecorder = rec
        closeSession()

        try {
            st.setDefaultBufferSize(previewSize.width, previewSize.height)
            val previewSurface = Surface(st)
            val recorderSurface = rec.surface
            val builder = cam.createCaptureRequest(CameraDevice.TEMPLATE_RECORD).apply {
                addTarget(previewSurface)
                addTarget(recorderSurface)
                set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
            }
            @Suppress("DEPRECATION")
            cam.createCaptureSession(listOf(previewSurface, recorderSurface), object : CameraCaptureSession.StateCallback() {
                override fun onConfigured(session: CameraCaptureSession) {
                    if (cameraDevice == null) return
                    captureSession = session
                    try {
                        session.setRepeatingRequest(builder.build(), null, cameraHandler)
                        rec.start()
                        isRecording = true
                        recordStartedAt = System.currentTimeMillis()
                        AppLog.i("Recorder", "recording started codec=" + cfg.codecName + " size=" + videoSize.width + "x" + videoSize.height + " hint=" + hint)
                        runOnUiThread {
                            updateRecordingUi(true)
                            uiHandler.post(timerTick)
                        }
                    } catch (e: Exception) {
                        AppLog.e("Recorder", "rec.start failed", e)
                        releaseRecorder()
                        runOnUiThread {
                            updateRecordingUi(false)
                            toast(s(R.string.composer_cameraError))
                        }
                        startPreviewSession()
                    }
                }
                override fun onConfigureFailed(session: CameraCaptureSession) {
                    AppLog.e("Recorder", "record session configure failed")
                    releaseRecorder()
                    runOnUiThread { toast(s(R.string.composer_cameraError)) }
                    startPreviewSession()
                }
            }, cameraHandler)
        } catch (e: Exception) {
            AppLog.e("Recorder", "startRecording failed", e)
            releaseRecorder()
            startPreviewSession()
        }
    }

    private fun prepareRecorder(path: String, cfg: VideoCodecPolicy.Config, orientationHint: Int): MediaRecorder {
        @Suppress("DEPRECATION")
        val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(this)
        } else {
            MediaRecorder()
        }
        try {
            rec.setAudioSource(MediaRecorder.AudioSource.CAMCORDER)
            rec.setVideoSource(MediaRecorder.VideoSource.SURFACE)
            rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            rec.setOutputFile(path)
            rec.setVideoEncodingBitRate(cfg.videoBitRate)
            rec.setVideoFrameRate(cfg.frameRate)
            rec.setVideoSize(videoSize.width, videoSize.height)
            rec.setVideoEncoder(cfg.videoEncoder)
            rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            rec.setAudioChannels(cfg.audioChannels)
            rec.setAudioSamplingRate(cfg.audioSampleRate)
            rec.setAudioEncodingBitRate(cfg.audioBitRate)
            rec.setMaxDuration(cfg.maxDurationSec * 1000)
            rec.setOrientationHint(orientationHint)
            rec.setOnInfoListener { _, what, _ ->
                if (what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED) {
                    runOnUiThread { stopRecording(save = true) }
                }
            }
            rec.prepare()
            return rec
        } catch (e: Exception) {
            try {
                rec.release()
            } catch (_: Exception) {
            }
            throw e
        }
    }

    private fun stopRecording(save: Boolean) {
        if (!isRecording || isStopping) return
        isStopping = true
        isRecording = false
        uiHandler.removeCallbacks(timerTick)
        try {
            captureSession?.stopRepeating()
            captureSession?.abortCaptures()
        } catch (_: Exception) {
        }
        var ok = false
        try {
            mediaRecorder?.stop()
            ok = true
        } catch (e: Exception) {
            AppLog.w("Recorder", "stop failed (too short?): " + e.message)
        }
        releaseRecorder()
        closeSession()
        isStopping = false

        val outFile = store.pendingVideoFile()
        if (save && ok && outFile.exists() && outFile.length() > 0L) {
            AppLog.i("Recorder", "saved video " + outFile.length() + " bytes")
            setResult(RESULT_OK)
            finish()
        } else {
            try {
                outFile.delete()
            } catch (_: Exception) {
            }
            if (!isFinishing && !isDestroyed) {
                updateRecordingUi(false)
                startPreviewSession()
            }
        }
    }

    private fun switchCamera() {
        if (isRecording) return
        val next = if (currentCameraId == backCameraId) frontCameraId else backCameraId
        if (next == null || next == currentCameraId) return
        currentCameraId = next
        openCameraDevice()
    }

    private fun updateRecordingUi(recording: Boolean) {
        if (recording) {
            recordBtn.text = "■  " + s(R.string.camera_stop)
            recordBtn.background = Ui.solid(this, palette.danger, 20f)
            recordBtn.setTextColor(Color.WHITE)
            switchBtn.isEnabled = false
            switchBtn.alpha = 0.4f
        } else {
            recordBtn.text = s(R.string.camera_record)
            recordBtn.background = Ui.solid(this, palette.accent, 20f)
            recordBtn.setTextColor(palette.accentInk)
            timerText.text = "00:00  /  " + formatClock(MAX_VIDEO_SECONDS)
            statusText.text = s(R.string.camera_ready)
            switchBtn.isEnabled = true
            switchBtn.alpha = 1f
        }
    }

    private fun configurePreviewTransform(viewWidth: Int, viewHeight: Int) {
        if (viewWidth <= 0 || viewHeight <= 0) return
        val rotation = displayRotationDegrees()
        val matrix = Matrix()
        val viewRect = RectF(0f, 0f, viewWidth.toFloat(), viewHeight.toFloat())
        val bufferRect = RectF(0f, 0f, previewSize.height.toFloat(), previewSize.width.toFloat())
        val cx = viewRect.centerX()
        val cy = viewRect.centerY()
        if (rotation == 90 || rotation == 270) {
            bufferRect.offset(cx - bufferRect.centerX(), cy - bufferRect.centerY())
            matrix.setRectToRect(viewRect, bufferRect, Matrix.ScaleToFit.FILL)
            val scale = maxOf(
                viewHeight.toFloat() / previewSize.height.toFloat(),
                viewWidth.toFloat() / previewSize.width.toFloat(),
            )
            matrix.postScale(scale, scale, cx, cy)
            matrix.postRotate((360 - rotation).toFloat(), cx, cy)
        } else if (rotation == 180) {
            matrix.postRotate(180f, cx, cy)
        }
        textureView.setTransform(matrix)
    }

    private fun displayRotationDegrees(): Int {
        @Suppress("DEPRECATION")
        val rot = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display?.rotation ?: Surface.ROTATION_0
        } else {
            windowManager.defaultDisplay.rotation
        }
        return when (rot) {
            Surface.ROTATION_90 -> 90
            Surface.ROTATION_180 -> 180
            Surface.ROTATION_270 -> 270
            else -> 0
        }
    }

    private fun formatClock(sec: Int): String {
        val m = sec / 60
        val s = sec % 60
        return String.format(java.util.Locale.US, "%02d:%02d", m, s)
    }

    private fun releaseRecorder() {
        val rec = mediaRecorder
        mediaRecorder = null
        try {
            rec?.release()
        } catch (_: Exception) {
        }
    }

    private fun closeSession() {
        val sess = captureSession
        captureSession = null
        try {
            sess?.close()
        } catch (_: Exception) {
        }
    }

    private fun closeCamera() {
        closeSession()
        val cam = cameraDevice
        cameraDevice = null
        try {
            cam?.close()
        } catch (_: Exception) {
        }
        releaseRecorder()
    }

    companion object {
        private const val REQ_CAM_MIC = 204
    }
}
