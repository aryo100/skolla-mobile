package id.skolla.demo

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

enum class LivePhase { UPCOMING, LIVE, FINISHED }
fun liveWeek(selected: LocalDate): List<LocalDate> {
    val monday = selected.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    return (0L..6L).map(monday::plusDays)
}
fun liveDay(rows: List<Classroom>, day: LocalDate): List<Classroom> = rows
    .filter { it.status == "published" && it.date == day.toString() }
    .sortedBy { it.time.substringBefore(' ').replace('.', ':') }

fun livePhase(row: Classroom, now: Long): LivePhase {
    val start = runCatching {
        LocalDate.parse(row.date).atTime(LocalTime.parse(row.time.substringBefore(' ').replace('.', ':')))
            .atZone(ZoneId.of("Asia/Jakarta")).toInstant().toEpochMilli()
    }.getOrNull() ?: return LivePhase.UPCOMING
    return when {
        now < start -> LivePhase.UPCOMING
        now < start + row.durationMinutes * 60_000L -> LivePhase.LIVE
        else -> LivePhase.FINISHED
    }
}