
package com.kidsautoclipper

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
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
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.FFprobeKit
import com.arthenica.ffmpegkit.ReturnCode
import java.io.File
import java.util.Locale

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

fun copyVideo(context: Context, uri: Uri): File {
    val input = File(context.cacheDir, "source_video.mp4")
    context.contentResolver.openInputStream(uri).use { stream ->
        requireNotNull(stream) { "Tidak bisa membuka video" }
        input.outputStream().use { output ->
            stream.copyTo(output)
        }
    }
    return input
}

fun saveVideo(context: Context, file: File, index: Int): String {
    if (Build.VERSION.SDK_INT >= 29) {
        val values = ContentValues().apply {
            put(
                MediaStore.Video.Media.DISPLAY_NAME,
                "KidsAutoClipper_$index.mp4"
            )
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            put(
                MediaStore.Video.Media.RELATIVE_PATH,
                Environment.DIRECTORY_MOVIES + "/KidsAutoClipper"
            )
            put(MediaStore.Video.Media.IS_PENDING, 1)
        }

        val uri = context.contentResolver.insert(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            values
        ) ?: error("Gagal membuat file galeri")

        try {
            context.contentResolver.openOutputStream(uri).use { output ->
                requireNotNull(output) { "Gagal membuka file hasil" }
                file.inputStream().use { input ->
                    input.copyTo(output)
                }
            }

            val completed = ContentValues().apply {
                put(MediaStore.Video.Media.IS_PENDING, 0)
            }
            context.contentResolver.update(uri, completed, null, null)

            return "Galeri: KidsAutoClipper_$index.mp4"
        } catch (e: Exception) {
            context.contentResolver.delete(uri, null, null)
            throw e
        }
    }

    val directory = File(
        context.getExternalFilesDir(Environment.DIRECTORY_MOVIES),
        "KidsAutoClipper"
    )
    directory.mkdirs()

    val destination = File(directory, "KidsAutoClipper_$index.mp4")
    file.copyTo(destination, overwrite = true)

    return destination.absolutePath
}

@Composable
fun HomeScreen() {
    val context = LocalContext.current
    val activity = context as ComponentActivity
    var selectedVideo by remember { mutableStateOf<Uri?>(null) }
    var clipCount by remember { mutableIntStateOf(10) }
    var status by remember {
        mutableStateOf("Silakan pilih video")
    }
    var processing by remember {
        mutableStateOf(false)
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
        Spacer(Modifier.height(15.dp))

        Text(
            "KIDS AUTO CLIPPER 3.0",
            style = MaterialTheme.typography.headlineSmall
        )

        Text("AI VIDEO STUDIO")

        HorizontalDivider()

        Button(
            onClick = {
                picker.launch(arrayOf("video/*"))
            },
            enabled = !processing,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("PILIH VIDEO DARI HP")
        }

        Text(
            selectedVideo?.lastPathSegment
                ?: "Belum ada video dipilih"
        )

        HorizontalDivider()

        Text("JUMLAH KLIP: $clipCount")

        Slider(
            value = clipCount.toFloat(),
            onValueChange = {
                clipCount = it.toInt()
            },
            valueRange = 10f..20f,
            steps = 9,
            enabled = !processing
        )

        Text("Format hasil: Vertikal 9:16")

        Button(
            onClick = {
                val uri = selectedVideo ?: return@Button

                processing = true
                status = "Memulai proses video..."

                Thread {
                    try {
                        val input = copyVideo(context, uri)

                        val probe = FFprobeKit.getMediaInformation(
                            input.absolutePath
                        )

                        val info = probe.mediaInformation
                            ?: error("Tidak bisa membaca informasi video")

                        val totalDuration = info.duration
                            ?.toDoubleOrNull()
                            ?: error("Durasi video tidak ditemukan")

                        val segmentDuration =
                            totalDuration / clipCount

                        require(segmentDuration >= 1.5) {
                            "Video terlalu pendek untuk jumlah klip ini"
                        }

                        val outputDirectory = File(
                            context.cacheDir,
                            "kids_clips"
                        )

                        outputDirectory.deleteRecursively()
                        outputDirectory.mkdirs()

                        var savedCount = 0

                        for (i in 0 until clipCount) {
                            val start = i * segmentDuration
                            val duration = if (i == clipCount - 1) {
                                totalDuration - start
                            } else {
                                segmentDuration
                            }

                            val output = File(
                                outputDirectory,
                                "clip_${i + 1}.mp4"
                            )

                            val startText = String.format(
                                Locale.US,
                                "%.3f",
                                start
                            )

                            val durationText = String.format(
                                Locale.US,
                                "%.3f",
                                duration
                            )

                            val command =
                                "-i '${input.absolutePath}' " +
                                "-ss $startText " +
                                "-t $durationText " +
                                "-map 0:v:0 -map '0:a?' " +
                                "-vf \"scale=720:1280:force_original_aspect_ratio=increase,crop=720:1280\" " +
                                "-c:v mpeg4 -q:v 3 " +
                                "-c:a aac -b:a 128k " +
                                "-threads 2 -movflags +faststart " +
                                "'${output.absolutePath}'"

                            val session = FFmpegKit.execute(command)

                            if (!ReturnCode.isSuccess(
                                    session.returnCode
                                )
                            ) {
                                error(
                                    "Gagal memproses klip ${i + 1}"
                                )
                            }

                            saveVideo(context, output, i + 1)
                            savedCount++

                            activity.runOnUiThread {
                                status =
                                    "Berhasil membuat $savedCount dari $clipCount klip"
                            }
                        }

                        activity.runOnUiThread {
                            processing = false
                            status =
                                "SELESAI! $savedCount klip tersimpan."
                        }

                    } catch (e: Exception) {
                        activity.runOnUiThread {
                            processing = false
                            status =
                                "Gagal: ${e.message ?: "Kesalahan proses"}"
                        }
                    }
                }.start()
            },
            enabled = selectedVideo != null && !processing,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                if (processing) "SEDANG MEMPROSES..."
                else "MULAI CLIPPING"
            )
        }

        if (processing) {
            CircularProgressIndicator()
        }

        Text(status)

        HorizontalDivider()

        Text(
            "Gunakan video milik sendiri atau video " +
            "yang sudah mendapat izin untuk diedit.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}





