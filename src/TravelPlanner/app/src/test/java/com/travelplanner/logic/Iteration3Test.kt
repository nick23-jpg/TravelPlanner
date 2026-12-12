package com.travelplanner.logic

import com.travelplanner.data.ExpenseCategory
import com.travelplanner.logic.TestData.MEMBER
import com.travelplanner.logic.TestData.ORGANIZER
import com.travelplanner.logic.TestData.OUTSIDER
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

// US-10: invitations, including the Organizer seeing a declined invitation.
class InvitationsTest {

    private val invited = TestData.trip().copy(invitedIds = listOf(OUTSIDER))

    @Test fun `inviting adds the person to the invited list (FR-5_1)`() {
        val result = Invitations.invite(TestData.trip(), OUTSIDER, "Jordan")
        assertTrue(result is Invitations.InviteResult.Sent)
        assertEquals(listOf(OUTSIDER), (result as Invitations.InviteResult.Sent).trip.invitedIds)
    }

    @Test fun `the organizer, members and people already invited cannot be invited`() {
        assertTrue(Invitations.invite(TestData.trip(), ORGANIZER, "Sam") is Invitations.InviteResult.Refused)
        assertTrue(Invitations.invite(TestData.trip(), MEMBER, "Priya") is Invitations.InviteResult.Refused)
        assertTrue(Invitations.invite(invited, OUTSIDER, "Jordan") is Invitations.InviteResult.Refused)
    }

    @Test fun `accepting makes the person a member (FR-5_2)`() {
        val trip = Invitations.answer(invited, OUTSIDER, accept = true)!!
        assertTrue(OUTSIDER in trip.memberIds)
        assertTrue(trip.invitedIds.isEmpty())
        assertTrue(trip.declinedIds.isEmpty())
        assertTrue(Permissions.canView(trip, OUTSIDER))
    }

    @Test fun `declining is recorded for the organizer and the trip stays hidden (US-10)`() {
        val trip = Invitations.answer(invited, OUTSIDER, accept = false)!!
        assertEquals(listOf(OUTSIDER), trip.declinedIds)
        assertTrue(trip.invitedIds.isEmpty())
        assertFalse(Permissions.canView(trip, OUTSIDER))
    }

    @Test fun `answering without an invitation changes nothing`() {
        assertNull(Invitations.answer(TestData.trip(), OUTSIDER, accept = true))
    }

    @Test fun `inviting someone who declined clears the declined status, and dismiss removes it`() {
        val declined = Invitations.answer(invited, OUTSIDER, accept = false)!!
        val again = (Invitations.invite(declined, OUTSIDER, "Jordan") as Invitations.InviteResult.Sent).trip
        assertEquals(listOf(OUTSIDER), again.invitedIds)
        assertTrue(again.declinedIds.isEmpty())
        assertTrue(Invitations.dismissDeclined(declined, OUTSIDER).declinedIds.isEmpty())
    }
}

// US-07: the save-time warning uses the total after the new expense is added.
class OverBudgetOnSaveTest {

    @Test fun `an expense that pushes spending past the budget is flagged (US-07)`() {
        val before = TestData.trip(expenses = listOf(TestData.expense(90_000, ExpenseCategory.FOOD)), budgetCents = 100_000)
        assertFalse(BudgetCalculator.isOverBudget(before))
        val after = before.copy(expenses = before.expenses + TestData.expense(20_000, ExpenseCategory.OTHER))
        assertTrue(BudgetCalculator.isOverBudget(after))
        assertEquals(-10_000L, BudgetCalculator.remaining(after))
    }

    @Test fun `spending exactly the budget is not over (FR-3_5)`() {
        val trip = TestData.trip(expenses = listOf(TestData.expense(100_000, ExpenseCategory.FOOD)), budgetCents = 100_000)
        assertFalse(BudgetCalculator.isOverBudget(trip))
    }
}

// NFR-8: the sample data has the size the requirement asks for.
class SampleDataTest {

    private val today = LocalDate.of(2026, 12, 11)
    private val trips = SampleData.trips(ORGANIZER, today)

    @Test fun `20 trips with 100 activities owned by the user (NFR-8)`() {
        assertEquals(20, trips.size)
        assertEquals(100, trips.sumOf { it.activities.size })
        assertTrue(trips.all { it.ownerId == ORGANIZER && SampleData.isSample(it) })
        assertEquals(20, trips.map { it.id }.toSet().size)
    }

    @Test fun `every sample activity is inside its trip's dates`() {
        trips.forEach { trip ->
            trip.activities.forEach { assertTrue(it.date in trip.startDate..trip.endDate) }
        }
    }

    @Test fun `both upcoming and past trips are included`() {
        val sorted = TripRules.sortTrips(trips, today)
        assertTrue(sorted.any { it.endDate < today.toString() })
        assertTrue(sorted.any { it.endDate >= today.toString() })
    }

    @Test fun `the user's own trips are not sample trips`() {
        assertFalse(SampleData.isSample(TestData.trip()))
    }
}
