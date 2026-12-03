// end-tour dialog: asks the tour's end date+time (prefilled now, editable, stored in the
// existing finished_at column), then has the officer pick the primary visit's category
// (manual, no more auto-derivation) and shows its points, then marks every attached visit done
// and the trip finished, and kicks a sync so the change reaches the server right away. Visit
// dates are independent of tour dates -- finishing a tour never touches a visit's endDate.
package bd.sicip.qavisit.ui.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Arrangement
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
import bd.sicip.qavisit.domain.CATEGORY_LABELS
import bd.sicip.qavisit.domain.POINTS
import bd.sicip.qavisit.domain.isSameDayCategory
import bd.sicip.qavisit.domain.points
import bd.sicip.qavisit.domain.primaryVisit
import bd.sicip.qavisit.ui.common.DaysStepper
import bd.sicip.qavisit.ui.common.PickerDropdown
import bd.sicip.qavisit.ui.common.TimeField
import bd.sicip.qavisit.ui.common.showDatePicker
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

private val CATEGORIES = POINTS.keys.toList()

@Composable
fun FinishTripDialog(trip: Trip, visits: List<Visit>, db: AppDb, onDismiss: () -> Unit, onFinished: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val primary = remember(visits) { primaryVisit(visits, { it.isAdditional }, { it.category != "N/A" }) }
    var endDate by remember { mutableStateOf(LocalDate.now().toString()) }
    var endTime by remember { mutableStateOf(String.format("%02d:%02d:00", LocalTime.now().hour, LocalTime.now().minute)) }
    val finishedAt = "${endDate}T${endTime}Z"
    val datesOk = finishedAt >= trip.startedAt // ISO strings, lexicographic compare == chronological
    var category by remember { mutableStateOf<String?>(null) }
    var days by remember { mutableStateOf(1) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("End tour") },
        text = {
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // weight(1f)+widthIn floor: TimeField's clock icon needs ~134dp or it clips
                    OutlinedButton(onClick = { showDatePicker(context, endDate) { endDate = it } }, modifier = Modifier.weight(1f)) {
                        Text(endDate, maxLines = 1)
                    }
                    TimeField(value = endTime, onChange = { endTime = it }, modifier = Modifier.widthIn(min = 136.dp))
                }
                if (!datesOk) {
                    Text("End can't be before the tour start.", color = MaterialTheme.colorScheme.error)
                }
                if (primary == null) {
                    Text("No visit attached. The tour ends without one.")
                } else {
                    Text("Primary visit: ${primary.institute}")
                    PickerDropdown(
                        label = "Category",
                        options = CATEGORIES,
                        selected = category ?: "",
                        onSelect = { category = it },
                        displayLabel = { CATEGORY_LABELS[it] ?: "Pick category" },
                    )
                    category?.let { picked ->
                        if (isSameDayCategory(picked)) DaysStepper(days, onChange = { days = it })
                        Text("Points: ${points(picked, days)}")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    scope.launch {
                        finishTrip(db, trip, visits, primary, category ?: "N/A", days, true, finishedAt)
                        SyncNow.enqueue(context)
                        onFinished()
                    }
                },
                enabled = datesOk && (primary == null || category != null),
            ) { Text("End tour") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

suspend fun finishTrip(
    db: AppDb,
    trip: Trip,
    visits: List<Visit>,
    primary: Visit?,
    primaryCategory: String,
    primaryDays: Int,
    primaryCategoryOverride: Boolean,
    finishedAt: String,
) {
    val now = Instant.now().toString()
    visits.forEach { v ->
        val isPrimary = v.id == primary?.id
        db.visitDao().upsert(
            v.copy(
                category = if (isPrimary) primaryCategory else v.category,
                days = if (isPrimary) primaryDays else v.days,
                categoryOverride = if (isPrimary) primaryCategoryOverride else v.categoryOverride,
                status = "done",
                updatedAt = now,
                dirty = true,
            ),
        )
    }
    db.tripDao().upsert(trip.copy(status = "finished", finishedAt = finishedAt, updatedAt = now, dirty = true))
}
