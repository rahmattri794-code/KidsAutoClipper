
package com.kidsautoclipper

import android.content.Context
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                HomeScreen()
            }
        }
    }
}

@Composable
fun HomeScreen() {
    val context = LocalContext.current

    var videoLink by remember { mutableStateOf("") }
    var selectedVideo by remember { mutableStateOf<Uri?>(null) }
    var clipCount by remember { mutableIntStateOf(10) }
    var status by remember { mutableStateOf("Silakan tempel link video") }

    fun validYouTubeLink(link: String): Boolean {
        return try {
            val uri = Uri.parse(link.trim())
            val host = uri.host?.lowercase() ?: return false
            uri.scheme == "https" &&
                (host == "youtube.com" ||
                 host.endsWith(".youtube.com") ||
                 host == "youtu.be")
        } catch (e: Exception) {
            false
        }
    }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            selectedVideo = uri
            status = "Video berhasil dipilih"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(20.dp))

        Text(
            "🎬 KidsAutoClipper 2.0",
            style = MaterialTheme.typography.headlineMedium
        )

        Text("AI Video Studio")

        OutlinedTextField(
            value = videoLink,
            onValueChange = { videoLink = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Link YouTube") },
            placeholder = {
                Text("Tempel link video di sini")
            },
            singleLine = true
        )

        Button(
            onClick = {
                val clipboard =
                    context.getSystemService(Context.CLIPBOARD_SERVICE)
                            as ClipboardManager

                val copiedText = clipboard.primaryClip
                    ?.takeIf { it.itemCount > 0 }
                    ?.getItemAt(0)
                    ?.coerceToText(context)
                    ?.toString()
                    .orEmpty()

                if (copiedText.isNotBlank()) {
                    videoLink = copiedText.trim()
                    status = if (validYouTubeLink(videoLink)) {
                        "Link YouTube berhasil ditempel"
                    } else {
                        "Link bukan URL YouTube yang valid"
                    }
                } else {
                    status = "Clipboard masih kosong"
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("TEMPEL LINK")
        }

        Button(
            onClick = {
                if (validYouTubeLink(videoLink)) {
                    context.startActivity(
                        Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse(videoLink.trim())
                        )
                    )
                } else {
                    status = "Masukkan link YouTube yang valid"
                }
            },
            enabled = videoLink.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("BUKA VIDEO YOUTUBE")
        }

        HorizontalDivider()

        Text("Pilih video yang boleh Anda edit")

        Button(
            onClick = {
                picker.launch(arrayOf("video/*"))
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("PILIH FILE VIDEO")
        }

        Text(
            selectedVideo?.lastPathSegment
                ?: "Belum ada video dipilih"
        )

        Text("Target jumlah klip: $clipCount")

        Slider(
            value = clipCount.toFloat(),
            onValueChange = {
                clipCount = it.toInt()
            },
            valueRange = 10f..20f,
            steps = 9
        )

        Button(
            onClick = {
                status = "File siap untuk tahap pemotongan video"
            },
            enabled = selectedVideo != null,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("MULAI CLIPPING")
        }

        Text(status)

        Text(
            "Catatan: fitur ini belum mengunduh video YouTube " +
            "atau memotong video otomatis. Gunakan file yang " +
            "Anda miliki atau punya izin untuk mengedit.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}



