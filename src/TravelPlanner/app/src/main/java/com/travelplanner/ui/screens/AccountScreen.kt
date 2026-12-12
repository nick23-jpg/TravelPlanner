package com.travelplanner.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.travelplanner.data.Role
import com.travelplanner.data.User
import com.travelplanner.logic.Permissions
import com.travelplanner.logic.PhotoMatcher
import com.travelplanner.logic.SampleData
import com.travelplanner.ui.AuthViewModel
import com.travelplanner.ui.TripViewModel
import com.travelplanner.ui.components.Avatar
import com.travelplanner.ui.components.ConfirmDialog
import com.travelplanner.ui.components.FormScaffold
import com.travelplanner.ui.components.SectionHeader
import com.travelplanner.ui.components.TripPhoto
import com.travelplanner.ui.formatDateRange

// FR-8.4: personal details (editable) and the list of the user's trips. FR-8.2: sign out.
@Composable
fun AccountScreen(auth: AuthViewModel, vm: TripViewModel, user: User, onBack: () -> Unit, onOpenTrip: (String) -> Unit, onSignedOut: () -> Unit) {
    val trips by vm.myTrips.collectAsState()
    val invitations by vm.invitations.collectAsState()
    var firstName by rememberSaveable { mutableStateOf(user.firstName) }
    var lastName by rememberSaveable { mutableStateOf(user.lastName) }
    var email by rememberSaveable { mutableStateOf(user.email) }
    var phone by rememberSaveable { mutableStateOf(user.phone) }
    var errors by remember { mutableStateOf(mapOf<String, String>()) }
    var saved by remember { mutableStateOf(false) }
    var confirmSample by remember { mutableStateOf(false) }
    val changed = firstName != user.firstName || lastName != user.lastName || email != user.email || phone != user.phone

    FormScaffold(
        title = "Account",
        onBack = onBack,
        actions = {
            IconButton(onClick = { auth.signOut(); onSignedOut() }) {
                Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = "Sign out")
            }
        }
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Avatar(user.initials, size = 72.dp)
            Text(user.fullName, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp))
            Text(
                "${trips.size} trip(s) · ${invitations.size} invitation(s)",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        SectionHeader("Personal details")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextInput("First name", firstName, { firstName = it; saved = false }, errors["firstName"], Modifier.weight(1f))
            TextInput("Last name", lastName, { lastName = it; saved = false }, errors["lastName"], Modifier.weight(1f))
        }
        TextInput("Email", email, { email = it; saved = false }, errors["email"], keyboard = KeyboardType.Email)
        TextInput("Phone", phone, { phone = it; saved = false }, errors["phone"], keyboard = KeyboardType.Phone, helper = "Members of your shared trips can see this")
        Button(
            onClick = {
                errors = auth.updateProfile(firstName, lastName, email, phone)
                saved = errors.isEmpty()
            },
            enabled = changed,
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (saved && !changed) "Saved" else "Save changes") }

        SectionHeader("Your trips")
        trips.forEach { trip ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenTrip(trip.id) }
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    TripPhoto(
                        PhotoMatcher.photoFor(trip.coverPhoto, trip.destination),
                        Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(trip.name, style = MaterialTheme.typography.titleSmall)
                        val role = if (Permissions.roleOf(trip, user.id) == Role.ORGANIZER) "Organizer" else "Member"
                        Text("${trip.destination} · ${formatDateRange(trip.startDate, trip.endDate)} · $role", style = MaterialTheme.typography.bodySmall)
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                }
            }
        }

        // NFR-8: fill the app with 20 trips and 100 activities, then time how fast each screen opens.
        SectionHeader("Testing")
        Text(
            "Adds ${SampleData.TRIP_COUNT} sample trips with ${SampleData.TRIP_COUNT * SampleData.ACTIVITIES_PER_TRIP} activities to your account. Your own trips aren't changed.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { confirmSample = true }, modifier = Modifier.weight(1f)) { Text("Load sample data") }
            OutlinedButton(
                onClick = { vm.removeSampleData() },
                enabled = trips.any { SampleData.isSample(it) },
                modifier = Modifier.weight(1f)
            ) { Text("Remove sample data") }
        }
    }

    if (confirmSample) {
        ConfirmDialog(
            title = "Load sample data?",
            text = "${SampleData.TRIP_COUNT} sample trips will be added to your account. Use Remove sample data to delete them afterwards.",
            confirmLabel = "Load",
            onConfirm = { vm.loadSampleData(); confirmSample = false },
            onDismiss = { confirmSample = false }
        )
    }
}
