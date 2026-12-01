package com.travelplanner.logic

import com.travelplanner.data.Accommodation
import com.travelplanner.data.Activity
import com.travelplanner.data.Expense
import com.travelplanner.data.ExpenseCategory
import com.travelplanner.data.Transport
import com.travelplanner.data.TransportType
import com.travelplanner.data.Trip

// Shared sample data for the tests: the Toronto trip from the mockups.
object TestData {
    const val ORGANIZER = "sam"
    const val MEMBER = "priya"
    const val OUTSIDER = "jordan"

    fun trip(
        activities: List<Activity> = emptyList(),
        expenses: List<Expense> = emptyList(),
        budgetCents: Long? = 100_000
    ) = Trip(
        id = "toronto",
        name = "Toronto & Montreal",
        destination = "Toronto",
        startDate = "2027-06-01",
        endDate = "2027-06-10",
        travelers = 3,
        ownerId = ORGANIZER,
        memberIds = listOf(MEMBER),
        activities = activities,
        budgetCents = budgetCents,
        expenses = expenses
    )

    fun activity(id: String, date: String, start: String, end: String? = null) =
        Activity(id = id, title = id, date = date, startTime = start, endTime = end)

    fun expense(cents: Long, category: ExpenseCategory, addedBy: String = ORGANIZER) =
        Expense(amountCents = cents, category = category, date = "2027-06-01", addedBy = addedBy)

    fun stay(checkIn: String, checkOut: String) =
        Accommodation(name = "Hotel Le Germain", address = "75 Bremner Blvd", checkIn = checkIn, checkOut = checkOut, addedBy = ORGANIZER)

    fun flight(departure: String, arrival: String) =
        Transport(type = TransportType.FLIGHT, provider = "Air Canada", fromLocation = "YYT", toLocation = "YYZ", departure = departure, arrival = arrival, addedBy = ORGANIZER)
}
