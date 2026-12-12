package com.travelplanner.data

import kotlinx.serialization.Serializable
import java.util.UUID

// Everything the app stores is one of these classes. kotlinx.serialization turns them into
// JSON (FR-7.1). Every new field has a default value, so trips saved by Iteration 1 still load.
//
// Dates are stored as "yyyy-MM-dd", times as "HH:mm" and date-times as "yyyy-MM-ddTHH:mm".
// In those formats, comparing the text also compares the time order, so sorting is simple.
// Money is stored in cents (Long), never as a Double, so totals never pick up rounding errors.

fun newId(): String = UUID.randomUUID().toString()

// ---------- Accounts (FR-8) ----------

@Serializable
data class User(
    val id: String = newId(),
    val firstName: String,
    val lastName: String,
    val email: String,
    val phone: String = "",
    // NFR-14: only salted hashes are stored, never the password or answer itself.
    val passwordHash: String,
    val passwordSalt: String,
    val securityQuestion: String,
    val securityAnswerHash: String,
    val securityAnswerSalt: String
) {
    val fullName: String get() = "$firstName $lastName"
    val initials: String get() = "${firstName.take(1)}${lastName.take(1)}".uppercase()
}

@Serializable
data class Session(val userId: String? = null)

// ---------- Trips (FR-1) ----------

@Serializable
enum class Role { ORGANIZER, MEMBER }

@Serializable
data class Trip(
    val id: String = newId(),
    val name: String,
    val destination: String,
    val startDate: String,
    val endDate: String,
    val travelers: Int,
    val description: String = "",
    // FR-1.7: null means "pick a photo automatically from the destination".
    val coverPhoto: String? = null,
    // FR-5: who is on the trip. The owner is the Organizer; everyone in memberIds is a Member.
    val ownerId: String = "",
    val memberIds: List<String> = emptyList(),
    val invitedIds: List<String> = emptyList(),
    // FR-5.2 / US-10: people who declined, so the Organizer can see the answer.
    val declinedIds: List<String> = emptyList(),
    val stops: List<Stop> = emptyList(),
    val activities: List<Activity> = emptyList(),
    // FR-3.1: no budget until the Organizer sets one.
    val budgetCents: Long? = null,
    val currency: String = "CAD",
    val expenses: List<Expense> = emptyList(),
    val accommodations: List<Accommodation> = emptyList(),
    val transports: List<Transport> = emptyList(),
    val notes: String = "",
    val emergencyContacts: List<EmergencyContact> = emptyList(),
    val responsibilities: List<Responsibility> = emptyList()
)

// FR-1.6: an extra destination inside the trip.
@Serializable
data class Stop(
    val id: String = newId(),
    val name: String,
    val arrivalDate: String,
    val departureDate: String
)

// ---------- Itinerary (FR-2) ----------

@Serializable
data class Activity(
    val id: String = newId(),
    val title: String,
    val date: String,
    val startTime: String,
    val endTime: String? = null,
    val location: String = "",
    val notes: String = ""
)

// ---------- Budget (FR-3) ----------

@Serializable
enum class ExpenseCategory(val label: String) {
    TRANSPORTATION("Transportation"),
    ACCOMMODATION("Accommodation"),
    FOOD("Food"),
    ACTIVITIES("Activities"),
    OTHER("Other")
}

@Serializable
data class Expense(
    val id: String = newId(),
    val amountCents: Long,
    val category: ExpenseCategory,
    val date: String,
    val note: String = "",
    // FR-5.3: who added it decides who may edit or delete it.
    val addedBy: String = ""
)

// ---------- Bookings and travel information (FR-4) ----------

@Serializable
data class Accommodation(
    val id: String = newId(),
    val name: String,
    val address: String,
    val checkIn: String,
    val checkOut: String,
    val confirmation: String = "",
    val addedBy: String = ""
)

@Serializable
enum class TransportType(val label: String) {
    FLIGHT("Flight"),
    TRAIN("Train"),
    BUS("Bus"),
    CAR_RENTAL("Car rental"),
    OTHER("Other")
}

@Serializable
data class Transport(
    val id: String = newId(),
    val type: TransportType,
    val provider: String,
    val fromLocation: String,
    val toLocation: String,
    val departure: String,
    val arrival: String,
    val confirmation: String = "",
    val addedBy: String = ""
)

@Serializable
data class EmergencyContact(
    val id: String = newId(),
    val name: String,
    val phone: String,
    val relationship: String
)

// ---------- Group planning (FR-5.6) ----------

@Serializable
data class Responsibility(
    val id: String = newId(),
    val title: String,
    val assigneeId: String,
    // Optional link to an itinerary activity ("a task, or an activity").
    val activityId: String? = null,
    val done: Boolean = false
)
