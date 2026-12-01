package com.travelplanner.logic

import com.travelplanner.data.Accommodation
import com.travelplanner.data.Transport
import com.travelplanner.data.Trip
import com.travelplanner.data.newId
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

// FR-4.6: when a new trip goes somewhere the user has been before, offer to copy that trip's
// stays and transportation. Copied dates move by the gap between the two trips' start dates,
// so a hotel booked for "day 1 to day 4" lands on day 1 to day 4 of the new trip.
object BookingCopier {

    // The most recent other trip of this user to the same destination that has any bookings.
    fun findPreviousTrip(myTrips: List<Trip>, destination: String, excludeTripId: String? = null): Trip? {
        val target = destination.trim().lowercase()
        if (target.isEmpty()) return null
        return myTrips
            .filter { it.id != excludeTripId }
            .filter { trip ->
                trip.destination.trim().lowercase() == target ||
                    trip.stops.any { it.name.trim().lowercase() == target }
            }
            .filter { it.accommodations.isNotEmpty() || it.transports.isNotEmpty() }
            .maxByOrNull { it.startDate }
    }

    fun copy(from: Trip, toStartDate: String, addedBy: String): Pair<List<Accommodation>, List<Transport>> {
        val shift = ChronoUnit.DAYS.between(LocalDate.parse(from.startDate), LocalDate.parse(toStartDate))
        val stays = from.accommodations.map {
            it.copy(
                id = newId(),
                checkIn = shiftDate(it.checkIn, shift),
                checkOut = shiftDate(it.checkOut, shift),
                addedBy = addedBy
            )
        }
        val rides = from.transports.map {
            it.copy(
                id = newId(),
                departure = shiftDateTime(it.departure, shift),
                arrival = shiftDateTime(it.arrival, shift),
                addedBy = addedBy
            )
        }
        return stays to rides
    }

    private fun shiftDate(date: String, days: Long): String = LocalDate.parse(date).plusDays(days).toString()

    private fun shiftDateTime(dateTime: String, days: Long): String =
        LocalDateTime.parse(dateTime).plusDays(days).toString().take(16)
}
