package id.skolla.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val inJakarta = ZoneId.of("Asia/Jakarta")
private val resultDate = DateTimeFormatter.ofPattern("d MMM yyyy · HH.mm 'WIB'", Locale.forLanguageTag("id-ID"))

fun dateTime(value: Long): String = resultDate.format(Instant.ofEpochMilli(value).atZone(inJakarta))
private fun dateTime(value: String) = runCatching { dateTime(Instant.parse(value).toEpochMilli()) }.getOrDefault(value)

private fun remaining(deadline: Long, now: Long): String {
    val seconds = ((deadline - now + 999) / 1000).coerceAtLeast(0)
    return "%02d:%02d".format(Locale.ROOT, seconds / 60, seconds % 60)
}

@Composable fun ExamsScreen(model: StudentModel, state: Session) {
    Heading("Tryout & latihan", "Kerjakan simulasi, pelajari pembahasan, dan pantau perkembanganmu.")
    if (state.attempt != null) LinkRow("Lanjutkan pengerjaan", "Jawaban dan tanda ragu-ragu tersimpan", Icons.Default.Timer) { model.resume() }
    LinkRow("Tryout Instan", "Atur jurusan IPA atau IPS dan target prodi", Icons.Default.Bolt, Gold) {
        model.open("instant")
    }
    SectionTitle("Pilihan tryout")
    model.catalog.exams.filter { it.status == "published" }.forEach { exam ->
        val type = if (exam.kind == "scheduled") "Terjadwal" else "Mandiri"
        val detail = buildString {
            append("$type · ${exam.subtests.size} subtes · ${exam.durationMinutes} menit")
            if (exam.premium && !state.premium) append(" · Premium")
        }
        LinkRow(exam.title, detail, Icons.AutoMirrored.Filled.Assignment, modifier = Modifier.testTag("exam-${exam.id}")) {
            model.open("exam/${exam.id}")
        }
    }
    SectionTitle("Persiapan ujian")
    LinkRow("Latihan dan kuis per topik", "Pilih mata pelajaran untuk memulai", Icons.Default.Quiz) { model.tab("study") }
    LinkRow("Riwayat pengerjaan", "${state.results.size} hasil tersimpan", Icons.Default.History) { model.open("history") }
    LinkRow("Peringkat tryout", "Bandingkan skor dari simulasi", Icons.Default.Leaderboard, Gold) { model.open("ranking") }
    LinkRow("Rekomendasi kampus", "Jelajahi program berdasarkan skor demo", Icons.Default.School, subjectColor("math")) { model.open("university") }
}

@Composable fun ExamIntro(model: StudentModel, state: Session, id: String, now: Long) {
    val exam = model.catalog.exams.firstOrNull { it.id == id } ?: return
    val scheduled = exam.kind == "scheduled"
    val registered = id in state.examSignups
    val latest = state.results.firstOrNull { it.kind == "exam" && it.activityId == id }
    val preferences = if (exam.kind == "instant") {
        val running = state.attempt?.takeIf { it.kind == "exam" && it.activityId == id }
        if (running == null) state.instantTryoutPreferences else running.tryoutPreferences
    } else null
    val available = model.rules.examAvailability(exam, now)
    val total = exam.subtests.sumOf { it.questionIds.size }
    LearningHero(exam.title, exam.description)
    Panel {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Pill(if (scheduled) "Terjadwal" else "Mandiri")
            if (exam.premium) Pill("Premium", ColorPremium, Gold)
        }
        Text("$total soal · ${exam.durationMinutes} menit · ${exam.subtests.size} subtes", style = MaterialTheme.typography.titleSmall)
        if (scheduled) {
            Text("Buka ${dateTime(exam.startsAt)}", color = Slate, style = MaterialTheme.typography.bodySmall)
            Text("Tutup ${dateTime(exam.endsAt)}", color = Slate, style = MaterialTheme.typography.bodySmall)
        }
        SectionTitle("Petunjuk")
        Text("Pilih subtes untuk memulai waktunya. Kamu bisa kembali ke daftar subtes, dan waktu yang sudah berjalan tetap dihitung.", color = Slate)
        Text("Tandai soal untuk ditinjau kembali sebelum waktu berakhir. Ketika batas waktu tryout habis, jawaban dikumpulkan otomatis.", color = Slate)
    }
    when {
        state.attempt != null -> Primary("Lanjutkan pengerjaan") { model.resume() }
        !model.rules.canOpen(state, exam) -> Primary("Lihat paket premium") { model.open("plans") }
        scheduled && !registered -> {
            available?.let { Text(it, color = Slate) }
            val end = runCatching { Instant.parse(exam.endsAt).toEpochMilli() }.getOrNull()
            Primary("Daftar tryout", end != null && now < end) { model.signup(id) }
        }
        available != null -> {
            if (registered) Pill("Terdaftar")
            EmptyState("Tryout terjadwal", available, Icons.Default.Schedule)
        }
        else -> {
            if (registered) Pill("Terdaftar")
            if (latest == null) Primary("Mulai tryout") { model.start(id, "exam") }
            else {
                Primary("Lihat hasil terakhir") { model.open("result/${latest.id}") }
                if (exam.kind == "instant") Secondary("Ulangi tryout") { model.start(id, "exam") }
            }
        }
    }
    preferences?.let {
        TryoutTargetSummary(model.catalog, it, if (latest != null && state.attempt?.activityId != id) "Target Tryout Berikutnya" else "Target Tryout Instan")
    }
    if (exam.kind == "instant") {
        LinkRow("Ubah target tryout", "Atur jurusan dan program studi", Icons.Default.Tune) { model.open("instant") }
    }
    Panel {
        SectionTitle("Daftar subtes")
        exam.subtests.forEachIndexed { index, subtest ->
            Text("${index + 1}. ${subtest.title} · ${subtest.durationMinutes} menit", color = Slate)
        }
    }
}

@Composable fun ActivityIntro(model: StudentModel, state: Session, activity: String) {
    val kind = activity.substringBefore('~')
    val topicId = activity.substringAfter('~', "")
    val topic = model.catalog.topics.firstOrNull { it.id == topicId && model.rules.canOpen(state, it) } ?: return
    val sheet = model.rules.sheet(topicId, kind) ?: return
    LearningHero(sheet.title, if (kind == "quiz") "Uji pemahamanmu setelah membaca materi." else "Latih kembali konsep yang baru dipelajari.")
    Panel {
        Pill("${topic.questionIds.size} soal")
        Text("Pilih satu jawaban tiap soal. Kamu dapat berpindah soal dan kembali untuk memeriksa jawaban selama waktu tersedia.", color = Slate)
        Text("Waktu pengerjaan ${sheet.durationMinutes} menit. Hasil dan pembahasan tersedia setelah jawaban dikumpulkan.", color = Slate)
    }
    if (state.attempt != null) Primary("Lanjutkan pengerjaan") { model.resume() }
    else Primary(if (kind == "quiz") "Mulai kuis" else "Mulai latihan") { model.start(topicId, kind) }
}

@Composable fun SubtestsScreen(model: StudentModel, state: Session, now: Long) {
    val attempt = state.attempt ?: return
    val sheet = model.rules.sheet(attempt.activityId, attempt.kind) ?: return
    Heading(sheet.title, "${attempt.answers.size}/${sheet.questionIds.size} soal dijawab")
    TimerCard("Sisa waktu tryout", remaining(attempt.deadline, now))
    attempt.tryoutPreferences?.let { TryoutTargetSummary(model.catalog, it) }
    sheet.sections.forEachIndexed { index, section ->
        val deadline = attempt.subtestDeadlines[index]
        val ended = deadline != null && now >= deadline
        val count = sheet.indices(index).count { it in attempt.answers }
        Panel {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                IconTile(Icons.AutoMirrored.Filled.Assignment, Cyan, Pale)
                Column(Modifier.weight(1f)) {
                    Text(section.title, style = MaterialTheme.typography.titleMedium)
                    Text("$count/${section.questionIds.size} soal · ${section.durationMinutes} menit", color = Slate, style = MaterialTheme.typography.bodySmall)
                }
            }
            if (deadline != null) {
                Pill(if (ended) "Waktu subtes habis" else "Sisa ${remaining(deadline, now)}", if (ended) Red.copy(alpha = .12f) else Pale, if (ended) Red else Cyan)
            }
            Secondary(if (deadline == null) "Buka subtes" else if (ended) "Subtes ditutup" else "Lanjut subtes", !ended) { model.enterSection(index) }
        }
    }
    SubmitControl(model, state, sheet, "Kumpulkan tryout")
}

@Composable private fun TimerCard(title: String, duration: String) {
    Panel(tint = Pale) {
        Row(
            Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Default.Timer, null, tint = Cyan)
            Text(title, Modifier.weight(1f), color = Navy, style = MaterialTheme.typography.titleSmall)
            Text(duration, color = Cyan, style = MaterialTheme.typography.titleLarge)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable fun TestScreen(model: StudentModel, state: Session, now: Long) {
    val attempt = state.attempt ?: return
    val sheet = model.rules.sheet(attempt.activityId, attempt.kind) ?: return
    val index = attempt.index
    val section = sheet.sectionAt(index)
    val definition = sheet.sections[section]
    val range = sheet.indices(section)
    val sectionDeadline = attempt.subtestDeadlines[section] ?: attempt.deadline
    val closed = now >= sectionDeadline
    val question = model.catalog.questionsById[sheet.questionIds.getOrNull(index)] ?: return
    Heading(definition.title, "Soal ${index - range.first + 1} dari ${range.count()}")
    TimerCard(if (attempt.kind == "exam") "Sisa waktu subtes" else "Sisa waktu", remaining(sectionDeadline, now))
    if (attempt.kind == "exam") Text("Waktu tryout ${remaining(attempt.deadline, now)}", color = Slate, style = MaterialTheme.typography.bodySmall)
    if (closed) {
        EmptyState("Waktu subtes habis", "Jawaban pada subtes ini sudah terkunci. Lanjutkan ke daftar subtes.", Icons.Default.TimerOff)
        if (attempt.kind == "exam") Primary("Daftar subtes") { model.back() }
    } else {
        Panel {
            Text(question.prompt, style = MaterialTheme.typography.titleLarge)
            question.options.forEachIndexed { option, text ->
                val selected = attempt.answers[index] == option
                Row(
                    Modifier.fillMaxWidth().clip(SmallRounded).background(if (selected) Pale else Base)
                        .border(1.dp, if (selected) Cyan else Line, SmallRounded)
                        .clickable { model.answer(index, option) }.testTag("answer-$option")
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    RadioButton(selected, onClick = null)
                    Text("${'A' + option}. $text", color = Navy)
                }
            }
            TextButton(onClick = { model.flag(index) }) {
                Icon(if (index in attempt.flags) Icons.Default.Flag else Icons.Default.OutlinedFlag, null)
                Spacer(Modifier.width(5.dp))
                Text(if (index in attempt.flags) "Hapus tanda ragu-ragu" else "Tandai ragu-ragu")
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Secondary("Sebelumnya", index > range.first, Modifier.weight(1f)) { model.move(index - 1) }
            Primary(
                if (index == range.last && attempt.kind == "exam") "Daftar subtes" else "Berikutnya",
                index < range.last || attempt.kind == "exam",
                Modifier.weight(1f)
            ) {
                if (index < range.last) model.move(index + 1) else model.back()
            }
        }
        Panel {
            SectionTitle("Navigasi soal")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                range.forEach { questionIndex ->
                    val flagged = questionIndex in attempt.flags
                    val answered = questionIndex in attempt.answers
                    FilterChip(
                        selected = questionIndex == index,
                        onClick = { model.move(questionIndex) },
                        label = { Text((questionIndex - range.first + 1).toString()) },
                        leadingIcon = if (flagged || answered) {
                            { Icon(if (flagged) Icons.Default.Flag else Icons.Default.Check, if (flagged) "Ragu-ragu" else "Dijawab", modifier = Modifier.size(15.dp)) }
                        } else null
                    )
                }
            }
            Text("${range.count { it in attempt.answers }} dijawab · ${range.count { it in attempt.flags }} ragu-ragu", color = Slate, style = MaterialTheme.typography.bodySmall)
        }
    }
    SubmitControl(model, state, sheet, "Kumpulkan")
}

@Composable private fun SubmitControl(model: StudentModel, state: Session, sheet: TestSheet, label: String) {
    val attempt = state.attempt ?: return
    var confirming by rememberSaveable { mutableStateOf(false) }
    Secondary(label) { confirming = true }
    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text("Kumpulkan jawaban?") },
            text = { Text("${attempt.answers.size} dari ${sheet.questionIds.size} soal sudah dijawab. Setelah dikumpulkan, jawaban tidak dapat diubah.") },
            confirmButton = { TextButton(onClick = { confirming = false; model.submit() }) { Text("Kumpulkan jawaban") } },
            dismissButton = { TextButton(onClick = { confirming = false }) { Text("Lanjut mengerjakan") } }
        )
    }
}

@Composable fun ResultScreen(model: StudentModel, state: Session, id: String) {
    val result = state.results.firstOrNull { it.id == id } ?: return
    val sheet = model.rules.sheet(result.activityId, result.kind) ?: return
    Heading("Hasil pengerjaan", sheet.title)
    Panel(tint = Pale) {
        Pill(result.reason)
        Text("${result.score}/100", style = MaterialTheme.typography.displaySmall, color = Cyan)
        Text(dateTime(result.endedAt), color = Slate)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            ResultMetric("Benar", result.correct, Modifier.weight(1f))
            ResultMetric("Salah", result.incorrect, Modifier.weight(1f))
            ResultMetric("Kosong", result.unanswered, Modifier.weight(1f))
        }
    }
    sheet.sections.forEachIndexed { section, definition ->
        val indices = sheet.indices(section)
        val correct = indices.count { result.answers[it] == model.catalog.questionsById[sheet.questionIds[it]]?.answer }
        Panel { ProgressMeter(definition.title, correct, indices.count()) }
    }
    result.tryoutPreferences?.let { TryoutTargetSummary(model.catalog, it) }
    Primary("Buka pembahasan") { model.open("review/$id") }
    if (result.kind == "exam") {
        LinkRow("Peringkat tryout", "Skor kamu dan peserta demo", Icons.Default.Leaderboard) { model.open("ranking/$id") }
        LinkRow("Rekomendasi kampus", "Program studi dan ambang skor contoh", Icons.Default.School) { model.open("university/$id") }
    }
    Secondary("Lihat riwayat") { model.open("history") }
}

@Composable private fun ResultMetric(label: String, count: Int, modifier: Modifier) {
    Column(modifier.clip(SmallRounded).background(White).padding(9.dp)) {
        Text(count.toString(), style = MaterialTheme.typography.titleMedium)
        Text(label, color = Slate, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable fun ReviewScreen(model: StudentModel, state: Session, id: String) {
    val result = state.results.firstOrNull { it.id == id } ?: return
    val sheet = model.rules.sheet(result.activityId, result.kind) ?: return
    var section by rememberSaveable { mutableIntStateOf(0) }
    var questionIndex by rememberSaveable { mutableIntStateOf(0) }
    val range = sheet.indices(section)
    val index = range.first + questionIndex
    val question = model.catalog.questionsById[sheet.questionIds[index]] ?: return
    val answer = result.answers[index]
    Heading(sheet.title, "${sheet.sections[section].title} · Soal ${questionIndex + 1} dari ${range.count()}")
    if (sheet.sections.size > 1) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Secondary("Subtes sebelumnya", section > 0, Modifier.weight(1f)) { section--; questionIndex = 0 }
            Secondary("Subtes berikutnya", section < sheet.sections.lastIndex, Modifier.weight(1f)) { section++; questionIndex = 0 }
        }
    }
    Panel {
        when {
            answer == null -> Pill("Belum dijawab")
            answer == question.answer -> Pill("Benar", Green.copy(alpha = .13f), Green)
            else -> Pill("Salah", Red.copy(alpha = .12f), Red)
        }
        Text(question.prompt, style = MaterialTheme.typography.titleLarge)
        Text("Jawabanmu · ${answer?.let(question.options::get) ?: "Kosong"}", color = Slate)
        Text("Jawaban benar · ${question.options[question.answer]}", color = Green)
        HorizontalDivider(color = Line)
        Text(question.explanation, style = MaterialTheme.typography.bodyLarge)
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Secondary("Soal sebelumnya", index > range.first, Modifier.weight(1f)) { questionIndex-- }
        Primary("Soal berikutnya", index < range.last, Modifier.weight(1f)) { questionIndex++ }
    }
}

@Composable fun HistoryScreen(model: StudentModel, state: Session) {
    Heading("Riwayat belajar", "Buka kembali materi, asesmen, kelas terdaftar, dan transaksi demo.")
    SectionTitle("Riwayat materi")
    val topics = model.catalog.topics.filter { it.status == "published" && it.id in state.progress }
    if (topics.isEmpty()) {
        LinkRow("Buka ruang belajar", "Materi muncul setelah kamu membaca modul atau menonton video", Icons.Default.AutoStories) {
            model.open("study")
        }
    }
    topics.forEach { topic ->
        val status = if (state.progress[topic.id]?.complete == true) "Selesai" else "Berjalan"
        val grade = model.catalog.grades.firstOrNull { it.id == topic.gradeId }?.label.orEmpty()
        LinkRow(topic.title, "$grade · $status", subjectIcon(topic.subjectId), subjectColor(topic.subjectId)) {
            model.open("topic/${topic.id}")
        }
    }
    SectionTitle("Riwayat pengerjaan")
    state.attempt?.let { attempt ->
        model.rules.sheet(attempt.activityId, attempt.kind)?.let { sheet ->
            LinkRow(sheet.title, "Sedang dikerjakan · ${attempt.answers.size}/${sheet.questionIds.size} dijawab", Icons.Default.Timer) {
                model.resume()
            }
        }
    }
    if (state.results.isEmpty() && state.attempt == null) {
        LinkRow("Lihat daftar tryout", "Hasil latihan, kuis, dan tryout akan muncul di sini", Icons.Default.History) {
            model.open("exams")
        }
    }
    state.results.forEach { result ->
        val title = model.rules.sheet(result.activityId, result.kind)?.title.orEmpty()
        LinkRow(title, "Skor ${result.score} · ${dateTime(result.endedAt)}", Icons.Default.History) { model.open("result/${result.id}") }
    }

    SectionTitle("Kelas terdaftar")
    val classes = model.catalog.sessions.filter { it.status == "published" && it.id in state.enrolled }
    if (classes.isEmpty()) {
        LinkRow("Lihat jadwal kelas", "Kelas yang kamu daftarkan akan muncul di sini", Icons.Default.LiveTv) { model.open("live") }
    }
    classes.forEach { classroom -> ClassroomLink(model, state, classroom) }

    SectionTitle("Transaksi")
    if (state.orders.isEmpty()) {
        LinkRow("Lihat paket belajar", "Struk pembelian demo akan muncul di sini", Icons.AutoMirrored.Filled.ReceiptLong) { model.open("plans") }
    }
    state.orders.forEach { order ->
        model.catalog.packages.firstOrNull { it.id == order.planId }?.let { plan ->
            LinkRow(plan.title, "${rupiah(order.total)} · Lihat struk", Icons.AutoMirrored.Filled.ReceiptLong, Gold) {
                model.open("receipt/${order.planId}")
            }
        }
    }
}

@Composable fun RankingScreen(model: StudentModel, state: Session, id: String) {
    val exams = state.results.filter { it.kind == "exam" }
    val selected = exams.firstOrNull { it.id == id }
    val own = selected?.score ?: exams.maxOfOrNull(Result::score)
    val description = selected?.let { model.rules.sheet(it.activityId, it.kind)?.title }
    Heading("Peringkat tryout", description ?: "Peringkat sesi ini memakai skor tertinggi.")
    if (own == null) EmptyState("Skor kamu belum tercatat", "Selesaikan satu tryout untuk masuk peringkat.", Icons.Default.Leaderboard)
    Scoreboard(model, state, own, "poin")
}

@Composable fun Scoreboard(model: StudentModel, state: Session, own: Int?, suffix: String) {
    val players = model.catalog.students.map { Triple(it.name, it.score, false) } +
        listOfNotNull(own?.let { Triple(state.profile?.name.orEmpty(), it, true) })
    players.sortedByDescending { it.second }.forEachIndexed { index, (name, score, isOwn) ->
        Panel(tint = if (isOwn) Pale else White) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Pill((index + 1).toString())
                Text(if (isOwn) "$name (kamu)" else name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Text("$score $suffix", color = Cyan, style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

@Composable fun RecommendationsScreen(model: StudentModel, state: Session, id: String) {
    val results = state.results.filter { it.kind == "exam" }
    val selected = results.firstOrNull { it.id == id }
    val score = selected?.score ?: results.maxOfOrNull(Result::score)
    Heading("Rekomendasi kampus", "Bandingkan skor tryout dengan ambang contoh untuk mengeksplorasi pilihan.")
    if (score == null) EmptyState("Belum ada skor tryout", "Coba satu tryout untuk melihat perbandingan skor.", Icons.Default.School)
    else Panel(tint = Pale) {
        val label = if (selected == null) "Skor tertinggimu" else "Skor tryout"
        Text("$label · $score/100", style = MaterialTheme.typography.titleMedium)
    }
    model.catalog.universities.sortedByDescending(University::threshold).forEach { university ->
        Panel {
            Text(university.name, style = MaterialTheme.typography.titleMedium)
            Text("${university.program} · Ambang contoh ${university.threshold}", color = Slate)
            if (score != null) {
                val achieved = score >= university.threshold
                Pill(if (achieved) "Mencapai ambang contoh" else "Selisih ${university.threshold - score} poin",
                    if (achieved) Green.copy(alpha = .12f) else Pale, if (achieved) Green else Cyan)
            }
        }
    }
    Text("Perbandingan ini adalah hasil simulasi lokal. Keputusan penerimaan mengikuti ketentuan perguruan tinggi.", color = Slate, style = MaterialTheme.typography.bodySmall)
}
