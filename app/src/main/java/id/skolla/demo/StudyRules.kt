package id.skolla.demo

import java.time.Instant
import kotlin.math.roundToInt

class StudyRules(private val catalog: Catalog) {
    fun reset() = Session()

    fun canOpen(state: Session, topic: Topic) = !topic.premium || state.premium

    fun canOpen(state: Session, exam: Exam) = !exam.premium || state.premium

    fun examAvailability(exam: Exam, now: Long): String? {
        if (exam.status != "published") return "Tryout belum tersedia."
        if (exam.kind != "scheduled") return null
        val opening = parseTime(exam.startsAt)
        val closing = parseTime(exam.endsAt)
        return when {
            opening == null || closing == null -> "Jadwal tryout belum tersedia."
            now < opening -> "Pendaftaran sudah dibuka. Pengerjaan dimulai sesuai jadwal."
            now >= closing -> "Periode pengerjaan sudah berakhir."
            else -> null
        }
    }

    fun sheet(id: String, kind: String): TestSheet? {
        if (kind == "exam") {
            val exam = catalog.exams.firstOrNull { it.id == id } ?: return null
            return TestSheet(
                exam.title,
                exam.subtests.map { TestSection(it.title, it.questionIds, it.durationMinutes) },
                exam.durationMinutes
            )
        }
        val topic = catalog.topics.firstOrNull { it.id == id } ?: return null
        val title = if (kind == "quiz") "Kuis · ${topic.title}" else "Latihan · ${topic.title}"
        return TestSheet(title, listOf(TestSection(title, topic.questionIds, 10)), 10)
    }

    fun simulateSnbp(state: Session, program: String, grades: List<Double>): Session {
        if (catalog.universities.none { it.id == program } || grades.size != 5 ||
            grades.any { !it.isFinite() || it !in 0.0..100.0 }
        ) return state
        val average = (grades.average() * 10).roundToInt() / 10.0
        return state.copy(snbp = SnbpInput(program, average, 0, grades.toList()))
    }

    fun measureLab(state: Session): Session {
        if (!state.closedCircuit) return state
        val reading = CircuitMeasurement(state.voltage, state.resistance)
        if (reading in state.labMeasurements) return state
        return state.copy(labMeasurements = state.labMeasurements + reading)
    }

    fun saveInstantTryoutPreferences(state: Session, track: TryoutTrack, programIds: List<String>): Session {
        if (state.profile == null || programIds.size > maxTryoutPrograms ||
            programIds.distinct().size != programIds.size ||
            programIds.any { id -> catalog.universities.none { it.id == id } }
        ) return state
        return state.copy(instantTryoutPreferences = TryoutPreferences(track, programIds.toList()))
    }

    fun start(state: Session, id: String, now: Long, kind: String = "exam"): Session {
        val ready = expire(state, now)
        if (ready.profile == null || ready.attempt != null) return ready
        val exam = catalog.exams.firstOrNull { it.id == id }
        if (kind == "exam") {
            if (exam == null || !canOpen(ready, exam) || examAvailability(exam, now) != null) return ready
        } else {
            val topic = catalog.topics.firstOrNull { it.id == id } ?: return ready
            if (!canOpen(ready, topic)) return ready
        }
        val test = sheet(id, kind) ?: return ready
        if (test.questionIds.isEmpty()) return ready
        val maximum = now + test.durationMinutes * 60_000L
        val periodEnd = if (exam?.kind == "scheduled") parseTime(exam.endsAt) else null
        val deadline = minOf(maximum, periodEnd ?: maximum)
        val preferences = ready.instantTryoutPreferences
            ?.takeIf { kind == "exam" && exam?.kind == "instant" }
            ?.let { it.copy(programIds = it.programIds.toList()) }
        return ready.copy(attempt = Attempt(
            "$id-$now-${ready.results.size}", id, kind, deadline, tryoutPreferences = preferences
        ))
    }

    fun enterSection(state: Session, section: Int, now: Long): Session {
        val ready = expire(state, now)
        val attempt = ready.attempt ?: return ready
        val definition = sheet(attempt.activityId, attempt.kind) ?: return ready
        val subtest = definition.sections.getOrNull(section) ?: return ready
        val deadline = attempt.subtestDeadlines[section]
            ?: minOf(attempt.deadline, now + subtest.durationMinutes * 60_000L)
        if (now >= deadline) return ready
        val indices = definition.indices(section)
        val index = if (attempt.index in indices) attempt.index else indices.first
        return ready.copy(attempt = attempt.copy(index = index, subtestDeadlines = attempt.subtestDeadlines + (section to deadline)))
    }

    fun move(state: Session, index: Int): Session {
        val attempt = state.attempt ?: return state
        val definition = sheet(attempt.activityId, attempt.kind) ?: return state
        if (index !in definition.questionIds.indices || definition.sectionAt(index) != definition.sectionAt(attempt.index)) return state
        return state.copy(attempt = attempt.copy(index = index))
    }

    fun answer(state: Session, index: Int, selection: Int, now: Long): Session {
        val ready = expire(state, now)
        val attempt = ready.attempt ?: return ready
        val definition = sheet(attempt.activityId, attempt.kind) ?: return ready
        val question = catalog.questionsById[definition.questionIds.getOrNull(index)] ?: return ready
        val subtestEnd = attempt.subtestDeadlines[definition.sectionAt(index)] ?: return ready
        if (now >= subtestEnd || selection !in question.options.indices) return ready
        return ready.copy(attempt = attempt.copy(answers = attempt.answers + (index to selection)))
    }

    fun flag(state: Session, index: Int, now: Long): Session {
        val ready = expire(state, now)
        val attempt = ready.attempt ?: return ready
        val definition = sheet(attempt.activityId, attempt.kind) ?: return ready
        if (index !in definition.questionIds.indices) return ready
        val subtestEnd = attempt.subtestDeadlines[definition.sectionAt(index)] ?: return ready
        if (now >= subtestEnd) return ready
        val flags = if (index in attempt.flags) attempt.flags - index else attempt.flags + index
        return ready.copy(attempt = attempt.copy(flags = flags))
    }

    fun expire(state: Session, now: Long): Session {
        val attempt = state.attempt ?: return state
        return if (now >= attempt.deadline) finish(state, attempt, attempt.deadline, "Waktu habis") else state
    }

    fun submit(state: Session, now: Long): Session {
        val attempt = state.attempt ?: return state
        return if (now >= attempt.deadline) expire(state, now) else finish(state, attempt, now, "Dikumpulkan")
    }

    private fun finish(state: Session, attempt: Attempt, now: Long, reason: String): Session {
        val definition = sheet(attempt.activityId, attempt.kind) ?: return state.copy(attempt = null)
        if (state.results.any { it.id == attempt.id }) return state.copy(attempt = null)
        val correct = definition.questionIds.withIndex().count { (index, questionId) ->
            attempt.answers[index]?.let { it == catalog.questionsById[questionId]?.answer } == true
        }
        val answered = attempt.answers.keys.count { it in definition.questionIds.indices }
        val total = definition.questionIds.size
        val latest = Result(attempt.id, attempt.activityId, attempt.kind, now, attempt.answers,
            correct, answered - correct, total - answered, correct * 100 / total.coerceAtLeast(1), reason,
            tryoutPreferences = attempt.tryoutPreferences)
        return state.copy(attempt = null, results = (listOf(latest) + state.results).take(32), coins = state.coins + 10 + correct * 2)
    }

    fun quote(id: String, code: String): Quote? =
        catalog.packages.firstOrNull { it.id == id }?.let { quote(it, code) }

    private fun quote(plan: Plan, code: String): Quote? {
        val normalized = code.trim()
        val percent = if (normalized.isEmpty()) 0 else catalog.vouchers
            .firstOrNull { it.active && it.code.equals(normalized, ignoreCase = true) }?.percent ?: return null
        val discount = plan.price * percent.coerceIn(0, 100) / 100
        return Quote(plan.price, discount, plan.price - discount)
    }

    fun checkout(state: Session, id: String, code: String): Session {
        if (state.profile == null || state.orders.any { it.planId == id }) return state
        val plan = catalog.packages.firstOrNull { it.id == id } ?: return state
        val quote = quote(plan, code) ?: return state
        return state.copy(
            orders = listOf(Order(id, quote.total, code.trim().uppercase())) + state.orders,
            coins = state.coins + plan.bonusCoins
        )
    }

    fun module(state: Session, id: String): Session = updateProgress(state, id) { it.copy(moduleRead = true) }

    fun video(state: Session, id: String, position: Long, duration: Long, ended: Boolean): Session {
        if (duration <= 0) return state
        val percent = (position.coerceIn(0, duration) * 100 / duration).toInt()
        return updateProgress(state, id) {
            it.copy(
                videoPercent = maxOf(it.videoPercent, percent),
                videoPositionMs = if (ended) 0 else position.coerceIn(0L, duration),
                videoComplete = it.videoComplete || ended || percent >= 95
            )
        }
    }

    private fun updateProgress(state: Session, id: String, change: (Progress) -> Progress): Session {
        val topic = catalog.topics.firstOrNull { it.id == id } ?: return state
        if (!canOpen(state, topic)) return state
        val old = state.progress[id] ?: Progress()
        val new = change(old)
        if (new == old) return state
        val reward = (if (!old.moduleRead && new.moduleRead) 10 else 0) +
            (if (!old.videoComplete && new.videoComplete) 15 else 0)
        return state.copy(progress = state.progress + (id to new), coins = state.coins + reward)
    }

    private fun parseTime(value: String): Long? =
        runCatching { Instant.parse(value).toEpochMilli() }.getOrNull()
}
