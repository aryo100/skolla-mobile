package id.skolla.demo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

private val fields = listOf("Sains & teknologi", "Bahasa & komunikasi", "Sosial & pendidikan", "Seni & desain")
private val prompts = listOf(
    "Kegiatan mana yang paling menarik bagimu?",
    "Apa yang ingin kamu kerjakan saat kerja kelompok?",
    "Topik mana yang ingin kamu pelajari lebih jauh?",
    "Apa yang paling membuatmu puas saat belajar?",
    "Acara mana yang akan kamu ikuti di sekolah?",
    "Proyek mana yang ingin kamu buat minggu ini?"
)
private val surveyChoices = listOf(
    listOf("Menguji alat baru", "Menulis cerita", "Membantu teman belajar", "Membuat ilustrasi"),
    listOf("Menganalisis data", "Menyiapkan presentasi", "Menyusun pembagian tugas", "Merancang tampilan"),
    listOf("Cara kerja energi", "Bahasa dan budaya", "Perilaku masyarakat", "Warna dan bentuk"),
    listOf("Menemukan pola", "Menjelaskan gagasan", "Mendengarkan pengalaman orang", "Menciptakan karya"),
    listOf("Eksperimen sains", "Lomba pidato", "Klub relawan", "Pameran seni"),
    listOf("Simulasi interaktif", "Artikel pendek", "Panduan belajar bersama", "Poster visual")
)

@Composable fun InterestScreen(model: StudentModel, state: Session) {
    Heading("Minat belajar", "Pilih aktivitas yang paling menarik bagimu.")
    val next = prompts.indices.firstOrNull { it !in state.survey }
    var index by rememberSaveable { mutableIntStateOf(next ?: prompts.lastIndex) }
    var showResult by rememberSaveable { mutableStateOf(next == null) }
    if (showResult) {
        val counts = fields.indices.associateWith { selection -> state.survey.values.count { it == selection } }
        val top = counts.filterValues { it == counts.values.maxOrNull() }.keys.map { fields[it] }
        Panel(tint = Pale) {
            IconTile(Icons.Default.Explore, Cyan, androidx.compose.ui.graphics.Color.White)
            SectionTitle("Ringkasan minat")
            Text(top.joinToString(" · "), style = MaterialTheme.typography.headlineSmall)
            Text("Bidang ini paling sering kamu pilih. Coba topik atau proyek kecil dari salah satunya.", color = Slate)
        }
        counts.forEach { (field, count) -> Panel { ProgressMeter(fields[field], count, prompts.size) } }
        Text("Ringkasan berasal dari pilihan aktivitas dalam survei singkat.", color = Slate, style = MaterialTheme.typography.bodySmall)
        Secondary("Ulangi survei") {
            model.resetSurvey()
            index = 0
            showResult = false
        }
        return
    }
    Panel {
        ProgressMeter("Terjawab", state.survey.size, prompts.size)
        Pill("Pertanyaan ${index + 1} dari ${prompts.size}")
        Text(prompts[index], style = MaterialTheme.typography.titleLarge)
        surveyChoices[index].forEachIndexed { selection, text ->
            val selected = state.survey[index] == selection
            Row(
                Modifier.fillMaxWidth().clip(SmallRounded).background(if (selected) Pale else Base)
                    .clickable { model.survey(index, selection) }.padding(11.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RadioButton(selected, null)
                Text(text)
            }
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Secondary("Sebelumnya", index > 0, Modifier.weight(1f)) { index-- }
        val finished = index == prompts.lastIndex
        Primary(
            if (finished) "Lihat ringkasan" else "Berikutnya",
            if (finished) state.survey.size == prompts.size else index in state.survey,
            Modifier.weight(1f)
        ) { if (finished) showResult = true else index++ }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable fun SnbpScreen(model: StudentModel, state: Session) {
    var program by rememberSaveable { mutableStateOf(state.snbp?.program ?: model.catalog.universities.firstOrNull()?.id.orEmpty()) }
    var average by rememberSaveable { mutableStateOf(state.snbp?.average?.toString().orEmpty()) }
    var achievements by rememberSaveable { mutableStateOf(state.snbp?.achievements?.toString() ?: "0") }
    var semesters by rememberSaveable { mutableStateOf(state.snbp?.semesterGrades?.isNotEmpty() ?: true) }
    var semesterValues by rememberSaveable {
        val saved = state.snbp?.semesterGrades.orEmpty()
        mutableStateOf(ArrayList(List(5) { index -> saved.getOrNull(index)?.toString().orEmpty() }))
    }
    val semesterGrades = semesterValues.mapNotNull { it.replace(',', '.').toDoubleOrNull() }
    val number = average.replace(',', '.').toDoubleOrNull()
    val awards = achievements.toIntOrNull()
    Heading("Simulasi SNBP", "Bandingkan nilai rapor dengan ambang contoh program studi.")
    Panel {
        SectionTitle("Pilihan program studi")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            model.catalog.universities.forEach { item ->
                FilterChip(program == item.id, { program = item.id }, { Text(item.program) })
            }
        }
        Text(model.catalog.universities.firstOrNull { it.id == program }?.name.orEmpty(), color = Slate)
        SectionTitle("Nilai rapor")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(semesters, { semesters = true }, { Text("Per semester") })
            FilterChip(!semesters, { semesters = false }, { Text("Rata-rata & prestasi") })
        }
        if (semesters) {
            Text("Masukkan nilai lima semester dari 0 sampai 100.", color = Slate)
            semesterValues.forEachIndexed { index, value ->
                OutlinedTextField(
                    value, { updated -> semesterValues = ArrayList(semesterValues).apply { set(index, updated.take(6)) } },
                    label = { Text("Semester ${index + 1}") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Primary("Hitung simulasi", program.isNotEmpty() && semesterGrades.size == 5 && semesterGrades.all { it in 0.0..100.0 }) {
                model.simulateSnbp(program, semesterGrades)
            }
        } else {
            OutlinedTextField(
                average, { average = it.take(6) }, label = { Text("Rata-rata nilai rapor (0–100)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                achievements, { achievements = it.take(2) }, label = { Text("Jumlah prestasi (0–10)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            Primary("Hitung simulasi", program.isNotEmpty() && number != null && number in 0.0..100.0 && awards != null && awards in 0..10) {
                if (number != null && awards != null) model.snbp(program, number, awards)
            }
        }
    }
    state.snbp?.let { input ->
        val university = model.catalog.universities.firstOrNull { it.id == input.program } ?: return@let
        val example = (input.average + input.achievements.coerceAtMost(3)).coerceAtMost(100.0)
        Panel(tint = Pale) {
            SectionTitle("Hasil simulasi")
            Text("${university.program} · ${university.name}", style = MaterialTheme.typography.titleMedium)
            Text("%.1f / 100".format(Locale.forLanguageTag("id-ID"), example), style = MaterialTheme.typography.headlineSmall, color = Cyan)
            Text("Ambang contoh ${university.threshold} · ${if (example >= university.threshold) "Mencapai ambang" else "Di bawah ambang"}")
            val explanation = if (input.semesterGrades.isEmpty()) "Skor contoh menjumlahkan rata-rata dan hingga 3 poin prestasi."
                else "Rata-rata dari ${input.semesterGrades.size} semester · Selisih ${String.format(Locale.forLanguageTag("id-ID"), "%+.1f", example - university.threshold)} poin"
            Text(explanation, color = Slate, style = MaterialTheme.typography.bodySmall)
        }
    }
    Text("Perhitungan ini berlaku untuk simulasi demo. Seleksi resmi menggunakan ketentuan jalur SNBP.", color = Slate, style = MaterialTheme.typography.bodySmall)
}

@Composable fun ReportsScreen(model: StudentModel, state: Session) {
    val topics = visibleTopics(model, state)
    val completed = topics.count { state.progress[it.id]?.complete == true }
    val average = state.results.takeIf(List<Result>::isNotEmpty)?.map(Result::score)?.average()?.roundToInt()
    Heading("Laporan belajar", gradeLabel(model, state))
    Panel(tint = Pale) {
        SectionTitle("Ambis Meter")
        ProgressMeter("Topik selesai", completed, topics.size)
        Text("${state.results.size} pengerjaan · ${average?.let { "Rata-rata $it/100" } ?: "Belum ada nilai"}", color = Slate)
        Text("${state.enrolled.size} kelas terdaftar", color = Slate)
    }
    SectionTitle("Per mata pelajaran")
    availableSubjects(model, state).forEach { subject ->
        val relevant = topics.filter { it.subjectId == subject.id }
        val modules = relevant.count { state.progress[it.id]?.moduleRead == true }
        val videos = relevant.count { state.progress[it.id]?.videoComplete == true }
        Panel {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                IconTile(subjectIcon(subject.id), subjectColor(subject.id), subjectColor(subject.id).copy(alpha = .12f))
                Text(subject.title, style = MaterialTheme.typography.titleMedium)
            }
            ProgressMeter("Modul", modules, relevant.size)
            ProgressMeter("Video", videos, relevant.size)
        }
    }
    LinkRow("Riwayat pengerjaan", "Buka skor dan pembahasan", Icons.Default.History) { model.open("history") }
}

@Composable fun MissionsScreen(model: StudentModel, state: Session) {
    LearningHero("${state.coins} koin", "Selesaikan aktivitas dan ambil hadiah misi.")
    model.missions(state).forEach { mission ->
        val claimed = mission.id in state.claimed
        Panel {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                IconTile(Icons.Default.EmojiEvents, Gold, ColorPremium)
                Column(Modifier.weight(1f)) {
                    Text(mission.title, style = MaterialTheme.typography.titleMedium)
                    Text(mission.description, color = Slate, style = MaterialTheme.typography.bodySmall)
                }
            }
            Pill("+${mission.coins} koin", ColorPremium, Gold)
            Primary(if (claimed) "Hadiah diambil" else if (mission.reached) "Ambil hadiah" else "Dalam proses", mission.reached && !claimed) {
                model.claim(mission.id)
            }
        }
    }
    SectionTitle("Lencana")
    val badges = model.missions(state).filter { it.id in state.claimed }
    if (badges.isEmpty()) EmptyState("Belum ada lencana", "Ambil hadiah misi pertamamu untuk mendapatkan lencana.", Icons.Default.MilitaryTech)
    else badges.forEach { mission -> Panel { Pill(mission.title, ColorPremium, Gold) } }
    LinkRow("Papan peringkat", "Lihat posisi koin dalam sesi ini", Icons.Default.Leaderboard, Gold) { model.open("leaderboard") }
}

@Composable fun LeaderboardScreen(model: StudentModel, state: Session) {
    Heading("Papan peringkat", "Koin belajar kamu dan peserta demo.")
    Scoreboard(model, state, state.coins, "koin")
}

private val cardIcons: List<ImageVector> = listOf(
    Icons.Default.Calculate, Icons.Default.AutoStories, Icons.Default.Science,
    Icons.Default.School, Icons.Default.Language, Icons.Default.Lightbulb
)
private val cardNames = listOf("Kalkulator", "Buku", "Sains", "Sekolah", "Bahasa", "Ide")
private val cardColors = listOf(subjectColor("math"), subjectColor("indo"), Green, Cyan, Red, Gold)

@Composable fun MemoryScreen(model: StudentModel, state: Session) {
    val round = state.memory
    LaunchedEffect(Unit) { if (round.deck.isEmpty()) model.newMemory() }
    LaunchedEffect(round.selected) {
        if (round.selected.size == 2) {
            delay(850)
            model.coverMismatch()
        }
    }
    Heading("Kartu memori", "Balik dua kartu dan temukan semua pasangan.")
    Panel(tint = Pale) {
        ProgressMeter("Pasangan", round.matched.size / 2, round.deck.size / 2)
        Text("${round.moves} langkah", color = Slate)
        (state.memoryBest ?: round.takeIf(MemoryRound::complete)?.moves)?.let {
            Text("Rekor sesi ini · $it langkah", color = Slate)
        }
    }
    round.deck.indices.chunked(4).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { index ->
                val face = round.deck[index]
                val matched = index in round.matched
                val revealed = matched || index in round.selected
                val color = cardColors[face]
                val label = if (revealed) cardNames[face] else "Kartu ${index + 1}"
                Box(
                    Modifier.weight(1f).aspectRatio(.86f).clip(SmallRounded)
                        .background(if (revealed) color.copy(alpha = .12f) else Navy)
                        .border(1.dp, if (revealed) color else Navy, SmallRounded)
                        .clickable(enabled = !revealed && round.selected.size < 2) { model.reveal(index) }
                        .semantics { contentDescription = if (matched) "$label cocok" else label },
                    contentAlignment = Alignment.Center
                ) { Icon(if (revealed) cardIcons[face] else Icons.Default.QuestionMark, null, tint = if (revealed) color else Bright) }
            }
        }
    }
    if (round.complete) Panel(tint = Pale) {
        Text("Semua pasangan ditemukan!", style = MaterialTheme.typography.titleLarge, color = Green)
        Text("Selesai dalam ${round.moves} langkah. Misi kartu memori bisa diklaim.", color = Slate)
    }
    Secondary(if (round.complete) "Main lagi" else "Acak ulang kartu") { model.newMemory() }
}

@Composable fun LabScreen(model: StudentModel, state: Session) {
    val current = if (state.closedCircuit) state.voltage.toFloat() / state.resistance else 0f
    val measured = state.closedCircuit && CircuitMeasurement(state.voltage, state.resistance) in state.labMeasurements
    Heading("Lab sains", "Amati perubahan arus ketika tegangan atau hambatan diubah.")
    Panel(tint = Pale) {
        SectionTitle("Rangkaian 2D")
        Circuit(state.closedCircuit, current)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (state.closedCircuit) "Sakelar tertutup" else "Sakelar terbuka", Modifier.weight(1f))
            Switch(state.closedCircuit, { model.circuit(state.voltage, state.resistance, it) })
        }
        Text("Arus  ${"%.2f".format(Locale.forLanguageTag("id-ID"), current)} A", color = Cyan, style = MaterialTheme.typography.headlineSmall)
    }
    Panel {
        Text("Tegangan · ${state.voltage} V", style = MaterialTheme.typography.titleMedium)
        Slider(state.voltage.toFloat(), { model.circuit(it.roundToInt(), state.resistance, state.closedCircuit) }, valueRange = 1f..18f, steps = 16)
        Text("Hambatan · ${state.resistance} Ω", style = MaterialTheme.typography.titleMedium)
        Slider(state.resistance.toFloat(), { model.circuit(state.voltage, it.roundToInt(), state.closedCircuit) }, valueRange = 1f..12f, steps = 10)
        Text("Hukum Ohm · I = V ÷ R", style = MaterialTheme.typography.titleMedium)
        Text("Jika sakelar terbuka, tidak ada arus. Tutup sakelar dan geser nilai tegangan atau hambatan untuk melihat pengaruhnya.", color = Slate)
        Primary("Ukur arus", state.closedCircuit && !measured) { model.measureLab() }
        if (measured) Text("Pengukuran tersimpan", color = Green, style = MaterialTheme.typography.bodySmall)
        Text("${state.labMeasurements.size} pengaturan diukur", style = MaterialTheme.typography.bodySmall, color = Slate)
        Secondary("Atur ulang rangkaian") { model.circuit(9, 3, false) }
    }
}

@Composable private fun Circuit(closed: Boolean, current: Float) {
    Canvas(Modifier.fillMaxWidth().height(154.dp).semantics { contentDescription = if (closed) "Rangkaian tertutup" else "Rangkaian terbuka" }) {
        val left = size.width * .10f
        val right = size.width * .90f
        val top = size.height * .22f
        val bottom = size.height * .75f
        val mid = size.width / 2f
        val scale = size.width / 320f
        val wire = if (closed) Cyan else Slate
        val width = 3.dp.toPx()
        fun wireLine(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(wire, Offset(x1, y1), Offset(x2, y2), width, StrokeCap.Round)
        wireLine(left, top, mid - 38 * scale, top)
        wireLine(mid + 38 * scale, top, right, top)
        wireLine(right, top, right, bottom)
        wireLine(right, bottom, mid + 36 * scale, bottom)
        wireLine(mid - 36 * scale, bottom, left, bottom)
        wireLine(left, bottom, left, top + 35 * scale)
        wireLine(left, top + 26 * scale, left, top)
        val resistor = Path().apply {
            moveTo(mid - 38 * scale, top)
            for (turn in 0..6) lineTo(mid + (-30 + turn * 10) * scale, top + (if (turn % 2 == 0) -9 else 9) * scale)
            lineTo(mid + 38 * scale, top)
        }
        drawPath(resistor, Gold, style = Stroke(width = width))
        drawCircle(wire, width * 1.5f, Offset(mid - 36 * scale, bottom))
        drawCircle(wire, width * 1.5f, Offset(mid + 36 * scale, bottom))
        wireLine(mid - 36 * scale, bottom, mid + 36 * scale, if (closed) bottom else bottom - 23 * scale)
        val bulb = Offset(right, (top + bottom) / 2)
        drawCircle(Pale, 18 * scale, bulb)
        drawCircle(if (closed) ColorPremium else Base, 17 * scale, bulb)
        drawCircle(wire, 17 * scale, bulb, style = Stroke(width = width))
        if (closed) drawCircle(Bright.copy(alpha = (.35f + current / 12).coerceAtMost(1f)), (6 + current.coerceAtMost(10f)) * scale, bulb)
        drawLine(Navy, Offset(left - 12 * scale, top + 26 * scale), Offset(left + 12 * scale, top + 26 * scale), width * 1.4f)
        drawLine(Navy, Offset(left - 8 * scale, top + 35 * scale), Offset(left + 8 * scale, top + 35 * scale), width * 1.4f)
    }
}
