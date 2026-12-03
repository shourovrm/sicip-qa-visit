// home tab: dashboard (points/rank/visits + this-month line) on top, ACTIVE TOUR hero when a
// tour is running (Add travel / Add visit / Travels summary -> TravelsSheet / End tour),
// ONGOING visits attached to that tour,
// then UPCOMING scheduled visits -- each with its own small "Start" button that opens the
// start-tour sheet pre-checked for that visit, plus "+ Visit" to clone another scheduled visit
// at the same date+district. FAB schedules a brand-new visit.
package bd.sicip.qavisit.ui.home

import bd.sicip.qavisit.domain.report.allowsPurpose
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.shape.CircleShape
import bd.sicip.qavisit.ui.common.SectionLabel
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import bd.sicip.qavisit.data.auth.SessionStore
import bd.sicip.qavisit.data.db.AppDb
import bd.sicip.qavisit.ui.common.LocalOpenTmsSettings
import bd.sicip.qavisit.ui.common.TmsBanners
import bd.sicip.qavisit.ui.common.rememberTmsBannerState
import bd.sicip.qavisit.data.db.Visit
import bd.sicip.qavisit.data.remote.SupabaseClient
import bd.sicip.qavisit.data.sync.SyncNow
import bd.sicip.qavisit.domain.dayNumber
import bd.sicip.qavisit.domain.formatFare
import bd.sicip.qavisit.domain.primaryVisit
import bd.sicip.qavisit.ui.common.StatusPill
import bd.sicip.qavisit.ui.theme.LocalStatusColors
import bd.sicip.qavisit.ui.theme.StatusPair
import bd.sicip.qavisit.ui.reports.ReportTypePickerDialog
import bd.sicip.qavisit.ui.reports.reportTypeForVisit
import bd.sicip.qavisit.ui.reports.reportTypeLabel
import bd.sicip.qavisit.ui.reports.startReportForVisit
import bd.sicip.qavisit.ui.reports.visitEligibleForReport
import bd.sicip.qavisit.ui.visits.VisitForm
import bd.sicip.qavisit.update.downloadAndInstall
import kotlinx.coroutines.launch

// what to prefill the inline VisitForm with -- active tour's "Add visit" attaches to that trip;
// an upcoming card's "+ Visit" clones date+district into a brand-new unattached scheduled row.
private data class AddVisitRequest(
    val tripId: String? = null,
    val forceAdditional: Boolean = false,
    val initialDistrict: String? = null,
    val initialStartDate: String? = null,
)

@Composable
fun HomeScreen(
    officerId: String,
    db: AppDb,
    sessionStore: SessionStore,
    onOpenTrip: (String) -> Unit,
    onFinishTrip: (String) -> Unit,
    onStartTrip: (visitId: String?) -> Unit,
    onScheduleVisit: () -> Unit,
    onEditVisit: (String) -> Unit,
    onOpenReport: (String) -> Unit,
    client: SupabaseClient = SupabaseClient(),
) {
    val context = LocalContext.current
    val vm = remember(officerId, db) { HomeViewModel(officerId, db, sessionStore, client, context = context) }
    val state by vm.state.collectAsState(initial = HomeUiState())
    val updateNotice by vm.updateNotice.collectAsState()
    var dismissedTmsNotice by rememberSaveable { mutableStateOf<String?>(null) }
    val tmsBanners = rememberTmsBannerState(officerId, db, dismissedTmsNotice)
    val openTmsSettings = LocalOpenTmsSettings.current
    val scope = rememberCoroutineScope()
    // set only for a legacy Monitoring Visit row with no visit_type yet (QA report spec §1) --
    // reportTypeForVisit(visit) returns null for those, so "Start report" must ask which report
    // instead of guessing.
    var pendingReportVisit by remember { mutableStateOf<Visit?>(null) }

    var addVisitRequest by remember { mutableStateOf<AddVisitRequest?>(null) }
    var showAddTravel by remember { mutableStateOf(false) }
    var showTravels by remember { mutableStateOf(false) }
    var travelPlaces by remember { mutableStateOf<List<String>>(emptyList()) }

    // "Add visit" (active tour) and "+ Visit" (upcoming card) both reuse VisitForm inline --
    // same swap-the-whole-screen-for-the-form pattern Start tour's "+ New visit" uses.
    val visitReq = addVisitRequest
    if (visitReq != null) {
        VisitForm(
            officerId = officerId,
            db = db,
            visitDao = db.visitDao(),
            officerDao = db.officerDao(),
            tripId = visitReq.tripId,
            forceAdditional = visitReq.forceAdditional,
            initialDistrict = visitReq.initialDistrict,
            initialStartDate = visitReq.initialStartDate,
            onDone = {
                SyncNow.enqueue(context)
                addVisitRequest = null
            },
        )
        return
    }

    Scaffold(
        floatingActionButton = {
            // always shown, also during a tour -- user kept the v1.24 Home (2026-10-18)
            FloatingActionButton(
                onClick = onScheduleVisit,
                containerColor = MaterialTheme.colorScheme.tertiary,
                contentColor = MaterialTheme.colorScheme.onTertiary,
            ) { Icon(Icons.Filled.Add, contentDescription = "Schedule visit") }
        },
    ) { innerPadding ->
        if (state.loading) return@Scaffold

        val trip = state.activeTrip

        LazyColumn(
            contentPadding = PaddingValues(16.dp, innerPadding.calculateTopPadding(), 16.dp, innerPadding.calculateBottomPadding() + 80.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            updateNotice?.let { notice ->
                item {
                    UpdateBanner(
                        version = notice.latestVersion,
                        onGet = {
                            downloadAndInstall(context, notice.apkUrl, notice.latestVersion)
                            Toast.makeText(context, "Downloading update…", Toast.LENGTH_SHORT).show()
                        },
                        onDismiss = { vm.dismissUpdateNotice() },
                    )
                }
            }

            if (tmsBanners.any) {
                item { TmsBanners(
                        tmsBanners,
                        onOpenSettings = openTmsSettings,
                        onDismissPasswordNotice = { dismissedTmsNotice = tmsBanners.passwordNotice },
                    ) }
            }

            item {
                Dashboard(
                    myPoints = state.myPoints,
                    myRank = state.myRank,
                    officerCount = state.officerCount,
                    visitCount = state.myVisitCount,
                    monthVisitCount = state.monthVisitCount,
                    monthPoints = state.monthPoints,
                )
            }

            if (trip != null) {
                item {
                    ActiveTripHero(
                        dayNumber = dayNumber(trip.startedAt),
                        primary = primaryVisit(state.activeTripVisits, { it.isAdditional }, { it.category != "N/A" }),
                        startedAt = trip.startedAt,
                        visitCount = state.activeTripVisits.size,
                        travelCount = state.activeTripLegs.size,
                        travelFareTotal = state.activeTripLegs.sumOf { it.fare },
                        onOpen = { onOpenTrip(trip.id) },
                        onAddTravel = { showAddTravel = true },
                        onOpenTravels = { showTravels = true },
                        onAddVisit = {
                            addVisitRequest = AddVisitRequest(
                                tripId = trip.id,
                                forceAdditional = state.activeTripVisits.any { !it.isAdditional },
                            )
                        },
                        onFinishTrip = { onFinishTrip(trip.id) },
                    )
                }
            }

            if (trip != null && state.activeTripVisits.isNotEmpty()) {
                item {
                    SectionLabel("Ongoing")
                }
                items(state.activeTripVisits) { visit ->
                    OngoingVisitCard(
                        visit,
                        reportInfo = state.activeTripReports[visit.id],
                        reportable = visitEligibleForReport(visit),
                        onClick = { onEditVisit(visit.id) },
                        onOpenReport = { reportId -> onOpenReport(reportId) },
                        onStartReport = {
                            val forcedType = reportTypeForVisit(visit)
                            if (forcedType != null) {
                                scope.launch {
                                    val officerName = db.officerDao().byId(officerId)?.name ?: ""
                                    val report = startReportForVisit(db, context, visit, officerId, officerName, forcedType)
                                    onOpenReport(report.id)
                                }
                            } else {
                                pendingReportVisit = visit
                            }
                        },
                    )
                }
            }

            if (state.upcoming.isNotEmpty()) {
                item {
                    SectionLabel("Upcoming")
                }
                items(state.upcoming) { visit ->
                    UpcomingVisitCard(
                        visit,
                        onClick = { onEditVisit(visit.id) },
                        onAddAnother = {
                            addVisitRequest = AddVisitRequest(initialDistrict = visit.district, initialStartDate = visit.startDate)
                        },
                        onStart = { onStartTrip(visit.id) },
                    )
                }
            } else if (trip == null) {
                item { TeachingCard() }
            }
        }

        // Add travel: same LegFormFields modal BillScreen uses for travel-leg CRUD, just
        // writing straight onto the active trip instead of a bill-prep candidate.
        if (showAddTravel && trip != null) {
            LaunchedEffect(Unit) { travelPlaces = db.travelLegDao().distinctPlaces() }
            val draft = rememberLegDraft()
            AlertDialog(
                onDismissRequest = { showAddTravel = false },
                title = { Text("Add travel") },
                text = {
                    Column(modifier = Modifier.heightIn(max = 416.dp).verticalScroll(rememberScrollState())) {
                        LegFormFields(draft, travelPlaces)
                    }
                },
                confirmButton = {
                    Button(
                        enabled = draft.valid,
                        onClick = {
                            scope.launch {
                                db.travelLegDao().upsert(draft.toEntity(trip.id))
                                SyncNow.enqueue(context)
                                showAddTravel = false
                            }
                        },
                    ) { Text("Save") }
                },
                dismissButton = { TextButton(onClick = { showAddTravel = false }) { Text("Cancel") } },
            )
        }

        // Travels sheet: view/edit/delete every leg on the running tour -- legs come straight
        // from state.activeTripLegs (byTripFlow), so an edit inside the sheet recomposes live.
        if (showTravels && trip != null) {
            TravelsSheet(
                tripId = trip.id,
                legs = state.activeTripLegs,
                db = db,
                onDismiss = { showTravels = false },
            )
        }

        pendingReportVisit?.let { visit ->
            ReportTypePickerDialog(
                institute = visit.institute,
                onPick = { type ->
                    pendingReportVisit = null
                    scope.launch {
                        val officerName = db.officerDao().byId(officerId)?.name ?: ""
                        val report = startReportForVisit(db, context, visit, officerId, officerName, type)
                        onOpenReport(report.id)
                    }
                },
                onDismiss = { pendingReportVisit = null },
            )
        }
    }
}

@Composable
private fun Dashboard(
    myPoints: Int,
    myRank: Int,
    officerCount: Int,
    visitCount: Int,
    monthVisitCount: Int,
    monthPoints: Int,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PointsRow(myPoints = myPoints, myRank = myRank, officerCount = officerCount, visitCount = visitCount)
        Text(
            "This month: $monthVisitCount visits · $monthPoints pts",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun UpdateBanner(version: String, onGet: () -> Unit, onDismiss: () -> Unit) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(start = 20.dp, end = 4.dp, top = 4.dp, bottom = 4.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Update available: v$version",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onGet, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.tertiary)) {
                    Text("Get")
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Dismiss", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun TeachingCard() {
    Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Schedule a visit to begin", style = MaterialTheme.typography.titleMedium)
            Text(
                "Tap + to schedule a visit, then start a tour from it.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ActiveTripHero(
    dayNumber: Int,
    primary: Visit?,
    startedAt: String,
    visitCount: Int,
    travelCount: Int,
    travelFareTotal: Double,
    onOpen: () -> Unit,
    onAddTravel: () -> Unit,
    onOpenTravels: () -> Unit,
    onAddVisit: () -> Unit,
    onFinishTrip: () -> Unit,
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
        modifier = Modifier.fillMaxWidth(),
        onClick = onOpen,
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("Active tour · Day $dayNumber", color = MaterialTheme.colorScheme.onPrimary)
            Text(
                text = primary?.let { "${it.purpose} · ${it.institute}" } ?: "Tour without a visit",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onPrimary,
            )
            Text(
                "Started ${startedAt.take(10)} · $visitCount visits · $travelCount travels",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedHeroButton("Add travel", onAddTravel, Modifier.weight(1f))
                OutlinedHeroButton("Add visit", onAddVisit, Modifier.weight(1f))
            }
            TravelsSummaryButton(travelCount, travelFareTotal, onOpenTravels)
            Button(
                onClick = onFinishTrip,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = MaterialTheme.colorScheme.onTertiary,
                ),
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) { Text("End tour") }
        }
    }
}

// full-width "Travels" row button on the active-tour hero -- opens TravelsSheet. count badge in
// tertiary (orange) so it echoes the hero's own tertiary "End tour" accent; fare suffix dimmer.
@Composable
private fun TravelsSummaryButton(count: Int, fareTotal: Double, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 16.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Travels")
            Text(
                "$count",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onTertiary,
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.tertiary, CircleShape)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            )
            Text(
                "· ${formatFare(fareTotal)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
            )
        }
    }
}

@Composable
private fun OutlinedHeroButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        shape = CircleShape,
        modifier = modifier.height(48.dp),
    ) { Text(text) }
}

@Composable
private fun PointsRow(myPoints: Int, myRank: Int, officerCount: Int, visitCount: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        SnippetCard("My points", "$myPoints", Modifier.weight(1f))
        SnippetCard("Rank", "#$myRank / $officerCount", Modifier.weight(1f))
        SnippetCard("Visits", "$visitCount", Modifier.weight(1f))
    }
}

@Composable
private fun SnippetCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(shape = MaterialTheme.shapes.large, modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleLarge)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// visits attached to the running tour -- read-only status, no action buttons on the card body
// itself (edit is via the card tap -> VisitForm, same as everywhere else). The report line
// (B1 mockup) is its OWN clickable row nested inside, so tapping it opens the report instead of
// the visit edit form -- Compose resolves nested clickables to whichever one the tap landed on.
@Composable
private fun OngoingVisitCard(
    visit: Visit,
    reportInfo: VisitReportInfo?,
    reportable: Boolean,
    onClick: () -> Unit,
    onOpenReport: (String) -> Unit,
    onStartReport: () -> Unit,
) {
    Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(visit.institute, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${visit.purpose} · ${visit.district}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        visit.startDate,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                StatusPill("Ongoing", StatusPair(bg = MaterialTheme.colorScheme.primaryContainer, ink = MaterialTheme.colorScheme.onPrimaryContainer))
            }
            // capacity assessment etc. get no report line: reports are for monitoring visits
            if (reportInfo != null || reportable) ReportLine(reportInfo, onOpenReport, onStartReport)
            if (visit.visitType == "qa") VisitKitLine()
        }
    }
}

@Composable
private fun ReportLine(reportInfo: VisitReportInfo?, onOpenReport: (String) -> Unit, onStartReport: () -> Unit) {
    val flaggedSections = reportInfo?.progress?.sections?.values?.count { it.flagged } ?: 0
    Row(
        modifier = Modifier
            .padding(top = 8.dp)
            .clickable { if (reportInfo != null) onOpenReport(reportInfo.report.id) else onStartReport() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            if (reportInfo != null) Icons.Filled.Description else Icons.Filled.Add,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
        )
        Text(
            if (reportInfo != null) {
                val p = reportInfo.progress
                "${reportTypeLabel(reportInfo.report.type)} · ${p.sectionsDone} of ${p.sectionsCounted}"
            } else {
                "Start report"
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        if (flaggedSections > 0) {
            Text(
                "$flaggedSections",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onError,
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.error, CircleShape)
                    .padding(horizontal = 6.dp, vertical = 1.dp),
            )
        }
    }
}

@Composable
private fun UpcomingVisitCard(visit: Visit, onClick: () -> Unit, onAddAnother: () -> Unit, onStart: () -> Unit) {
    Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Column(Modifier.padding(16.dp).fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // weighted + ellipsized so a long institute name can never squeeze the pill offscreen.
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(visit.institute, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${visit.purpose} · ${visit.district}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        visit.startDate,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                // compact v1.24 column: pill over two small pill buttons. 32dp buttons are a
                // deliberate exception to the 40dp rule (user, 2026-10-18); gate exempts this file.
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill("Scheduled", LocalStatusColors.current.onVisit)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = onAddAnother,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            shape = CircleShape,
                            modifier = Modifier.height(32.dp),
                        ) { Text("Visit", style = MaterialTheme.typography.labelMedium) }
                        Button(
                            onClick = onStart,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiary,
                                contentColor = MaterialTheme.colorScheme.onTertiary,
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            shape = CircleShape,
                            modifier = Modifier.height(32.dp),
                        ) { Text("Start", style = MaterialTheme.typography.labelMedium) }
                    }
                }
            }
            if (visit.visitType == "qa") VisitKitLine()
        }
    }
}
