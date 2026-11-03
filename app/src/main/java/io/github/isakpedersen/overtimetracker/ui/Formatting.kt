package io.github.isakpedersen.overtimetracker.ui

import io.github.isakpedersen.overtimetracker.data.Session
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

// The UI is only in Norwegian, so dates must not follow the device language.
private val norwegian: Locale = Locale.forLanguageTag("nb-NO")
private val dateFormat = DateTimeFormatter.ofPattern("EEEE d. MMMM", norwegian)
private val monthFormat = DateTimeFormatter.ofPattern("LLLL", norwegian)
private val timeFormat = DateTimeFormatter.ofPattern("HH:mm", norwegian)

/** `01:02:03` */
fun formatClock(totalSeconds: Long): String = String.format(
    Locale.ROOT,
    "%02d:%02d:%02d",
    totalSeconds / 3600,
    totalSeconds / 60 % 60,
    totalSeconds % 60,
)

/** `1 t 05 min` */
fun formatDuration(totalMinutes: Long): String =
    String.format(Locale.ROOT, "%d t %02d min", totalMinutes / 60, totalMinutes % 60)

/** `16:00 – 17:30`, or `23:30 – 01:00 +1` when it ends on a later day. */
fun formatSessionRange(session: Session, zone: ZoneId): String {
    val start = session.start.atZone(zone)
    val end = session.end.atZone(zone)
    val laterDays = ChronoUnit.DAYS.between(start.toLocalDate(), end.toLocalDate())
    val suffix = if (laterDays > 0) " +$laterDays" else ""
    return "${formatTime(start.toLocalTime())} – ${formatTime(end.toLocalTime())}$suffix"
}

/** `01` */
fun formatDayNumber(day: Int): String = String.format(Locale.ROOT, "%02d", day)

/** `Mandag 2. november` */
fun formatDate(date: LocalDate): String = dateFormat.format(date).capitalized()

/** `November` */
fun formatMonthName(month: YearMonth): String = monthFormat.format(month).capitalized()

/** `21:24` */
fun formatTime(time: LocalTime): String = timeFormat.format(time)

private fun String.capitalized(): String = replaceFirstChar { it.titlecase(norwegian) }
