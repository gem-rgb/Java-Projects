package com.king.hotelmanagement

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.king.hotelmanagement.data.GuestReviewEntity
import com.king.hotelmanagement.data.HotelDatabase
import com.king.hotelmanagement.data.HotelRepository
import com.king.hotelmanagement.data.HotelRoomEntity
import com.king.hotelmanagement.data.InvoiceEntity
import com.king.hotelmanagement.data.PaymentMethod
import com.king.hotelmanagement.data.ReservationEntity
import com.king.hotelmanagement.data.RoomTaskEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HotelUiState(
    val rooms: List<HotelRoomEntity> = emptyList(),
    val reservations: List<ReservationEntity> = emptyList(),
    val invoices: List<InvoiceEntity> = emptyList(),
    val roomTasks: List<RoomTaskEntity> = emptyList(),
    val reviews: List<GuestReviewEntity> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val notice: String? = null
)

class HotelViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = HotelRepository(HotelDatabase.getInstance(application))
    private val _state = MutableStateFlow(HotelUiState())
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            runCatching { repository.ensureSampleRooms() }
                .onFailure { exception ->
                    _state.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = exception.localizedMessage
                                ?: "Hotel data could not be initialized."
                        )
                    }
                }
            combine(
                repository.rooms,
                repository.reservations,
                repository.invoices,
                repository.roomTasks,
                repository.reviews
            ) { rooms, reservations, invoices, roomTasks, reviews ->
                HotelUiState(
                    rooms = rooms,
                    reservations = reservations,
                    invoices = invoices,
                    roomTasks = roomTasks,
                    reviews = reviews,
                    isLoading = false
                )
            }
                .catch { exception ->
                    _state.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = exception.localizedMessage
                                ?: "Hotel data could not be loaded."
                        )
                    }
                }
                .collect { data ->
                    _state.update {
                        data.copy(notice = it.notice)
                    }
                }
        }
    }

    fun createReservation(
        room: HotelRoomEntity,
        guestName: String,
        guestEmail: String,
        guestPhone: String,
        checkIn: String,
        checkOut: String,
        guests: Int
    ) = performAction("Reservation created.") {
        val totalRooms = _state.value.rooms.size.coerceAtLeast(1)
        val reservedRooms = _state.value.reservations.count {
            it.status != com.king.hotelmanagement.data.ReservationStatus.CANCELLED
        }
        repository.createReservation(
            room = room,
            guestName = guestName,
            guestEmail = guestEmail,
            guestPhone = guestPhone,
            checkInDate = checkIn,
            checkOutDate = checkOut,
            guestCount = guests,
            occupancyRatio = (reservedRooms.toDouble() / totalRooms).coerceIn(0.0, 1.0)
        )
    }

    fun updateReservationStatus(reservation: ReservationEntity, status: String) =
        performAction("Reservation updated.") {
            repository.updateReservationStatus(reservation, status)
        }

    fun recordPayment(
        reservationId: String,
        amountKes: Long,
        method: String,
        reference: String
    ) = performAction("Payment recorded on the local invoice.") {
        repository.recordPayment(reservationId, amountKes, method, reference)
    }

    fun addRoomTask(room: HotelRoomEntity, taskType: String, notes: String) =
        performAction("Room task created.") {
            repository.addRoomTask(room, taskType, notes)
        }

    fun updateRoomTask(task: RoomTaskEntity, status: String) =
        performAction("Room task updated.") {
            repository.updateRoomTask(task, status)
        }

    fun addReview(reservation: ReservationEntity, rating: Int, comment: String) =
        performAction("Review saved and analyzed on this device.") {
            repository.addReview(reservation, rating, comment)
        }

    fun clearNotice() {
        _state.update { it.copy(notice = null) }
    }

    private fun performAction(successMessage: String, action: suspend () -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(errorMessage = null, notice = null) }
            runCatching { action() }
                .onSuccess { _state.update { it.copy(notice = successMessage) } }
                .onFailure { exception ->
                    _state.update {
                        it.copy(
                            errorMessage = exception.localizedMessage
                                ?: "The action could not be completed."
                        )
                    }
                }
        }
    }
}
