package com.nguyenhieu.edgedock

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

/**
 * 1ms transparent foreground Activity used to legally start Android 14+
 * FOREGROUND_SERVICE_TYPE_MICROPHONE recording from a floating overlay gesture,
 * and to request RECORD_AUDIO permission cleanly on first use.
 */
class VoiceRecordTrampolineActivity : Activity() {

    companion object {
        private const val REQ_RECORD_AUDIO = 7011
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (QuickVoiceRecorderService.isRecording) {
            QuickVoiceRecorderService.stop(this)
            finishQuietly()
            return
        }

        val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            QuickVoiceRecorderService.start(this)
            finishQuietly()
        } else {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.RECORD_AUDIO),
                REQ_RECORD_AUDIO
            )
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_RECORD_AUDIO) {
            val ok = grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED
            if (ok) {
                QuickVoiceRecorderService.start(this)
            } else {
                Toast.makeText(this, "Cần cấp quyền Micro để ghi âm nhanh", Toast.LENGTH_SHORT).show()
            }
        }
        finishQuietly()
    }

    private fun finishQuietly() {
        finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }
}
