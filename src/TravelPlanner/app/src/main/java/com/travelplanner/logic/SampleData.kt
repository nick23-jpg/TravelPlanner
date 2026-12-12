package com.travelplanner.logic

import com.travelplanner.data.Activity
import com.travelplanner.data.Expense
import com.travelplanner.data.ExpenseCategory
import com.travelplanner.data.Trip
import java.time.LocalDate

// NFR-8 test data: 20 trips with 100 activities in total, owned by the signed-in user.
// Loaded from the Account screen, then each screen is timed (it must open within 1 second).
// Every sample trip's id starts with SAMPLE_PREFIX, so "Remove sample data" deletes only these.
object SampleData {

    const val SAMPLE_PREFIX = "sample-"
    const val TRIP_COUNT = 20
    const val ACTIVITIES_PER_TRIP = 5

    private val destinations = listOf(
        "Toronto", "New York", "London", "Barcelona", "Venice", "Berlin", "Kyoto", "Beijing", "Bali", "Rio de Janeiro",
        "Doha", "Montreal", "Tokyo", "Madrid", "Rome", "Munich", "Osaka", "Shanghai", "Cancun", "Vancouver"
    )
    private val activityTitles = listOf("City walking tour", "Museum visit", "Lunch downtown", "Boat cruise", "Dinner reservation")
    private val startTimes = listOf("09:00", "11:00", "13:00", "15:30", "19:00")

    fun isSample(trip: Trip): Boolean = trip.id.startsWith(SAMPLE_PREFIX)

    // Half the trips are in the past and half upcoming, so both parts of the trip list are filled.
    fun trips(ownerId: String, today: LocalDate): List<Trip> = (0 until TRIP_COUNT).map { i ->
        val start = today.plusDays((i - TRIP_COUNT / 2) * 21L)
        val end = start.plusDays(4)
        val activities = (0 until ACTIVITIES_PER_TRIP).map { a ->
            Activity(
                id = "$SAMPLE_PREFIX$i-act-$a",
                title = activityTitles[a],
                date = start.plusDays(a.toLong() % 5).toString(),
                startTime = startTimes[a],
                endTime = null,
                location = destinations[i]
            )
        }
        val expenses = ExpenseCategory.values().mapIndexed { c, category ->
            Expense(
                id = "$SAMPLE_PREFIX$i-exp-$c",
                amountCents = 2_500L * (c + 1),
                category = category,
                date = start.toString(),
                note = "Sample ${category.label.lowercase()}",
                addedBy = ownerId
            )
        }
        Trip(
            id = "$SAMPLE_PREFIX$i",
            name = "Sample trip ${i + 1}: ${destinations[i]}",
            destination = destinations[i],
            startDate = start.toString(),
            endDate = end.toString(),
            travelers = 1 + i % 4,
            ownerId = ownerId,
            activities = activities,
            budgetCents = 100_000L,
            expenses = expenses
        )
    }
}
