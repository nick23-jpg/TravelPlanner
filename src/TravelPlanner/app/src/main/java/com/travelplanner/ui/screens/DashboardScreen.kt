package com.travelplanner.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Hotel
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Luggage
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.travelplanner.logic.Booking
import com.travelplanner.logic.BudgetCalculator
import com.travelplanner.logic.Permissions
import com.travelplanner.logic.PhotoMatcher
import com.travelplanner.logic.TripRules
import com.travelplanner.ui.Routes
import com.travelplanner.ui.TripTab
import com.travelplanner.ui.TripViewModel
import com.travelplanner.ui.components.Avatar
import com.travelplanner.ui.components.Banner
import com.travelplanner.ui.components.EmptyState
import com.travelplanner.ui.components.IconTile
import com.travelplanner.ui.components.SectionHeader
import com.travelplanner.ui.components.TripPhoto
import com.travelplanner.ui.components.TripTabScaffold
import com.travelplanner.ui.formatDateRange
import com.travelplanner.ui.formatDateTime
import com.travelplanner.ui.formatMoney
import com.travelplanner.ui.formatShortDate
import com.travelplanner.ui.formatTime
import com.travelplanner.ui.theme.CatAccommodation
import com.travelplanner.ui.theme.CatTransportation
import com.travelplanner.ui.travelersLabel
import java.time.LocalDate
import java.time.LocalDateTime

// FR-6.1: one screen that sums up the trip. FR-6.2: every section opens its own screen.
@Composable
fun DashboardScreen(vm: TripViewModel, tripId: String, nav: NavController) {
    val trips by vm.myTrips.collectAsState()
    val userId by vm.currentUserId.collectAsState()
    val trip = trips.find { it.id == tripId } ?: return
    val organizer = Permissions.isOrganizer(trip, userId)
    val now = LocalDateTime.now()
    val nextUp = TripRules.nextActivities(trip, now)
    val bookings = TripRules.upcomingBookings(trip, now)
    val days = TripRules.daysUntil(trip, LocalDate.now())

    TripTabScaffold(tab = TripTab.DASHBOARD, tripId = tripId, navController = nav, title = null) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(bottom = padding.calculateBottomPadding())
                .verticalScroll(rememberScrollState())
        ) {
            // Header: photo, name, dates, days to go, people on the trip
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(300.dp)
            ) {
                TripPhoto(PhotoMatcher.photoFor(trip.coverPhoto, trip.destination), Modifier.fillMaxSize())
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color(0x66000000), Color.Transparent, Color(0xCC000000))))
                )
                Row(
                    Modifier
                        .statusBarsPadding()
                        .padding(8.dp)
                        .fillMaxWidth()
                ) {
                    RoundIconButton(Icons.AutoMirrored.Filled.ArrowBack, "Back to my trips") { nav.popBackStack() }
                    Spacer(Modifier.weight(1f))
                    if (organizer) {
                        RoundIconButton(Icons.Outlined.Image, "Change cover photo") { nav.navigate(Routes.coverPhoto(tripId)) }
                        Spacer(Modifier.width(8.dp))
                        RoundIconButton(Icons.Outlined.Edit, "Edit trip") { nav.navigate(Routes.tripForm(tripId)) }
                    }
                }
                Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                    Pill(
                        when {
                            days > 1 -> "In $days days"
                            days == 1L -> "Tomorrow"
                            LocalDate.now().isAfter(LocalDate.parse(trip.endDate)) -> "Past trip"
                            else -> "Happening now"
                        }
                    )
                    Text(trip.name, style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${formatDateRange(trip.startDate, trip.endDate)} · ${travelersLabel(trip.travelers)}",
                            color = Color.White, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f)
                        )
                        Permissions.peopleOn(trip).take(4).forEach { id ->
                            vm.user(id)?.let { Avatar(it.initials, size = 28.dp) }
                        }
                    }
                }
            }

            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (trip.stops.isNotEmpty()) {
                    Text(
                        "Stops: " + trip.stops.joinToString(" → ") { it.name },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clickable { nav.navigate(Routes.stops(tripId)) }
                    )
                }
                if (BudgetCalculator.isOverBudget(trip)) {
                    Banner(
                        "You're over budget by ${formatMoney(-(BudgetCalculator.remaining(trip) ?: 0L), trip.currency)}",
                        MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer, Icons.Outlined.WarningAmber
                    )
                }

                // Budget and bookings summary tiles
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val budget = trip.budgetCents
                    SummaryTile(
                        title = "Budget",
                        icon = Icons.Outlined.AccountBalanceWallet,
                        big = if (budget == null) "Not set" else formatMoney(BudgetCalculator.remaining(trip) ?: 0L, trip.currency) + " left",
                        small = if (budget == null) "Tap to set one" else "${formatMoney(BudgetCalculator.totalSpent(trip), trip.currency)} of ${formatMoney(budget, trip.currency)}",
                        progress = if (budget == null) null else BudgetCalculator.fractionUsed(trip),
                        container = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.weight(1f)
                    ) { nav.navigate(Routes.tab(tripId, TripTab.BUDGET)) }
                    SummaryTile(
                        title = "Bookings",
                        icon = Icons.Outlined.Luggage,
                        big = "${TripRules.bookingCount(trip)} saved",
                        small = bookings.firstOrNull()?.let { "Next: " + bookingTitle(it) } ?: "Nothing coming up",
                        progress = null,
                        container = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.weight(1f)
                    ) { nav.navigate(Routes.tab(tripId, TripTab.BOOKINGS)) }
                }

                // Next 3 activities
                SectionHeader("Next up") {
                    TextButton(onClick = { nav.navigate(Routes.tab(tripId, TripTab.ITINERARY)) }) {
                        Text("Itinerary")
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                    }
                }
                if (nextUp.isEmpty()) EmptyState("No upcoming activities.")
                nextUp.forEach { activity ->
                    DashboardRow(
                        icon = Icons.Outlined.Place,
                        tint = MaterialTheme.colorScheme.primary,
                        title = activity.title,
                        subtitle = formatShortDate(activity.date) + " · " + formatTime(activity.startTime) +
                            (if (activity.location.isNotBlank()) " · " + activity.location else "")
                    ) { nav.navigate(Routes.tab(tripId, TripTab.ITINERARY)) }
                }

                // Upcoming bookings
                SectionHeader("Upcoming bookings") {
                    TextButton(onClick = { nav.navigate(Routes.tab(tripId, TripTab.BOOKINGS)) }) {
                        Text("Bookings")
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                    }
                }
                if (bookings.isEmpty()) EmptyState("No bookings coming up.")
                bookings.forEach { booking ->
                    when (booking) {
                        is Booking.Stay -> DashboardRow(
                            Icons.Outlined.Hotel, CatAccommodation, booking.stay.name,
                            "Check in ${formatShortDate(booking.stay.checkIn)} · ${TripRules.nights(booking.stay)} nights"
                        ) { nav.navigate(Routes.tab(tripId, TripTab.BOOKINGS)) }
                        is Booking.Ride -> DashboardRow(
                            Icons.Outlined.Flight, CatTransportation, "${booking.ride.provider} · ${booking.ride.type.label}",
                            "${formatDateTime(booking.ride.departure)} · ${booking.ride.fromLocation} → ${booking.ride.toLocation}"
                        ) { nav.navigate(Routes.tab(tripId, TripTab.BOOKINGS)) }
                    }
                }
            }
        }
    }
}

private fun bookingTitle(booking: Booking): String = when (booking) {
    is Booking.Stay -> booking.stay.name
    is Booking.Ride -> "${booking.ride.provider}, ${formatShortDate(booking.ride.departure.take(10))}"
}

@Composable
private fun RoundIconButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .clip(CircleShape)
            .background(Color(0xCCFFFFFF))
    ) { Icon(icon, contentDescription = description, tint = Color.Black) }
}

@Composable
private fun SummaryTile(
    title: String, icon: ImageVector, big: String, small: String, progress: Float?,
    container: Color, modifier: Modifier, onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = container),
        shape = RoundedCornerShape(24.dp),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                Icon(icon, contentDescription = null)
            }
            Text(big, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(small, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (progress != null) {
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .clip(RoundedCornerShape(50))
                )
            }
        }
    }
}

@Composable
private fun DashboardRow(icon: ImageVector, tint: Color, title: String, subtitle: String, onClick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconTile(icon, tint)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
