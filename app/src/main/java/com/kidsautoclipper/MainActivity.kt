package com.kidsautoclipper
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.key
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.compose.ui.platform.LocalContext
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.ReturnCode
import java.io.File
import java.io.FileOutputStream

private val Navy = Color(0xFF080D1B)
private val Panel = Color(0xFF111D33)
private val PanelLight = Color(0xFF1C2C49)
private val NeonBlue = Color(0xFF168BFF)
private val NeonPurple = Color(0xFF9065FF)
private val TextWhite = Color(0xFFF4F7FF)
private val Muted = Color(0xFF9BAAC4)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                KidsAutoClipperScreen()
                var show3DStudio by remember {
    mutableStateOf(false)
                }
            }
        }
    }
}

@Composable
fun KidsAutoClipperScreen() {
    val context = LocalContext.current
    val activity = context as ComponentActivity

    var videoUri by remember { mutableStateOf<Uri?>(null) }
    var musicUri by remember { mutableStateOf<Uri?>(null) }

    var youtubeLink by remember { mutableStateOf("") }
    var startText by remember { mutableStateOf("0") }
    var durationText by remember { mutableStateOf("60") }
    var subtitleText by remember { mutableStateOf("") }

    var status by remember { mutableStateOf("Pilih video untuk mulai") }
    var processing by remember { mutableStateOf(false) }

    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            videoUri = uri
            status = "Video berhasil dipilih"
        }
    }

    val musicPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            musicUri = uri
            status = "Musik berhasil dipilih"
        }
    }

    fun openYouTube() {
        val link = youtubeLink.trim()

        if (!link.startsWith("https://www.youtube.com/") &&
            !link.startsWith("https://youtu.be/") &&
            !link.startsWith("https://m.youtube.com/") &&
            !link.startsWith("http://www.youtube.com/")
        ) {
            Toast.makeText(
                context,
                "Masukkan link YouTube yang benar",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(link))
            )
        } catch (e: Exception) {
            Toast.makeText(
                context,
                "YouTube tidak dapat dibuka",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Navy)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // HEADER
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
               NeonCard("AI 3D STORY STUDIO") {
               NeonButton("BUKA STUDIO ANIMASI 3D") {
              show3DStudio = true
    }
}

if (show3DStudio) {
    Dialog(
        onDismissRequest = {
            show3DStudio = false
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false
        )
    ) {
        Story3DScreen(
            onBack = {
                show3DStudio = false
            }
        )
    }
}
                Text(
                    "KIDS AUTO",
                    color = TextWhite,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "CLIPPER",
                    color = NeonBlue,
                    fontSize = 29.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    "PREMIUM VIDEO STUDIO 5.0",
                    color = Muted,
                    fontSize = 10.sp,
                    letterSpacing = 2.sp
                )
            }

            Surface(
                color = PanelLight,
                shape = RoundedCornerShape(18.dp)
            ) {
                Text(
                    "▶",
                    color = NeonBlue,
                    fontSize = 35.sp,
                    modifier = Modifier.padding(17.dp)
                )
            }
        }

        Spacer(Modifier.height(22.dp))

        // VIDEO PREVIEW
        
        // VIDEO PREVIEW
        NeonCard("VIDEO WORKSPACE") {
            if (videoUri == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                        .background(Navy, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "PILIH VIDEO TERLEBIH DAHULU",
                        color = TextWhite
                    )
                }
            } else {
                key(videoUri) {
                    val player = remember {
                        ExoPlayer.Builder(context).build()
                    }

                    DisposableEffect(player) {
                        player.setMediaItem(
                            MediaItem.fromUri(videoUri!!)
                        )
                        player.prepare()
                        onDispose {
                            player.release()
                        }
                    }

                    AndroidView(
                        factory = { viewContext ->
                            PlayerView(viewContext).apply {
                                this.player = player
                                useController = true
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp)
                    )
                }
            }

            Text(
                "VIDEO PREVIEW • FORMAT 9:16",
                color = NeonBlue,
                fontSize = 11.sp
            )
        }

        // YOUTUBE


        // YOUTUBE
        NeonCard("YOUTUBE SOURCE") {
            OutlinedTextField(
                value = youtubeLink,
                onValueChange = { youtubeLink = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Tempel link YouTube") },
                colors = neonFieldColors()
            )

            Spacer(Modifier.height(10.dp))

            NeonButton("▶  BUKA YOUTUBE") {
                openYouTube()
            }

            Text(
                "Link membuka YouTube. Impor file video yang sudah diunduh secara sah.",
                color = Muted,
                fontSize = 11.sp
            )
        }

        // VIDEO IMPORT
        NeonCard("PILIH SUMBER VIDEO") {
            NeonButton("▣  PILIH VIDEO DARI GALERI") {
                videoPicker.launch(arrayOf("video/*"))
            }

            Spacer(Modifier.height(9.dp))

            NeonButton("↓  IMPOR VIDEO HASIL DOWNLOAD", purple = true) {
                videoPicker.launch(arrayOf("video/*"))
            }

            Text(
                if (videoUri == null) "Belum ada video dipilih"
                else "Video siap diedit",
                color = if (videoUri == null) Muted else Color(0xFF65E6A5),
                fontSize = 12.sp
            )
        }

        // CUT SETTINGS
        NeonCard("PENGATURAN POTONG VIDEO") {
            OutlinedTextField(
                value = startText,
                onValueChange = { startText = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Mulai dari detik") },
                colors = neonFieldColors()
            )

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = durationText,
                onValueChange = { durationText = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Durasi klip (maksimal 60 detik)") },
                colors = neonFieldColors()
            )
        }

        // SUBTITLE
        NeonCard("SUBTITLE MANUAL") {
            OutlinedTextField(
                value = subtitleText,
                onValueChange = { subtitleText = it },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                label = { Text("Tulis subtitle video") },
                colors = neonFieldColors()
            )
        }

        // MUSIC
        NeonCard("BACKGROUND MUSIC") {
            NeonButton("♫  PILIH MUSIK DARI HP") {
                musicPicker.launch(arrayOf("audio/*"))
            }

            Text(
                if (musicUri == null) "Audio asli video akan digunakan"
                else "Musik tambahan sudah dipilih",
                color = Muted,
                fontSize = 12.sp
            )
        }

        // EFFECTS
        NeonCard("VIDEO EFFECTS") {
            Text(
                "9:16 VERTICAL  •  CENTER ZOOM",
                color = TextWhite,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "FADE IN  •  FADE OUT",
                color = NeonBlue,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }

        Spacer(Modifier.height(15.dp))

        // EXPORT BUTTON
        NeonButton(
            text = if (processing) "SEDANG MEMPROSES..." else "▶  PROSES VIDEO",
            enabled = !processing
        ) {
            val selectedVideo = videoUri
            val selectedMusic = musicUri
            val start = startText.toDoubleOrNull()
            val duration = durationText.toDoubleOrNull()
            val caption = subtitleText

            if (selectedVideo == null) {
                status = "Pilih video terlebih dahulu"
                return@NeonButton
            }

            if (start == null || duration == null ||
                start < 0 || duration <= 0 || duration > 60
            ) {
                status = "Waktu tidak valid. Maksimal 60 detik."
                return@NeonButton
            }

            processing = true
            status = "Menyiapkan video..."

            Thread {
                try {
                    val inputVideo = copyToCache(
                        context,
                        selectedVideo,
                        "input_video.mp4"
                    )

                    val inputMusic = selectedMusic?.let {
                        copyToCache(context, it, "background_music")
                    }

                    val output = File(
                        context.cacheDir,
                        "kids_clipper_output.mp4"
                    )

                    val subtitleFile = File(
                        context.cacheDir,
                        "kids_subtitle.txt"
                    )
                    subtitleFile.writeText(caption)

                    val fade = minOf(1.0, duration / 2.0)
                    val fadeOutStart = duration - fade

                    val filters = mutableListOf(
                        "scale=900:1600:force_original_aspect_ratio=increase",
                        "crop=720:1280",
                        "setsar=1",
                        "fade=t=in:st=0:d=$fade",
                        "fade=t=out:st=$fadeOutStart:d=$fade"
                    )

                    if (caption.isNotBlank()) {
                        filters.add(
                            "drawtext=fontfile=/system/fonts/Roboto-Regular.ttf:" +
                            "textfile=${subtitleFile.absolutePath}:" +
                            "fontcolor=white:fontsize=36:" +
                            "borderw=3:bordercolor=black:" +
                            "x=(w-text_w)/2:y=h-th-100"
                        )
                    }

                    val command = StringBuilder()
                    command.append("-y ")
                    command.append("-ss $start ")
                    command.append("-i ${inputVideo.absolutePath} ")

                    if (inputMusic != null) {
                        command.append("-stream_loop -1 ")
                        command.append("-i ${inputMusic.absolutePath} ")
                    }

                    command.append("-t $duration ")
                    command.append("-vf \"${filters.joinToString(",")}\" ")
                    command.append("-map 0:v:0 ")

                    if (inputMusic != null) {
                        command.append("-map 1:a:0 ")
                    } else {
                        command.append("-map 0:a? ")
                    }

                    command.append(
                        "-af \"afade=t=in:st=0:d=$fade," +
                        "afade=t=out:st=$fadeOutStart:d=$fade\" "
                    )
                    command.append(
                        "-c:v libx264 -preset ultrafast -pix_fmt yuv420p "
                    )
                    command.append("-c:a aac -b:a 128k ")
                    command.append("-movflags +faststart ")
                    command.append(output.absolutePath)

                    FFmpegKit.executeAsync(command.toString()) { session ->
                        val success = ReturnCode.isSuccess(session.returnCode)

                        activity.runOnUiThread {
                            if (success && output.exists() && output.length() > 0) {
                                try {
                                    saveVideoToGallery(context, output)
                                    status = "BERHASIL! MP4 tersimpan di galeri."
                                } catch (e: Exception) {
                                    status = "Gagal menyimpan: ${e.message}"
                                }
                            } else {
                                status = "Proses gagal. Periksa format video."
                            }

                            processing = false
                        }
                    }
                } catch (e: Exception) {
                    activity.runOnUiThread {
                        status = "Kesalahan: ${e.message}"
                        processing = false
                    }
                }
            }.start()
        }

        Spacer(Modifier.height(16.dp))

        Text(
            status,
            color = Color(0xFF65E6A5),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(20.dp))

        Text(
            "KIDSAUTOCLIPPER 5.0",
            color = Muted,
            fontSize = 11.sp,
            letterSpacing = 2.sp
        )

        Text(
            "CREATE • EDIT • EXPORT",
            color = NeonBlue,
            fontSize = 10.sp
        )

        Spacer(Modifier.height(15.dp))
    }
}

@Composable
fun NeonCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp)
            .background(Panel, RoundedCornerShape(19.dp))
            .padding(15.dp)
    ) {
        Text(
            title,
            color = NeonBlue,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.sp
        )

        Spacer(Modifier.height(13.dp))
        content()
    }
}

@Composable
fun NeonButton(
    text: String,
    enabled: Boolean = true,
    purple: Boolean = false,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (purple) NeonPurple else NeonBlue,
            contentColor = Color.White,
            disabledContainerColor = Color.DarkGray
        )
    ) {
        Text(
            text,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 13.sp
        )
    }
}

@Composable
fun neonFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = TextWhite,
    unfocusedTextColor = TextWhite,
    focusedBorderColor = NeonBlue,
    unfocusedBorderColor = Muted,
    focusedLabelColor = NeonBlue,
    unfocusedLabelColor = Muted,
    cursorColor = NeonBlue
)

fun copyToCache(
    context: Context,
    uri: Uri,
    name: String
): File {
    val file = File(context.cacheDir, name)

    context.contentResolver.openInputStream(uri).use { input ->
        requireNotNull(input) { "File tidak bisa dibuka" }

        FileOutputStream(file).use { output ->
            input.copyTo(output)
        }
    }

    return file
}

fun saveVideoToGallery(context: Context, file: File) {
    val values = ContentValues().apply {
        put(
            MediaStore.Video.Media.DISPLAY_NAME,
            "KidsAutoClipper_${System.currentTimeMillis()}.mp4"
        )
        put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(
                MediaStore.Video.Media.RELATIVE_PATH,
                "Movies/KidsAutoClipper"
            )
            put(MediaStore.Video.Media.IS_PENDING, 1)
        }
    }

    val resolver = context.contentResolver
    val uri = resolver.insert(
        MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
        values
    ) ?: throw Exception("Tidak bisa membuat file video")

    try {
        resolver.openOutputStream(uri).use { output ->
            requireNotNull(output) { "Tidak bisa menyimpan video" }

            file.inputStream().use { input ->
                input.copyTo(output)
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val completed = ContentValues().apply {
                put(MediaStore.Video.Media.IS_PENDING, 0)
            }
            resolver.update(uri, completed, null, null)
        }
    } catch (e: Exception) {
        resolver.delete(uri, null, null)
        throw e
    }
}







