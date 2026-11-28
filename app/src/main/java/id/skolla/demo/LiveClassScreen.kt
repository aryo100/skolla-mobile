package id.skolla.demo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val liveLocale = Locale.forLanguageTag("id-ID")
private val dayFormatter = DateTimeFormatter.ofPattern("EEEE", liveLocale)
private val dateFormatter = DateTimeFormatter.ofPattern("d MMM, yyyy", liveLocale)

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun LiveScreen(model: StudentModel, state: Session, now: Long) {
    val today = Instant.ofEpochMilli(now).atZone(ZoneId.of("Asia/Jakarta")).toLocalDate()
    val sessions = model.catalog.sessions.filter { it.status == "published" }
    val firstDate = sessions.mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }.filter { it >= today }.minOrNull() ?: today
    var selected by rememberSaveable { mutableStateOf(firstDate.toString()) }
    var tab by rememberSaveable { mutableIntStateOf(1) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    val day = LocalDate.parse(selected)
    val agenda = liveDay(sessions, day)
    Box(Modifier.fillMaxWidth()) {
        LiveReferenceHero()
        IconButton(onClick = { model.open("history") }, modifier = Modifier.align(Alignment.TopEnd).padding(16.dp).size(44.dp).clip(SmallRounded).background(Color(0xFFFFF0CA))) {
            Icon(Icons.Default.History, "Riwayat kelas", tint = Gold, modifier = Modifier.size(29.dp))
        }
    }
    TabRow(selectedTabIndex = tab, containerColor = White, contentColor = Cyan, modifier = Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))) {
        listOf("Kelas", "Jadwal").forEachIndexed { index, label ->
            Tab(selected = tab == index, onClick = { tab = index }, modifier = Modifier.heightIn(min = 58.dp), text = { Text(label, style = MaterialTheme.typography.titleLarge) }, selectedContentColor = Cyan, unselectedContentColor = Color(0xFFB5D9EA))
        }
    }
    if (tab == 0) {
        Column(Modifier.padding(AppSpacing.Screen), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Daftar ke kelas pilihanmu dan pelajari ulang lewat rekaman.", style = MaterialTheme.typography.bodyMedium, color = Slate)
            sessions.forEach { ClassroomLink(model, state, it) }
            LinkRow("Konsultasi belajar", "Jadwalkan percakapan belajar", Icons.Default.Forum, Violet) { model.open("consult") }
        }
    } else {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { selected = day.minusWeeks(1).toString() }) { Icon(Icons.Default.ChevronLeft, "Minggu sebelumnya", tint = Cyan) }
            Text(day.format(DateTimeFormatter.ofPattern("MMMM yyyy", liveLocale)), style = MaterialTheme.typography.labelMedium, color = Slate)
            IconButton(onClick = { selected = day.plusWeeks(1).toString() }) { Icon(Icons.Default.ChevronRight, "Minggu berikutnya", tint = Cyan) }
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val dayWidth = maxOf(48.dp, (maxWidth - 16.dp) / 7)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 8.dp)) {
                liveWeek(day).forEach { date ->
                    val isSelected = date == day
                    Column(
                        Modifier.width(dayWidth).heightIn(min = 64.dp).clip(SmallRounded).background(if (isSelected) Cyan else White)
                            .selectableDate(isSelected, "Jadwal ${date.format(dateFormatter)}", { selected = date.toString() }).testTag("live-day-$date").padding(vertical = 9.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(date.format(dayFormatter).take(3), style = MaterialTheme.typography.bodySmall, color = if (isSelected) White else Slate)
                        Text(date.dayOfMonth.toString().padStart(2, '0'), style = MaterialTheme.typography.titleLarge, color = if (isSelected) White else Ink)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().background(Pale).heightIn(min = 58.dp).clickable { showDatePicker = true }.padding(horizontal = AppSpacing.Screen, vertical = 15.dp), horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.CalendarMonth, null, tint = Cyan)
            Text(day.format(dateFormatter), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, color = Cyan)
            Icon(Icons.Default.ChevronRight, "Pilih tanggal kelas", tint = Cyan)
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = AppSpacing.Screen, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (agenda.isEmpty()) {
                EmptyState("Belum ada kelas di tanggal ini", "Pilih tanggal lain atau lihat semua kelas.", Icons.Default.CalendarMonth)
                Spacer(Modifier.height(12.dp))
                Secondary("Lihat semua kelas") { tab = 0 }
            }
            agenda.forEachIndexed { index, classroom -> LiveTimelineCard(model, state, classroom, now, index == 0) }
        }
    }
    if (showDatePicker) {
        val picker = rememberDatePickerState(initialSelectedDateMillis = day.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
        DatePickerDialog(onDismissRequest = { showDatePicker = false },
            confirmButton = { TextButton(onClick = { picker.selectedDateMillis?.let { selected = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString() }; showDatePicker = false }, enabled = picker.selectedDateMillis != null) { Text("Pilih tanggal") } },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Batal") } }
        ) { DatePicker(state = picker, title = { Text("Pilih tanggal kelas", Modifier.padding(20.dp)) }) }
    }
}

private fun Modifier.selectableDate(isSelected: Boolean, label: String, action: () -> Unit) = this
    .semantics { selected = isSelected; contentDescription = label }
    .clickable(role = Role.Tab, onClick = action)

@Composable private fun LiveTimelineCard(model: StudentModel, state: Session, classroom: Classroom, now: Long, first: Boolean) {
    val phase = livePhase(classroom, now)
    val highlighted = phase == LivePhase.LIVE || (first && phase == LivePhase.UPCOMING)
    val foreground = if (highlighted) White else Ink
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(bottom = 16.dp)) {
        Text(classroom.time.substringBefore(' ').replace('.', ':'), Modifier.width(47.dp).padding(top = 15.dp), style = MaterialTheme.typography.bodySmall, color = Slate)
        Canvas(Modifier.width(21.dp).fillMaxHeight()) {
            drawLine(Color(0xFFEEF0F2), Offset(size.width / 2, 0f), Offset(size.width / 2, size.height), strokeWidth = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 5.dp.toPx())))
            drawCircle(White, 6.dp.toPx(), Offset(size.width / 2, 23.dp.toPx()))
            drawCircle(if (highlighted) Violet else Color(0xFFCBD3E4), 6.dp.toPx(), Offset(size.width / 2, 23.dp.toPx()), style = Stroke(3.dp.toPx()))
        }
        Column(Modifier.weight(1f).clip(Rounded).background(if (highlighted) Violet else White).border(1.dp, if (highlighted) Violet else Line, Rounded)
            .clickable(role = Role.Button) { model.open("class/${classroom.id}") }.testTag("live-session-${classroom.id}").padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(model.catalog.subjects.firstOrNull { it.id == classroom.subjectId }?.title.orEmpty(), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = foreground)
                if (phase == LivePhase.LIVE) Pill("● LIVE", White, Coral)
            }
            Text(classroom.title, style = MaterialTheme.typography.titleMedium, color = foreground)
            Text(when (phase) { LivePhase.LIVE -> "Kelas sedang berlangsung"; LivePhase.FINISHED -> "Kelas selesai · Tonton rekaman"; LivePhase.UPCOMING -> "Terjadwal · ${classroom.durationMinutes} menit" }, style = MaterialTheme.typography.bodySmall, color = if (highlighted) White.copy(alpha = .85f) else Slate)
            Text(if (classroom.id in state.enrolled) "Buka ruang kelas  ›" else "Lihat detail kelas  ›", style = MaterialTheme.typography.labelMedium, color = if (highlighted) White else Cyan)
        }
    }
}