package io.ferventio.shared.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.ferventio.shared.generated.resources.Res
import io.ferventio.shared.generated.resources.revisions_newer
import io.ferventio.shared.generated.resources.revisions_older
import org.jetbrains.compose.resources.stringResource

private const val PAGE_SIZE = 4

@Composable
fun <T> RevisionPages(entries: List<T>, row: @Composable (T) -> Unit) {
    if (entries.isEmpty()) return
    var page by remember(entries) { mutableIntStateOf(0) }
    val lastPage = entries.lastIndex / PAGE_SIZE
    if (lastPage > 0) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { page-- }, enabled = page > 0) {
                Icon(Icons.Default.ChevronLeft, stringResource(Res.string.revisions_newer))
            }
            Text("${page + 1} / ${lastPage + 1}")
            IconButton(onClick = { page++ }, enabled = page < lastPage) {
                Icon(Icons.Default.ChevronRight, stringResource(Res.string.revisions_older))
            }
        }
    }
    val start = page * PAGE_SIZE
    entries.subList(start, minOf(start + PAGE_SIZE, entries.size)).forEach { row(it) }
}
