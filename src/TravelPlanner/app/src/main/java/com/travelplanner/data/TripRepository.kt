package com.travelplanner.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.builtins.ListSerializer
import java.io.File

// The only class that reads or writes trips.json. It keeps every trip in memory as a StateFlow,
// so every screen watching it redraws the moment something changes, and saves each change.
class TripRepository(file: File) {

    private val store = JsonFileStore(file, ListSerializer(Trip.serializer())) { emptyList() }

    private val _trips = MutableStateFlow(store.load())
    val trips: StateFlow<List<Trip>> = _trips.asStateFlow()

    val loadFailed: Boolean get() = store.loadFailed

    fun getTrip(id: String): Trip? = _trips.value.find { it.id == id }

    // Adds a new trip, or replaces the trip with the same id.
    fun saveTrip(trip: Trip) {
        val list = _trips.value.toMutableList()
        val index = list.indexOfFirst { it.id == trip.id }
        if (index >= 0) list[index] = trip else list.add(trip)
        update(list)
    }

    fun deleteTrip(id: String) = update(_trips.value.filter { it.id != id })

    // Applies a change to one trip: updateTrip(id) { it.copy(name = "New name") }
    fun updateTrip(id: String, change: (Trip) -> Trip) {
        val trip = getTrip(id) ?: return
        saveTrip(change(trip))
    }

    // Changes many trips with one save (used to load and remove the NFR-8 sample data).
    fun replaceTrips(change: (List<Trip>) -> List<Trip>) = update(change(_trips.value))

    // Trips saved by Iteration 1 have no owner. The first account to sign in becomes their owner.
    fun claimTripsWithoutOwner(userId: String) {
        if (_trips.value.none { it.ownerId.isBlank() }) return
        update(_trips.value.map { if (it.ownerId.isBlank()) it.copy(ownerId = userId) else it })
    }

    private fun update(list: List<Trip>) {
        _trips.value = list
        store.save(list)
    }
}
