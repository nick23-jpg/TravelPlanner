package com.travelplanner.logic

import com.travelplanner.data.Trip

// Inviting people to a trip and answering invitations (FR-5.1, FR-5.2, US-10).
// The ViewModel finds the accounts and saves the trip; the rules live here so they can be unit tested.
object Invitations {

    sealed class InviteResult {
        data class Sent(val trip: Trip) : InviteResult()
        data class Refused(val message: String) : InviteResult()
    }

    // FR-5.1: someone who declined earlier can be invited again; their "Declined" status is cleared.
    fun invite(trip: Trip, inviteeId: String, inviteeFirstName: String): InviteResult = when {
        inviteeId == trip.ownerId -> InviteResult.Refused("You're already the Organizer of this trip")
        inviteeId in trip.memberIds -> InviteResult.Refused("$inviteeFirstName is already on this trip")
        inviteeId in trip.invitedIds -> InviteResult.Refused("$inviteeFirstName has already been invited")
        else -> InviteResult.Sent(
            trip.copy(invitedIds = trip.invitedIds + inviteeId, declinedIds = trip.declinedIds - inviteeId)
        )
    }

    // FR-5.2: accepting makes the user a Member. Declining keeps a record so the Organizer
    // sees that the invitation was declined (US-10). Returns null when there was no invitation.
    fun answer(trip: Trip, userId: String, accept: Boolean): Trip? {
        if (userId !in trip.invitedIds) return null
        return trip.copy(
            invitedIds = trip.invitedIds - userId,
            memberIds = if (accept) trip.memberIds + userId else trip.memberIds,
            declinedIds = if (accept) trip.declinedIds - userId else (trip.declinedIds - userId) + userId
        )
    }

    // The Organizer clears a "Declined" line from the Members screen.
    fun dismissDeclined(trip: Trip, userId: String): Trip = trip.copy(declinedIds = trip.declinedIds - userId)
}
