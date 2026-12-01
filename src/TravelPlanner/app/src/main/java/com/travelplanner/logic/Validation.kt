package com.travelplanner.logic

import com.travelplanner.data.ExpenseCategory
import java.math.BigDecimal

// Every input rule in the requirements, in one place (NFR-3, NFR-11).
// Each function returns a map of field name -> error message. An empty map means the input is valid,
// and the screen shows each message under the field it belongs to.
typealias Errors = Map<String, String>

object Validation {

    const val TRIP_NAME_MAX = 48

    // FR-1.1 and FR-1.2
    fun trip(name: String, destination: String, startDate: String, endDate: String, travelers: String): Errors {
        val e = mutableMapOf<String, String>()
        if (name.isBlank()) e["name"] = "Enter a trip name"
        else if (name.trim().length > TRIP_NAME_MAX) e["name"] = "Use $TRIP_NAME_MAX characters or fewer"
        if (destination.isBlank()) e["destination"] = "Enter a destination"
        if (startDate.isEmpty()) e["start"] = "Pick a start date"
        if (endDate.isEmpty()) e["end"] = "Pick an end date"
        else if (startDate.isNotEmpty() && endDate < startDate) e["end"] = "End date can't be before the start date"
        val count = travelers.toIntOrNull()
        if (count == null || count < 1) e["travelers"] = "Enter at least 1 traveler"
        return e
    }

    // FR-1.6: a stop's dates must be in order and inside the trip.
    fun stop(name: String, arrival: String, departure: String, tripStart: String, tripEnd: String): Errors {
        val e = mutableMapOf<String, String>()
        if (name.isBlank()) e["name"] = "Enter the stop's name"
        if (arrival.isEmpty()) e["arrival"] = "Pick an arrival date"
        else if (arrival < tripStart || arrival > tripEnd) e["arrival"] = "Must be within the trip dates"
        if (departure.isEmpty()) e["departure"] = "Pick a departure date"
        else if (departure < tripStart || departure > tripEnd) e["departure"] = "Must be within the trip dates"
        else if (arrival.isNotEmpty() && departure < arrival) e["departure"] = "Departure can't be before arrival"
        return e
    }

    // FR-2.1 and FR-2.2
    fun activity(title: String, date: String, startTime: String, endTime: String, tripStart: String, tripEnd: String): Errors {
        val e = mutableMapOf<String, String>()
        if (title.isBlank()) e["title"] = "Enter a title"
        if (date.isEmpty()) e["date"] = "Pick a date"
        else if (date < tripStart || date > tripEnd) e["date"] = "Pick a date within the trip"
        if (startTime.isEmpty()) e["start"] = "Pick a start time"
        if (endTime.isNotEmpty() && startTime.isNotEmpty() && endTime <= startTime) e["end"] = "End time must be after the start time"
        return e
    }

    // FR-3.1
    fun budget(amount: String, currency: String): Errors {
        val e = mutableMapOf<String, String>()
        val cents = Money.parseCents(amount)
        if (cents == null || cents <= 0) e["amount"] = "Enter an amount greater than 0"
        if (currency.isBlank()) e["currency"] = "Choose a currency"
        return e
    }

    // FR-3.2
    fun expense(amount: String, category: ExpenseCategory?, date: String): Errors {
        val e = mutableMapOf<String, String>()
        val cents = Money.parseCents(amount)
        if (cents == null || cents <= 0) e["amount"] = "Enter an amount greater than 0"
        if (category == null) e["category"] = "Choose a category"
        if (date.isEmpty()) e["date"] = "Pick a date"
        return e
    }

    // FR-4.1 and FR-4.3
    fun accommodation(name: String, address: String, checkIn: String, checkOut: String): Errors {
        val e = mutableMapOf<String, String>()
        if (name.isBlank()) e["name"] = "Enter the place's name"
        if (address.isBlank()) e["address"] = "Enter the address"
        if (checkIn.isEmpty()) e["checkIn"] = "Pick a check-in date"
        if (checkOut.isEmpty()) e["checkOut"] = "Pick a check-out date"
        else if (checkIn.isNotEmpty() && checkOut < checkIn) e["checkOut"] = "Check-out can't be before check-in"
        return e
    }

    // FR-4.2 and FR-4.3
    fun transport(
        provider: String, from: String, to: String,
        departureDate: String, departureTime: String, arrivalDate: String, arrivalTime: String
    ): Errors {
        val e = mutableMapOf<String, String>()
        if (provider.isBlank()) e["provider"] = "Enter the provider"
        if (from.isBlank()) e["from"] = "Enter where it leaves from"
        if (to.isBlank()) e["to"] = "Enter where it arrives"
        if (departureDate.isEmpty()) e["departureDate"] = "Pick a date"
        if (departureTime.isEmpty()) e["departureTime"] = "Pick a time"
        if (arrivalDate.isEmpty()) e["arrivalDate"] = "Pick a date"
        if (arrivalTime.isEmpty()) e["arrivalTime"] = "Pick a time"
        if (e.isEmpty() && "${arrivalDate}T$arrivalTime" < "${departureDate}T$departureTime") {
            e["arrivalDate"] = "Arrival can't be before departure"
        }
        return e
    }

    // FR-4.5
    fun contact(name: String, phone: String, relationship: String): Errors {
        val e = mutableMapOf<String, String>()
        if (name.isBlank()) e["name"] = "Enter a name"
        if (!isValidPhone(phone)) e["phone"] = "Enter a valid phone number"
        if (relationship.isBlank()) e["relationship"] = "Enter the relationship"
        return e
    }

    // FR-8.1 (and the security question for FR-8.3)
    fun signUp(
        firstName: String, lastName: String, email: String, phone: String,
        password: String, confirm: String, question: String, answer: String, emailTaken: Boolean
    ): Errors {
        val e = mutableMapOf<String, String>()
        if (firstName.isBlank()) e["firstName"] = "Enter your first name"
        if (lastName.isBlank()) e["lastName"] = "Enter your last name"
        if (!isValidEmail(email)) e["email"] = "Enter a valid email address"
        else if (emailTaken) e["email"] = "An account with this email already exists"
        if (phone.isNotBlank() && !isValidPhone(phone)) e["phone"] = "Enter a valid phone number"
        e.putAll(newPassword(password, confirm))
        if (question.isBlank()) e["question"] = "Choose a security question"
        if (answer.isBlank()) e["answer"] = "Enter an answer"
        return e
    }

    // FR-8.4
    fun profile(firstName: String, lastName: String, email: String, phone: String, emailTaken: Boolean): Errors {
        val e = mutableMapOf<String, String>()
        if (firstName.isBlank()) e["firstName"] = "Enter your first name"
        if (lastName.isBlank()) e["lastName"] = "Enter your last name"
        if (!isValidEmail(email)) e["email"] = "Enter a valid email address"
        else if (emailTaken) e["email"] = "Another account already uses this email"
        if (phone.isNotBlank() && !isValidPhone(phone)) e["phone"] = "Enter a valid phone number"
        return e
    }

    fun newPassword(password: String, confirm: String): Errors {
        val e = mutableMapOf<String, String>()
        if (password.length < 8 || password.none { it.isLetter() } || password.none { it.isDigit() }) {
            e["password"] = "Use at least 8 characters, with a letter and a number"
        }
        if (confirm != password) e["confirm"] = "Passwords don't match"
        return e
    }

    fun isValidEmail(email: String): Boolean =
        Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(email.trim())

    fun isValidPhone(phone: String): Boolean {
        val trimmed = phone.trim()
        val digits = trimmed.count { it.isDigit() }
        return digits in 7..15 && trimmed.all { it.isDigit() || it in "+-() ." }
    }
}

object Money {
    // "12.5" -> 1250 cents. Returns null for anything that isn't a number with at most 2 decimals.
    fun parseCents(text: String): Long? {
        val cleaned = text.trim().replace(",", "").removePrefix("$")
        if (cleaned.isEmpty()) return null
        return try {
            val value = BigDecimal(cleaned)
            if (value.scale() > 2) null else value.movePointRight(2).longValueExact()
        } catch (e: Exception) {
            null
        }
    }

    // 1250 -> "12.50", for putting an amount back into a text field when editing.
    fun centsToInput(cents: Long): String = BigDecimal(cents).movePointLeft(2).toPlainString()
}
