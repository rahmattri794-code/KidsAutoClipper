
package com.kidsautoclipper
import org.json.JSONArray
import org.json.JSONObject
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.speech.tts.TextToSpeech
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
import java.util.Locale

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
data class SavedStory(
    val id: Long,
    val title: String,
    val text: String
)

private const val STORY_PREFS = "kids_story_storage"
private const val STORY_KEY = "saved_stories"

fun loadSavedStories(context: Context): List<SavedStory> {
    val prefs = context.getSharedPreferences(
        STORY_PREFS,
        Context.MODE_PRIVATE
    )

    val raw = prefs.getString(STORY_KEY, "[]") ?: "[]"

    return try {
        val array = JSONArray(raw)

        List(array.length()) { index ->
            val item = array.getJSONObject(index)

            SavedStory(
                id = item.optLong("id"),
                title = item.optString("title"),
                text = item.optString("text")
            )
        }
    } catch (_: Exception) {
        emptyList()
    }
}

fun saveStories(context: Context, stories: List<SavedStory>) {
    val array = JSONArray()

    stories.forEach { story ->
        array.put(
            JSONObject().apply {
                put("id", story.id)
                put("title", story.title)
                put("text", story.text)
            }
        )
    }

    context.getSharedPreferences(
        STORY_PREFS,
        Context.MODE_PRIVATE
    ).edit()
        .putString(STORY_KEY, array.toString())
        .apply()
}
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
    var clips by remember { mutableStateOf<List<ClipSegment>>(emptyList()) }
    var status by remember {
    mutableStateOf("Pilih video untuk mulai")
}
var processing by remember {
    mutableStateOf(false)
}
    // Fitur dongeng offline dan narator Android
    var savedStories by remember {
    mutableStateOf(loadSavedStories(context))
}

var storyTopic by remember { mutableStateOf("") }

var storyText by remember {
    mutableStateOf(savedStories.firstOrNull()?.text.orEmpty())
}
    var ttsReady by remember { mutableStateOf(false) }
    var showStory3D by remember { mutableStateOf(false) }

    val storyTts = remember(context) {
        TextToSpeech(context) { result ->
            ttsReady = result == TextToSpeech.SUCCESS
        }
    }

    DisposableEffect(storyTts) {
        onDispose {
            storyTts.stop()
            storyTts.shutdown()
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            videoUri = uri
            clips = emptyList()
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

    if (showStory3D) {
    Story3DScreen(
        storyText = storyText,
        onBack = { showStory3D = false }
    )
} else {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Navy)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
            Text(
            "KIDS AUTO",
            color = White,
            fontSize = 27.sp,
            fontWeight = FontWeight.ExtraBold
        )

        Text(
            "CLIPPER 6.0",
            color = Blue,
            fontSize = 30.sp,
            fontWeight = FontWeight.Black
        )

        Text(
            "AUTOMATIC VIDEO HIGHLIGHT STUDIO",
            color = Muted,
            fontSize = 10.sp
        )

        Spacer(Modifier.height(22.dp))

        NeonCard("DONGENG OTOMATIS OFFLINE") {
            Text(
                "Masukkan tema atau nama tokoh. Cerita dibuat langsung di HP tanpa API berbayar.",
                color = Muted,
                fontSize = 12.sp
            )

            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = storyTopic,
                onValueChange = { storyTopic = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Tema dongeng, contoh: Kelinci pemberani") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = White,
                    unfocusedTextColor = White,
                    focusedBorderColor = Blue,
                    unfocusedBorderColor = Muted,
                    focusedLabelColor = Blue,
                    unfocusedLabelColor = Muted,
                    cursorColor = Blue
                )
            )

            Spacer(Modifier.height(10.dp))

            NeonButton("✦ BUAT DONGENG OTOMATIS") {
    val newText = createOfflineStory(storyTopic)

    val newStory = SavedStory(
        id = System.currentTimeMillis(),
        title = storyTopic.trim().ifBlank {
            "Petualangan di Hutan Ajaib"
        },
        text = newText
    )

    savedStories = (listOf(newStory) + savedStories).take(30)
    saveStories(context, savedStories)

    storyText = newText
    status = "Dongeng berhasil dibuat dan disimpan otomatis"
            }

        
                

if (savedStories.isEmpty()) {
    Text(
        "Belum ada dongeng tersimpan.",
        color = Muted,
        fontSize = 12.sp
    )
} else {
    savedStories.forEach { saved ->
        Spacer(Modifier.height(8.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Navy, RoundedCornerShape(12.dp))
                .padding(10.dp)
        ) {
            Text(
                saved.title,
                color = White,
                fontWeight = FontWeight.Bold
            )

            Text(
                saved.text.take(100) + if (saved.text.length > 100) "..." else "",
                color = Muted,
                fontSize = 11.sp
            )

            Spacer(Modifier.height(8.dp))

            NeonButton("BUKA DONGENG") {
                storyTopic = saved.title
                storyText = saved.text
                status = "Dongeng berhasil dibuka"
            }

            NeonButton("HAPUS DONGENG", purple = true) {
                savedStories = savedStories.filterNot {
                    it.id == saved.id
                }

                saveStories(context, savedStories)

                if (storyText == saved.text) {
                    storyText = ""
                }

                status = "Dongeng berhasil dihapus"
            }
        }
    }
}
            if (storyText.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    "HASIL DONGENG",
                    color = Blue,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    storyText,
                    color = White,
                    fontSize = 13.sp
                )

                Spacer(Modifier.height(10.dp))

                NeonButton(
                    text = if (ttsReady) "▶ PUTAR SUARA NARATOR" else "MENYIAPKAN SUARA..."
                    ,
                    enabled = ttsReady
                ) {
                    storyTts.language = Locale("id", "ID")
                    storyTts.setSpeechRate(0.88f)
                    storyTts.setPitch(1.0f)
                    val speakResult = storyTts.speak(
                        storyText,
                        TextToSpeech.QUEUE_FLUSH,
                        null,
                        "kids_story_narration"
                    )
                    if (speakResult == TextToSpeech.ERROR) {
                        status = "Narator gagal diputar. Periksa mesin Text-to-Speech HP."
                    } else {
                        status = "Narator sedang membacakan dongeng"
                    }
                }

                NeonButton("■ HENTIKAN NARATOR", purple = true) {
                    storyTts.stop()
                    status = "Narator dihentikan"
                }

                NeonButton("🎬 BUAT ADEGAN ANIMASI 3D PER KALIMAT") {
                    storyTts.stop()
                    showStory3D = true
                    status = "Membuka studio animasi 3D gratis"
                }
            }
            }
        NeonCard("VIDEO WORKSPACE") {
            if (videoUri == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .background(
                            Navy,
                            RoundedCornerShape(14.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "PILIH VIDEO TERLEBIH DAHULU",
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

            Spacer(Modifier.height(10.dp))

            NeonButton("PILIH VIDEO DARI HP") {
                videoPicker.launch(arrayOf("video/*"))
            }
        }

        NeonCard("AUTO HIGHLIGHT ANALYZER") {
            Text(
                "Aplikasi akan memeriksa perubahan gambar untuk mencari bagian video yang aktif.",
                color = Muted,
                fontSize = 12.sp
            )

            Spacer(Modifier.height(12.dp))

            NeonButton(
                text = if (processing) {
                    "SEDANG MENGANALISIS..."
                } else {
                    "✦ ANALISIS VIDEO OTOMATIS"
                },
                enabled = !processing
            ) {
                val selected = videoUri

                if (selected == null) {
                    status = "Pilih video terlebih dahulu"
                    return@NeonButton
                }

                processing = true
                clips = emptyList()
                status = "Menganalisis perubahan gambar..."

                thread {
                    try {
                        val result = analyzeVideo(context, selected)

                        activity.runOnUiThread {
                            clips = result
                            processing = false
                            status = if (result.isEmpty()) {
                                "Tidak ditemukan kandidat klip"
                            } else {
                                "${result.size} kandidat klip ditemukan"
                            }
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

        if (clips.isNotEmpty()) {
            NeonCard("HASIL AUTO CLIP") {
                Text(
                    "Pilih bagian video yang ingin diekspor.",
                    color = Muted,
                    fontSize = 12.sp
                )

                Spacer(Modifier.height(10.dp))

                clips.forEachIndexed { index, clip ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 7.dp),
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
                            },
                            colors = CheckboxDefaults.colors(
                                checkedColor = Blue
                            )
                        )

                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                "KLIP ${index + 1}",
                                color = White,
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                "Mulai ${clip.start.toInt()} detik • " +
                                    "${clip.duration.toInt()} detik",
                                color = Muted,
                                fontSize = 12.sp
                            )

                            Text(
                                "Aktivitas visual: " +
                                    "${(clip.score * 100).toInt()}%",
                                color = Green,
                                fontSize = 11.sp
                            )
                        }
                    }

                    HorizontalDivider(color = Panel)
                }

                NeonButton(
                    text = "PILIH SEMUA KLIP",
                    purple = true
                ) {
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
            NeonButton("♫ PILIH MUSIK DARI HP") {
                musicPicker.launch(arrayOf("audio/*"))
            }

            Text(
                if (musicUri == null) {
                    "Audio asli video akan digunakan"
                } else {
                    "Musik tambahan sudah dipilih"
                },
                color = Muted,
                fontSize = 12.sp
            )
        }

        NeonCard("AUTO EDIT SETTINGS") {
            Text(
                "FORMAT VIDEO",
                color = Blue,
                fontWeight = FontWeight.Bold
            )

            Text(
                "9:16 VERTICAL • 720 × 1280",
                color = White
            )

            Spacer(Modifier.height(10.dp))

            Text(
                "VIDEO EFFECTS",
                color = Blue,
                fontWeight = FontWeight.Bold
            )

            Text(
                "CENTER CROP • FADE IN • FADE OUT",
                color = White
            )
        }

                Spacer(Modifier.height(10.dp))

        NeonCard("EXPORT VIDEO") {
            NeonButton(
                text = if (processing) "SEDANG MEMPROSES..." 
                else "▶ EXPORT SEMUA KLIP TERPILIH",
                enabled = !processing
            ) {
                val selectedClips = clips.filter { it.selected }
                val selectedVideo = videoUri
                val selectedMusic = musicUri

                if (selectedVideo == null) {
                    status = "Pilih video terlebih dahulu"
                    return@NeonButton
                }

                if (selectedClips.isEmpty()) {
                    status = "Pilih minimal satu klip"
                    return@NeonButton
                }

                processing = true
                status = "Menyiapkan export..."

                thread {
                    try {
                        val inputVideo = copyToCache(
                            context, selectedVideo, "auto_clip_input.mp4"
                        )

                        val inputMusic = selectedMusic?.let {
                            copyToCache(context, it, "auto_clip_music")
                        }

                        var successCount = 0

                        selectedClips.forEachIndexed { index, clip ->
                            activity.runOnUiThread {
                                status = "Merender klip ${index + 1} dari ${selectedClips.size}"
                            }

                            val output = File(
                                context.cacheDir,
                                "auto_clip_${index + 1}.mp4"
                            )

                            if (output.exists()) output.delete()

                            val fade = minOf(0.5, clip.duration / 4.0)
                            val fadeOut = clip.duration - fade

                            val filters =
                                "scale=720:1280:force_original_aspect_ratio=increase," +
                                "crop=720:1280,setsar=1," +
                                "fade=t=in:st=0:d=$fade," +
                                "fade=t=out:st=$fadeOut:d=$fade"

                            val command = StringBuilder()
                            command.append("-y -ss ${clip.start} ")
                            command.append("-i ${shellQuote(inputVideo.absolutePath)} ")

                            if (inputMusic != null) {
                                command.append("-stream_loop -1 ")
                                command.append("-i ${shellQuote(inputMusic.absolutePath)} ")
                            }

                            command.append("-t ${clip.duration} ")
                            command.append("-vf \"$filters\" ")
                            command.append("-map 0:v:0 ")

                            if (inputMusic != null) {
                                command.append("-map 1:a:0? ")
                            } else {
                                command.append("-map 0:a? ")
                            }

                            command.append("-c:v libopenh264 -b:v 2M -pix_fmt yuv420p ")
                            command.append("-c:a aac -b:a 128k -movflags +faststart ")
                            command.append(shellQuote(output.absolutePath))

                            val session = FFmpegKit.execute(command.toString())

                            if (
                                ReturnCode.isSuccess(session.returnCode) &&
                                output.exists() &&
                                output.length() > 0
                            ) {
                                saveVideoToGallery(context, output)
                                successCount++
                            } else {
                                val ffmpegOutput = session.getAllLogsAsString()
                                    ?: session.output
                                    ?: "Tidak ada log dari FFmpeg"
                                val shortLog = ffmpegOutput.takeLast(1800)
                                val failTrace = session.failStackTrace
                                val detail = buildString {
                                    append("Kode FFmpeg: ${session.returnCode}")
                                    if (!failTrace.isNullOrBlank()) {
                                        append("\nDetail: ")
                                        append(failTrace)
                                    }
                                    append("\nLog FFmpeg:\n")
                                    append(shortLog)
                                }
                                throw Exception("Klip ${index + 1} gagal: $detail")
                            }
                        }

                        activity.runOnUiThread {
                            processing = false
                            status = "BERHASIL! $successCount klip tersimpan di Galeri."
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

        Spacer(Modifier.height(15.dp))

        Text(
            status,
            color = Green,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )

        Spacer(Modifier.height(20.dp))

        Text(
            "KIDS AUTO CLIPPER 6.0",
            color = Muted,
            fontSize = 11.sp
        )

                Text(
            "CREATE • CLIP • EXPORT",
            color = Blue,
            fontSize = 10.sp
        )
    }
    }
    }
fun createOfflineStory(topicInput: String): String {
    val topic = topicInput.trim().ifBlank { "Petualangan di Hutan Ajaib" }
    val title = topic.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale("id", "ID")) else it.toString() }

    return """
        $title

        Pada suatu pagi yang cerah, hiduplah seorang anak yang baik hati. Ia sangat penasaran dengan dunia di sekitarnya. Hari itu, ia memutuskan untuk menjelajahi tempat baru dan mencari pengalaman yang menyenangkan.

        Di tengah perjalanan, ia bertemu dengan seekor hewan kecil yang sedang kesulitan. Tanpa ragu, ia berhenti dan menawarkan bantuan. Mereka bekerja sama dengan sabar sampai masalah itu perlahan-lahan terselesaikan.

        Teman barunya mengucapkan terima kasih. Mereka lalu melanjutkan perjalanan dan menemukan sebuah tempat yang indah. Di sana, mereka belajar bahwa keberanian bukan berarti tidak merasa takut, tetapi tetap melakukan hal yang benar dan saling menolong.

        Sejak hari itu, mereka menjadi sahabat. Mereka selalu ingat bahwa kebaikan kecil dapat membawa kebahagiaan besar.

        Pesan moral: jadilah pemberani, baik hati, dan suka menolong sesama.
    """.trimIndent()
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

        require(duration > 0) {
            "Durasi video tidak terbaca"
        }

        if (duration <= 20.0) {
            return listOf(
                ClipSegment(0.0, duration, 0.0)
            )
        }

        val differences = mutableListOf<Pair<Double, Double>>()
        var previous: Bitmap? = null

        var second = 0.0

        while (second < duration) {
            val frame = retriever.getFrameAtTime(
                (second * 1_000_000).toLong(),
                MediaMetadataRetriever.OPTION_CLOSEST_SYNC
            )

            if (frame != null) {
                val score = if (previous == null) {
                    0.0
                } else {
                    visualDifference(previous!!, frame)
                }

                differences.add(second to score)

                previous?.recycle()
                previous = frame
            }

            second += 2.0
        }

        previous?.recycle()

        val window = 20.0
        val step = 10.0

        val candidates = mutableListOf<ClipSegment>()

        var start = 0.0

        while (start + window <= duration) {
            val end = start + window

            val scores = differences.filter {
                it.first > start && it.first <= end
            }.map { it.second }

            val average = if (scores.isEmpty()) {
                0.0
            } else {
                scores.average()
            }

            candidates.add(
                ClipSegment(
                    start = start,
                    duration = window,
                    score = average
                )
            )

            start += step
        }

        if (candidates.isEmpty()) {
            candidates.add(
                ClipSegment(
                    0.0,
                    minOf(20.0, duration),
                    0.0
                )
            )
        }

        val chosen = mutableListOf<ClipSegment>()

        candidates
            .sortedByDescending { it.score }
            .forEach { candidate ->
                val overlaps = chosen.any {
                    abs(it.start - candidate.start) < window
                }

                if (!overlaps && chosen.size < 5) {
                    chosen.add(candidate)
                }
            }

        return chosen.sortedBy { it.start }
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

    var difference = 0.0
    var samples = 0

    for (y in 0 until height) {
        for (x in 0 until width) {
            val x1 = x * first.width / width
            val y1 = y * first.height / height
            val x2 = x * second.width / width
            val y2 = y * second.height / height

            val a = first.getPixel(x1, y1)
            val b = second.getPixel(x2, y2)

            val red = abs(
                android.graphics.Color.red(a) -
                    android.graphics.Color.red(b)
            )

            val green = abs(
                android.graphics.Color.green(a) -
                    android.graphics.Color.green(b)
            )

            val blue = abs(
                android.graphics.Color.blue(a) -
                    android.graphics.Color.blue(b)
            )

            difference += (red + green + blue) / 3.0
            samples++
        }
    }

    return (difference / samples) / 255.0
}

fun shellQuote(value: String): String {
    return "'" + value.replace("'", "'\\''") + "'"
}

fun copyToCache(
    context: Context,
    uri: Uri,
    name: String
): File {
    val file = File(context.cacheDir, name)

    context.contentResolver.openInputStream(uri).use { input ->
        requireNotNull(input) {
            "File tidak bisa dibuka"
        }

        FileOutputStream(file).use { output ->
            input.copyTo(output)
        }
    }

    return file
}

fun saveVideoToGallery(
    context: Context,
    file: File
) {
    val values = ContentValues().apply {
        put(
            MediaStore.Video.Media.DISPLAY_NAME,
            "KidsClip_${System.currentTimeMillis()}.mp4"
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
            requireNotNull(output) {
                "Tidak bisa menyimpan video"
            }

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

@Composable
fun NeonCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp)
            .background(
                Panel,
                RoundedCornerShape(19.dp)
            )
            .padding(15.dp)
    ) {
        Text(
            title,
            color = Blue,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold
        )

        Spacer(Modifier.height(12.dp))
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
            containerColor = if (purple) Purple else Blue,
            contentColor = Color.White
        )
    ) {
        Text(
            text,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 13.sp
        )
    }
}

                                    







