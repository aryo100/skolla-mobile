package id.skolla.demo

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

private data class Feature(
    val route: String, val label: String, val icon: ImageVector, val tint: Color = Cyan
)

private val features = listOf(
    Feature("study", "Materi belajar", Icons.Default.AutoStories),
    Feature("search", "Cari materi", Icons.Default.Search),
    Feature("bookmarks", "Materi tersimpan", Icons.Default.BookmarkBorder, subjectColor("math")),
    Feature("live", "Kelas live", Icons.Default.LiveTv, Green),
    Feature("consult", "Konsultasi belajar", Icons.Default.Forum, subjectColor("math")),
    Feature("exams", "Daftar tryout", Icons.AutoMirrored.Filled.Assignment),
    Feature("instant", "Tryout Instan", Icons.Default.Bolt, Gold),
    Feature("history", "Riwayat belajar", Icons.Default.History),
    Feature("ranking", "Peringkat tryout", Icons.Default.Leaderboard, Gold),
    Feature("university", "Rekomendasi kampus", Icons.Default.School, subjectColor("math")),
    Feature("interest", "Minat & bakat", Icons.Default.Explore, subjectColor("indo")),
    Feature("snbp", "Simulasi SNBP", Icons.Default.School, Green),
    Feature("reports", "Laporan belajar", Icons.Default.BarChart),
    Feature("missions", "Misi & lencana", Icons.Default.EmojiEvents, Gold),
    Feature("leaderboard", "Papan peringkat", Icons.Default.Leaderboard, subjectColor("math")),
    Feature("activities", "Aktivitas", Icons.Default.Extension, subjectColor("math")),
    Feature("memory", "Kartu memori", Icons.Default.Style, subjectColor("math")),
    Feature("lab", "Lab sains", Icons.Default.Science, Green),
    Feature("notices", "Notifikasi", Icons.Default.NotificationsNone),
    Feature("plans", "Paket belajar", Icons.Default.WorkspacePremium, Gold),
    Feature("referral", "Ajak teman", Icons.Default.Redeem, subjectColor("indo")),
    Feature("profile", "Profil & akun", Icons.Default.Person)
).associateBy(Feature::route)

@Composable fun FeaturesScreen(model: StudentModel) {
    SectionTitle("Belajar")
    FeatureGrid(model, listOf("study", "search", "bookmarks", "live", "consult"))
    SectionTitle("Tryout & kampus")
    FeatureGrid(model, listOf("exams", "instant", "history", "ranking", "university", "interest", "snbp"))
    SectionTitle("Progres & aktivitas")
    FeatureGrid(model, listOf("reports", "missions", "leaderboard", "activities", "memory", "lab"))
    SectionTitle("Akun")
    FeatureGrid(model, listOf("profile", "notices", "plans", "referral"))
}

@Composable fun ActivitiesScreen(model: StudentModel) {
    Heading("Aktivitas belajar", "Latih ingatan dan coba percobaan sains.")
    FeatureGrid(model, listOf("memory", "lab"))
}

@Composable fun FeatureGrid(model: StudentModel, keys: List<String>) {
    TileGrid(keys.map(features::getValue), maxColumns = 3) { feature, modifier ->
        ShortcutTile(feature.label, feature.icon, feature.tint, modifier.testTag("feature-${feature.route}")) {
            model.open(feature.route)
        }
    }
}

@Composable private fun <T> TileGrid(
    items: List<T>, maxColumns: Int, content: @Composable (T, Modifier) -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val fontScale = LocalDensity.current.fontScale
        val minWidth = ((if (maxColumns == 4) 76f else 96f) * fontScale.coerceAtLeast(1f)).dp
        val columns = ((maxWidth + 6.dp) / (minWidth + 6.dp)).toInt().coerceIn(1, maxColumns)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items.chunked(columns).forEach { row ->
                Row(
                    Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    row.forEach { item -> content(item, Modifier.weight(1f).fillMaxHeight()) }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable private fun ShortcutTile(
    label: String, icon: ImageVector, tint: Color, modifier: Modifier, detail: String? = null,
    action: () -> Unit
) {
    Column(
        modifier.clip(SmallRounded).background(White).border(1.dp, Line, SmallRounded)
            .heightIn(min = 112.dp).clickable(role = Role.Button, onClick = action)
            .padding(horizontal = 6.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconTile(icon, tint, tint.copy(alpha = .1f), 44)
        Text(label, style = MaterialTheme.typography.bodySmall, color = Ink, textAlign = TextAlign.Center)
        if (detail != null) {
            Text(detail, style = MaterialTheme.typography.labelSmall, color = Slate, textAlign = TextAlign.Center)
        }
    }
}

private data class HomeBanner(
    @param:DrawableRes val image: Int,
    val label: String,
    val context: String,
    val action: String,
    val route: String,
    val aspectRatio: Float
)

private val homeBanners = listOf(
    HomeBanner(R.drawable.paket_belajar, "Daftar Paket Belajar Skolla Sekarang", "Paket belajar demo", "Buka paket belajar", "plans", 646f / 264),
    HomeBanner(R.drawable.pemuda_pemudi_fest, "Pemuda Pemudi Fest 2021", "Arsip 2021", "Buka tryout demo", "exams", 647f / 265)
)

@Composable private fun HomeBanners(model: StudentModel) {
    val pager = rememberPagerState(pageCount = { homeBanners.size })
    Column(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 18.dp)) {
        HorizontalPager(state = pager, pageSpacing = 10.dp, contentPadding = PaddingValues(horizontal = AppSpacing.Screen), modifier = Modifier.testTag("home-banners")) { page ->
            val banner = homeBanners[page]
            Image(painterResource(banner.image), banner.label,
                Modifier.fillMaxWidth().shadow(3.dp, Rounded).clip(Rounded).aspectRatio(banner.aspectRatio)
                    .clickable(role = Role.Button, onClickLabel = banner.action) { model.open(banner.route) },
                contentScale = ContentScale.FillBounds)
        }
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.Center) {
            homeBanners.forEachIndexed { index, _ ->
                Box(Modifier.padding(horizontal = 3.dp).size(if (index == pager.currentPage) 6.dp else 5.dp).clip(CircleShape).background(if (index == pager.currentPage) Bright else Line))
            }
        }
    }
}
@Composable fun HomeScreen(model: StudentModel, state: Session, now: Long) {
    val name = state.profile?.name.orEmpty().substringBefore(' ')
    val topics = visibleTopics(model, state)
    val openTopics = topics.filter { model.rules.canOpen(state, it) }
    val continuing = (openTopics.filter { state.progress[it.id]?.complete == false } + openTopics.sortedBy { if (it.subjectId == "indo") 0 else 1 }).distinctBy { it.id }.take(3)
    val completed = topics.count { state.progress[it.id]?.complete == true }
    val read = topics.count { state.progress[it.id]?.moduleRead == true }
    val watched = topics.count { state.progress[it.id]?.videoComplete == true }
    var gradesOpen by rememberSaveable { mutableStateOf(false) }

    Column(Modifier.fillMaxWidth().padding(horizontal = AppSpacing.Screen, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Halo, $name!", style = MaterialTheme.typography.headlineSmall, color = Navy)
                Text("Siap belajar hal baru hari ini?", style = MaterialTheme.typography.bodySmall, color = Slate)
            }
            TextButton(onClick = { model.open("missions") }) { Icon(Icons.Default.EmojiEvents, null, Modifier.size(16.dp), tint = Gold); Text(" ${state.coins}", color = Gold) }
        }
        Row(Modifier.fillMaxWidth().shadow(2.dp, CircleShape).clip(CircleShape).background(White).clickable { model.open("plans") }.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            IconTile(Icons.Default.WorkspacePremium, Cyan, Pale, 32)
            Text(if (state.premium) "Paket belajarmu aktif" else "Pilih paket belajar Skolla", Modifier.weight(1f), color = Cyan, style = MaterialTheme.typography.titleSmall)
            Icon(Icons.Default.ChevronRight, null, tint = Cyan)
        }
    }
    HomeBanners(model)
    SectionDivider()
    Column(Modifier.padding(horizontal = AppSpacing.Screen, vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Mata Pelajaran", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, color = Navy)
            Box {
                FilledTonalButton(onClick = { gradesOpen = true }, shape = CircleShape, colors = ButtonDefaults.filledTonalButtonColors(containerColor = Bright, contentColor = Navy), contentPadding = PaddingValues(horizontal = 13.dp, vertical = 0.dp), modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(shortGrade(state.profile?.grade.orEmpty()), style = MaterialTheme.typography.titleSmall)
                    Icon(Icons.Default.ArrowDropDown, null, Modifier.size(19.dp))
                }
                DropdownMenu(gradesOpen, { gradesOpen = false }) {
                    model.catalog.grades.forEach { grade -> DropdownMenuItem(text = { Text(grade.label) }, onClick = { model.selectGrade(grade.id); gradesOpen = false }) }
                }
            }
        }
        TileGrid(availableSubjects(model, state), maxColumns = 4) { subject, modifier ->
            SubjectTile(subject, "", modifier.testTag("home-subject-${subject.id}")) { model.open("subject/${subject.id}") }
        }
    }
    SectionDivider()
    Column(Modifier.padding(top = 20.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {
        Box(Modifier.padding(horizontal = AppSpacing.Screen)) { SectionTitle("Lanjut Belajar", "Semua materi") { model.open("study") } }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = AppSpacing.Screen), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            continuing.forEach { topic ->
                Row(Modifier.width(280.dp).heightIn(min = 110.dp).clip(Rounded).background(if (topic.subjectId == "indo") Pale else Color(0xFFFFF6F6)).clickable { model.open("topic/${topic.id}") }.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SubjectArtwork(topic.subjectId, Modifier.size(48.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(topic.title, style = MaterialTheme.typography.titleMedium, color = Ink, maxLines = 2)
                        Text(model.catalog.subjects.firstOrNull { it.id == topic.subjectId }?.title.orEmpty(), color = Slate, style = MaterialTheme.typography.bodySmall)
                        Text("Bank Soal", color = Cyan, style = MaterialTheme.typography.titleSmall)
                    }
                    Icon(Icons.Default.ChevronRight, null, tint = Coral)
                }
            }
        }
        if (state.attempt != null) Box(Modifier.padding(horizontal = AppSpacing.Screen)) { LinkRow("Lanjutkan pengerjaan", "Jawabanmu tersimpan di sesi ini", Icons.Default.Timer) { model.resume() } }
    }
    SectionDivider()
    Column(Modifier.padding(AppSpacing.Screen), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionTitle("Jelajahi Skolla", "Semua Fitur") { model.open("features") }
        FeatureGrid(model, listOf("instant", "live", "consult", "interest", "snbp", "activities"))
        Panel(tint = Pale) {
            SectionTitle("Ambis Meter", "Lihat laporan") { model.open("reports") }
            ProgressMeter("Topik selesai", completed, topics.size)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ProgressMeter("Modul", read, topics.size, Modifier.weight(1f))
                ProgressMeter("Video", watched, topics.size, Modifier.weight(1f))
            }
        }
        SectionTitle("Agenda & misi")
        val upcoming = model.catalog.sessions.filter { it.status == "published" && livePhase(it, now) != LivePhase.FINISHED }.minByOrNull { it.date + it.time.substringBefore(' ').replace('.', ':') }
        if (upcoming != null) upcoming.let { session ->
            LinkRow(session.title, "${lessonDate(session.date)} · ${session.time}", Icons.Default.Event) { model.open("class/${session.id}") }
        }
        if (upcoming == null) LinkRow("Kelas live", "Lihat jadwal dan rekaman kelas", Icons.Default.LiveTv) { model.open("live") }
        LinkRow("Misi & lencana", "Tuntaskan tantangan dan kumpulkan koin", Icons.Default.EmojiEvents, Gold) { model.open("missions") }
    }
}

fun shortGrade(grade: String): String = when (grade) {
    "10" -> "X SMA"; "11" -> "XI SMA"; "12" -> "XII SMA"; "UTBK" -> "UTBK"; else -> "Kelas $grade"
}