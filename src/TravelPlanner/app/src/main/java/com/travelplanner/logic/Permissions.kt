package com.travelplanner.logic

import com.travelplanner.data.Responsibility
import com.travelplanner.data.Role
import com.travelplanner.data.Trip

// Who may see and change what (FR-5.3, FR-5.4, NFR-13).
// Screens use these to hide controls, and the ViewModel checks them again before saving,
// so a hidden button is never the only thing stopping a change.
object Permissions {

    // FR-5.3: everyone on a trip has exactly one role. null means "not on this trip".
    fun roleOf(trip: Trip, userId: String?): Role? = when {
        userId == null -> null
        trip.ownerId == userId -> Role.ORGANIZER
        userId in trip.memberIds -> Role.MEMBER
        else -> null
    }

    // NFR-13: only people on the trip can open or list it.
    fun canView(trip: Trip, userId: String?): Boolean = roleOf(trip, userId) != null

    fun isOrganizer(trip: Trip, userId: String?): Boolean = roleOf(trip, userId) == Role.ORGANIZER

    // Trip details, stops, itinerary, budget, travel info, members and responsibilities (FR-5.4).
    fun canEditTrip(trip: Trip, userId: String?): Boolean = isOrganizer(trip, userId)

    // FR-5.3: Members may add accommodation, transportation and expenses.
    fun canAddEntries(trip: Trip, userId: String?): Boolean = canView(trip, userId)

    // FR-5.3 and FR-5.4: Members may edit or delete only the entries they added.
    fun canEditEntry(trip: Trip, userId: String?, addedBy: String): Boolean =
        isOrganizer(trip, userId) || (canView(trip, userId) && addedBy == userId)

    // FR-5.6: the assignee marks their own responsibility done; the Organizer can too.
    fun canToggleResponsibility(trip: Trip, userId: String?, responsibility: Responsibility): Boolean =
        isOrganizer(trip, userId) || (canView(trip, userId) && responsibility.assigneeId == userId)

    // Everyone on the trip: the Organizer first, then the Members (FR-5.7).
    fun peopleOn(trip: Trip): List<String> = listOf(trip.ownerId) + trip.memberIds
}
