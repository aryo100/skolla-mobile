package id.skolla.demo

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    private val appModel by viewModels<StudentModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { SkollaTheme { StudentApp(appModel) } }
    }
}

data class Mission(val id: String, val title: String, val description: String, val reached: Boolean, val coins: Int)

class StudentModel(application: Application, private val savedState: SavedStateHandle) : AndroidViewModel(application) {
    val catalog = application.assets.open("seed.json").bufferedReader().use {
        SessionCodec.json.decodeFromString(Catalog.serializer(), it.readText())
    }
    val rules = StudyRules(catalog)
    private val _state = MutableStateFlow(SessionCodec.decode(savedState["session"]))
    val state = _state.asStateFlow()
    private val _now = MutableStateFlow(System.currentTimeMillis())
    val now = _now.asStateFlow()

    init {
        tick()
        viewModelScope.launch {
            while (true) {
                delay(500)
                tick()
            }
        }
    }

    private fun tick() {
        val time = System.currentTimeMillis()
        if (_state.value.attempt != null || time / 60_000 != _now.value / 60_000) _now.value = time
        update { current -> withCompletionRoute(current, rules.expire(current, time)) }
    }

    private fun update(transform: (Session) -> Session) {
        val old = _state.value
        val next = transform(old)
        if (old == next) return
        savedState["session"] = SessionCodec.encode(next)
        _state.value = next
    }

    fun login(name: String, email: String) = update {
        Session(profile = Profile(name.trim(), email.trim()))
    }

    fun selectGrade(grade: String) = update {
        it.copy(profile = it.profile?.copy(grade = grade), route = it.route.ifEmpty { listOf("home") })
    }

    fun editProfile(name: String, email: String, grade: String) = update {
        it.copy(profile = Profile(name.trim(), email.trim(), grade))
    }

    fun tab(route: String) = update { it.copy(route = listOf(route)) }

    fun open(route: String) = update {
        if (it.route.lastOrNull() == route) it else it.copy(route = (it.route.ifEmpty { listOf("home") } + route).takeLast(12))
    }

    fun back() = update {
        if (it.route.size > 1) it.copy(route = it.route.dropLast(1)) else it.copy(route = listOf("home"))
    }

    fun reset() = update { rules.reset() }

    fun readNotice(id: String) = update { it.copy(readNotices = it.readNotices + id) }

    fun markNotices() = update { it.copy(readNotices = catalog.notifications.map(Notice::id).toSet()) }

    fun bookmark(id: String) = update {
        it.copy(bookmarks = if (id in it.bookmarks) it.bookmarks - id else it.bookmarks + id)
    }

    fun module(id: String) = update { rules.module(it, id) }

    fun video(id: String, position: Long, duration: Long, ended: Boolean) =
        update { rules.video(it, id, position, duration, ended) }

    fun start(id: String, kind: String) = update { previous ->
        val current = rules.start(previous, id, System.currentTimeMillis(), kind)
        val attempt = current.attempt ?: return@update current
        _now.value = System.currentTimeMillis()
        val next = if (attempt.kind == "exam") current else rules.enterSection(current, 0, _now.value)
        val destination = if (attempt.kind == "exam") "subtests" else "test"
        next.copy(route = (next.route + destination).takeLast(12))
    }

    fun resume() = update {
        val ready = withCompletionRoute(it, rules.expire(it, System.currentTimeMillis()))
        val attempt = ready.attempt ?: return@update ready
        ready.copy(route = (ready.route + if (attempt.kind == "exam") "subtests" else "test").takeLast(12))
    }

    fun enterSection(index: Int) = update { previous ->
        val current = withCompletionRoute(previous, rules.enterSection(previous, index, System.currentTimeMillis()))
        val attempt = current.attempt ?: return@update current
        val deadline = attempt.subtestDeadlines[index] ?: return@update current
        if (System.currentTimeMillis() >= deadline || current.route.lastOrNull() == "test") current
        else current.copy(route = (current.route + "test").takeLast(12))
    }

    fun move(index: Int) = update { rules.move(it, index) }
    fun answer(index: Int, option: Int) = update { withCompletionRoute(it, rules.answer(it, index, option, System.currentTimeMillis())) }
    fun flag(index: Int) = update { withCompletionRoute(it, rules.flag(it, index, System.currentTimeMillis())) }
    fun submit() = update { withCompletionRoute(it, rules.submit(it, System.currentTimeMillis()), true) }

    private fun withCompletionRoute(previous: Session, next: Session, showResult: Boolean = false): Session {
        if (previous.attempt == null || next.attempt != null || next.results == previous.results) return next
        if (!showResult && next.route.lastOrNull() !in setOf("subtests", "test")) return next
        val back = next.route.filterNot { it == "test" || it == "subtests" }.ifEmpty { listOf("exams") }
        return next.copy(route = back + "result/${next.results.first().id}")
    }

    fun saveInstantTryoutPreferences(track: TryoutTrack, programIds: List<String>) =
        update { rules.saveInstantTryoutPreferences(it, track, programIds) }

    fun signup(id: String) = update { it.copy(examSignups = it.examSignups + id) }

    fun enroll(id: String) = update { it.copy(enrolled = it.enrolled + id) }

    fun send(id: String, message: String) = update { current ->
        val content = message.trim().take(240).takeIf(String::isNotEmpty) ?: return@update current
        val turns = current.chats[id].orEmpty()
        val reply = if (id.startsWith("consult-")) {
            when {
                "jadwal" in content.lowercase() -> "Jadwal konsultasi ada di kartu pemesanan. Siapkan satu topik yang ingin kamu bahas."
                turns.isEmpty() -> "Terima kasih sudah berbagi. Apa satu hambatan yang ingin kamu selesaikan minggu ini?"
                else -> "Coba tulis target kecil yang bisa selesai dalam 20 menit, lalu catat bagian yang masih membingungkan."
            }
        } else {
            when {
                "video" in content.lowercase() -> "Gunakan kontrol video untuk menjeda atau mengulang contoh pada rekaman."
                turns.isEmpty() -> "Halo! Coba sebutkan langkah yang membuatmu bingung supaya bisa kita bahas."
                else -> "Ulangi contoh di rekaman, lalu cek jawabanmu dengan cara yang berbeda."
            }
        }
        current.copy(chats = current.chats + (id to (turns + ChatEntry(content, reply)).takeLast(12)))
    }

    fun book(topic: String, slot: String) = update { current ->
        if (current.bookings.any { it.time == slot }) current
        else current.copy(bookings = (current.bookings + Booking("consult-${System.currentTimeMillis()}", topic, slot)).takeLast(8))
    }

    fun cancelBooking(id: String) = update {
        it.copy(bookings = it.bookings.filterNot { booking -> booking.id == id }, chats = it.chats - id)
    }

    fun checkout(id: String, code: String) = update { current ->
        val next = rules.checkout(current, id, code)
        if (current == next) current else next.copy(route = next.route + "receipt/$id")
    }

    fun referral(code: String) = update { current ->
        if (current.referral.isNotEmpty() || !code.trim().equals("TEMAN25", ignoreCase = true)) current
        else current.copy(referral = "TEMAN25", coins = current.coins + 25)
    }

    fun survey(index: Int, selection: Int) = update { it.copy(survey = it.survey + (index to selection)) }
    fun resetSurvey() = update { it.copy(survey = emptyMap()) }

    fun snbp(program: String, average: Double, achievements: Int) = update {
        it.copy(snbp = SnbpInput(program, average, achievements))
    }

    fun simulateSnbp(program: String, grades: List<Double>) = update { rules.simulateSnbp(it, program, grades) }

    fun measureLab() = update(rules::measureLab)

    fun missions(state: Session) = listOf(
        Mission("read", "Baca modul pertama", "Selesaikan satu modul belajar.", state.progress.values.any { it.moduleRead }, 20),
        Mission("video", "Tonton video pertama", "Tonton satu video hingga selesai.", state.progress.values.any { it.videoComplete }, 20),
        Mission("test", "Uji pemahaman", "Kumpulkan satu latihan, kuis, atau tryout.", state.results.isNotEmpty(), 30),
        Mission("classroom", "Belajar bersama", "Daftar ke salah satu kelas live.", state.enrolled.isNotEmpty(), 20),
        Mission("memory", "Pencocok andal", "Selesaikan permainan kartu memori.", state.memory.complete || "memory-game" in state.claimed, 15),
        Mission("lab", "Penjelajah lab", "Ukur arus pada dua pengaturan rangkaian berbeda.", state.labMeasurements.size >= 2, 20)
    )

    fun claim(id: String) = update { current ->
        val mission = missions(current).firstOrNull { it.id == id && it.reached } ?: return@update current
        if (id in current.claimed) current else current.copy(claimed = current.claimed + id, coins = current.coins + mission.coins)
    }

    fun newMemory() = update {
        val deck = (0..5).flatMap { card -> listOf(card, card) }.shuffled(Random(System.nanoTime()))
        val best = it.memoryBest ?: it.memory.takeIf(MemoryRound::complete)?.moves
        it.copy(memory = MemoryRound(deck = deck), memoryBest = best)
    }

    fun reveal(index: Int) = update { current ->
        val round = current.memory
        if (index !in round.deck.indices || index in round.matched || index in round.selected || round.selected.size == 2) return@update current
        val pair = round.selected + index
        val match = pair.size == 2 && round.deck[pair.first()] == round.deck[pair.last()]
        val modified = round.copy(
            selected = if (match) emptyList() else pair,
            matched = if (match) round.matched + pair else round.matched,
            moves = round.moves + if (pair.size == 2) 1 else 0
        )
        val reward = modified.complete && "memory-game" !in current.claimed
        current.copy(
            memory = modified,
            memoryBest = if (modified.complete) minOf(current.memoryBest ?: modified.moves, modified.moves) else current.memoryBest,
            coins = current.coins + if (reward) 10 else 0,
            claimed = if (reward) current.claimed + "memory-game" else current.claimed
        )
    }

    fun coverMismatch() = update {
        if (it.memory.selected.size == 2) it.copy(memory = it.memory.copy(selected = emptyList())) else it
    }

    fun circuit(voltage: Int, resistance: Int, closed: Boolean) = update {
        it.copy(voltage = voltage.coerceIn(1, 18), resistance = resistance.coerceIn(1, 12), closedCircuit = closed)
    }
}
