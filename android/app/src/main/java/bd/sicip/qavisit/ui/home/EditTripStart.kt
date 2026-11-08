// edit-start dialog: fixes a running tour's start date+time when the officer picked the wrong
// day at Start tour. If the picked date is after the earliest visit's start, offers that date.
package bd.sicip.qavisit.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import bd.sicip.qavisit.data.db.AppDb
import bd.sicip.qavisit.data.db.Trip
import bd.sicip.qavisit.data.db.Visit
import bd.sicip.qavisit.data.sync.SyncNow
import bd.sicip.qavisit.domain.suggestedStartDate
import bd.sicip.qavisit.ui.common.TimeField
import bd.sicip.qavisit.ui.common.showDatePicker
import kotlinx.coroutines.launch
import java.time.Instant

@Composable
fun EditTripStartDialog(trip: Trip, visits: List<Visit>, db: AppDb, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // startedAt is "yyyy-MM-ddTHH:mm:ss..." local wall time: split it back into the two pickers
    var startDate by remember { mutableStateOf(trip.startedAt.take(10)) }
    var startTime by remember { mutableStateOf(trip.startedAt.substring(11, 19)) }
    val visitStart = suggestedStartDate(visits.map { it.startDate }, startDate)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tour start") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // weight(1f)+widthIn floor: TimeField's clock icon needs ~134dp or it clips
                    OutlinedButton(onClick = { showDatePicker(context, startDate) { startDate = it } }, modifier = Modifier.weight(1f)) {
                        Text(startDate, maxLines = 1)
                    }
                    TimeField(value = startTime, onChange = { startTime = it }, modifier = Modifier.widthIn(min = 136.dp))
                }
                if (visitStart != startDate) {
                    Text("The visit started on $visitStart, before this date.")
                    TextButton(onClick = { startDate = visitStart }) { Text("Use $visitStart") }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                scope.launch {
                    val now = Instant.now().toString()
                    db.tripDao().upsert(trip.copy(startedAt = "${startDate}T${startTime}Z", updatedAt = now, dirty = true))
                    SyncNow.enqueue(context)
                    onSaved()
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
