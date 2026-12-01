package com.travelplanner.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Hotel
import androidx.compose.material.icons.outlined.Train
import androidx.compose.material.icons.outlined.TripOrigin
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.travelplanner.data.Accommodation
import com.travelplanner.data.Transport
import com.travelplanner.data.TransportType
import com.travelplanner.logic.Permissions
import com.travelplanner.logic.TripRules
import com.travelplanner.ui.Routes
import com.travelplanner.ui.TripTab
import com.travelplanner.ui.TripViewModel
import com.travelplanner.ui.components.ChoiceChips
import com.travelplanner.ui.components.ConfirmDialog
import com.travelplanner.ui.components.DateField
import com.travelplanner.ui.components.EmptyState
import com.travelplanner.ui.components.FormScaffold
import com.travelplanner.ui.components.IconTile
import com.travelplanner.ui.components.SectionHeader
import com.travelplanner.ui.components.TimeField
import com.travelplanner.ui.components.TripTabScaffold
import com.travelplanner.ui.formatDateTime
import com.travelplanner.ui.formatShortDate
import com.travelplanner.ui.theme.CatAccommodation
import com.travelplanner.ui.theme.CatTransportation

fun transportIcon(type: TransportType): ImageVector = when (type) {
    TransportType.FLIGHT -> Icons.Outlined.Flight
    TransportType.TRAIN -> Icons.Outlined.Train
    TransportType.BUS -> Icons.Outlined.DirectionsBus
    TransportType.CAR_RENTAL -> Icons.Outlined.DirectionsCar
    TransportType.OTHER -> Icons.Outlined.TripOrigin
}

private enum class BookingFilter(val label: String) { ALL("All"), STAYS("Stays"), TRANSPORT("Transport") }

// FR-4.1 to FR-4.4: everyone on the trip sees the same bookings (FR-5.5) and can add them (FR-5.3);
// each entry can be edited by the Organizer or by whoever added it.
@Composable
fun BookingsScreen(vm: TripViewModel, tripId: String, nav: NavController) {
    val trips by vm.myTrips.collectAsState()
    val userId by vm.currentUserId.collectAsState()
    val trip = trips.find { it.id == tripId } ?: return
    var filter by rememberSaveable { mutableStateOf(BookingFilter.ALL) }
    var addMenu by remember { mutableStateOf(false) }

    TripTabScaffold(
        tab = TripTab.BOOKINGS, tripId = tripId, navController = nav,
        title = "Bookings", subtitle = "${TripRules.bookingCount(trip)} for this trip",
        floatingActionButton = {
            if (Permissions.canAddEntries(trip, userId)) {
                Box {
                    ExtendedFloatingActionButton(
                        onClick = { addMenu = true },
                        icon = { Icon(Icons.Default.Add, contentDescription = null) },
                        text = { Text("Add booking") }
                    )
                    DropdownMenu(expanded = addMenu, onDismissRequest = { addMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("Stay") },
                            leadingIcon = { Icon(Icons.Outlined.Hotel, contentDescription = null) },
                            onClick = { addMenu = false; nav.navigate(Routes.stayForm(tripId)) }
                        )
                        DropdownMenuItem(
                            text = { Text("Transportation") },
                            leadingIcon = { Icon(Icons.Outlined.Flight, contentDescription = null) },
                            onClick = { addMenu = false; nav.navigate(Routes.transportForm(tripId)) }
                        )
                    }
                }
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
            item { ChoiceChips(BookingFilter.values().toList(), filter, { it.label }) { filter = it } }

            if (filter != BookingFilter.STAYS) {
                item { SectionHeader("Transportation") }
                if (trip.transports.isEmpty()) item { EmptyState("No transportation yet.") }
                items(trip.transports.sortedBy { it.departure }, key = { it.id }) { ride ->
                    BookingCard(
                        icon = transportIcon(ride.type), tintIsStay = false,
                        title = "${ride.provider} · ${ride.type.label}",
                        lines = listOf(
                            "${ride.fromLocation} → ${ride.toLocation}",
                            "Departs ${formatDateTime(ride.departure)} · Arrives ${formatDateTime(ride.arrival)}"
                        ) + confirmationLine(ride.confirmation) + addedByLine(vm, ride.addedBy),
                        canEdit = Permissions.canEditEntry(trip, userId, ride.addedBy)
                    ) { nav.navigate(Routes.transportForm(tripId, ride.id)) }
                }
            }
            if (filter != BookingFilter.TRANSPORT) {
                item { SectionHeader("Stays") }
                if (trip.accommodations.isEmpty()) item { EmptyState("No stays yet.") }
                items(trip.accommodations.sortedBy { it.checkIn }, key = { it.id }) { stay ->
                    BookingCard(
                        icon = Icons.Outlined.Hotel, tintIsStay = true,
                        title = stay.name,
                        lines = listOf(
                            stay.address,
                            "${formatShortDate(stay.checkIn)} – ${formatShortDate(stay.checkOut)} · ${TripRules.nights(stay)} nights"
                        ) + confirmationLine(stay.confirmation) + addedByLine(vm, stay.addedBy),
                        canEdit = Permissions.canEditEntry(trip, userId, stay.addedBy)
                    ) { nav.navigate(Routes.stayForm(tripId, stay.id)) }
                }
            }
        }
    }
}

private fun confirmationLine(code: String): List<String> = if (code.isBlank()) emptyList() else listOf("Confirmation: $code")

private fun addedByLine(vm: TripViewModel, userId: String): List<String> =
    vm.user(userId)?.let { listOf("Added by ${it.firstName}") } ?: emptyList()

@Composable
private fun BookingCard(icon: ImageVector, tintIsStay: Boolean, title: String, lines: List<String>, canEdit: Boolean, onClick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (canEdit) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
            IconTile(icon, if (tintIsStay) CatAccommodation else CatTransportation)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall)
                lines.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
    }
}

// FR-4.1, FR-4.3, FR-4.4: add or edit a stay.
@Composable
fun StayFormScreen(vm: TripViewModel, tripId: String, stayId: String?, onDone: () -> Unit) {
    val trip = remember(tripId) { vm.myTrips.value.find { it.id == tripId } } ?: return
    val existing: Accommodation? = remember(stayId) { stayId?.let { id -> trip.accommodations.find { it.id == id } } }

    var name by rememberSaveable { mutableStateOf(existing?.name ?: "") }
    var address by rememberSaveable { mutableStateOf(existing?.address ?: "") }
    var checkIn by rememberSaveable { mutableStateOf(existing?.checkIn ?: trip.startDate) }
    var checkOut by rememberSaveable { mutableStateOf(existing?.checkOut ?: trip.endDate) }
    var confirmation by rememberSaveable { mutableStateOf(existing?.confirmation ?: "") }
    var errors by remember { mutableStateOf(mapOf<String, String>()) }
    var confirmDelete by remember { mutableStateOf(false) }

    FormScaffold(
        title = if (existing == null) "Add stay" else "Edit stay",
        onBack = onDone,
        actions = {
            if (existing != null) IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Outlined.Delete, contentDescription = "Delete stay") }
        }
    ) {
        TextInput("Name", name, { name = it }, errors["name"])
        TextInput("Address", address, { address = it }, errors["address"])
        DateField("Check-in", checkIn, { checkIn = it }, errors["checkIn"])
        DateField("Check-out", checkOut, { checkOut = it }, errors["checkOut"])
        TextInput("Confirmation number (optional)", confirmation, { confirmation = it }, null)
        errors["form"]?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(
            onClick = {
                errors = vm.saveAccommodation(tripId, stayId, name, address, checkIn, checkOut, confirmation)
                if (errors.isEmpty()) onDone()
            },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        ) { Text(if (existing == null) "Add stay" else "Save changes") }
    }

    if (confirmDelete && existing != null) {
        ConfirmDialog("Delete this stay?", "\"${existing.name}\" will be removed from the trip.", "Delete",
            onConfirm = { vm.deleteAccommodation(tripId, existing.id); confirmDelete = false; onDone() },
            onDismiss = { confirmDelete = false })
    }
}

// FR-4.2, FR-4.3, FR-4.4: add or edit transportation.
@Composable
fun TransportFormScreen(vm: TripViewModel, tripId: String, transportId: String?, onDone: () -> Unit) {
    val trip = remember(tripId) { vm.myTrips.value.find { it.id == tripId } } ?: return
    val existing: Transport? = remember(transportId) { transportId?.let { id -> trip.transports.find { it.id == id } } }

    var type by rememberSaveable { mutableStateOf(existing?.type ?: TransportType.FLIGHT) }
    var provider by rememberSaveable { mutableStateOf(existing?.provider ?: "") }
    var from by rememberSaveable { mutableStateOf(existing?.fromLocation ?: "") }
    var to by rememberSaveable { mutableStateOf(existing?.toLocation ?: "") }
    var departureDate by rememberSaveable { mutableStateOf(existing?.departure?.take(10) ?: trip.startDate) }
    var departureTime by rememberSaveable { mutableStateOf(existing?.departure?.drop(11) ?: "") }
    var arrivalDate by rememberSaveable { mutableStateOf(existing?.arrival?.take(10) ?: trip.startDate) }
    var arrivalTime by rememberSaveable { mutableStateOf(existing?.arrival?.drop(11) ?: "") }
    var confirmation by rememberSaveable { mutableStateOf(existing?.confirmation ?: "") }
    var errors by remember { mutableStateOf(mapOf<String, String>()) }
    var confirmDelete by remember { mutableStateOf(false) }

    FormScaffold(
        title = if (existing == null) "Add transportation" else "Edit transportation",
        onBack = onDone,
        actions = {
            if (existing != null) IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Outlined.Delete, contentDescription = "Delete transportation") }
        }
    ) {
        Text("Type", style = MaterialTheme.typography.labelLarge)
        ChoiceChips(TransportType.values().toList(), type, { it.label }) { type = it }
        TextInput("Provider (e.g. Air Canada, VIA Rail)", provider, { provider = it }, errors["provider"])
        TextInput("From", from, { from = it }, errors["from"])
        TextInput("To", to, { to = it }, errors["to"])
        Text("Departure", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DateField("Date", departureDate, { departureDate = it }, errors["departureDate"], Modifier.weight(1.3f))
            TimeField("Time", departureTime, { departureTime = it }, errors["departureTime"], Modifier.weight(1f))
        }
        Text("Arrival", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DateField("Date", arrivalDate, { arrivalDate = it }, errors["arrivalDate"], Modifier.weight(1.3f))
            TimeField("Time", arrivalTime, { arrivalTime = it }, errors["arrivalTime"], Modifier.weight(1f))
        }
        TextInput("Confirmation number (optional)", confirmation, { confirmation = it }, null)
        errors["form"]?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(
            onClick = {
                errors = vm.saveTransport(tripId, transportId, type, provider, from, to, departureDate, departureTime, arrivalDate, arrivalTime, confirmation)
                if (errors.isEmpty()) onDone()
            },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        ) { Text(if (existing == null) "Add transportation" else "Save changes") }
    }

    if (confirmDelete && existing != null) {
        ConfirmDialog("Delete this booking?", "${existing.provider} (${existing.fromLocation} → ${existing.toLocation}) will be removed.", "Delete",
            onConfirm = { vm.deleteTransport(tripId, existing.id); confirmDelete = false; onDone() },
            onDismiss = { confirmDelete = false })
    }
}
