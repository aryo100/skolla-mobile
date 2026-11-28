package id.skolla.demo

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay

val ColorPremium = androidx.compose.ui.graphics.Color(0xFFFFF1CD)

fun visibleTopics(model: StudentModel, state: Session) =
    model.catalog.topics.filter { it.gradeId == state.profile?.grade && it.status == "published" && (state.profile?.grade !in setOf("10", "11", "12", "UTBK") || it.subjectId != "science") }

fun availableSubjects(model: StudentModel, state: Session): List<Subject> {
    val ids = visibleTopics(model, state).map { it.subjectId }.toSet()
    val order = listOf("indo", "english", "biology", "physics", "chemistry", "math", "science")
    return model.catalog.subjects.filter { it.id in ids }.sortedBy { order.indexOf(it.id) }
}
@Composable fun SubjectTiles(model: StudentModel, state: Session) {
    val topics = visibleTopics(model, state)
    availableSubjects(model, state).chunked(2).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { subject ->
                val material = topics.filter { it.subjectId == subject.id }
                val completed = material.count { state.progress[it.id]?.complete == true }
                SubjectTile(subject, "$completed/${material.size} topik selesai", Modifier.weight(1f)) {
                    model.open("subject/${subject.id}")
                }
            }
        }
    }
}

@Composable fun StudyScreen(model: StudentModel, state: Session) {
    Heading("Belajar", "${gradeLabel(model, state)} · Pilih mata pelajaran yang ingin kamu pelajari.")
    SubjectTiles(model, state)
    LinkRow("Materi tersimpan", "${state.bookmarks.size} topik ditandai", Icons.Default.BookmarkBorder) { model.open("bookmarks") }
}

@Composable fun SubjectScreen(model: StudentModel, state: Session, id: String) {
    val subject = model.catalog.subjects.firstOrNull { it.id == id } ?: return
    LearningHero(subject.title, subject.description)
    SectionTitle("Topik ${gradeLabel(model, state)}")
    visibleTopics(model, state).filter { it.subjectId == id }.forEach { TopicLink(model, state, it) }
}

@Composable fun TopicLink(model: StudentModel, state: Session, topic: Topic) {
    val detail = when {
        topic.premium && !state.premium -> "Premium · ${topic.durationMinutes} menit"
        state.progress[topic.id]?.complete == true -> "Selesai · ${topic.durationMinutes} menit"
        else -> "${topic.durationMinutes} menit · Modul, video, dan latihan"
    }
    LinkRow(topic.title, detail, subjectIcon(topic.subjectId), subjectColor(topic.subjectId)) { model.open("topic/${topic.id}") }
}

@Composable fun TopicScreen(model: StudentModel, state: Session, id: String) {
    val topic = model.catalog.topics.firstOrNull { it.id == id } ?: return
    val progress = state.progress[id] ?: Progress()
    LearningHero(topic.title, topic.description)
    Panel {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Pill("${topic.durationMinutes} menit")
            if (topic.premium) Pill("Premium", ColorPremium, Gold)
            if (progress.complete) Pill("Selesai", Green.copy(alpha = .12f), Green)
        }
        SectionTitle("Progres topik")
        ProgressMeter("Video", progress.videoPercent, 100)
        Text(if (progress.moduleRead) "Modul sudah dibaca" else "Modul belum selesai", style = MaterialTheme.typography.bodySmall, color = Slate)
        Secondary(if (id in state.bookmarks) "Hapus dari tersimpan" else "Simpan materi") { model.bookmark(id) }
    }
    if (!model.rules.canOpen(state, topic)) {
        Panel(tint = ColorPremium) {
            Heading("Materi premium", "Aktifkan paket belajar untuk membuka video, modul, dan latihan topik ini.")
            Primary("Lihat paket belajar") { model.open("plans") }
        }
        return
    }
    LinkRow("Modul", "Baca konsep dan contoh", Icons.AutoMirrored.Filled.Article) { model.open("module/$id") }
    LinkRow("Video", if (progress.videoPercent > 0) "Progres ${progress.videoPercent}%" else "Putar video pembelajaran", Icons.Default.PlayCircle) { model.open("video/$id") }
    LinkRow("Latihan soal", "${topic.questionIds.size} soal dengan pembahasan", Icons.Default.EditNote) { model.open("activity/practice~$id") }
    LinkRow("Kuis", "Uji pemahaman sebelum beralih topik", Icons.Default.Quiz) { model.open("activity/quiz~$id") }
}

@Composable fun ModuleScreen(model: StudentModel, state: Session, id: String) {
    val topic = model.catalog.topics.firstOrNull { it.id == id && model.rules.canOpen(state, it) } ?: return
    val complete = state.progress[id]?.moduleRead == true
    Heading(topic.title, "Baca dan coba contoh sebelum melanjutkan.")
    Panel {
        topic.module.lineSequence().filter(String::isNotBlank).forEach { line ->
            when {
                line.startsWith("#") -> Text(line.trimStart('#', ' '), style = MaterialTheme.typography.titleMedium, color = Navy)
                line.startsWith("- ") -> Text(markdownInline("• " + line.drop(2)), color = Slate)
                else -> Text(markdownInline(line), color = Slate, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
    Primary(if (complete) "Modul selesai dibaca" else "Tandai sudah dibaca", !complete) { model.module(id) }
    Secondary("Lanjut ke video") { model.open("video/$id") }
}

private fun markdownInline(line: String) = buildAnnotatedString {
    line.split("**").forEachIndexed { index, text ->
        if (index % 2 == 0) append(text) else withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(text) }
    }
}

@Composable fun VideoScreen(model: StudentModel, state: Session, id: String) {
    val topic = model.catalog.topics.firstOrNull { it.id == id && model.rules.canOpen(state, it) } ?: return
    val progress = state.progress[id] ?: Progress()
    Heading(topic.title, "Video pembelajaran")
    LessonPlayer(topic.subjectId, progress.videoPositionMs) { position, duration, ended ->
        model.video(id, position, duration, ended)
    }
    Panel {
        ProgressMeter("Ditonton", progress.videoPercent, 100)
        Text(if (progress.videoComplete) "Video sudah selesai ditonton." else "Progres tersimpan saat kamu menjeda atau kembali.", style = MaterialTheme.typography.bodySmall, color = Slate)
    }
    Secondary("Buka modul") { model.open("module/$id") }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable fun LessonPlayer(subjectId: String, position: Long = 0L, onProgress: (Long, Long, Boolean) -> Unit = { _, _, _ -> }) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val report by rememberUpdatedState(onProgress)
    val resource = when (subjectId) {
        "math" -> R.raw.lesson_math
        "indo" -> R.raw.lesson_indo
        "english" -> R.raw.lesson_english
        "science", "biology", "physics", "chemistry" -> R.raw.lesson_science
        else -> R.raw.lesson_demo
    }
    val player = remember(context, resource) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri("android.resource://${context.packageName}/$resource"))
            seekTo(position)
            prepare()
        }
    }
    var playbackError by remember(player) { mutableStateOf(false) }
    DisposableEffect(player, lifecycle) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) report(player.duration, player.duration, true)
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (!isPlaying) report(player.currentPosition, player.duration, player.playbackState == Player.STATE_ENDED)
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                playbackError = true
            }
        }
        val lifecycleListener = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                player.pause()
                report(player.currentPosition, player.duration, player.playbackState == Player.STATE_ENDED)
            }
        }
        player.addListener(listener)
        lifecycle.addObserver(lifecycleListener)
        onDispose {
            lifecycle.removeObserver(lifecycleListener)
            player.removeListener(listener)
            report(player.currentPosition, player.duration, player.playbackState == Player.STATE_ENDED)
            player.release()
        }
    }
    LaunchedEffect(player) {
        while (true) {
            delay(1000)
            if (player.isPlaying) report(player.currentPosition, player.duration, false)
        }
    }
    AndroidView(
        modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9).clip(RoundedCornerShape(16.dp)).testTag("lesson-video"),
        factory = {
            PlayerView(it).apply {
                this.player = player
                useController = true
                controllerShowTimeoutMs = 3500
            }
        },
        update = { it.player = player },
        onRelease = { it.player = null }
    )
    if (playbackError) {
        Text("Video belum dapat diputar.", color = Red)
        Secondary("Coba putar ulang") {
            playbackError = false
            player.prepare()
            player.play()
        }
    }
}

@Composable fun SearchScreen(model: StudentModel, state: Session) {
    var query by rememberSaveable { mutableStateOf("") }
    Heading("Temukan materi dan kelas live", "Cari topik di kelas ${gradeLabel(model, state)} atau cari judul kelas.")
    OutlinedTextField(
        value = query, onValueChange = { query = it.take(100) },
        label = { Text("Kata kunci pencarian") },
        leadingIcon = { Icon(Icons.Default.Search, null) },
        singleLine = true, modifier = Modifier.fillMaxWidth()
    )
    val term = query.trim()
    val matches = visibleTopics(model, state).filter { topic ->
        val subject = model.catalog.subjects.firstOrNull { it.id == topic.subjectId }?.title.orEmpty()
        "${topic.title} ${topic.description} $subject".contains(term, ignoreCase = true)
    }
    val classes = if (term.isEmpty()) emptyList() else model.catalog.sessions.filter {
        it.status == "published" && it.title.contains(term, ignoreCase = true)
    }
    if (matches.isEmpty() && classes.isEmpty()) {
        EmptyState("Tidak ada hasil", "Coba kata kunci lain.", Icons.Default.Search)
    }
    if (matches.isNotEmpty()) {
        SectionTitle(if (term.isEmpty()) "Materi di kelasmu" else "Topik")
        matches.forEach { TopicLink(model, state, it) }
    }
    if (classes.isNotEmpty()) {
        SectionTitle("Kelas live")
        classes.forEach { ClassroomLink(model, state, it) }
    }
}

@Composable fun BookmarksScreen(model: StudentModel, state: Session) {
    val topics = model.catalog.topics.filter { it.id in state.bookmarks }
    if (topics.isEmpty()) EmptyState("Belum ada materi tersimpan", "Simpan topik untuk membukanya kembali di sini.", Icons.Default.BookmarkBorder)
    else topics.forEach { TopicLink(model, state, it) }
}
