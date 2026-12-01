package com.nguyenhieu.edgedock

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class QuickVoiceRecorderService : Service() {

    companion object {
        private const val CHANNEL_ID = "edge_dock_voice_rec_channel"
        private const val NOTIF_ID = 7022
        const val ACTION_START = "com.nguyenhieu.edgedock.ACTION_REC_START"
        const val ACTION_STOP = "com.nguyenhieu.edgedock.ACTION_REC_STOP"

        @Volatile
        var isRecording: Boolean = false
            private set

        fun start(context: Context) {
            val i = Intent(context, QuickVoiceRecorderService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(i)
            } else {
                context.startService(i)
            }
        }

        fun stop(context: Context) {
            val i = Intent(context, QuickVoiceRecorderService::class.java).apply {
                action = ACTION_STOP
            }
            try {
                context.startService(i)
            } catch (_: Throwable) {
            }
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private var wm: WindowManager? = null
    private var recorder: MediaRecorder? = null
    private var outputPfd: ParcelFileDescriptor? = null
    private var outputUri: Uri? = null
    private var legacyFile: File? = null
    private var startedAtMs: Long = 0L

    private var pillRoot: FrameLayout? = null
    private var timerTv: TextView? = null
    private var redDotView: View? = null
    private var dotBright: Boolean = true

    private val tickRunnable = object : Runnable {
        override fun run() {
            if (!isRecording) return
            val elapsedSec = ((System.currentTimeMillis() - startedAtMs) / 1000L).coerceAtLeast(0L)
            val mm = elapsedSec / 60L
            val ss = elapsedSec % 60L
            val formatted = String.format(Locale.US, "%02d:%02d", mm, ss)
            timerTv?.text = formatted
            dotBright = !dotBright
            redDotView?.alpha = if (dotBright) 1f else 0.35f
            handler.postDelayed(this, 500L)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopAndSaveRecording()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START, null -> {
                if (!isRecording) {
                    startRecordingFlow()
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(tickRunnable)
        if (isRecording) {
            stopAndSaveRecording(silentToast = true)
        } else {
            detachFloatingPill()
        }
        super.onDestroy()
    }

    private fun dp(v: Float): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, resources.displayMetrics).toInt()

    private fun startForegroundMic(): Boolean {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "Ghi âm nhanh Edge Dock",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                setShowBadge(false)
                setSound(null, null)
            }
            nm.createNotificationChannel(ch)
        }
        val stopIntent = Intent(this, QuickVoiceRecorderService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPi = PendingIntent.getService(
            this,
            7022,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_fg)
            .setContentTitle("Đang ghi âm")
            .setContentText("Chạm Dừng hoặc kéo lại góc trên phải để lưu")
            .setOngoing(true)
            .setSilent(true)
            .addAction(0, "■ Dừng & Lưu", stopPi)
            .build()

        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
            } else {
                startForeground(NOTIF_ID, notif)
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun startRecordingFlow() {
        if (!startForegroundMic()) {
            Toast.makeText(this, "Không thể mở Micro ghi âm", Toast.LENGTH_SHORT).show()
            stopSelf()
            return
        }

        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "GhiAm_$stamp.m4a"

        try {
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(this)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioSamplingRate(44100)
            mr.setAudioEncodingBitRate(128000)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val relDir = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    "${Environment.DIRECTORY_RECORDINGS}/EdgeDock"
                } else {
                    "${Environment.DIRECTORY_MUSIC}/EdgeDock"
                }
                val values = ContentValues().apply {
                    put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Audio.Media.MIME_TYPE, "audio/mp4")
                    put(MediaStore.Audio.Media.RELATIVE_PATH, relDir)
                    put(MediaStore.Audio.Media.IS_PENDING, 1)
                }
                val uri = contentResolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("MediaStore insert failed")
                val pfd = contentResolver.openFileDescriptor(uri, "w")
                    ?: throw IllegalStateException("Cannot open audio file descriptor")
                outputUri = uri
                outputPfd = pfd
                mr.setOutputFile(pfd.fileDescriptor)
            } else {
                val dir = File(getExternalFilesDir(Environment.DIRECTORY_MUSIC), "EdgeDock").apply { mkdirs() }
                val out = File(dir, fileName)
                legacyFile = out
                mr.setOutputFile(out.absolutePath)
            }

            mr.prepare()
            mr.start()

            recorder = mr
            startedAtMs = System.currentTimeMillis()
            isRecording = true
            attachFloatingPill()
            handler.post(tickRunnable)
            Toast.makeText(this, "Đang ghi âm...", Toast.LENGTH_SHORT).show()
        } catch (t: Throwable) {
            cleanupFailedStart()
            Toast.makeText(this, "Lỗi ghi âm: ${t.message ?: "không rõ"}", Toast.LENGTH_SHORT).show()
            stopSelf()
        }
    }

    private fun cleanupFailedStart() {
        try {
            recorder?.release()
        } catch (_: Throwable) {
        }
        recorder = null
        try {
            outputPfd?.close()
        } catch (_: Throwable) {
        }
        outputPfd = null
        outputUri?.let {
            try {
                contentResolver.delete(it, null, null)
            } catch (_: Throwable) {
            }
        }
        outputUri = null
        isRecording = false
        detachFloatingPill()
    }

    private fun stopAndSaveRecording(silentToast: Boolean = false) {
        handler.removeCallbacks(tickRunnable)
        val wasRecording = isRecording
        isRecording = false
        val elapsedSec = ((System.currentTimeMillis() - startedAtMs) / 1000L).coerceAtLeast(0L)

        try {
            recorder?.stop()
        } catch (_: Throwable) {
        }
        try {
            recorder?.release()
        } catch (_: Throwable) {
        }
        recorder = null

        try {
            outputPfd?.close()
        } catch (_: Throwable) {
        }
        outputPfd = null

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            outputUri?.let { uri ->
                try {
                    val doneVals = ContentValues().apply {
                        put(MediaStore.Audio.Media.IS_PENDING, 0)
                    }
                    contentResolver.update(uri, doneVals, null, null)
                } catch (_: Throwable) {
                }
            }
        }
        outputUri = null
        legacyFile = null
        detachFloatingPill()

        if (wasRecording && !silentToast) {
            val durStr = String.format(Locale.US, "%02d:%02d", elapsedSec / 60L, elapsedSec % 60L)
            Toast.makeText(this, "Đã lưu ghi âm ($durStr) vào Recordings/EdgeDock", Toast.LENGTH_SHORT).show()
        }
    }

    private fun attachFloatingPill() {
        if (!Settings.canDrawOverlays(this)) return
        detachFloatingPill()
        val windowMgr = (getSystemService(Context.WINDOW_SERVICE) as? WindowManager) ?: return
        wm = windowMgr

        val root = FrameLayout(this)
        val pill = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#F0181C25"))
                setStroke(dp(1f).coerceAtLeast(1), Color.parseColor("#6B262F"))
                cornerRadius = dp(99f).toFloat()
            }
            setPadding(dp(10f), dp(6f), dp(8f), dp(6f))
            elevation = dp(8f).toFloat()
            setOnClickListener {
                stopAndSaveRecording()
                stopSelf()
            }
        }

        val dot = View(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#EF4444"))
            }
        }
        val tv = TextView(this).apply {
            text = "00:00"
            setTextColor(Color.parseColor("#F8FAFC"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            fontFeatureSettings = "tnum"
        }
        val stopSquare = View(this).apply {
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#EF4444"))
                cornerRadius = dp(2.5f).toFloat()
            }
        }
        val stopBox = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#2F1A20"))
                cornerRadius = dp(99f).toFloat()
            }
            addView(
                stopSquare,
                FrameLayout.LayoutParams(dp(8f), dp(8f)).apply { gravity = Gravity.CENTER }
            )
        }

        pill.addView(dot, LinearLayout.LayoutParams(dp(8f), dp(8f)))
        pill.addView(
            tv,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginStart = dp(6f)
                marginEnd = dp(8f)
            }
        )
        pill.addView(stopBox, LinearLayout.LayoutParams(dp(22f), dp(22f)))

        root.addView(
            pill,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        )

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = dp(12f)
            y = dp(46f)
        }

        pillRoot = root
        timerTv = tv
        redDotView = dot
        try {
            windowMgr.addView(root, params)
        } catch (_: Throwable) {
            pillRoot = null
            timerTv = null
            redDotView = null
        }
    }

    private fun detachFloatingPill() {
        val r = pillRoot ?: return
        pillRoot = null
        timerTv = null
        redDotView = null
        try {
            wm?.removeViewImmediate(r)
        } catch (_: Throwable) {
            try {
                wm?.removeView(r)
            } catch (_: Throwable) {
            }
        }
    }
}
