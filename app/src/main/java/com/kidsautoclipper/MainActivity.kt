
package com.kidsautoclipper

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    var selectedVideo by remember {
        mutableStateOf<Uri?>(null)
    }

    var clipCount by remember {
        mutableIntStateOf(10)
    }

    var status by remember {
        mutableStateOf("Silakan pilih video")
    }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            selectedVideo = uri
            status = "Video berhasil dipilih"
        }
    }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(25.dp))

            Text(
                "🎬 Kids Auto Clipper",
                style = MaterialTheme.typography.headlineMedium
            )

            Text("AI Video Studio")

            Button(
                onClick = {
                    picker.launch(arrayOf("video/*"))
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("PILIH VIDEO")
            }

            Text(
                selectedVideo?.lastPathSegment
                    ?: "Belum ada video"
            )

            Text("Jumlah klip: $clipCount")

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
                    status = "Video siap diproses pada tahap berikutnya"
                },
                enabled = selectedVideo != null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("MULAI CLIPPING")
            }

            Text(status)
        }
    }
}
