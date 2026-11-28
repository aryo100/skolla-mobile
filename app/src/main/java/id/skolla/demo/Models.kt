package id.skolla.demo

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable data class Grade(val id: String, val label: String, val group: String)
@Serializable data class Subject(val id: String, val title: String, val color: String, val description: String)
@Serializable data class Topic(
    val id: String, val subjectId: String, val gradeId: String, val title: String,
    val description: String, val module: String, val durationMinutes: Int, val premium: Boolean,
    val questionIds: List<String>, val status: String = "published"
)
@Serializable data class Question(
    val id: String, val topicId: String, val prompt: String, val options: List<String>,
    val answer: Int, val explanation: String
)
@Serializable data class Subtest(val id: String, val title: String, val durationMinutes: Int, val questionIds: List<String>)
@Serializable data class Exam(
    val id: String, val title: String, val description: String, val kind: String, val premium: Boolean,
    val subtests: List<Subtest>, val durationMinutes: Int, val status: String, val startsAt: String = "",
    val endsAt: String = ""
)
@Serializable data class Plan(
    val id: String, val title: String, val price: Int, val months: Int,
    val description: String, val benefits: List<String>, val bonusCoins: Int = 0
)
@Serializable data class Voucher(val code: String, val percent: Int, val active: Boolean)
@Serializable data class Classroom(
    val id: String, val title: String, val subjectId: String, val date: String, val time: String,
    val durationMinutes: Int, val status: String, val description: String
)
@Serializable data class Notice(val id: String, val title: String, val body: String)
@Serializable data class University(val id: String, val name: String, val program: String, val threshold: Int)
@Serializable data class Peer(val id: String, val name: String, val score: Int)
@Serializable data class Catalog(
    val grades: List<Grade> = emptyList(), val subjects: List<Subject> = emptyList(),
    val topics: List<Topic> = emptyList(), val questions: List<Question> = emptyList(),
    val exams: List<Exam> = emptyList(), val packages: List<Plan> = emptyList(),
    val vouchers: List<Voucher> = emptyList(), val sessions: List<Classroom> = emptyList(),
    val notifications: List<Notice> = emptyList(), val universities: List<University> = emptyList(),
    val students: List<Peer> = emptyList()
) {
    val questionsById = questions.associateBy(Question::id)
}

@Serializable data class Profile(val name: String, val email: String, val grade: String = "")
@Serializable data class Progress(
    val moduleRead: Boolean = false, val videoPercent: Int = 0, val videoPositionMs: Long = 0L,
    val videoComplete: Boolean = false
) {
    val complete: Boolean get() = moduleRead && videoComplete
}
@Serializable enum class TryoutTrack { IPA, IPS }

const val maxTryoutPrograms = 3

@Serializable data class TryoutPreferences(
    val track: TryoutTrack, val programIds: List<String>
)

@Serializable data class Attempt(
    val id: String, val activityId: String, val kind: String, val deadline: Long,
    val answers: Map<Int, Int> = emptyMap(), val flags: Set<Int> = emptySet(),
    val index: Int = 0, val subtestDeadlines: Map<Int, Long> = emptyMap(),
    val tryoutPreferences: TryoutPreferences? = null
)
@Serializable data class Result(
    val id: String, val activityId: String, val kind: String, val endedAt: Long,
    val answers: Map<Int, Int>, val correct: Int, val incorrect: Int, val unanswered: Int,
    val score: Int, val reason: String,
    val tryoutPreferences: TryoutPreferences? = null
)
@Serializable data class Order(val planId: String, val total: Int, val voucher: String)
data class Quote(val base: Int, val discount: Int, val total: Int)
@Serializable data class Booking(val id: String, val topic: String, val time: String)
@Serializable data class ChatEntry(val sent: String, val reply: String)
@Serializable data class SnbpInput(
    val program: String, val average: Double, val achievements: Int, val semesterGrades: List<Double> = emptyList()
)
@Serializable data class CircuitMeasurement(val voltage: Int, val resistance: Int)
@Serializable data class MemoryRound(
    val deck: List<Int> = emptyList(), val matched: Set<Int> = emptySet(),
    val selected: List<Int> = emptyList(), val moves: Int = 0
) {
    val complete: Boolean get() = deck.isNotEmpty() && matched.size == deck.size
}
@Serializable data class Session(
    val profile: Profile? = null, val route: List<String> = emptyList(),
    val progress: Map<String, Progress> = emptyMap(), val bookmarks: Set<String> = emptySet(),
    val readNotices: Set<String> = emptySet(), val enrolled: Set<String> = emptySet(),
    val examSignups: Set<String> = emptySet(),
    val attempt: Attempt? = null, val results: List<Result> = emptyList(),
    val orders: List<Order> = emptyList(), val coins: Int = 0, val claimed: Set<String> = emptySet(),
    val bookings: List<Booking> = emptyList(), val chats: Map<String, List<ChatEntry>> = emptyMap(),
    val referral: String = "", val survey: Map<Int, Int> = emptyMap(),
    val snbp: SnbpInput? = null, val memory: MemoryRound = MemoryRound(),
    val voltage: Int = 9, val resistance: Int = 3, val closedCircuit: Boolean = false,
    val instantTryoutPreferences: TryoutPreferences? = null,
    val memoryBest: Int? = null, val labMeasurements: Set<CircuitMeasurement> = emptySet()
) {
    val premium: Boolean get() = orders.isNotEmpty()
}

object SessionCodec {
    val json = Json { ignoreUnknownKeys = true }

    fun encode(session: Session): String = json.encodeToString(Session.serializer(), session)

    fun decode(saved: String?): Session {
        if (saved == null) return Session()
        return runCatching { json.decodeFromString(Session.serializer(), saved) }.getOrDefault(Session())
    }
}

data class TestSection(val title: String, val questionIds: List<String>, val durationMinutes: Int)
data class TestSheet(val title: String, val sections: List<TestSection>, val durationMinutes: Int) {
    val questionIds: List<String> = sections.flatMap(TestSection::questionIds)

    fun sectionAt(index: Int): Int {
        var end = 0
        for ((section, definition) in sections.withIndex()) {
            end += definition.questionIds.size
            if (index < end) return section
        }
        return sections.lastIndex.coerceAtLeast(0)
    }

    fun indices(section: Int): IntRange {
        val start = sections.take(section).sumOf { it.questionIds.size }
        return start until start + sections[section].questionIds.size
    }
}
