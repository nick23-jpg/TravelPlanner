package com.travelplanner.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.travelplanner.data.EmergencyContact
import com.travelplanner.data.Stop
import com.travelplanner.logic.Permissions
import com.travelplanner.logic.PhotoMatcher
import com.travelplanner.ui.Routes
import com.travelplanner.ui.TripTab
import com.travelplanner.ui.TripViewModel
import com.travelplanner.ui.components.ConfirmDialog
import com.travelplanner.ui.components.DateField
import com.travelplanner.ui.components.EmptyState
import com.travelplanner.ui.components.FormScaffold
import com.travelplanner.ui.components.IconTile
import com.travelplanner.ui.components.SectionHeader
import com.travelplanner.ui.components.TripTabScaffold
import com.travelplanner.ui.formatShortDate

// The fifth tab: the trip's less frequent screens, each one tap away (NFR-2).
@Composable
fun MoreScreen(vm: TripViewModel, tripId: String, nav: NavController) {
    val trips by vm.myTrips.collectAsState()
    val userId by vm.currentUserId.collectAsState()
    val trip = trips.find { it.id == tripId } ?: return
    val organizer = Permissions.isOrganizer(trip, userId)
    var confirmDelete by remember { mutableStateOf(false) }
    val openCount = trip.responsibilities.count { !it.done }

    TripTabScaffold(tab = TripTab.MORE, tripId = tripId, navController = nav, title = "More", subtitle = trip.name) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MoreRow(Icons.AutoMirrored.Outlined.Notes, "Travel info", "Notes, ${trip.emergencyContacts.size} emergency contact(s)") { nav.navigate(Routes.travelInfo(tripId)) }
            MoreRow(Icons.Outlined.Group, "Members", "${Permissions.peopleOn(trip).size} on the trip · $openCount open responsibilities") { nav.navigate(Routes.members(tripId)) }
            MoreRow(Icons.Outlined.Place, "Stops", if (trip.stops.isEmpty()) "Only ${trip.destination}" else trip.stops.joinToString(", ") { it.name }) { nav.navigate(Routes.stops(tripId)) }
            if (organizer) {
                SectionHeader("Trip settings")
                MoreRow(Icons.Outlined.Image, "Change cover photo", "Currently: " + PhotoMatcher.labelFor(PhotoMatcher.photoFor(trip.coverPhoto, trip.destination))) {
                    nav.navigate(Routes.coverPhoto(tripId))
                }
                MoreRow(Icons.Outlined.Delete, "Delete trip", "Removes it for everyone on the trip", tint = MaterialTheme.colorScheme.error) { confirmDelete = true }
            }
        }
    }

    // FR-1.4
    if (confirmDelete) {
        ConfirmDialog(
            title = "Delete this trip?",
            text = "\"${trip.name}\" and everything in it (activities, expenses and bookings) will be removed for everyone on the trip. This can't be undone.",
            confirmLabel = "Delete trip",
            onConfirm = {
                confirmDelete = false
                nav.popBackStack(Routes.TRIPS, inclusive = false)
                vm.deleteTrip(tripId)
            },
            onDismiss = { confirmDelete = false }
        )
    }
}

@Composable
private fun MoreRow(icon: ImageVector, title: String, subtitle: String, tint: Color = MaterialTheme.colorScheme.primary, onClick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconTile(icon, tint)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = if (tint == MaterialTheme.colorScheme.error) tint else Color.Unspecified)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        }
    }
}

// FR-1.7: change the cover photo after the trip exists.
@Composable
fun CoverPhotoScreen(vm: TripViewModel, tripId: String, onDone: () -> Unit) {
    val trip = remember(tripId) { vm.myTrips.value.find { it.id == tripId } } ?: return
    CoverPhotoPicker(
        selected = trip.coverPhoto,
        matched = PhotoMatcher.match(trip.destination),
        onPick = { key -> vm.setCoverPhoto(tripId, key); onDone() },
        onBack = onDone
    )
}

// FR-4.5: notes and emergency contacts. Everyone on the trip can read them; the Organizer edits.
@Composable
fun TravelInfoScreen(vm: TripViewModel, tripId: String, onBack: () -> Unit) {
    val trips by vm.myTrips.collectAsState()
    val userId by vm.currentUserId.collectAsState()
    val trip = trips.find { it.id == tripId } ?: return
    val canEdit = Permissions.canEditTrip(trip, userId)
    var notes by rememberSaveable(trip.id) { mutableStateOf(trip.notes) }
    var editing by remember { mutableStateOf<EmergencyContact?>(null) }
    var adding by remember { mutableStateOf(false) }

    FormScaffold(title = "Travel info", onBack = onBack) {
        SectionHeader("Notes")
        if (canEdit) {
            TextInput("Travel notes", notes, { notes = it }, null, singleLine = false)
            Button(onClick = { vm.saveNotes(tripId, notes) }, enabled = notes.trim() != trip.notes) { Text("Save notes") }
        } else {
            Text(trip.notes.ifBlank { "No notes yet." }, style = MaterialTheme.typography.bodyMedium)
        }

        SectionHeader("Emergency contacts") {
            if (canEdit) TextButton(onClick = { adding = true }) { Text("Add") }
        }
        if (trip.emergencyContacts.isEmpty()) EmptyState("No emergency contacts yet.")
        trip.emergencyContacts.forEach { contact ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (canEdit) Modifier.clickable { editing = contact } else Modifier)
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconTile(Icons.Outlined.Phone, MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(contact.name, style = MaterialTheme.typography.titleSmall)
                        Text("${contact.relationship} · ${contact.phone}", style = MaterialTheme.typography.bodySmall)
                    }
                    if (canEdit) {
                        IconButton(onClick = { vm.deleteContact(tripId, contact.id) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete ${contact.name}")
                        }
                    }
                }
            }
        }
    }

    if (adding || editing != null) {
        ContactDialog(
            contact = editing,
            onSave = { name, phone, relationship -> vm.saveContact(tripId, editing?.id, name, phone, relationship) },
            onClose = { adding = false; editing = null }
        )
    }
}

@Composable
private fun ContactDialog(contact: EmergencyContact?, onSave: (String, String, String) -> Map<String, String>, onClose: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(contact?.name ?: "") }
    var phone by rememberSaveable { mutableStateOf(contact?.phone ?: "") }
    var relationship by rememberSaveable { mutableStateOf(contact?.relationship ?: "") }
    var errors by remember { mutableStateOf(mapOf<String, String>()) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(if (contact == null) "Add emergency contact" else "Edit emergency contact") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TextInput("Name", name, { name = it }, errors["name"])
                TextInput("Phone number", phone, { phone = it }, errors["phone"], keyboard = KeyboardType.Phone)
                TextInput("Relationship (e.g. Mother)", relationship, { relationship = it }, errors["relationship"])
            }
        },
        confirmButton = {
            TextButton(onClick = {
                errors = onSave(name, phone, relationship)
                if (errors.isEmpty()) onClose()
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } }
    )
}

// FR-1.6: extra destinations, each with arrival and departure dates inside the trip.
@Composable
fun StopsScreen(vm: TripViewModel, tripId: String, onBack: () -> Unit) {
    val trips by vm.myTrips.collectAsState()
    val userId by vm.currentUserId.collectAsState()
    val trip = trips.find { it.id == tripId } ?: return
    val canEdit = Permissions.canEditTrip(trip, userId)
    var editing by remember { mutableStateOf<Stop?>(null) }
    var adding by remember { mutableStateOf(false) }

    FormScaffold(title = "Stops", onBack = onBack) {
        Text(
            "Main destination: ${trip.destination}. Add the other places this trip goes to.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (trip.stops.isEmpty()) EmptyState("No other stops yet.")
        trip.stops.forEach { stop ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (canEdit) Modifier.clickable { editing = stop } else Modifier)
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconTile(Icons.Outlined.Place, MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stop.name, style = MaterialTheme.typography.titleSmall)
                        Text("${formatShortDate(stop.arrivalDate)} – ${formatShortDate(stop.departureDate)}", style = MaterialTheme.typography.bodySmall)
                    }
                    if (canEdit) {
                        IconButton(onClick = { vm.deleteStop(tripId, stop.id) }) { Icon(Icons.Outlined.Delete, contentDescription = "Delete ${stop.name}") }
                    }
                }
            }
        }
        if (canEdit) OutlinedButton(onClick = { adding = true }, modifier = Modifier.fillMaxWidth()) { Text("Add stop") }
    }

    if (adding || editing != null) {
        StopDialog(
            stop = editing, tripStart = trip.startDate,
            onSave = { name, arrival, departure -> vm.saveStop(tripId, editing?.id, name, arrival, departure) },
            onClose = { adding = false; editing = null }
        )
    }
}

@Composable
private fun StopDialog(stop: Stop?, tripStart: String, onSave: (String, String, String) -> Map<String, String>, onClose: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(stop?.name ?: "") }
    var arrival by rememberSaveable { mutableStateOf(stop?.arrivalDate ?: tripStart) }
    var departure by rememberSaveable { mutableStateOf(stop?.departureDate ?: "") }
    var errors by remember { mutableStateOf(mapOf<String, String>()) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(if (stop == null) "Add stop" else "Edit stop") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TextInput("Place", name, { name = it }, errors["name"])
                DateField("Arrival", arrival, { arrival = it }, errors["arrival"])
                DateField("Departure", departure, { departure = it }, errors["departure"])
            }
        },
        confirmButton = {
            TextButton(onClick = {
                errors = onSave(name, arrival, departure)
                if (errors.isEmpty()) onClose()
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } }
    )
}
