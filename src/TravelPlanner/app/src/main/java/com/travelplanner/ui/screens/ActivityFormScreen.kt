package com.travelplanner.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.travelplanner.data.Activity
import com.travelplanner.logic.Permissions
import com.travelplanner.logic.TripRules
import com.travelplanner.ui.Routes
import com.travelplanner.ui.TripTab
import com.travelplanner.ui.TripViewModel
import com.travelplanner.ui.components.Banner
import com.travelplanner.ui.components.DateField
import com.travelplanner.ui.components.EmptyState
import com.travelplanner.ui.components.FormScaffold
import com.travelplanner.ui.components.TimeField
import com.travelplanner.ui.components.TripTabScaffold
import com.travelplanner.ui.formatDate
import com.travelplanner.ui.formatTime
import java.time.LocalDate
import java.time.temporal.ChronoUnit

// FR-2.3: the itinerary grouped by day and sorted by time.
// FR-2.4: the Organizer taps an activity to edit it, or the bin to delete it.
// FR-5.4: Members see the same itinerary without any edit controls.
@Composable
fun ItineraryScreen(vm: TripViewModel, tripId: String, nav: NavController) {
    val trips by vm.myTrips.collectAsState()
    val userId by vm.currentUserId.collectAsState()
    val trip = trips.find { it.id == tripId } ?: return
    val canEdit = Permissions.canEditTrip(trip, userId)
    val days = TripRules.groupByDay(trip.activities)
    val totalDays = ChronoUnit.DAYS.between(LocalDate.parse(trip.startDate), LocalDate.parse(trip.endDate)) + 1

    TripTabScaffold(
        tab = TripTab.ITINERARY, tripId = tripId, navController = nav,
        title = "Itinerary", subtitle = "${trip.name} · $totalDays days",
        floatingActionButton = {
            if (canEdit) {
                ExtendedFloatingActionButton(
                    onClick = { nav.navigate(Routes.activityForm(tripId)) },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Add activity") }
                )
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!canEdit) {
                item {
                    Banner(
                        "You're a member of this trip. Only the Organizer can change the itinerary.",
                        MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer, Icons.Outlined.Info
                    )
                }
            }
            if (days.isEmpty()) {
                item { EmptyState(if (canEdit) "No activities yet. Tap Add activity to plan your first day." else "No activities yet.") }
            }
            days.forEach { (date, activities) ->
                item(key = "day-$date") {
                    val dayNumber = ChronoUnit.DAYS.between(LocalDate.parse(trip.startDate), LocalDate.parse(date)) + 1
                    Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Day $dayNumber · ${formatDate(date)}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                        Text(if (activities.size == 1) "1 activity" else "${activities.size} activities", style = MaterialTheme.typography.labelMedium)
                    }
                }
                items(activities, key = { it.id }) { activity ->
                    val assigned = trip.responsibilities.filter { it.activityId == activity.id }
                    ActivityRow(
                        activity = activity,
                        assignedTo = assigned.mapNotNull { r -> vm.user(r.assigneeId)?.firstName?.let { name -> if (r.done) "$name ✓" else name } },
                        canEdit = canEdit,
                        onClick = { nav.navigate(Routes.activityForm(tripId, activity.id)) },
                        onDelete = { vm.deleteActivity(tripId, activity.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ActivityRow(activity: Activity, assignedTo: List<String>, canEdit: Boolean, onClick: () -> Unit, onDelete: () -> Unit) {
    Row(verticalAlignment = Alignment.Top) {
        Column(Modifier.width(72.dp).padding(top = 12.dp)) {
            Text(formatTime(activity.startTime), style = MaterialTheme.typography.labelLarge)
            activity.endTime?.let { Text(formatTime(it), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .weight(1f)
                .then(if (canEdit) Modifier.clickable(onClick = onClick) else Modifier)
        ) {
            Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(activity.title, style = MaterialTheme.typography.titleMedium)
                    if (activity.location.isNotBlank()) {
                        Text(activity.location, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (activity.notes.isNotBlank()) {
                        Text(activity.notes, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    if (assignedTo.isNotEmpty()) {
                        Text("Assigned: " + assignedTo.joinToString(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
                if (canEdit) {
                    IconButton(onClick = onDelete) { Icon(Icons.Outlined.Delete, contentDescription = "Delete ${activity.title}") }
                } else {
                    Spacer(Modifier.width(12.dp))
                }
            }
        }
    }
}

// FR-2.1, FR-2.2, FR-2.4 and FR-2.5: add or edit an activity, with a warning when it overlaps another.
@Composable
fun ActivityFormScreen(vm: TripViewModel, tripId: String, activityId: String?, onDone: () -> Unit) {
    val trip = remember(tripId) { vm.myTrips.value.find { it.id == tripId } } ?: return
    val existing = remember(activityId) { activityId?.let { id -> trip.activities.find { it.id == id } } }

    var title by rememberSaveable { mutableStateOf(existing?.title ?: "") }
    var date by rememberSaveable { mutableStateOf(existing?.date ?: trip.startDate) }
    var startTime by rememberSaveable { mutableStateOf(existing?.startTime ?: "") }
    var endTime by rememberSaveable { mutableStateOf(existing?.endTime ?: "") }
    var location by rememberSaveable { mutableStateOf(existing?.location ?: "") }
    var notes by rememberSaveable { mutableStateOf(existing?.notes ?: "") }
    var errors by remember { mutableStateOf(mapOf<String, String>()) }
    var overlaps by remember { mutableStateOf(emptyList<Activity>()) }

    fun save(allowOverlap: Boolean) {
        val result = vm.saveActivity(tripId, activityId, title, date, startTime, endTime, location, notes, allowOverlap)
        errors = result.errors
        overlaps = result.overlaps
        if (result.saved) onDone()
    }

    FormScaffold(title = if (existing == null) "Add activity" else "Edit activity", onBack = onDone) {
        TextInput("Title", title, { title = it }, errors["title"])
        DateField("Date", date, { date = it }, errors["date"])
        Text(
            "Between ${formatDate(trip.startDate)} and ${formatDate(trip.endDate)}",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TimeField("Start time", startTime, { startTime = it }, errors["start"], Modifier.weight(1f))
            TimeField("End (optional)", endTime, { endTime = it }, errors["end"], Modifier.weight(1f))
        }
        if (endTime.isNotEmpty()) TextButton(onClick = { endTime = "" }) { Text("Clear end time") }
        TextInput("Location (optional)", location, { location = it }, null)
        TextInput("Notes (optional)", notes, { notes = it }, null, singleLine = false)
        errors["form"]?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(onClick = { save(allowOverlap = false) }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Text(if (existing == null) "Add activity" else "Save changes")
        }
    }

    // FR-2.5: warn, then let the user change the time or save anyway.
    if (overlaps.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { overlaps = emptyList() },
            title = { Text("Time overlap") },
            text = {
                Text(
                    "This overlaps " + overlaps.joinToString { o ->
                        "${o.title} (${formatTime(o.startTime)}" + (o.endTime?.let { " – " + formatTime(it) } ?: "") + ")"
                    } + " on ${formatDate(date)}. You can save anyway or change the time."
                )
            },
            confirmButton = { TextButton(onClick = { save(allowOverlap = true) }) { Text("Save anyway") } },
            dismissButton = { TextButton(onClick = { overlaps = emptyList() }) { Text("Change time") } }
        )
    }
}
