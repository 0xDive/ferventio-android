package io.ferventio.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.ferventio.app.R
import io.ferventio.app.twitch.LogKind
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

internal data class ViewerDay(val date: LocalDate, val messages: Int, val events: Int)

internal fun HistoryEntry.day(zone: ZoneId): LocalDate = Instant.ofEpochMilli(row.time).atZone(zone).toLocalDate()

internal fun viewerActivity(entries: List<HistoryEntry>, zone: ZoneId): List<ViewerDay> =
    entries.groupBy { it.day(zone) }.map { (date, rows) ->
        val messages = rows.count { it.row.kind == LogKind.CHAT }
        ViewerDay(date, messages, rows.size - messages)
    }.sortedByDescending { it.date }

@Composable
internal fun ViewerActivity(
    entries: List<HistoryEntry>,
    zone: ZoneId,
    history: ViewerHistory,
    strings: AppResourceStrings,
    selected: LocalDate?,
    readingLocal: Boolean,
    failed: Boolean,
    back: () -> Unit,
    select: (LocalDate?) -> Unit,
) {
    val days = remember(entries, zone) { viewerActivity(entries, zone) }
    val total = days.sumOf { it.messages }
    val max = days.maxOfOrNull { it.messages + it.events } ?: 1
    val date = remember(strings) { DateTimeFormatter.ofPattern("d MMMM yyyy", strings.configuration.locales[0]) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, strings.string(R.string.activity_back)) }
        Column(Modifier.weight(1f)) {
            VerbatimText(strings.string(R.string.activity_title), style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold)
            VerbatimText(strings.string(R.string.activity_scope), style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    Surface(Modifier.fillMaxWidth().padding(top = 4.dp), shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow) {
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 320.dp).testTag("viewer-days"),
            contentPadding = PaddingValues(vertical = 4.dp)) {
            item {
                Row(Modifier.fillMaxWidth().semantics { this.selected = selected == null }.clickable { select(null) }.heightIn(min = 48.dp)
                    .padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        VerbatimText(strings.string(R.string.activity_all), fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.bodyMedium)
                        VerbatimText(strings.quantity(R.plurals.history_messages, total, total) + " · " +
                                strings.quantity(R.plurals.ferventio_local_history_retention_days, days.size, days.size),
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (selected == null) Icon(Icons.Default.Check, null, Modifier.size(18.dp))
                }
                if (readingLocal || history.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (failed || history.error != null) VerbatimText(
                    strings.string(if (failed) R.string.history_local_error else R.string.logs_unavailable),
                    Modifier.padding(horizontal = 12.dp), style = MaterialTheme.typography.bodySmall)
            }
            items(days, key = { it.date.toEpochDay() }) { day ->
                Row(Modifier.fillMaxWidth().semantics { this.selected = selected == day.date }.clickable { select(day.date) }.heightIn(min = 56.dp)
                    .padding(horizontal = 12.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(1f)) {
                        VerbatimText(date.format(day.date), fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.bodyMedium)
                        VerbatimText(strings.quantity(R.plurals.history_messages, day.messages, day.messages) + " · " +
                                strings.quantity(R.plurals.history_events, day.events, day.events),
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Box(Modifier.width(64.dp).height(5.dp).background(MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.shapes.small)) {
                        Box(Modifier.fillMaxHeight().fillMaxWidth((day.messages + day.events).toFloat() / max)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.shapes.small))
                    }
                    Icon(if (selected == day.date) Icons.Default.Check else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        null, Modifier.size(18.dp))
                }
            }
            if (history.canLoadOlder || history.error == HistoryError.UNAVAILABLE) item {
                TextButton(onClick = history::older, modifier = Modifier.fillMaxWidth()) {
                    VerbatimText(strings.string(if (history.canLoadOlder) R.string.logs_older else R.string.chat_preview_retry))
                }
            }
        }
    }
}
