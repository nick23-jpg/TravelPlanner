package com.travelplanner.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.travelplanner.TravelPlannerApplication
import com.travelplanner.data.User
import com.travelplanner.logic.Errors
import com.travelplanner.logic.PasswordHasher
import com.travelplanner.logic.Validation
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

// Accounts: create, sign in, sign out, reset password and edit profile (FR-8.1 to FR-8.4).
class AuthViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as TravelPlannerApplication).container
    private val users = container.users
    private val session = container.session
    private val trips = container.trips

    // The signed-in user, or null when nobody is signed in.
    val currentUser: StateFlow<User?> = combine(session.userId, users.users) { id, all ->
        all.find { it.id == id }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, session.userId.value?.let { users.getUser(it) })

    // FR-8.1: creates the account (with hashed password and answer) and signs straight in.
    fun signUp(
        firstName: String, lastName: String, email: String, phone: String,
        password: String, confirm: String, question: String, answer: String
    ): Errors {
        val errors = Validation.signUp(
            firstName, lastName, email, phone, password, confirm, question, answer,
            emailTaken = users.findByEmail(email) != null
        )
        if (errors.isNotEmpty()) return errors

        val passwordSalt = PasswordHasher.newSalt()
        val answerSalt = PasswordHasher.newSalt()
        val user = User(
            firstName = firstName.trim(),
            lastName = lastName.trim(),
            email = email.trim(),
            phone = phone.trim(),
            passwordHash = PasswordHasher.hash(password, passwordSalt),
            passwordSalt = passwordSalt,
            securityQuestion = question,
            securityAnswerHash = PasswordHasher.hash(PasswordHasher.normalizeAnswer(answer), answerSalt),
            securityAnswerSalt = answerSalt
        )
        users.saveUser(user)
        startSession(user.id)
        return emptyMap()
    }

    // FR-8.2: returns an error message, or null when signed in.
    fun signIn(email: String, password: String): String? {
        val user = users.findByEmail(email)
        if (user == null || !PasswordHasher.matches(password, user.passwordSalt, user.passwordHash)) {
            return "Email or password is incorrect"
        }
        startSession(user.id)
        return null
    }

    fun signOut() = session.signOut()

    // FR-8.3, step 1: the question chosen at sign-up, or null if no account has this email.
    fun securityQuestionFor(email: String): String? = users.findByEmail(email)?.securityQuestion

    // FR-8.3, step 2: a correct answer lets the user set a new password.
    fun resetPassword(email: String, answer: String, password: String, confirm: String): Errors {
        val user = users.findByEmail(email) ?: return mapOf("email" to "No account uses this email")
        val correct = PasswordHasher.matches(
            PasswordHasher.normalizeAnswer(answer), user.securityAnswerSalt, user.securityAnswerHash
        )
        if (!correct) return mapOf("answer" to "That answer isn't right")
        val errors = Validation.newPassword(password, confirm)
        if (errors.isNotEmpty()) return errors
        val salt = PasswordHasher.newSalt()
        users.saveUser(user.copy(passwordHash = PasswordHasher.hash(password, salt), passwordSalt = salt))
        return emptyMap()
    }

    // FR-8.4: edit name and contact details.
    fun updateProfile(firstName: String, lastName: String, email: String, phone: String): Errors {
        val user = currentUser.value ?: return mapOf("form" to "Sign in first")
        val other = users.findByEmail(email)
        val errors = Validation.profile(firstName, lastName, email, phone, emailTaken = other != null && other.id != user.id)
        if (errors.isNotEmpty()) return errors
        users.saveUser(user.copy(firstName = firstName.trim(), lastName = lastName.trim(), email = email.trim(), phone = phone.trim()))
        return emptyMap()
    }

    private fun startSession(userId: String) {
        session.signIn(userId)
        trips.claimTripsWithoutOwner(userId) // Iteration 1 trips go to the first account
    }

    companion object {
        val SECURITY_QUESTIONS = listOf(
            "What was your first pet's name?",
            "What city were you born in?",
            "What was the name of your first school?",
            "What is your favourite food?",
            "What was your childhood nickname?"
        )
    }
}
