package id.skolla.demo

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

private data class Destination(val key: String, val label: String, val icon: ImageVector)

private val destinations = listOf(
    Destination("home", "Beranda", Icons.Default.Home),
    Destination("exams", "Tryout", Icons.AutoMirrored.Filled.Assignment),
    Destination("live", "Live Class", Icons.Default.LiveTv),
    Destination("consult", "Konsul", Icons.Default.Forum),
    Destination("profile", "Profil", Icons.Default.Person)
)
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun StudentApp(model: StudentModel) {
    val state by model.state.collectAsStateWithLifecycle()
    val now by model.now.collectAsStateWithLifecycle()
    val profile = state.profile
    val current = state.route.lastOrNull() ?: "home"
    val page = current.substringBefore('/')
    val id = current.substringAfter('/', "")
    val topLevel = state.route.size <= 1 && destinations.any { it.key == page }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(current, profile != null, profile?.grade.orEmpty()) {
        keyboard?.hide()
        focusManager.clearFocus(force = true)
    }
    BackHandler(enabled = profile != null && profile.grade.isNotEmpty() && (!topLevel || page != "home")) { model.back() }

    val edgeToEdge = profile != null && profile.grade.isNotEmpty() && page in setOf("home", "live")
    Box(Modifier.fillMaxSize()) {
        AppBackdrop(authentication = profile == null || profile.grade.isEmpty(), modifier = Modifier.matchParentSize())
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            if (profile != null && profile.grade.isNotEmpty() && !(topLevel && page == "live")) {
                if (topLevel) {
                    TopAppBar(
                        title = { Brand(true) },
                        expandedHeight = 52.dp,
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = Base, scrolledContainerColor = Base),
                        actions = {
                            IconButton(onClick = { model.open("search") }) { Icon(Icons.Default.Search, "Cari materi") }
                            IconButton(onClick = { model.open("features") }) { Icon(Icons.Default.Apps, "Semua Fitur") }
                            IconButton(onClick = { model.open("notices") }) {
                                BadgedBox(badge = {
                                    if (model.catalog.notifications.any { it.id !in state.readNotices }) Badge(containerColor = Cyan)
                                }) { Icon(Icons.Default.NotificationsNone, "Notifikasi") }
                            }
                        }
                    )
                } else {
                    TopAppBar(
                        title = { Text(pageTitle(page), style = MaterialTheme.typography.titleLarge) },
                        expandedHeight = 52.dp,
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = Base, scrolledContainerColor = Base),
                        navigationIcon = {
                            IconButton(onClick = model::back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali") }
                        }
                    )
                }
            }
        },
        bottomBar = {
            if (profile != null && profile.grade.isNotEmpty() && page !in setOf("test", "subtests", "module", "video")) {
                val selected = when (page) {
                    "exams", "instant", "exam", "activity", "result", "review", "ranking", "university" -> "exams"
                    "live", "class" -> "live"
                    "consult", "chat" -> "consult"
                    "profile", "edit", "notices", "notice", "plans", "checkout", "receipt", "referral" -> "profile"
                    else -> "home"
                }
                ReferenceBottomBar(selected) { model.tab(it) }
            }
        }    ) { padding ->
        key(current, profile?.grade.orEmpty(), profile != null) {
            Box(
                Modifier.fillMaxSize().background(Color.Transparent).padding(padding).imePadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                        .padding(horizontal = if (edgeToEdge) 0.dp else AppSpacing.Screen)
                        .padding(top = if (edgeToEdge) 0.dp else AppSpacing.Section, bottom = 32.dp).testTag("screen-content"),
                    verticalArrangement = Arrangement.spacedBy(if (edgeToEdge) 0.dp else AppSpacing.Section)
                ) {
                    when {
                        profile == null -> AuthScreen(model)
                        profile.grade.isEmpty() -> Onboarding(model)
                        else -> when (page) {
                            "home" -> HomeScreen(model, state, now)
                            "features" -> FeaturesScreen(model)
                            "activities" -> ActivitiesScreen(model)
                            "instant" -> InstantTryoutSetup(model, state)
                            "study" -> StudyScreen(model, state)
                            "subject" -> SubjectScreen(model, state, id)
                            "topic" -> TopicScreen(model, state, id)
                            "module" -> ModuleScreen(model, state, id)
                            "video" -> VideoScreen(model, state, id)
                            "search" -> SearchScreen(model, state)
                            "bookmarks" -> BookmarksScreen(model, state)
                            "exams" -> ExamsScreen(model, state)
                            "exam" -> ExamIntro(model, state, id, now)
                            "activity" -> ActivityIntro(model, state, id)
                            "subtests" -> SubtestsScreen(model, state, now)
                            "test" -> TestScreen(model, state, now)
                            "result" -> ResultScreen(model, state, id)
                            "review" -> ReviewScreen(model, state, id)
                            "history" -> HistoryScreen(model, state)
                            "ranking" -> RankingScreen(model, state, id)
                            "university" -> RecommendationsScreen(model, state, id)
                            "live" -> LiveScreen(model, state, now)
                            "class" -> ClassroomScreen(model, state, id)
                            "consult" -> ConsultScreen(model, state)
                            "chat" -> ChatScreen(model, state, id)
                            "profile" -> ProfileScreen(model, state)
                            "edit" -> EditProfileScreen(model, state)
                            "notices" -> NoticesScreen(model, state)
                            "notice" -> NoticeScreen(model, state, id)
                            "plans" -> PlansScreen(model, state)
                            "checkout" -> CheckoutScreen(model, state, id)
                            "receipt" -> ReceiptScreen(model, state, id)
                            "referral" -> ReferralScreen(model, state)
                            "interest" -> InterestScreen(model, state)
                            "snbp" -> SnbpScreen(model, state)
                            "reports" -> ReportsScreen(model, state)
                            "missions" -> MissionsScreen(model, state)
                            "leaderboard" -> LeaderboardScreen(model, state)
                            "memory" -> MemoryScreen(model, state)
                            "lab" -> LabScreen(model, state)
                            else -> EmptyState("Halaman belum tersedia", "Kembali untuk melanjutkan belajar.")
                        }
                    }
                }
            }
        }
    }
    }
}

private fun pageTitle(page: String) = when (page) {
    "features" -> "Semua Fitur"
    "activities" -> "Aktivitas"
    "instant" -> "Tryout Instan"
    "study" -> "Belajar"
    "exams" -> "Tryout"
    "live" -> "Kelas live"
    "profile" -> "Profil"
    "subject" -> "Mata pelajaran"
    "topic" -> "Topik belajar"
    "module" -> "Modul belajar"
    "video" -> "Video belajar"
    "search" -> "Pencarian"
    "bookmarks" -> "Materi tersimpan"
    "exam", "activity" -> "Petunjuk pengerjaan"
    "subtests" -> "Daftar subtes"
    "test" -> "Pengerjaan"
    "result" -> "Hasil"
    "review" -> "Pembahasan"
    "history" -> "Riwayat belajar"
    "ranking" -> "Peringkat tryout"
    "university" -> "Rekomendasi kampus"
    "class" -> "Ruang kelas"
    "consult" -> "Konsultasi"
    "chat" -> "Percakapan"
    "edit" -> "Ubah profil"
    "notices", "notice" -> "Notifikasi"
    "plans" -> "Paket belajar"
    "checkout" -> "Konfirmasi paket"
    "receipt" -> "Rincian pesanan"
    "referral" -> "Ajak teman"
    "interest" -> "Minat belajar"
    "snbp" -> "Simulasi SNBP"
    "reports" -> "Laporan belajar"
    "missions" -> "Misi & lencana"
    "leaderboard" -> "Papan peringkat"
    "memory" -> "Kartu memori"
    "lab" -> "Lab sains"
    else -> "Skolla"
}

@Composable private fun AuthScreen(model: StudentModel) {
    var register by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }
    var reveal by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf("") }
    val fieldColors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Color(0xFFF5F8FB), focusedContainerColor = White, unfocusedBorderColor = Line, focusedBorderColor = Cyan, unfocusedLabelColor = Slate, focusedLabelColor = Cyan)
    Column(
        Modifier.fillMaxWidth().testTag("auth-screen"),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Brand(compact = true); Pill("Ruang belajar", White, Navy) }
        Text("Belajar hari ini,\nlebih siap esok hari.", color = Navy, style = MaterialTheme.typography.headlineMedium)
        Panel(modifier = Modifier.testTag("auth-card")) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(if (register) "Daftar ke Skolla" else "Masuk ke Skolla", color = Navy, style = MaterialTheme.typography.titleLarge)
                Text(if (register) "Mulai langkah belajar yang sesuai denganmu." else "Senang bertemu kembali, Skollamate.", color = Slate, style = MaterialTheme.typography.bodySmall)
            }
            if (register) {
                OutlinedTextField(name, { name = it.take(60) }, label = { Text("Nama lengkap") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("auth-name"), shape = SmallRounded, colors = fieldColors, textStyle = MaterialTheme.typography.bodyLarge)
            }
            OutlinedTextField(
                email, { email = it.take(100) }, label = { Text("Email") }, singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("auth-email"), shape = SmallRounded, colors = fieldColors, textStyle = MaterialTheme.typography.bodyLarge,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
            )
            OutlinedTextField(
                secret, { secret = it.take(80) }, label = { Text("Kata sandi demo") }, singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("auth-password"), shape = SmallRounded, colors = fieldColors, textStyle = MaterialTheme.typography.bodyLarge,
                visualTransformation = if (reveal) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    IconButton(onClick = { reveal = !reveal }) {
                        Icon(if (reveal) Icons.Default.VisibilityOff else Icons.Default.Visibility, if (reveal) "Sembunyikan kata sandi" else "Tampilkan kata sandi", tint = Slate)
                    }
                }
            )
            if (error.isNotEmpty()) Text(error, color = Red, style = MaterialTheme.typography.bodySmall)
            Primary(if (register) "Daftar" else "Masuk") {
                error = when {
                    register && name.trim().length < 2 -> "Masukkan nama minimal 2 huruf."
                    !validEmail(email) -> "Masukkan alamat email yang valid."
                    secret.length < 4 -> "Gunakan minimal 4 karakter untuk kata sandi demo."
                    else -> ""
                }
                if (error.isEmpty()) {
                    val display = if (register) name else email.substringBefore("@").replace('.', ' ').replaceFirstChar(Char::uppercaseChar)
                    model.login(display, email)
                }
            }
            Secondary("Masuk sebagai demo") { model.login("Alya", "alya@example.test") }
            TextButton(onClick = { register = !register; error = "" }, modifier = Modifier.fillMaxWidth()) {
                Text(if (register) "Sudah punya akun? Masuk" else "Belum punya akun? Daftar")
            }
            Text("Demo lokal · kata sandi minimal 4 karakter.", color = Slate, style = MaterialTheme.typography.bodySmall)
        }
    }
}

fun validEmail(value: String) = value.trim().matches(Regex("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))

@Composable private fun Onboarding(model: StudentModel) {
    var grade by rememberSaveable { mutableStateOf("12") }
    Brand()
    Panel { Heading("Pilih kelasmu", "Materi dan latihan akan mengikuti kelas yang kamu pilih.") }
    GradePicker(model.catalog.grades, grade) { grade = it }
    Primary("Mulai belajar") { model.selectGrade(grade) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable fun GradePicker(grades: List<Grade>, selected: String, onSelect: (String) -> Unit) {
    Panel {
        grades.groupBy(Grade::group).forEach { (group, levels) ->
            Text(group, style = MaterialTheme.typography.titleSmall, color = Slate)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                levels.forEach { grade ->
                    FilterChip(selected == grade.id, { onSelect(grade.id) }, { Text(grade.label) })
                }
            }
        }
    }
}

fun gradeLabel(model: StudentModel, state: Session) =
    model.catalog.grades.firstOrNull { it.id == state.profile?.grade }?.label.orEmpty()

@Composable fun ProgressMeter(label: String, current: Int, total: Int, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("$label  $current/$total", style = MaterialTheme.typography.titleSmall)
        LinearProgressIndicator(
            progress = { if (total == 0) 0f else current.toFloat() / total },
            modifier = Modifier.fillMaxWidth().clip(CircleShape), color = Cyan, trackColor = Pale
        )
    }
}

@Composable private fun ProfileScreen(model: StudentModel, state: Session) {
    val profile = state.profile ?: return
    var reset by rememberSaveable { mutableStateOf(false) }
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconTile(Icons.Default.Person, Cyan, Pale, 52)
            Column(Modifier.weight(1f)) {
                Text(profile.name, style = MaterialTheme.typography.titleLarge)
                Text(profile.email, color = Slate, style = MaterialTheme.typography.bodySmall)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Pill(gradeLabel(model, state))
            if (state.premium) Pill("Premium aktif", ColorPremium, Gold)
        }
        Secondary("Ubah profil") { model.open("edit") }
    }
    LinkRow("Semua Fitur", "Belajar, tryout, dan aktivitas", Icons.Default.Apps) { model.open("features") }
    FeatureGrid(model, listOf("bookmarks", "notices", "history", "reports", "missions", "leaderboard", "plans", "referral"))
    Secondary("Reset Demo") { reset = true }
    if (reset) {
        AlertDialog(
            onDismissRequest = { reset = false },
            title = { Text("Reset Demo?") },
            text = { Text("Profil dan semua aktivitas dalam sesi ini akan dihapus.") },
            confirmButton = { TextButton(onClick = { reset = false; model.reset() }) { Text("Reset sesi") } },
            dismissButton = { TextButton(onClick = { reset = false }) { Text("Batal") } }
        )
    }
}

@Composable private fun EditProfileScreen(model: StudentModel, state: Session) {
    val profile = state.profile ?: return
    var name by rememberSaveable { mutableStateOf(profile.name) }
    var email by rememberSaveable { mutableStateOf(profile.email) }
    var grade by rememberSaveable { mutableStateOf(profile.grade) }
    Panel {
        OutlinedTextField(name, { name = it.take(60) }, label = { Text("Nama") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
            email, { email = it.take(100) }, label = { Text("Email") }, singleLine = true,
            modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
        )
    }
    GradePicker(model.catalog.grades, grade) { grade = it }
    Primary("Simpan profil", name.trim().length >= 2 && validEmail(email)) {
        model.editProfile(name, email, grade)
        model.back()
    }
}

@Composable private fun NoticesScreen(model: StudentModel, state: Session) {
    SectionTitle("Kotak masuk", "Tandai dibaca") { model.markNotices() }
    model.catalog.notifications.forEach { notice ->
        LinkRow(notice.title, if (notice.id in state.readNotices) notice.body else "Baru · ${notice.body}", Icons.Default.Notifications) {
            model.readNotice(notice.id)
            model.open("notice/${notice.id}")
        }
    }
}

@Composable private fun NoticeScreen(model: StudentModel, state: Session, id: String) {
    val notice = model.catalog.notifications.firstOrNull { it.id == id } ?: return
    Panel {
        if (id in state.readNotices) Pill("Dibaca")
        Heading(notice.title, notice.body)
    }
}
