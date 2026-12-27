
package com.kidsautoclipper
import android.graphics.Bitmap
import android.content.ContentValues
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.ReturnCode
import java.io.File
import java.io.FileOutputStream
import kotlin.concurrent.thread
import kotlin.math.abs

private val Navy = Color(0xFF080D1B)
private val Panel = Color(0xFF111D33)
private val Blue = Color(0xFF168BFF)
private val Purple = Color(0xFF9065FF)
private val White = Color(0xFFF4F7FF)
private val Muted = Color(0xFF9BAAC4)
private val Green = Color(0xFF65E6A5)

data class ClipSegment(
    val start: Double,
    val duration: Double,
    val score: Double,
    val selected: Boolean = true
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                KidsAutoClipperScreen()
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
    var clips by remember {
        mutableStateOf<List<ClipSegment>>(emptyList())
    }
    var processing by remember { mutableStateOf(false) }
    var status by remember {
        mutableStateOf("Import video untuk mulai")
    }

    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            videoUri = uri
            clips = emptyList()
            status = "Video berhasil diimpor"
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Navy)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "KIDS AUTO CLIPPER",
            color = White,
            fontSize = 25.sp,
            fontWeight = FontWeight.Black
        )

        Text(
            "AI VIDEO STUDIO",
            color = Blue,
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold
        )

        Text(
            "CREATE • CLIP • EDIT • EXPORT",
            color = Muted,
            fontSize = 11.sp
        )

        Spacer(Modifier.height(22.dp))

        NeonCard("VIDEO WORKSPACE") {
            if (videoUri == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .background(
                            Navy,
                            RoundedCornerShape(14.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "VIDEO PREVIEW",
                        color = Muted
                    )
                }
            } else {
                key(videoUri) {
                    val player = remember {
                        ExoPlayer.Builder(context).build()
                    }

                    DisposableEffect(player, videoUri) {
                        player.setMediaItem(
                            MediaItem.fromUri(videoUri!!)
                        )
                        player.prepare()

                        onDispose {
                            player.release()
                        }
                    }

                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                this.player = player
                                useController = true
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            NeonButton("＋ IMPORT VIDEO") {
                videoPicker.launch(arrayOf("video/*"))
            }
        }

        NeonCard("AI AUTO CLIP") {
            Text(
                "Analisis video untuk mencari kandidat klip menarik.",
                color = Muted,
                fontSize = 12.sp
            )

            Spacer(Modifier.height(10.dp))

            NeonButton(
                text = if (processing) {
                    "SEDANG MENGANALISIS..."
                } else {
                    "✦ ANALYZE VIDEO"
                },
                enabled = !processing
            ) {
                val selected = videoUri

                if (selected == null) {
                    status = "Import video terlebih dahulu"
                } else {
                    processing = true
                    clips = emptyList()
                    status = "Menganalisis video..."

                    thread {
                        try {
                            val result = analyzeVideo(
                                context,
                                selected
                            )

                            activity.runOnUiThread {
                                clips = result
                                processing = false
                                status =
                                    "${result.size} kandidat klip ditemukan"
                            }
                        } catch (e: Exception) {
                            activity.runOnUiThread {
                                processing = false
                                status = "Analisis gagal: ${e.message}"
                            }
                        }
                    }
                }
            }
        }
        if (clips.isNotEmpty()) {
            NeonCard("YOUR CLIP RESULTS") {
                clips.forEachIndexed { index, clip ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = clip.selected,
                            onCheckedChange = { checked ->
                                clips = clips.mapIndexed { i, item ->
                                    if (i == index) {
                                        item.copy(selected = checked)
                                    } else {
                                        item
                                    }
                                }
                            }
                        )

                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                "CLIP ${index + 1}",
                                color = White,
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                "Mulai ${clip.start.toInt()} detik • " +
                                    "${clip.duration.toInt()} detik",
                                color = Muted,
                                fontSize = 12.sp
                            )
                        }

                        Text(
                            "${(clip.score * 100).toInt()}%",
                            color = Green
                        )
                    }

                    HorizontalDivider(color = Panel)
                }

                NeonButton("PILIH SEMUA KLIP", purple = true) {
                    clips = clips.map {
                        it.copy(selected = true)
                    }
                }

                NeonButton("BATALKAN SEMUA") {
                    clips = clips.map {
                        it.copy(selected = false)
                    }
                }
            }
        }

        NeonCard("BACKGROUND MUSIC") {
            NeonButton("♫ IMPORT MUSIC") {
                musicPicker.launch(arrayOf("audio/*"))
            }

            Text(
                if (musicUri == null) {
                    "Menggunakan audio asli video"
                } else {
                    "Musik tambahan sudah dipilih"
                },
                color = Muted,
                fontSize = 12.sp
            )
        }

        NeonCard("EXPORT SETTINGS") {
            Text(
                "VIDEO RATIO",
                color = Blue,
                fontWeight = FontWeight.Bold
            )

            Text("9:16 • 720 × 1280", color = White)

            Spacer(Modifier.height(10.dp))

            Text(
                "OUTPUT FORMAT",
                color = Blue,
                fontWeight = FontWeight.Bold
            )

            Text("MP4 • H.264", color = White)
        }
        NeonCard("EXPORT STUDIO") {
            NeonButton(
                text = if (processing) {
                    "SEDANG MEMPROSES..."
                } else {
                    "▶ EXPORT SELECTED CLIPS"
                },
                enabled = !processing
            ) {
                val selectedClips = clips.filter {
                    it.selected
                }

                val selectedVideo = videoUri
                val selectedMusic = musicUri

                if (selectedVideo == null) {
                    status = "Import video terlebih dahulu"
                } else if (selectedClips.isEmpty()) {
                    status = "Pilih minimal satu klip"
                } else {
                    processing = true
                    status = "Menyiapkan export..."

                    thread {
                        try {
                            val count = exportClips(
                                context,
                                selectedVideo,
                                selectedMusic,
                                selectedClips
                            )

                            activity.runOnUiThread {
                                processing = false
                                status =
                                    "$count klip berhasil disimpan ke galeri"
                            }
                        } catch (e: Exception) {
                            activity.runOnUiThread {
                                processing = false
                                status = "Export gagal: ${e.message}"
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = status,
            color = Green,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(30.dp))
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
            .padding(bottom = 16.dp)
            .background(
                Panel,
                RoundedCornerShape(20.dp)
            )
            .padding(16.dp)
    ) {
        Text(
            text = title,
            color = Blue,
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold
        )

        Spacer(Modifier.height(14.dp))

        content()
    }
}

@Composable
fun NeonButton(
    text: String,
    purple: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (purple) Purple else Blue,
            contentColor = White,
            disabledContainerColor = Color.DarkGray,
            disabledContentColor = Muted
        )
    ) {
        Text(
            text = text,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )
    }
}
fun analyzeVideo(
    context: Context,
    uri: Uri
): List<ClipSegment> {

    val retriever = MediaMetadataRetriever()

    try {
        retriever.setDataSource(context, uri)

        val durationMs = retriever.extractMetadata(
            MediaMetadataRetriever.METADATA_KEY_DURATION
        )?.toLongOrNull() ?: 0L

        val duration = durationMs / 1000.0

        if (duration <= 0) return emptyList()

        if (duration <= 60.0) {
            return listOf(
                ClipSegment(
                    start = 0.0,
                    duration = duration,
                    score = 1.0
                )
            )
        }

        val scores = mutableListOf<Pair<Double, Double>>()
        var previous: Bitmap? = null
        var second = 2.0

        while (second < duration) {
            val frame = retriever.getFrameAtTime(
                (second * 1_000_000).toLong(),
                MediaMetadataRetriever.OPTION_CLOSEST_SYNC
            )

            if (frame != null) {
                previous?.let {
                    scores.add(
                        second to visualDifference(it, frame)
                    )
                    it.recycle()
                }

                previous = frame
            }

            second += 2.0
        }

        previous?.recycle()

        val candidates = mutableListOf<ClipSegment>()
        var start = 0.0

        while (start + 60.0 <= duration) {
            val end = start + 60.0

            val values = scores.filter {
                it.first >= start && it.first <= end
            }

            val average = if (values.isNotEmpty()) {
                values.map { it.second }.average()
            } else {
                0.0
            }

            candidates.add(
                ClipSegment(
                    start = start,
                    duration = 60.0,
                    score = average.coerceIn(0.0, 1.0)
                )
            )

            start += 30.0
        }

        return candidates
            .sortedByDescending { it.score }
            .take(5)
            .sortedBy { it.start }

    } finally {
        retriever.release()
    }
}
fun visualDifference(
    first: Bitmap,
    second: Bitmap
): Double {

    val width = 8
    val height = 8

    val firstScaled = Bitmap.createScaledBitmap(
        first,
        width,
        height,
        false
    )

    val secondScaled = Bitmap.createScaledBitmap(
        second,
        width,
        height,
        false
    )

    var totalDifference = 0.0

    for (y in 0 until height) {
        for (x in 0 until width) {

            val color1 = firstScaled.getPixel(x, y)
            val color2 = secondScaled.getPixel(x, y)

            val red1 = (color1 shr 16) and 0xFF
            val green1 = (color1 shr 8) and 0xFF
            val blue1 = color1 and 0xFF

            val red2 = (color2 shr 16) and 0xFF
            val green2 = (color2 shr 8) and 0xFF
            val blue2 = color2 and 0xFF

            totalDifference += abs(red1 - red2)
            totalDifference += abs(green1 - green2)
            totalDifference += abs(blue1 - blue2)
        }
    }

    firstScaled.recycle()
    secondScaled.recycle()

    return totalDifference / (width * height * 3 * 255.0)
}
fun copyToCache(
    context: Context,
    uri: Uri,
    name: String
): File {
    val file = File(context.cacheDir, name)

    context.contentResolver.openInputStream(uri).use { input ->
        requireNotNull(input) {
            "Tidak bisa membaca file"
        }

        FileOutputStream(file).use { output ->
            input.copyTo(output)
        }
    }

    return file
}

fun shellQuote(value: String): String {
    return "'" + value.replace("'", "'\\''") + "'"
}

fun exportClips(
    context: Context,
    videoUri: Uri,
    musicUri: Uri?,
    clips: List<ClipSegment>
): Int {

    val videoFile = copyToCache(
        context,
        videoUri,
        "source_video.mp4"
    )

    val musicFile = musicUri?.let {
        copyToCache(context, it, "background_music")
    }

    var successCount = 0

    clips.forEachIndexed { index, clip ->

        val outputFile = File(
            context.cacheDir,
            "clip_${System.currentTimeMillis()}_$index.mp4"
        )

        val command = StringBuilder()

        command.append("-y ")
        command.append("-ss ${clip.start} ")
        command.append("-i ${shellQuote(videoFile.absolutePath)} ")

        if (musicFile != null) {
            command.append("-stream_loop -1 ")
            command.append("-i ${shellQuote(musicFile.absolutePath)} ")
            command.append("-map 0:v:0 -map 1:a:0 ")
        } else {
            command.append("-map 0:v:0 -map '0:a?' ")
        }

        command.append("-t ${clip.duration} ")

        command.append(
            "-vf \"scale=720:1280:" +
                "force_original_aspect_ratio=increase," +
                "crop=720:1280,setsar=1\" "
        )

        command.append(
            "-c:v libopenh264 " +
                "-b:v 2M " +
                "-pix_fmt yuv420p "
        )

        command.append(
            "-c:a aac -b:a 128k "
        )

        if (musicFile != null) {
            command.append("-shortest ")
        }

        command.append("-movflags +faststart ")
        command.append(shellQuote(outputFile.absolutePath))

        val session = FFmpegKit.execute(command.toString())

        if (ReturnCode.isSuccess(session.returnCode)) {
            if (saveVideoToGallery(context, outputFile)) {
                successCount++
            }
        }

        outputFile.delete()
    }

    videoFile.delete()
    musicFile?.delete()

    return successCount
}

fun saveVideoToGallery(
    context: Context,
    file: File
): Boolean {

    val resolver = context.contentResolver

    val values = ContentValues().apply {
        put(
            MediaStore.Video.Media.DISPLAY_NAME,
            "KidsAutoClipper_${System.currentTimeMillis()}.mp4"
        )

        put(
            MediaStore.Video.Media.MIME_TYPE,
            "video/mp4"
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(
                MediaStore.Video.Media.RELATIVE_PATH,
                "Movies/KidsAutoClipper"
            )

            put(
                MediaStore.Video.Media.IS_PENDING,
                1
            )
        }
    }

    val uri = resolver.insert(
        MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
        values
    ) ?: return false

    return try {
        resolver.openOutputStream(uri)?.use { output ->
            file.inputStream().use { input ->
                input.copyTo(output)
            }
        } ?: throw Exception("Gagal membuka penyimpanan")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val updateValues = ContentValues().apply {
                put(MediaStore.Video.Media.IS_PENDING, 0)
            }

            resolver.update(uri, updateValues, null, null)
        }

        true

    } catch (e: Exception) {
        resolver.delete(uri, null, null)
        throw e
    }
}
