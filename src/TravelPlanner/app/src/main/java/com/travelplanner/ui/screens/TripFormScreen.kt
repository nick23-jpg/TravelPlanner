package com.travelplanner.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.travelplanner.logic.PhotoMatcher
import com.travelplanner.logic.Validation
import com.travelplanner.ui.TripViewModel
import com.travelplanner.ui.components.BackButton
import com.travelplanner.ui.components.DateField
import com.travelplanner.ui.components.FormScaffold
import com.travelplanner.ui.components.TripPhoto

// FR-1.1 to FR-1.3: create (tripId == null) or edit a trip.
// FR-1.7: the cover photo follows the destination until the user picks one.
// FR-4.6: when creating a trip to a place visited before, offer to copy that trip's bookings.
@Composable
fun TripFormScreen(vm: TripViewModel, tripId: String?, onDone: (savedTripId: String?) -> Unit) {
    val existing = remember(tripId) { tripId?.let { id -> vm.myTrips.value.find { it.id == id } } }

    var name by rememberSaveable { mutableStateOf(existing?.name ?: "") }
    var destination by rememberSaveable { mutableStateOf(existing?.destination ?: "") }
    var startDate by rememberSaveable { mutableStateOf(existing?.startDate ?: "") }
    var endDate by rememberSaveable { mutableStateOf(existing?.endDate ?: "") }
    var travelers by rememberSaveable { mutableStateOf(existing?.travelers?.toString() ?: "1") }
    var description by rememberSaveable { mutableStateOf(existing?.description ?: "") }
    var coverPhoto by rememberSaveable { mutableStateOf(existing?.coverPhoto) }
    var copyBookings by rememberSaveable { mutableStateOf(false) }
    var choosingPhoto by remember { mutableStateOf(false) }
    var errors by remember { mutableStateOf(mapOf<String, String>()) }

    if (choosingPhoto) {
        CoverPhotoPicker(
            selected = coverPhoto,
            matched = PhotoMatcher.match(destination),
            onPick = { coverPhoto = it; choosingPhoto = false },
            onBack = { choosingPhoto = false }
        )
        return
    }

    val previousTrip = if (existing == null) vm.previousTripWithBookings(destination, null) else null
    val photo = PhotoMatcher.photoFor(coverPhoto, destination)

    FormScaffold(title = if (existing == null) "New trip" else "Edit trip", onBack = { onDone(null) }) {
        // Cover photo preview
        Box(
            Modifier
                .fillMaxWidth()
                .height(160.dp)
                .clip(RoundedCornerShape(20.dp))
        ) {
            TripPhoto(photo, Modifier.fillMaxSize(), description = "Cover photo: ${PhotoMatcher.labelFor(photo)}")
            Row(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Pill(if (coverPhoto == null) "Matched to ${destination.ifBlank { "destination" }}" else "Your pick")
                Button(onClick = { choosingPhoto = true }) { Text("Change") }
            }
        }

        TextInput("Trip name", name, { name = it }, errors["name"], helper = "${name.length}/${Validation.TRIP_NAME_MAX} characters")
        TextInput("Main destination", destination, { destination = it }, errors["destination"])
        DateField("Start date", startDate, { startDate = it }, errors["start"])
        DateField("End date", endDate, { endDate = it }, errors["end"])
        TextInput("Number of travelers", travelers, { travelers = it.filter { c -> c.isDigit() } }, errors["travelers"], keyboard = KeyboardType.Number)
        TextInput("Description (optional)", description, { description = it }, null, singleLine = false)

        // FR-4.6
        if (previousTrip != null) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("You've been to ${previousTrip.destination} before", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Copy the ${previousTrip.accommodations.size} stay(s) and ${previousTrip.transports.size} transportation booking(s) from \"${previousTrip.name}\"?",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Switch(checked = copyBookings, onCheckedChange = { copyBookings = it })
                }
            }
        }

        Button(
            onClick = {
                val result = vm.saveTrip(
                    tripId, name, destination, startDate, endDate, travelers, description, coverPhoto,
                    copyBookingsFrom = if (copyBookings) previousTrip?.id else null
                )
                errors = result.errors
                if (result.ok) onDone(result.id)
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
        ) { Text(if (existing == null) "Create trip" else "Save changes") }
    }
}

// FR-1.7: choose one of the 12 photos, or go back to the automatic match.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoverPhotoPicker(selected: String?, matched: String, onPick: (String?) -> Unit, onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Choose cover photo") },
                navigationIcon = { BackButton(onBack) },
                actions = { TextButton(onClick = { onPick(null) }) { Text("Use automatic") } }
            )
        }
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(PhotoMatcher.options, key = { it.key }) { option ->
                val isSelected = option.key == (selected ?: matched)
                Column(Modifier.clickable { onPick(option.key) }) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(16.dp))
                    ) {
                        TripPhoto(option.key, Modifier.fillMaxSize(), description = option.label)
                        if (isSelected) {
                            Icon(
                                Icons.Filled.CheckCircle, contentDescription = "Selected", tint = Color.White,
                                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                            )
                        }
                        if (option.key == matched) {
                            Row(Modifier.align(Alignment.BottomStart).padding(8.dp)) { Pill("Matched") }
                        }
                    }
                    Text(option.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}
