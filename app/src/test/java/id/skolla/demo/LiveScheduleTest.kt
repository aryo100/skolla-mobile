package id.skolla.demo

import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class LiveScheduleTest {
    @Test fun weekStartsOnMondayAndCrossesTheYear() {
        val days = liveWeek(LocalDate.parse("2027-01-01"))
        assertEquals(7, days.size)
        assertEquals("2026-12-28", days.first().toString())
        assertEquals("2027-01-03", days.last().toString())
    }
    @Test fun liveStatusUsesWibAndItsEndIsExclusive() {
        val row = Classroom("demo", "Demo", "math", "2026-12-01", "16.00 WIB", 45, "published", "")
        assertEquals(LivePhase.UPCOMING, livePhase(row, Instant.parse("2026-12-01T08:59:59Z").toEpochMilli()))
        assertEquals(LivePhase.LIVE, livePhase(row, Instant.parse("2026-12-01T09:00:00Z").toEpochMilli()))
        assertEquals(LivePhase.FINISHED, livePhase(row, Instant.parse("2026-12-01T09:45:00Z").toEpochMilli()))
    }
    @Test fun dayFiltersAndOrdersPublishedSessionsWithoutChangingInput() {
        val rows=listOf(
            Classroom("late", "Later", "math", "2026-12-01", "16.00 WIB", 45, "published", ""),
            Classroom("early", "Earlier", "math", "2026-12-01", "09:00", 45, "published", ""),
            Classroom("draft", "Draft", "math", "2026-12-01", "08:00", 45, "draft", ""),
            Classroom("other", "Other", "math", "2026-12-02", "08:00", 45, "published", "")
        )
        assertEquals(listOf("early","late"), liveDay(rows, LocalDate.parse("2026-12-01")).map { it.id })
        assertTrue(liveDay(rows, LocalDate.parse("2026-12-03")).isEmpty())
        assertEquals("late",rows.first().id)
    }
}