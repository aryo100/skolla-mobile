package id.skolla.demo

import org.junit.Assert.*
import org.junit.Test

class StudyRulesTest {
    private val questions = listOf(
        Question("q", "topic", "Pertanyaan?", listOf("A", "B", "C", "D"), 1, "Jawaban B.")
    )
    private val topic = Topic("topic", "math", "12", "Pola", "", "## Pola", 8, true, listOf("q"))
    private val exam = Exam(
        "exam", "Ujian", "", "instant", false,
        listOf(Subtest("one", "Pertama", 1, listOf("q")), Subtest("two", "Kedua", 1, listOf("q"))),
        2, "published", "", ""
    )
    private val catalog = Catalog(
        topics = listOf(topic),
        questions = questions,
        exams = listOf(exam),
        packages = listOf(Plan("p", "Paket", 99000, 1, "", emptyList())),
        vouchers = listOf(Voucher("SKOLLA20", 20, true), Voucher("MATI", 60, false))
    )
    private val rules = StudyRules(catalog)
    private val signedIn = Session(profile = Profile("Rani", "demo@example.test", "12"))

    @Test fun duplicateSeedQuestionsHaveIndependentAnswerSlots() {
        var state = rules.enterSection(rules.start(signedIn, exam.id, 10L), 0, 11L)
        state = rules.answer(state, 0, 1, 11L)
        state = rules.enterSection(state, 1, 11L)
        state = rules.answer(state, 1, 0, 11L)
        val result = rules.submit(state, 12L).results.single()
        assertEquals(1, result.correct)
        assertEquals(1, result.incorrect)
        assertEquals(0, result.unanswered)
        assertEquals(50, result.score)
    }

    @Test fun expiryFinishesWithUnansweredAndNoDuplicateRewards() {
        var state = rules.start(signedIn, exam.id, 100L)
        val deadline = state.attempt!!.deadline
        state = rules.enterSection(state, 0, deadline - 1)
        state = rules.answer(state, 0, 1, deadline - 1)
        assertSame(state, rules.expire(state, deadline - 1))
        val expired = rules.answer(state, 1, 1, deadline)
        assertNull(expired.attempt)
        assertEquals(1, expired.results.single().unanswered)
        assertEquals(1, expired.results.single().correct)
        assertEquals("Waktu habis", expired.results.single().reason)
        assertEquals(expired, rules.submit(expired, deadline + 1))
        assertTrue(expired.coins > signedIn.coins)
    }

    @Test fun unopenedAndExpiredSubtestsCannotBeAnswered() {
        val started = rules.start(signedIn, exam.id, 100L)
        assertSame(started, rules.answer(started, 1, 1, 101L))
        val opened = rules.enterSection(started, 0, 101L)
        val end = opened.attempt!!.subtestDeadlines.getValue(0)
        assertSame(opened, rules.move(opened, 1))
        assertSame(opened, rules.answer(opened, 0, 1, end))
        assertSame(opened, rules.enterSection(opened, 0, end))
    }

    @Test fun scheduledWindowIsEnforced() {
        val scheduled = exam.copy(kind = "scheduled", startsAt = "2026-01-01T00:00:00Z", endsAt = "2027-01-01T00:00:00Z")
        val check = StudyRules(catalog.copy(exams = listOf(scheduled)))
        assertNull(check.start(signedIn, scheduled.id, 0L).attempt)
        val end = java.time.Instant.parse(scheduled.endsAt).toEpochMilli()
        assertEquals(end, check.start(signedIn, scheduled.id, end - 1).attempt?.deadline)
    }

    @Test fun savedDeltasRestoreFlagsAnswersAndDeadline() {
        var state = rules.enterSection(rules.start(signedIn, exam.id, 100L), 0, 101L)
        state = rules.answer(state, 0, 1, 101L)
        state = rules.enterSection(state, 1, 101L)
        state = rules.flag(state, 1, 101L)
        state = rules.move(state, 1)
        val restored = SessionCodec.decode(SessionCodec.encode(state))
        assertEquals(state, restored)
        assertFalse(SessionCodec.encode(state).contains("Pertanyaan?"))
        assertNotNull(rules.expire(restored, restored.attempt!!.deadline).results.singleOrNull())
    }

    @Test fun checkoutAppliesValidVoucherAndUnlocksPremium() {
        assertFalse(rules.canOpen(signedIn, topic))
        assertEquals(79200, rules.quote("p", " skolla20 ")!!.total)
        assertNull(rules.quote("p", "MATI"))
        assertNull(rules.quote("p", "SALAH"))
        assertSame(signedIn, rules.checkout(signedIn, "p", "SALAH"))
        val paid = rules.checkout(signedIn, "p", "SKOLLA20")
        assertTrue(rules.canOpen(paid, topic))
        assertEquals(79200, paid.orders.single().total)
    }

    @Test fun checkoutCreditsEachPackageBonusOnce() {
        val bonusCatalog = SessionCodec.json.decodeFromString(
            Catalog.serializer(),
            """
            {
                "packages": [
                    {"id":"starter","title":"Starter","price":99000,"months":1,"description":"","benefits":[]},
                    {"id":"ambis","title":"Ambis","price":249000,"months":3,"description":"","benefits":[],"bonusCoins":250},
                    {"id":"champion","title":"Champion","price":699000,"months":12,"description":"","benefits":[],"bonusCoins":750}
                ]
            }
            """.trimIndent()
        )
        val packages = StudyRules(bonusCatalog.copy(vouchers = catalog.vouchers))
        val beginning = signedIn.copy(coins = 40)
        val starterOrder = packages.checkout(beginning, "starter", "")
        assertEquals(40, starterOrder.coins)
        val ambisOrder = packages.checkout(starterOrder, "ambis", "SKOLLA20")
        assertEquals(290, ambisOrder.coins)
        assertSame(ambisOrder, packages.checkout(ambisOrder, "ambis", ""))
        val championOrder = packages.checkout(ambisOrder, "champion", "")
        assertEquals(1040, championOrder.coins)
        assertSame(championOrder, packages.checkout(championOrder, "champion", ""))
    }

    @Test fun progressIsMonotonicAndCompletionIsRewardedOnce() {
        val paid = rules.checkout(signedIn, "p", "")
        val partial = rules.video(paid, topic.id, 40, 120, false)
        val replay = rules.video(partial, topic.id, 10, 120, false)
        assertEquals(33, replay.progress[topic.id]?.videoPercent)
        val completed = rules.video(replay, topic.id, 120, 120, true)
        assertTrue(completed.coins > partial.coins)
        assertEquals(completed, rules.video(completed, topic.id, 120, 120, true))
    }

    @Test fun instantTargetsRejectUnknownDuplicateAndExcessPrograms() {
        val programs = (1..4).map { University("campus-$it", "Kampus $it", "Prodi $it", 75) }
        val configured = StudyRules(catalog.copy(universities = programs))
        val ids = programs.map(University::id)
        val saved = configured.saveInstantTryoutPreferences(signedIn, TryoutTrack.IPS, ids.take(3))
        assertEquals(TryoutPreferences(TryoutTrack.IPS, ids.take(3)), saved.instantTryoutPreferences)
        assertSame(saved, configured.saveInstantTryoutPreferences(saved, TryoutTrack.IPA, ids))
        assertSame(saved, configured.saveInstantTryoutPreferences(saved, TryoutTrack.IPA, listOf("missing")))
        assertSame(saved, configured.saveInstantTryoutPreferences(saved, TryoutTrack.IPA, listOf(ids.first(), ids.first())))
    }

    @Test fun instantAttemptAndExpiredResultKeepTheirOriginalTargetsAfterEditAndRestore() {
        val campuses = listOf(University("a", "Kampus A", "Prodi A", 75), University("b", "Kampus B", "Prodi B", 80))
        val configured = StudyRules(catalog.copy(universities = campuses))
        val original = configured.saveInstantTryoutPreferences(signedIn, TryoutTrack.IPA, listOf("a"))
        val attempt = configured.start(original, exam.id, 100L)
        val edited = configured.saveInstantTryoutPreferences(attempt, TryoutTrack.IPS, listOf("b"))
        val restored = SessionCodec.decode(SessionCodec.encode(edited))
        assertEquals(edited, restored)
        val running = restored.attempt!!
        assertEquals(original.instantTryoutPreferences, running.tryoutPreferences)
        val expired = configured.expire(restored, running.deadline)
        assertEquals(original.instantTryoutPreferences, expired.results.single().tryoutPreferences)
        val retry = configured.start(expired, exam.id, running.deadline + 1)
        assertEquals(edited.instantTryoutPreferences, retry.attempt!!.tryoutPreferences)
        assertEquals(original.instantTryoutPreferences, SessionCodec.decode(SessionCodec.encode(retry)).results.single().tryoutPreferences)
    }

    @Test fun legacySessionRestoresWithoutApplyingTargetsToScheduledExamsOrPractice() {
        val old = SessionCodec.decode("""{"profile":{"name":"Rani","email":"demo@example.test","grade":"12"},"bookmarks":["topic"]}""")
        assertEquals(setOf("topic"), old.bookmarks)
        assertNull(old.instantTryoutPreferences)
        val scheduled = exam.copy(kind = "scheduled", startsAt = "2026-01-01T00:00:00Z", endsAt = "2027-01-01T00:00:00Z")
        val configured = StudyRules(catalog.copy(exams = listOf(scheduled)))
        val saved = configured.saveInstantTryoutPreferences(old, TryoutTrack.IPA, emptyList())
        val time = java.time.Instant.parse(scheduled.startsAt).toEpochMilli()
        assertNull(configured.start(saved, scheduled.id, time).attempt!!.tryoutPreferences)
        val premium = saved.copy(orders = listOf(Order("p", 99000, "")))
        assertNull(configured.start(premium, topic.id, time, "practice").attempt!!.tryoutPreferences)
    }

    @Test fun snbpRequiresFiveValidSemesterGradesAndRestoresTheirRoundedMean() {
        val campus = University("a", "Kampus A", "Prodi A", 85)
        val configured = StudyRules(catalog.copy(universities = listOf(campus)))
        assertSame(signedIn, configured.simulateSnbp(signedIn, campus.id, listOf(80.0, 85.0)))
        assertSame(signedIn, configured.simulateSnbp(signedIn, campus.id, listOf(84.5, 85.1, 86.0, 88.0, Double.NaN)))
        val grades = listOf(84.4, 85.1, 86.0, 87.0, 90.0)
        val updated = configured.simulateSnbp(signedIn, campus.id, grades)
        assertEquals(SnbpInput(campus.id, 86.5, 0, grades), SessionCodec.decode(SessionCodec.encode(updated)).snbp)
    }

    @Test fun labOnlyRecordsDistinctClosedCircuitMeasurements() {
        assertSame(signedIn, rules.measureLab(signedIn))
        val closed = signedIn.copy(closedCircuit = true)
        val measured = rules.measureLab(closed)
        assertEquals(setOf(CircuitMeasurement(9, 3)), measured.labMeasurements)
        assertSame(measured, rules.measureLab(measured))
        val second = rules.measureLab(measured.copy(resistance = 4))
        assertEquals(2, SessionCodec.decode(SessionCodec.encode(second)).labMeasurements.size)
    }

    @Test fun resetAndMalformedRestorationStartClean() {
        assertEquals(Session(), SessionCodec.decode("{broken"))
        assertEquals(Session(), SessionCodec.decode(null))
        assertEquals(Session(), rules.reset())
    }
}
