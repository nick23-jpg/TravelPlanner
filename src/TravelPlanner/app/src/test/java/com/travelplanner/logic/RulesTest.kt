package com.travelplanner.logic

import com.travelplanner.data.ExpenseCategory
import com.travelplanner.data.Responsibility
import com.travelplanner.data.Role
import com.travelplanner.logic.TestData.MEMBER
import com.travelplanner.logic.TestData.ORGANIZER
import com.travelplanner.logic.TestData.OUTSIDER
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class BudgetCalculatorTest {

    private val trip = TestData.trip(
        expenses = listOf(
            TestData.expense(12_000, ExpenseCategory.TRANSPORTATION),
            TestData.expense(6_850, ExpenseCategory.FOOD),
            TestData.expense(4_500, ExpenseCategory.ACTIVITIES),
            TestData.expense(1_650, ExpenseCategory.OTHER)
        ),
        budgetCents = 100_000
    )

    @Test fun `remaining is budget minus total spent (FR-3_3)`() {
        assertEquals(25_000L, BudgetCalculator.totalSpent(trip))
        assertEquals(75_000L, BudgetCalculator.remaining(trip))
    }

    @Test fun `every category has a total, including empty ones (FR-3_4)`() {
        val byCategory = BudgetCalculator.spentByCategory(trip)
        assertEquals(5, byCategory.size)
        assertEquals(6_850L, byCategory[ExpenseCategory.FOOD])
        assertEquals(0L, byCategory[ExpenseCategory.ACCOMMODATION])
    }

    @Test fun `warning only once spending goes over 100 percent (FR-3_5)`() {
        assertFalse(BudgetCalculator.isOverBudget(trip))
        assertFalse(BudgetCalculator.isOverBudget(trip.copy(budgetCents = 25_000)))
        assertTrue(BudgetCalculator.isOverBudget(trip.copy(budgetCents = 24_999)))
    }

    @Test fun `no budget means no remaining and no warning`() {
        val noBudget = trip.copy(budgetCents = null)
        assertNull(BudgetCalculator.remaining(noBudget))
        assertFalse(BudgetCalculator.isOverBudget(noBudget))
        assertEquals(0f, BudgetCalculator.fractionUsed(noBudget), 0.0001f)
    }
}

class TripRulesTest {

    @Test fun `upcoming trips first, soonest at the top, past trips last (FR-1_5)`() {
        val today = LocalDate.parse("2026-11-26")
        val past = TestData.trip().copy(id = "past", startDate = "2026-01-01", endDate = "2026-01-05")
        val later = TestData.trip().copy(id = "later", startDate = "2027-06-01", endDate = "2027-06-10")
        val sooner = TestData.trip().copy(id = "sooner", startDate = "2026-12-20", endDate = "2026-12-27")
        val now = TestData.trip().copy(id = "now", startDate = "2026-11-20", endDate = "2026-11-30")
        assertEquals(listOf("now", "sooner", "later", "past"), TripRules.sortTrips(listOf(past, later, sooner, now), today).map { it.id })
    }

    @Test fun `activities are grouped by day and sorted by time (FR-2_3)`() {
        val days = TripRules.groupByDay(
            listOf(
                TestData.activity("tower", "2027-06-02", "15:00"),
                TestData.activity("checkin", "2027-06-01", "13:00"),
                TestData.activity("flight", "2027-06-01", "08:15")
            )
        )
        assertEquals(listOf("2027-06-01", "2027-06-02"), days.keys.toList())
        assertEquals(listOf("flight", "checkin"), days["2027-06-01"]!!.map { it.id })
    }

    @Test fun `overlapping activities on the same day are found (FR-2_5)`() {
        val tower = TestData.activity("tower", "2027-06-02", "15:00", "17:00")
        val dinner = TestData.activity("dinner", "2027-06-02", "19:30", "21:00")
        val ferry = TestData.activity("ferry", "2027-06-02", "16:00", "17:30")
        assertEquals(listOf("tower"), TripRules.overlaps(ferry, listOf(tower, dinner)).map { it.id })
    }

    @Test fun `back-to-back activities do not overlap`() {
        val tower = TestData.activity("tower", "2027-06-02", "15:00", "17:00")
        val next = TestData.activity("next", "2027-06-02", "17:00", "18:00")
        assertTrue(TripRules.overlaps(next, listOf(tower)).isEmpty())
    }

    @Test fun `an activity without an end time counts as one hour`() {
        val tower = TestData.activity("tower", "2027-06-02", "15:00")
        assertEquals(1, TripRules.overlaps(TestData.activity("a", "2027-06-02", "15:30"), listOf(tower)).size)
        assertTrue(TripRules.overlaps(TestData.activity("b", "2027-06-02", "16:00"), listOf(tower)).isEmpty())
    }

    @Test fun `editing an activity does not overlap with itself or other days`() {
        val tower = TestData.activity("tower", "2027-06-02", "15:00", "17:00")
        assertTrue(TripRules.overlaps(tower.copy(endTime = "18:00"), listOf(tower)).isEmpty())
        assertTrue(TripRules.overlaps(tower.copy(id = "x", date = "2027-06-03"), listOf(tower)).isEmpty())
    }

    @Test fun `dashboard shows the next 3 activities from now (FR-6_1)`() {
        val trip = TestData.trip(
            activities = listOf(
                TestData.activity("a", "2027-06-01", "08:15"),
                TestData.activity("b", "2027-06-01", "13:00"),
                TestData.activity("c", "2027-06-02", "15:00"),
                TestData.activity("d", "2027-06-03", "10:00")
            )
        )
        assertEquals(listOf("a", "b", "c"), TripRules.nextActivities(trip, LocalDateTime.parse("2026-11-26T12:00")).map { it.id })
        assertEquals(listOf("c", "d"), TripRules.nextActivities(trip, LocalDateTime.parse("2027-06-01T14:00")).map { it.id })
    }

    @Test fun `days until departure (FR-6_1)`() {
        assertEquals(187L, TripRules.daysUntil(TestData.trip(), LocalDate.parse("2026-11-26")))
        assertEquals("In 187 days", TripRules.statusLabel(TestData.trip(), LocalDate.parse("2026-11-26")))
        assertEquals("Happening now", TripRules.statusLabel(TestData.trip(), LocalDate.parse("2027-06-03")))
        assertEquals("Past trip", TripRules.statusLabel(TestData.trip(), LocalDate.parse("2027-06-11")))
    }

    @Test fun `upcoming bookings mix stays and rides in time order (FR-6_1)`() {
        val trip = TestData.trip().copy(
            accommodations = listOf(TestData.stay("2027-06-01", "2027-06-04")),
            transports = listOf(TestData.flight("2027-05-31T22:00", "2027-06-01T01:00"))
        )
        val list = TripRules.upcomingBookings(trip, LocalDateTime.parse("2026-11-26T12:00"))
        assertTrue(list[0] is Booking.Ride)
        assertTrue(list[1] is Booking.Stay)
        assertEquals(3L, TripRules.nights(trip.accommodations[0]))
        assertTrue(TripRules.upcomingBookings(trip, LocalDateTime.parse("2027-06-05T00:00")).isEmpty())
    }
}

class PermissionsTest {

    private val trip = TestData.trip()

    @Test fun `each person has one role (FR-5_3)`() {
        assertEquals(Role.ORGANIZER, Permissions.roleOf(trip, ORGANIZER))
        assertEquals(Role.MEMBER, Permissions.roleOf(trip, MEMBER))
        assertNull(Permissions.roleOf(trip, OUTSIDER))
    }

    @Test fun `people not on the trip cannot see it (NFR-13)`() {
        assertTrue(Permissions.canView(trip, MEMBER))
        assertFalse(Permissions.canView(trip, OUTSIDER))
        assertFalse(Permissions.canView(trip, null))
    }

    @Test fun `only the organizer edits the trip, itinerary and budget (FR-5_4)`() {
        assertTrue(Permissions.canEditTrip(trip, ORGANIZER))
        assertFalse(Permissions.canEditTrip(trip, MEMBER))
    }

    @Test fun `members add entries and edit only their own (FR-5_3)`() {
        assertTrue(Permissions.canAddEntries(trip, MEMBER))
        assertFalse(Permissions.canAddEntries(trip, OUTSIDER))
        assertTrue(Permissions.canEditEntry(trip, MEMBER, addedBy = MEMBER))
        assertFalse(Permissions.canEditEntry(trip, MEMBER, addedBy = ORGANIZER))
        assertTrue(Permissions.canEditEntry(trip, ORGANIZER, addedBy = MEMBER))
        assertFalse(Permissions.canEditEntry(trip, OUTSIDER, addedBy = OUTSIDER))
    }

    @Test fun `the assignee marks their own responsibility done (FR-5_6)`() {
        val task = Responsibility(title = "Book the rental car", assigneeId = MEMBER)
        assertTrue(Permissions.canToggleResponsibility(trip, MEMBER, task))
        assertTrue(Permissions.canToggleResponsibility(trip, ORGANIZER, task))
        assertFalse(Permissions.canToggleResponsibility(trip, MEMBER, task.copy(assigneeId = ORGANIZER)))
    }
}

class PasswordHasherTest {

    @Test fun `the hash is not the password and checks correctly (NFR-14)`() {
        val salt = PasswordHasher.newSalt()
        val hash = PasswordHasher.hash("password1", salt)
        assertNotEquals("password1", hash)
        assertFalse(hash.contains("password1"))
        assertTrue(PasswordHasher.matches("password1", salt, hash))
        assertFalse(PasswordHasher.matches("password2", salt, hash))
    }

    @Test fun `the same password gets a different hash with a different salt`() {
        assertNotEquals(PasswordHasher.hash("password1", PasswordHasher.newSalt()), PasswordHasher.hash("password1", PasswordHasher.newSalt()))
    }

    @Test fun `security answers ignore case and extra spaces (FR-8_3)`() {
        assertEquals(PasswordHasher.normalizeAnswer("max"), PasswordHasher.normalizeAnswer("  MAX "))
        assertEquals("new york", PasswordHasher.normalizeAnswer("New   York"))
    }
}

class PhotoMatcherTest {

    @Test fun `destinations are matched to a photo (FR-1_7)`() {
        assertEquals("toronto", PhotoMatcher.match("Toronto, ON"))
        assertEquals("london", PhotoMatcher.match("London, UK"))
        assertEquals("kyoto", PhotoMatcher.match("Tokyo"))
        assertEquals("rio", PhotoMatcher.match("Rio de Janeiro"))
    }

    @Test fun `a word inside another word does not match`() {
        assertNotEquals("rio", PhotoMatcher.match("Ontario"))
    }

    @Test fun `unknown places get the beach photo, and a picked photo wins`() {
        assertEquals(PhotoMatcher.FALLBACK, PhotoMatcher.match("Gander"))
        assertEquals("venice", PhotoMatcher.photoFor("venice", "Toronto"))
        assertEquals("toronto", PhotoMatcher.photoFor(null, "Toronto"))
        assertEquals("toronto", PhotoMatcher.photoFor("not-a-photo", "Toronto"))
    }
}

class BookingCopierTest {

    private val previous = TestData.trip().copy(
        id = "old", destination = "Toronto", startDate = "2026-06-01", endDate = "2026-06-10",
        accommodations = listOf(TestData.stay("2026-06-01", "2026-06-04")),
        transports = listOf(TestData.flight("2026-06-01T08:15", "2026-06-01T10:05"))
    )

    @Test fun `finds an earlier trip to the same destination with bookings (FR-4_6)`() {
        assertEquals("old", BookingCopier.findPreviousTrip(listOf(previous), "toronto ")?.id)
        assertNull(BookingCopier.findPreviousTrip(listOf(previous), "Montreal"))
        assertNull(BookingCopier.findPreviousTrip(listOf(previous.copy(accommodations = emptyList(), transports = emptyList())), "Toronto"))
        assertNull(BookingCopier.findPreviousTrip(listOf(previous), "Toronto", excludeTripId = "old"))
    }

    @Test fun `copied bookings move to the new trip's dates with new ids (FR-4_6)`() {
        val (stays, rides) = BookingCopier.copy(previous, toStartDate = "2027-06-01", addedBy = MEMBER)
        assertEquals("2027-06-01", stays[0].checkIn)
        assertEquals("2027-06-04", stays[0].checkOut)
        assertEquals("2027-06-01T08:15", rides[0].departure)
        assertNotEquals(previous.accommodations[0].id, stays[0].id)
        assertEquals(MEMBER, rides[0].addedBy)
    }
}
