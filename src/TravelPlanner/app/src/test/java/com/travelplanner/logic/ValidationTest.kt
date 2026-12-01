package com.travelplanner.logic

import com.travelplanner.data.ExpenseCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// NFR-3 / NFR-9: every validation rule in FR-1.1, FR-1.2, FR-1.6, FR-2.2, FR-3.1, FR-3.2 and FR-4.3.
class ValidationTest {

    @Test fun `valid trip has no errors`() {
        assertTrue(Validation.trip("Toronto & Montreal", "Toronto", "2027-06-01", "2027-06-10", "3").isEmpty())
    }

    @Test fun `trip name is required and at most 48 characters (FR-1_1)`() {
        assertTrue(Validation.trip("  ", "Toronto", "2027-06-01", "2027-06-10", "3").containsKey("name"))
        assertTrue(Validation.trip("x".repeat(49), "Toronto", "2027-06-01", "2027-06-10", "3").containsKey("name"))
        assertFalse(Validation.trip("x".repeat(48), "Toronto", "2027-06-01", "2027-06-10", "3").containsKey("name"))
    }

    @Test fun `end date before start date is rejected (FR-1_2)`() {
        val errors = Validation.trip("Trip", "Toronto", "2027-06-10", "2027-06-01", "3")
        assertEquals("End date can't be before the start date", errors["end"])
    }

    @Test fun `a one-day trip is allowed`() {
        assertFalse(Validation.trip("Trip", "Toronto", "2027-06-01", "2027-06-01", "1").containsKey("end"))
    }

    @Test fun `at least one traveler (FR-1_1)`() {
        assertTrue(Validation.trip("Trip", "Toronto", "2027-06-01", "2027-06-02", "0").containsKey("travelers"))
        assertTrue(Validation.trip("Trip", "Toronto", "2027-06-01", "2027-06-02", "").containsKey("travelers"))
    }

    @Test fun `stop dates must be inside the trip and in order (FR-1_6)`() {
        assertTrue(Validation.stop("Montreal", "2027-06-05", "2027-06-10", "2027-06-01", "2027-06-10").isEmpty())
        assertTrue(Validation.stop("Montreal", "2027-05-30", "2027-06-02", "2027-06-01", "2027-06-10").containsKey("arrival"))
        assertTrue(Validation.stop("Montreal", "2027-06-05", "2027-06-11", "2027-06-01", "2027-06-10").containsKey("departure"))
        assertTrue(Validation.stop("Montreal", "2027-06-06", "2027-06-05", "2027-06-01", "2027-06-10").containsKey("departure"))
    }

    @Test fun `activity date must be inside the trip (FR-2_2)`() {
        assertTrue(Validation.activity("CN Tower", "2027-06-02", "15:00", "", "2027-06-01", "2027-06-10").isEmpty())
        assertTrue(Validation.activity("CN Tower", "2027-06-20", "15:00", "", "2027-06-01", "2027-06-10").containsKey("date"))
    }

    @Test fun `activity end time must be after start time`() {
        assertTrue(Validation.activity("CN Tower", "2027-06-02", "15:00", "14:00", "2027-06-01", "2027-06-10").containsKey("end"))
    }

    @Test fun `budget must be greater than 0 (FR-3_1)`() {
        assertTrue(Validation.budget("1000", "CAD").isEmpty())
        assertTrue(Validation.budget("0", "CAD").containsKey("amount"))
        assertTrue(Validation.budget("-5", "CAD").containsKey("amount"))
        assertTrue(Validation.budget("abc", "CAD").containsKey("amount"))
        assertTrue(Validation.budget("100", "").containsKey("currency"))
    }

    @Test fun `expense needs an amount over 0, a category and a date (FR-3_2)`() {
        assertTrue(Validation.expense("12.50", ExpenseCategory.FOOD, "2027-06-01").isEmpty())
        assertTrue(Validation.expense("0", ExpenseCategory.FOOD, "2027-06-01").containsKey("amount"))
        assertTrue(Validation.expense("10", null, "2027-06-01").containsKey("category"))
        assertTrue(Validation.expense("10", ExpenseCategory.FOOD, "").containsKey("date"))
    }

    @Test fun `check-out before check-in is rejected (FR-4_3)`() {
        assertTrue(Validation.accommodation("Hotel", "75 Bremner", "2027-06-01", "2027-06-04").isEmpty())
        assertTrue(Validation.accommodation("Hotel", "75 Bremner", "2027-06-04", "2027-06-01").containsKey("checkOut"))
    }

    @Test fun `arrival before departure is rejected (FR-4_3)`() {
        assertTrue(Validation.transport("Air Canada", "YYT", "YYZ", "2027-06-01", "08:15", "2027-06-01", "10:05").isEmpty())
        assertTrue(Validation.transport("Air Canada", "YYT", "YYZ", "2027-06-01", "08:15", "2027-06-01", "07:00").containsKey("arrivalDate"))
        assertTrue(Validation.transport("Air Canada", "YYT", "YYZ", "2027-06-02", "08:15", "2027-06-01", "10:00").containsKey("arrivalDate"))
    }

    @Test fun `emergency contact needs a real phone number (FR-4_5)`() {
        assertTrue(Validation.contact("Mom", "709-555-0142", "Mother").isEmpty())
        assertTrue(Validation.contact("Mom", "12", "Mother").containsKey("phone"))
    }

    @Test fun `sign up checks email, password strength and matching passwords (FR-8_1)`() {
        val ok = Validation.signUp("Sam", "Rivera", "sam@email.com", "", "password1", "password1", "Q?", "Max", emailTaken = false)
        assertTrue(ok.isEmpty())
        val bad = Validation.signUp("", "Rivera", "not-an-email", "", "short", "other", "", "", emailTaken = false)
        assertTrue(bad.keys.containsAll(listOf("firstName", "email", "password", "confirm", "question", "answer")))
        val taken = Validation.signUp("Sam", "Rivera", "sam@email.com", "", "password1", "password1", "Q?", "Max", emailTaken = true)
        assertTrue(taken.containsKey("email"))
    }

    @Test fun `money is parsed to cents without rounding errors`() {
        assertEquals(1250L, Money.parseCents("12.5"))
        assertEquals(100_000L, Money.parseCents("1,000"))
        assertEquals(1999L, Money.parseCents("$19.99"))
        assertNull(Money.parseCents("1.999"))
        assertNull(Money.parseCents(""))
        assertEquals("12.50", Money.centsToInput(1250))
    }
}
