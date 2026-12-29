package com.hanakokun7.folygonic

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.Settings
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class MainActivity : ComponentActivity() {
    private lateinit var tts: TextToSpeech
    private var storagePermissionRequested = false
    private var publicStorageWasGranted = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestPublicStorageAccess()
        val db = DictionaryDb(this)
        publicStorageWasGranted = db.canUsePublicStorage()
        tts = TextToSpeech(this) { }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerForActivityResult(ActivityResultContracts.RequestPermission()) {}.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        StudyNotifications.schedule(this)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Color(0xFF03A9F4),
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFF81D4FA),
                    onPrimaryContainer = Color(0xFF01579B),
                    secondary = Color(0xFF03A9F4),
                    onSecondary = Color.White,
                    secondaryContainer = Color(0xFFB3E5FC),
                    onSecondaryContainer = Color(0xFF01579B),
                    tertiary = Color(0xFF03A9F4),
                    onTertiary = Color.White,
                    tertiaryContainer = Color(0xFFB3E5FC),
                    onTertiaryContainer = Color(0xFF01579B)
                )
            ) {
                App(db = db, onSpeak = ::speak)
            }
        }
    }
    override fun onDestroy() { tts.shutdown(); super.onDestroy() }
    override fun onResume() {
        super.onResume()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            storagePermissionRequested &&
            Environment.isExternalStorageManager() &&
            !publicStorageWasGranted
        ) {
            recreate()
        }
    }

    private fun requestPublicStorageAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (!Environment.isExternalStorageManager()) {
                storagePermissionRequested = true
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:$packageName"))
                startActivity(intent)
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
            checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            storagePermissionRequested = true
            registerForActivityResult(
                ActivityResultContracts.RequestMultiplePermissions()
            ) { }.launch(arrayOf(
                Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ))
        }
    }
    private fun speak(text: String) {
        val setting = DictionaryDb(this).setting()
        val locale = when (setting?.first) {
            "ja-JP" -> Locale.JAPANESE
            "ko-KR" -> Locale.KOREAN
            "zh-CN" -> Locale.SIMPLIFIED_CHINESE
            "ru-RU" -> Locale("ru")
            "es-ES" -> Locale("es")
            else -> Locale.US
        }
        tts.language = locale
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "word")
    }
}
