// schedule/edit a visit. same screen both ways: visitId != null -> prefill + update in place.
// mirrors every field on the original paper/Google Form. Category is picked manually at End
// tour only -- the dropdown here only shows (and is editable) once a visit is done, so its
// category can be corrected after the fact; scheduled/new visits just stay "N/A".
package bd.sicip.qavisit.ui.visits

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import bd.sicip.qavisit.data.db.AppDb
import bd.sicip.qavisit.data.db.EmptiedTour
import bd.sicip.qavisit.data.db.OfficerDao
import bd.sicip.qavisit.data.db.Visit
import bd.sicip.qavisit.data.db.VisitDao
import bd.sicip.qavisit.data.db.deleteTour
import bd.sicip.qavisit.data.db.tourEmptiedBy
import bd.sicip.qavisit.data.seed.ASSOCIATIONS
import bd.sicip.qavisit.data.seed.DISTRICTS
import bd.sicip.qavisit.data.seed.PURPOSES
import bd.sicip.qavisit.domain.CATEGORY_LABELS
import bd.sicip.qavisit.domain.POINTS
import bd.sicip.qavisit.domain.isSameDayCategory
import bd.sicip.qavisit.ui.common.DaysStepper
import bd.sicip.qavisit.ui.common.PickerDropdown
import bd.sicip.qavisit.ui.common.showDatePicker
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.UUID

private val CATEGORY_OPTIONS = POINTS.keys.toList()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisitForm(
    officerId: String,
    db: AppDb,
    visitDao: VisitDao,
    officerDao: OfficerDao,
    visitId: String? = null,
    tripId: String? = null,
    forceAdditional: Boolean = false,
    // prefill for a brand-new visit only (Home's "+ Visit" clones date+district from another
    // scheduled card); ignored once visitId != null -- the byId LaunchedEffect below wins.
    initialDistrict: String? = null,
    initialStartDate: String? = null,
    onDone: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var existing by remember { mutableStateOf<Visit?>(null) }
    var loaded by remember { mutableStateOf(visitId == null) }
    var officerName by remember { mutableStateOf<String?>(null) }

    var institute by remember { mutableStateOf("") }
    var association by remember { mutableStateOf(ASSOCIATIONS.first()) }
    var district by remember { mutableStateOf(initialDistrict ?: DISTRICTS.first()) }
    var dhakaMetro by remember { mutableStateOf(false) }
    var purpose by remember { mutableStateOf(PURPOSES.first()) }
    // "surprise" | "qa" | null; only meaningful when purpose == "Monitoring Visit" (QA report
    // spec §1) -- cleared below whenever the purpose changes away from Monitoring Visit so a
    // stale pick from a previous purpose can never silently persist.
    var visitType by remember { mutableStateOf<String?>(null) }
    var refNo by remember { mutableStateOf("") }
    var refDate by remember { mutableStateOf<String?>(null) }
    var startDate by remember { mutableStateOf(initialStartDate ?: Instant.now().toString().take(10)) }
    var endDate by remember { mutableStateOf(initialStartDate ?: Instant.now().toString().take(10)) }
    var category by remember { mutableStateOf("N/A") }
    var days by remember { mutableStateOf(1) }
    var remarks by remember { mutableStateOf("") }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    // tour this delete would leave empty (dialog wording only -- recomputed on confirm)
    var emptiedTour by remember { mutableStateOf<EmptiedTour?>(null) }
    LaunchedEffect(showDeleteConfirm) {
        if (showDeleteConfirm) emptiedTour = existing?.let { tourEmptiedBy(db, it) }
    }
    var refOptions by remember { mutableStateOf(emptyList<String>()) }
    var instituteOptions by remember { mutableStateOf(emptyList<String>()) }

    LaunchedEffect(Unit) { refOptions = visitDao.distinctRefs() }
    LaunchedEffect(Unit) { instituteOptions = visitDao.distinctInstitutes() }

    LaunchedEffect(visitId) {
        if (visitId != null) {
            val row = visitDao.byId(visitId)
            existing = row
            officerName = row?.let { officerDao.byId(it.officerId)?.name }
            row?.let {
                institute = it.institute
                association = it.association
                district = it.district
                dhakaMetro = it.dhakaMetro ?: false
                purpose = it.purpose
                visitType = it.visitType
                refNo = it.refNo ?: ""
                refDate = it.refDate
                startDate = it.startDate
                endDate = it.endDate
                category = it.category
                days = it.days
                remarks = it.remarks ?: ""
            }
        }
        loaded = true
    }

    if (!loaded) return

    // someone else's visit, opened from the Team tab -- read-only, no edit surface.
    val readOnly = existing != null && existing?.officerId != officerId
    if (readOnly) {
        Column(modifier = Modifier.fillMaxSize()) {
            Text("Visit", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(16.dp))
            VisitDetail(existing!!, officerName)
        }
        return
    }

    val datesOk = startDate <= endDate
    // required for a brand-new Monitoring Visit only (spec §1) -- editing an existing visit that
    // predates this column can still be saved with visit_type left null.
    val visitTypeOk = purpose != "Monitoring Visit" || visitType != null || existing != null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = if (visitId == null) "Schedule visit" else "Edit visit",
            style = MaterialTheme.typography.titleLarge,
        )

        PickerDropdown(
            "Purpose",
            PURPOSES,
            purpose,
            { picked -> purpose = picked; if (picked != "Monitoring Visit") visitType = null },
        )

        // QA report spec §1: a 2-way choice, only for Monitoring Visit, required to save a NEW
        // visit (an existing legacy row can still be edited/saved with it left blank -- retroactively
        // forcing a pick on every old Monitoring Visit row isn't this form's job).
        if (purpose == "Monitoring Visit") {
            Column {
                Text("Monitoring type", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = visitType == "surprise",
                        onClick = { visitType = "surprise" },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    ) { Text("Surprise visit") }
                    SegmentedButton(
                        selected = visitType == "qa",
                        onClick = { visitType = "qa" },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    ) { Text("QA visit") }
                }
            }
        }

        PickerDropdown("Association", ASSOCIATIONS, association, { association = it }, searchable = true)
        PickerDropdown("District", DISTRICTS, district, { district = it }, searchable = true)

        if (district == "Dhaka") {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = !dhakaMetro,
                    onClick = { dhakaMetro = false },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                ) { Text("Outside metro") }
                SegmentedButton(
                    selected = dhakaMetro,
                    onClick = { dhakaMetro = true },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                ) { Text("Inside metro") }
            }
        }

        // institute: TMS list (Monitoring Visit + TMS login) or every institute ever visited (any
        // officer, synced). free typing still commits (onTextChange) either way.
        val tmsChoices = rememberTmsInstituteChoices(purpose, association, district)
        PickerDropdown(
            label = "Institute",
            options = tmsChoices.tmsNames ?: instituteOptions,
            selected = institute,
            onSelect = { institute = it },
            onTextChange = { institute = it },
            searchable = true,
        )
        val instituteNote = if (tmsChoices.tmsNames != null) "From TMS" else tmsChoices.note
        if (instituteNote != null) {
            Text(
                instituteNote,
                style = MaterialTheme.typography.bodySmall,
                color = if (tmsChoices.noteIsError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // ref no: type-to-filter over every ref_no ever used (distinctRefs), free typing still
        // commits (onTextChange), tapping a suggestion also pulls in its last ref_date.
        PickerDropdown(
            label = "Reference no (optional)",
            options = refOptions,
            selected = refNo,
            onSelect = { picked ->
                refNo = picked
                scope.launch { visitDao.refDateFor(picked)?.let { refDate = it } }
            },
            onTextChange = { refNo = it },
            searchable = true,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(
                onClick = { showDatePicker(context, refDate ?: startDate) { refDate = it } },
                modifier = Modifier.height(48.dp),
            ) { Text(if (refDate != null) "Reference date: $refDate" else "Reference date (optional)") }
            if (refDate != null) {
                TextButton(onClick = { refDate = null }) { Text("Clear") }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { showDatePicker(context, startDate) { startDate = it } },
                modifier = Modifier.height(48.dp),
            ) { Text("Start: $startDate") }
            OutlinedButton(
                onClick = { showDatePicker(context, endDate) { endDate = it } },
                modifier = Modifier.height(48.dp),
            ) { Text("End: $endDate") }
        }

        // category only exists once a visit is done -- End tour assigns it initially, this
        // dropdown lets it be corrected afterward. scheduled/new visits stay "N/A", no field shown.
        if (existing?.status == "done") {
            PickerDropdown(
                label = "Category",
                options = CATEGORY_OPTIONS,
                selected = category,
                onSelect = { category = it },
                displayLabel = { CATEGORY_LABELS[it] ?: it },
            )
            if (isSameDayCategory(category)) DaysStepper(days, onChange = { days = it })
        }

        OutlinedTextField(
            value = remarks,
            onValueChange = { remarks = it },
            label = { Text("Remarks (optional)") },
            modifier = Modifier.fillMaxWidth(),
        )

        if (!datesOk) {
            Text(
                "End date must not be before the start date",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }

        Button(
            onClick = {
                scope.launch {
                    saveVisit(
                        dao = visitDao,
                        existing = existing,
                        officerId = officerId,
                        tripId = tripId,
                        forceAdditional = forceAdditional,
                        institute = institute,
                        association = association,
                        district = district,
                        dhakaMetro = if (district == "Dhaka") dhakaMetro else null,
                        purpose = purpose,
                        visitType = if (purpose == "Monitoring Visit") visitType else null,
                        refNo = refNo.ifBlank { null },
                        refDate = refDate,
                        startDate = startDate,
                        endDate = endDate,
                        category = category,
                        days = days,
                        categoryOverride = existing?.categoryOverride ?: false,
                        remarks = remarks.ifBlank { null },
                    )
                    onDone()
                }
            },
            enabled = institute.isNotBlank() && datesOk && visitTypeOk,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.tertiary,
                contentColor = MaterialTheme.colorScheme.onTertiary,
            ),
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth().height(48.dp),
        ) { Text("Save") }

        // delete only makes sense on an existing row -- new/unsaved visits have nothing to soft-delete.
        if (existing != null) {
            OutlinedButton(
                onClick = { showDeleteConfirm = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) { Text("Delete visit") }
        }
    }

    if (showDeleteConfirm) {
        val target = existing ?: return
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete visit?") },
            text = {
                Text(
                    "This removes \"${target.institute}\" from your visit list. This can't be undone from the app." +
                        deleteTourNote(target.tripId != null, emptiedTour),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            val tour = tourEmptiedBy(db, target)
                            visitDao.softDelete(target.id, Instant.now().toString())
                            if (tour != null) deleteTour(db, tour.tripId)
                            onDone()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } },
        )
    }
}

// extra delete-dialog sentence for a visit on a tour: last visit takes the tour (and travels) with it.
private fun deleteTourNote(onTour: Boolean, emptiedTour: EmptiedTour?): String {
    if (!onTour) return ""
    if (emptiedTour == null) return " This visit is part of a tour. Deleting it removes it from that tour."
    val travels = when (emptiedTour.travelCount) {
        0 -> ""
        1 -> " and its 1 travel"
        else -> " and its ${emptiedTour.travelCount} travels"
    }
    return " It is the only visit of its tour, so the tour$travels will be deleted too."
}

// category/categoryOverride come straight from the caller (dropdown value, or unchanged for
// scheduled visits) -- this just persists them, same as every other field.
suspend fun saveVisit(
    dao: VisitDao,
    existing: Visit?,
    officerId: String,
    tripId: String?,
    forceAdditional: Boolean,
    institute: String,
    association: String,
    district: String,
    dhakaMetro: Boolean?,
    purpose: String,
    visitType: String?,
    refNo: String?,
    refDate: String?,
    startDate: String,
    endDate: String,
    category: String,
    days: Int,
    categoryOverride: Boolean,
    remarks: String?,
) {
    val now = Instant.now().toString()
    val isAdditional = forceAdditional || (existing?.isAdditional ?: false)
    dao.upsert(
        Visit(
            id = existing?.id ?: UUID.randomUUID().toString(),
            officerId = officerId,
            tripId = tripId ?: existing?.tripId,
            institute = institute,
            association = association,
            district = district,
            dhakaMetro = dhakaMetro,
            purpose = purpose,
            visitType = visitType,
            refNo = refNo,
            refDate = refDate,
            startDate = startDate,
            endDate = endDate,
            category = category,
            days = days,
            categoryOverride = categoryOverride,
            isAdditional = isAdditional,
            status = existing?.status ?: "scheduled",
            remarks = remarks,
            source = existing?.source ?: "app",
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
            deleted = existing?.deleted ?: false,
            dirty = true,
        ),
    )
}
