package com.proaudio.dlms

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import com.proaudio.dlms.service.DlmsBackgroundService
import com.proaudio.dlms.ui.DlmsRackScreen

class MainActivity : ComponentActivity() {

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions[Manifest.permission.RECORD_AUDIO] == true) {
            startDlmsService()
        }
    }

    @RequiresApi(Build.VERSION_CODES.P)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val requiredPermissions = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requiredPermissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        permissionLauncher.launch(requiredPermissions.toTypedArray())

        setContent {
            DlmsRackScreen(
                engine = DlmsBackgroundService.sharedEngine,
                onToggleService = { enable ->
                    if (enable) startDlmsService()
                    else stopService(Intent(this, DlmsBackgroundService::class.java))
                }
            )
        }
    }

    private fun startDlmsService() {
        val intent = Intent(this, DlmsBackgroundService::class.java)
        ContextCompat.startForegroundService(this, intent)
    }
}
