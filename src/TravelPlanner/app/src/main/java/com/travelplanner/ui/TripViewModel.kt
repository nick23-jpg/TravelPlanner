package com.travelplanner.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.travelplanner.TravelPlannerApplication
import com.travelplanner.data.Accommodation
import com.travelplanner.data.Activity
import com.travelplanner.data.EmergencyContact
import com.travelplanner.data.Expense
import com.travelplanner.data.ExpenseCategory
import com.travelplanner.data.Responsibility
import com.travelplanner.data.Stop
import com.travelplanner.data.Transport
import com.travelplanner.data.TransportType
import com.travelplanner.data.Trip
import com.travelplanner.data.User
import com.travelplanner.data.newId
import com.travelplanner.logic.BookingCopier
import com.travelplanner.logic.BudgetCalculator
import com.travelplanner.logic.Errors
import com.travelplanner.logic.Invitations
import com.travelplanner.logic.Money
import com.travelplanner.logic.Permissions
import com.travelplanner.logic.SampleData
import com.travelplanner.logic.TripRules
import com.travelplanner.logic.Validation
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

// The result of a save: the errors to show, and the id of what was saved when it worked.
data class SaveResult(val errors: Errors, val id: String? = null) {
    val ok: Boolean get() = errors.isEmpty()
}

// The result of saving an activity: errors, or the activities it overlaps (FR-2.5).
data class ActivityResult(val errors: Errors = emptyMap(), val overlaps: List<Activity> = emptyList(), val saved: Boolean = false)

// The result of saving an expense: errors, or whether the trip is now over budget (US-07).
data class ExpenseResult(val errors: Errors = emptyMap(), val overBudget: Boolean = false)

private val NOT_ALLOWED: Errors = mapOf("form" to "Only the trip's Organizer can change this")

// Holds the trips for every trip screen. Screens call these functions; nothing on screen touches
// files or makes decisions. Each function validates the input, checks the user's role, then saves.
class TripViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as TravelPlannerApplication).container
    private val repo = container.trips

    val currentUserId: StateFlow<String?> = container.session.userId
    val users: StateFlow<List<User>> = container.users.users

    // NFR-13: only trips the signed-in user is on. FR-1.5: sorted upcoming first.
    val myTrips: StateFlow<List<Trip>> = combine(repo.trips, currentUserId) { all, userId ->
        TripRules.sortTrips(all.filter { Permissions.canView(it, userId) }, LocalDate.now())
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // FR-5.2: trips the signed-in user has been invited to and hasn't answered yet.
    val invitations: StateFlow<List<Trip>> = combine(repo.trips, currentUserId) { all, userId ->
        if (userId == null) emptyList() else all.filter { userId in it.invitedIds }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // True when trips.json or users.json was damaged and couldn't be read (NFR-6).
    val dataLoadFailed: StateFlow<Boolean> = currentUserId.map { repo.loadFailed || container.users.loadFailed }
        .stateIn(viewModelScope, SharingStarted.Eagerly, repo.loadFailed || container.users.loadFailed)

    private val me: String? get() = currentUserId.value

    fun user(id: String): User? = container.users.getUser(id)

    private fun trip(id: String): Trip? = repo.getTrip(id)?.takeIf { Permissions.canView(it, me) }

    // ---------- Trips (FR-1.1 to FR-1.4, FR-1.7, FR-4.6) ----------

    fun saveTrip(
        tripId: String?, name: String, destination: String, startDate: String, endDate: String,
        travelers: String, description: String, coverPhoto: String?, copyBookingsFrom: String?
    ): SaveResult {
        val userId = me ?: return SaveResult(mapOf("form" to "Sign in first"))
        val errors = Validation.trip(name, destination, startDate, endDate, travelers)
        if (errors.isNotEmpty()) return SaveResult(errors)

        val existing = tripId?.let { trip(it) }
        if (existing != null && !Permissions.canEditTrip(existing, userId)) return SaveResult(NOT_ALLOWED)

        var saved = (existing ?: Trip(name = "", destination = "", startDate = "", endDate = "", travelers = 1, ownerId = userId)).copy(
            name = name.trim(),
            destination = destination.trim(),
            startDate = startDate,
            endDate = endDate,
            travelers = travelers.toInt(),
            description = description.trim(),
            coverPhoto = coverPhoto
        )
        // FR-4.6: copy stays and transportation from the earlier trip the user chose.
        val source = copyBookingsFrom?.let { trip(it) }
        if (existing == null && source != null) {
            val (stays, rides) = BookingCopier.copy(source, startDate, userId)
            saved = saved.copy(accommodations = stays, transports = rides)
        }
        repo.saveTrip(saved)
        return SaveResult(emptyMap(), saved.id)
    }

    // FR-4.6: an earlier trip to the same place that has bookings to offer.
    fun previousTripWithBookings(destination: String, excludeTripId: String?): Trip? =
        BookingCopier.findPreviousTrip(myTrips.value, destination, excludeTripId)

    // FR-1.4 (the screen asks for confirmation first)
    fun deleteTrip(tripId: String): Boolean {
        val t = trip(tripId) ?: return false
        if (!Permissions.canEditTrip(t, me)) return false
        repo.deleteTrip(tripId)
        return true
    }

    // FR-1.7: null goes back to the automatic photo.
    fun setCoverPhoto(tripId: String, key: String?) = editTrip(tripId) { it.copy(coverPhoto = key) }

    // ---------- Stops (FR-1.6) ----------

    fun saveStop(tripId: String, stopId: String?, name: String, arrival: String, departure: String): Errors {
        val t = trip(tripId) ?: return NOT_ALLOWED
        if (!Permissions.canEditTrip(t, me)) return NOT_ALLOWED
        val errors = Validation.stop(name, arrival, departure, t.startDate, t.endDate)
        if (errors.isNotEmpty()) return errors
        val stop = Stop(id = stopId ?: newId(), name = name.trim(), arrivalDate = arrival, departureDate = departure)
        repo.saveTrip(t.copy(stops = (t.stops.filter { it.id != stop.id } + stop).sortedBy { it.arrivalDate }))
        return emptyMap()
    }

    fun deleteStop(tripId: String, stopId: String) = editTrip(tripId) { t -> t.copy(stops = t.stops.filter { it.id != stopId }) }

    // ---------- Itinerary (FR-2.1 to FR-2.5) ----------

    // With allowOverlap = false, an overlapping activity is not saved; its overlaps come back so the
    // screen can warn the user. If they choose "Save anyway", the screen calls again with true.
    fun saveActivity(
        tripId: String, activityId: String?, title: String, date: String, startTime: String,
        endTime: String, location: String, notes: String, allowOverlap: Boolean
    ): ActivityResult {
        val t = trip(tripId) ?: return ActivityResult(NOT_ALLOWED)
        if (!Permissions.canEditTrip(t, me)) return ActivityResult(NOT_ALLOWED)
        val errors = Validation.activity(title, date, startTime, endTime, t.startDate, t.endDate)
        if (errors.isNotEmpty()) return ActivityResult(errors)

        val activity = Activity(
            id = activityId ?: newId(), title = title.trim(), date = date, startTime = startTime,
            endTime = endTime.ifEmpty { null }, location = location.trim(), notes = notes.trim()
        )
        val overlaps = TripRules.overlaps(activity, t.activities)
        if (overlaps.isNotEmpty() && !allowOverlap) return ActivityResult(overlaps = overlaps)

        repo.saveTrip(t.copy(activities = t.activities.filter { it.id != activity.id } + activity))
        return ActivityResult(saved = true)
    }

    fun deleteActivity(tripId: String, activityId: String) = editTrip(tripId) { t ->
        t.copy(
            activities = t.activities.filter { it.id != activityId },
            responsibilities = t.responsibilities.map { if (it.activityId == activityId) it.copy(activityId = null) else it }
        )
    }

    // ---------- Budget (FR-3.1, FR-3.2, FR-3.6) ----------

    fun setBudget(tripId: String, amount: String, currency: String): Errors {
        val t = trip(tripId) ?: return NOT_ALLOWED
        if (!Permissions.canEditTrip(t, me)) return NOT_ALLOWED
        val errors = Validation.budget(amount, currency)
        if (errors.isNotEmpty()) return errors
        repo.saveTrip(t.copy(budgetCents = Money.parseCents(amount), currency = currency))
        return emptyMap()
    }

    // US-07: overBudget is true when total spending is over the budget after this save,
    // so the screen can warn and offer "Adjust budget" or "Review expenses".
    fun saveExpense(tripId: String, expenseId: String?, amount: String, category: ExpenseCategory?, date: String, note: String): ExpenseResult {
        val userId = me ?: return ExpenseResult(NOT_ALLOWED)
        val t = trip(tripId) ?: return ExpenseResult(NOT_ALLOWED)
        val existing = expenseId?.let { id -> t.expenses.find { it.id == id } }
        if (existing == null && !Permissions.canAddEntries(t, userId)) return ExpenseResult(NOT_ALLOWED)
        if (existing != null && !Permissions.canEditEntry(t, userId, existing.addedBy)) return ExpenseResult(NOT_ALLOWED)
        val errors = Validation.expense(amount, category, date)
        if (errors.isNotEmpty() || category == null) return ExpenseResult(errors)

        val expense = Expense(
            id = existing?.id ?: newId(),
            amountCents = Money.parseCents(amount) ?: 0,
            category = category,
            date = date,
            note = note.trim(),
            addedBy = existing?.addedBy ?: userId
        )
        val saved = t.copy(expenses = t.expenses.filter { it.id != expense.id } + expense)
        repo.saveTrip(saved)
        return ExpenseResult(overBudget = BudgetCalculator.isOverBudget(saved))
    }

    fun deleteExpense(tripId: String, expenseId: String): Boolean {
        val t = trip(tripId) ?: return false
        val expense = t.expenses.find { it.id == expenseId } ?: return false
        if (!Permissions.canEditEntry(t, me, expense.addedBy)) return false
        repo.saveTrip(t.copy(expenses = t.expenses.filter { it.id != expenseId }))
        return true
    }

    // ---------- Bookings (FR-4.1 to FR-4.4) ----------

    fun saveAccommodation(
        tripId: String, stayId: String?, name: String, address: String,
        checkIn: String, checkOut: String, confirmation: String
    ): Errors {
        val userId = me ?: return NOT_ALLOWED
        val t = trip(tripId) ?: return NOT_ALLOWED
        val existing = stayId?.let { id -> t.accommodations.find { it.id == id } }
        if (existing == null && !Permissions.canAddEntries(t, userId)) return NOT_ALLOWED
        if (existing != null && !Permissions.canEditEntry(t, userId, existing.addedBy)) return NOT_ALLOWED
        val errors = Validation.accommodation(name, address, checkIn, checkOut)
        if (errors.isNotEmpty()) return errors

        val stay = Accommodation(
            id = existing?.id ?: newId(), name = name.trim(), address = address.trim(),
            checkIn = checkIn, checkOut = checkOut, confirmation = confirmation.trim(),
            addedBy = existing?.addedBy ?: userId
        )
        repo.saveTrip(t.copy(accommodations = t.accommodations.filter { it.id != stay.id } + stay))
        return emptyMap()
    }

    fun deleteAccommodation(tripId: String, stayId: String): Boolean {
        val t = trip(tripId) ?: return false
        val stay = t.accommodations.find { it.id == stayId } ?: return false
        if (!Permissions.canEditEntry(t, me, stay.addedBy)) return false
        repo.saveTrip(t.copy(accommodations = t.accommodations.filter { it.id != stayId }))
        return true
    }

    fun saveTransport(
        tripId: String, transportId: String?, type: TransportType, provider: String, from: String, to: String,
        departureDate: String, departureTime: String, arrivalDate: String, arrivalTime: String, confirmation: String
    ): Errors {
        val userId = me ?: return NOT_ALLOWED
        val t = trip(tripId) ?: return NOT_ALLOWED
        val existing = transportId?.let { id -> t.transports.find { it.id == id } }
        if (existing == null && !Permissions.canAddEntries(t, userId)) return NOT_ALLOWED
        if (existing != null && !Permissions.canEditEntry(t, userId, existing.addedBy)) return NOT_ALLOWED
        val errors = Validation.transport(provider, from, to, departureDate, departureTime, arrivalDate, arrivalTime)
        if (errors.isNotEmpty()) return errors

        val ride = Transport(
            id = existing?.id ?: newId(), type = type, provider = provider.trim(),
            fromLocation = from.trim(), toLocation = to.trim(),
            departure = "${departureDate}T$departureTime", arrival = "${arrivalDate}T$arrivalTime",
            confirmation = confirmation.trim(), addedBy = existing?.addedBy ?: userId
        )
        repo.saveTrip(t.copy(transports = t.transports.filter { it.id != ride.id } + ride))
        return emptyMap()
    }

    fun deleteTransport(tripId: String, transportId: String): Boolean {
        val t = trip(tripId) ?: return false
        val ride = t.transports.find { it.id == transportId } ?: return false
        if (!Permissions.canEditEntry(t, me, ride.addedBy)) return false
        repo.saveTrip(t.copy(transports = t.transports.filter { it.id != transportId }))
        return true
    }

    // ---------- Travel information (FR-4.5) ----------

    fun saveNotes(tripId: String, notes: String) = editTrip(tripId) { it.copy(notes = notes.trim()) }

    fun saveContact(tripId: String, contactId: String?, name: String, phone: String, relationship: String): Errors {
        val t = trip(tripId) ?: return NOT_ALLOWED
        if (!Permissions.canEditTrip(t, me)) return NOT_ALLOWED
        val errors = Validation.contact(name, phone, relationship)
        if (errors.isNotEmpty()) return errors
        val contact = EmergencyContact(id = contactId ?: newId(), name = name.trim(), phone = phone.trim(), relationship = relationship.trim())
        repo.saveTrip(t.copy(emergencyContacts = t.emergencyContacts.filter { it.id != contact.id } + contact))
        return emptyMap()
    }

    fun deleteContact(tripId: String, contactId: String) =
        editTrip(tripId) { t -> t.copy(emergencyContacts = t.emergencyContacts.filter { it.id != contactId }) }

    // ---------- Group planning (FR-5.1 to FR-5.8) ----------

    // FR-5.1: returns an error message, or null when the invitation was sent.
    fun invite(tripId: String, email: String): String? {
        val t = trip(tripId) ?: return "Trip not found"
        if (!Permissions.isOrganizer(t, me)) return "Only the Organizer can invite people"
        val invitee = container.users.findByEmail(email) ?: return "No account on this phone uses that email"
        return when (val result = Invitations.invite(t, invitee.id, invitee.firstName)) {
            is Invitations.InviteResult.Refused -> result.message
            is Invitations.InviteResult.Sent -> {
                repo.saveTrip(result.trip)
                null
            }
        }
    }

    // FR-5.2: accepting adds the user as a Member; declining is recorded so the Organizer sees it (US-10).
    fun acceptInvite(tripId: String) = answerInvite(tripId, accept = true)
    fun declineInvite(tripId: String) = answerInvite(tripId, accept = false)

    private fun answerInvite(tripId: String, accept: Boolean) {
        val userId = me ?: return
        val t = repo.getTrip(tripId) ?: return
        Invitations.answer(t, userId, accept)?.let { repo.saveTrip(it) }
    }

    fun cancelInvite(tripId: String, userId: String) = editTrip(tripId) { it.copy(invitedIds = it.invitedIds - userId) }

    fun dismissDeclined(tripId: String, userId: String) = editTrip(tripId) { Invitations.dismissDeclined(it, userId) }

    // FR-5.8: their open responsibilities go back to the Organizer.
    fun removeMember(tripId: String, userId: String) = editTrip(tripId) { t ->
        t.copy(
            memberIds = t.memberIds - userId,
            responsibilities = t.responsibilities.map { if (it.assigneeId == userId) it.copy(assigneeId = t.ownerId) else it }
        )
    }

    // FR-5.6: the Organizer assigns a task (optionally linked to an activity) to someone on the trip.
    fun saveResponsibility(tripId: String, responsibilityId: String?, title: String, assigneeId: String?, activityId: String?): Errors {
        val t = trip(tripId) ?: return NOT_ALLOWED
        if (!Permissions.canEditTrip(t, me)) return NOT_ALLOWED
        val errors = mutableMapOf<String, String>()
        if (title.isBlank()) errors["title"] = "Describe the task"
        if (assigneeId == null || assigneeId !in Permissions.peopleOn(t)) errors["assignee"] = "Choose who it's for"
        if (errors.isNotEmpty() || assigneeId == null) return errors
        val old = responsibilityId?.let { id -> t.responsibilities.find { it.id == id } }
        val item = Responsibility(
            id = old?.id ?: newId(), title = title.trim(), assigneeId = assigneeId,
            activityId = activityId, done = old?.done ?: false
        )
        repo.saveTrip(t.copy(responsibilities = t.responsibilities.filter { it.id != item.id } + item))
        return emptyMap()
    }

    fun toggleResponsibility(tripId: String, responsibilityId: String) {
        val t = trip(tripId) ?: return
        val item = t.responsibilities.find { it.id == responsibilityId } ?: return
        if (!Permissions.canToggleResponsibility(t, me, item)) return
        repo.saveTrip(t.copy(responsibilities = t.responsibilities.map { if (it.id == item.id) it.copy(done = !it.done) else it }))
    }

    fun deleteResponsibility(tripId: String, responsibilityId: String) =
        editTrip(tripId) { t -> t.copy(responsibilities = t.responsibilities.filter { it.id != responsibilityId }) }

    // ---------- Test data (NFR-8) ----------

    // Adds 20 sample trips (100 activities) for the signed-in user, replacing any earlier sample trips.
    fun loadSampleData() {
        val userId = me ?: return
        repo.replaceTrips { all -> all.filterNot { SampleData.isSample(it) } + SampleData.trips(userId, LocalDate.now()) }
    }

    fun removeSampleData() = repo.replaceTrips { all -> all.filterNot { SampleData.isSample(it) } }

    // Organizer-only change to a trip. Does nothing for anyone else.
    private fun editTrip(tripId: String, change: (Trip) -> Trip) {
        val t = trip(tripId) ?: return
        if (!Permissions.canEditTrip(t, me)) return
        repo.saveTrip(change(t))
    }
}
