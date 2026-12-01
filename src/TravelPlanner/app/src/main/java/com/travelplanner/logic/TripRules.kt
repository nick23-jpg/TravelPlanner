package com.travelplanner.logic

import com.travelplanner.data.Accommodation
import com.travelplanner.data.Activity
import com.travelplanner.data.Transport
import com.travelplanner.data.Trip
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit

// Rules about time: the itinerary, the dashboard and the trip list all use these.
object TripRules {

    // An activity with no end time is treated as lasting this long when checking overlaps.
    const val DEFAULT_ACTIVITY_MINUTES = 60L

    // FR-1.5: upcoming trips first (soonest at the top), then past trips (most recent first).
    fun sortTrips(trips: List<Trip>, today: LocalDate): List<Trip> {
        val todayText = today.toString()
        val (upcoming, past) = trips.partition { it.endDate >= todayText }
        return upcoming.sortedBy { it.startDate } + past.sortedByDescending { it.startDate }
    }

    // FR-2.3: activities grouped by day, each day sorted by start time.
    fun groupByDay(activities: List<Activity>): Map<String, List<Activity>> =
        activities.sortedWith(compareBy({ it.date }, { it.startTime })).groupBy { it.date }

    // FR-2.5: other activities on the same day whose time range overlaps this one.
    fun overlaps(candidate: Activity, existing: List<Activity>): List<Activity> {
        val (start, end) = range(candidate)
        return existing.filter { other ->
            if (other.id == candidate.id || other.date != candidate.date) return@filter false
            val (otherStart, otherEnd) = range(other)
            start < otherEnd && otherStart < end
        }.sortedBy { it.startTime }
    }

    private fun range(activity: Activity): Pair<LocalTime, LocalTime> {
        val start = LocalTime.parse(activity.startTime)
        val end = activity.endTime?.let { LocalTime.parse(it) }
            ?: start.plusMinutes(DEFAULT_ACTIVITY_MINUTES).let { if (it < start) LocalTime.MAX else it }
        return start to end
    }

    // FR-6.1: days until departure (0 on the first day, negative once it has started).
    fun daysUntil(trip: Trip, today: LocalDate): Long =
        ChronoUnit.DAYS.between(today, LocalDate.parse(trip.startDate))

    fun statusLabel(trip: Trip, today: LocalDate): String {
        val days = daysUntil(trip, today)
        return when {
            today.isAfter(LocalDate.parse(trip.endDate)) -> "Past trip"
            days > 1 -> "In $days days"
            days == 1L -> "Tomorrow"
            else -> "Happening now"
        }
    }

    // FR-6.1: the next activities from now on (the first ones, if the trip hasn't started).
    fun nextActivities(trip: Trip, now: LocalDateTime, count: Int = 3): List<Activity> =
        trip.activities
            .filter { LocalDateTime.parse("${it.date}T${it.startTime}") >= now }
            .sortedWith(compareBy({ it.date }, { it.startTime }))
            .take(count)

    // FR-6.1: stays and transportation that haven't finished yet, soonest first.
    fun upcomingBookings(trip: Trip, now: LocalDateTime, count: Int = 3): List<Booking> {
        val today = now.toLocalDate().toString()
        val nowText = now.toString().take(16)
        val stays = trip.accommodations.filter { it.checkOut >= today }.map { Booking.Stay(it) }
        val rides = trip.transports.filter { it.arrival >= nowText }.map { Booking.Ride(it) }
        return (stays + rides).sortedBy { it.startsAt }.take(count)
    }

    fun bookingCount(trip: Trip): Int = trip.accommodations.size + trip.transports.size

    fun nights(stay: Accommodation): Long =
        ChronoUnit.DAYS.between(LocalDate.parse(stay.checkIn), LocalDate.parse(stay.checkOut))
}

// A stay or a ride, so the dashboard can list both kinds of booking together in time order.
sealed class Booking {
    abstract val startsAt: String

    data class Stay(val stay: Accommodation) : Booking() {
        override val startsAt: String get() = stay.checkIn + "T00:00"
    }

    data class Ride(val ride: Transport) : Booking() {
        override val startsAt: String get() = ride.departure
    }
}
