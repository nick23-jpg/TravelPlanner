package com.travelplanner.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.builtins.ListSerializer
import java.io.File

// The only class that reads or writes users.json (all accounts on this device, FR-7.1).
class UserRepository(file: File) {

    private val store = JsonFileStore(file, ListSerializer(User.serializer())) { emptyList() }

    private val _users = MutableStateFlow(store.load())
    val users: StateFlow<List<User>> = _users.asStateFlow()

    val loadFailed: Boolean get() = store.loadFailed

    fun getUser(id: String): User? = _users.value.find { it.id == id }

    // Emails are compared ignoring case and surrounding spaces.
    fun findByEmail(email: String): User? =
        _users.value.find { it.email.equals(email.trim(), ignoreCase = true) }

    fun saveUser(user: User) {
        val list = _users.value.toMutableList()
        val index = list.indexOfFirst { it.id == user.id }
        if (index >= 0) list[index] = user else list.add(user)
        _users.value = list
        store.save(list)
    }
}

// Remembers who is signed in (session.json), so the app reopens on the same account (FR-8.2).
class SessionRepository(file: File) {

    private val store = JsonFileStore(file, Session.serializer()) { Session() }

    private val _userId = MutableStateFlow(store.load().userId)
    val userId: StateFlow<String?> = _userId.asStateFlow()

    fun signIn(userId: String) {
        _userId.value = userId
        store.save(Session(userId))
    }

    fun signOut() {
        _userId.value = null
        store.save(Session(null))
    }
}
