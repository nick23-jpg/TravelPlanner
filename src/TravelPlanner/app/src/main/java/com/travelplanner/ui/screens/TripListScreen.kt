package com.travelplanner.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.travelplanner.data.Role
import com.travelplanner.data.Trip
import com.travelplanner.data.User
import com.travelplanner.logic.Permissions
import com.travelplanner.logic.PhotoMatcher
import com.travelplanner.logic.TripRules
import com.travelplanner.ui.TripViewModel
import com.travelplanner.ui.components.Avatar
import com.travelplanner.ui.components.Banner
import com.travelplanner.ui.components.SectionHeader
import com.travelplanner.ui.components.TripPhoto
import com.travelplanner.ui.formatDateRange
import com.travelplanner.ui.travelersLabel
import java.time.LocalDate

// Home: invitations (FR-5.2) and every trip the user is on, upcoming first (FR-1.5), each with
// its cover photo (FR-1.7). Shared trips show who organizes them.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripListScreen(
    vm: TripViewModel,
    user: User,
    onAddTrip: () -> Unit,
    onOpenTrip: (String) -> Unit,
    onOpenAccount: () -> Unit
) {
    val trips by vm.myTrips.collectAsState()
    val invitations by vm.invitations.collectAsState()
    val loadFailed by vm.dataLoadFailed.collectAsState()
    val today = LocalDate.now()
    val upcomingCount = trips.count { it.endDate >= today.toString() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Hi, ${user.firstName}", style = MaterialTheme.typography.titleLarge)
                        Text(
                            if (upcomingCount == 1) "1 trip coming up" else "$upcomingCount trips coming up",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onOpenAccount) { Avatar(user.initials, size = 36.dp) }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddTrip,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("New trip") }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (loadFailed) {
                item {
                    Banner(
                        "Some saved data couldn't be read. The last backup was loaded where there was one, and the damaged file was kept on the phone.",
                        MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
            items(invitations, key = { "invite-" + it.id }) { trip ->
                InvitationCard(trip, organizer = vm.user(trip.ownerId), onAccept = { vm.acceptInvite(trip.id) }, onDecline = { vm.declineInvite(trip.id) })
            }
            if (trips.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(vertical = 64.dp), contentAlignment = Alignment.Center) {
                        Text(
                            "No trips yet. Tap New trip to plan your first one.",
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                item { SectionHeader("Your trips") }
                items(trips, key = { it.id }) { trip ->
                    val role = Permissions.roleOf(trip, user.id)
                    TripCard(
                        trip = trip,
                        status = TripRules.statusLabel(trip, today),
                        sharedBy = if (role == Role.MEMBER) vm.user(trip.ownerId)?.firstName else null,
                        onClick = { onOpenTrip(trip.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TripCard(trip: Trip, status: String, sharedBy: String?, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(190.dp)
        ) {
            TripPhoto(PhotoMatcher.photoFor(trip.coverPhoto, trip.destination), Modifier.fillMaxSize())
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xB3000000))))
            )
            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill(status)
                if (sharedBy != null) Pill("Shared by $sharedBy")
            }
            Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                Text(trip.name, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${trip.destination} · ${formatDateRange(trip.startDate, trip.endDate)} · ${travelersLabel(trip.travelers)}",
                    style = MaterialTheme.typography.bodyMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun Pill(text: String) {
    Surface(color = Color.White, shape = RoundedCornerShape(50)) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = Color.Black, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
    }
}

// FR-5.2: accept or decline an invitation.
@Composable
private fun InvitationCard(trip: Trip, organizer: User?, onAccept: () -> Unit, onDecline: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .padding(8.dp)
            ) { Icon(Icons.Outlined.Group, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Invitation from ${organizer?.fullName ?: "someone"}", style = MaterialTheme.typography.labelMedium)
                Text(trip.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("${trip.destination} · ${formatDateRange(trip.startDate, trip.endDate)}", style = MaterialTheme.typography.bodySmall)
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDecline) { Text("Decline") }
                    Button(onClick = onAccept) { Text("Accept") }
                }
            }
        }
    }
}
