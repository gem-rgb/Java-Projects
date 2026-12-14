package com.king.hotelmanagement.data

import androidx.room.withTransaction
import com.king.hotelmanagement.domain.HotelRules
import com.king.hotelmanagement.domain.ReviewSentimentAnalyzer
import com.king.hotelmanagement.domain.SmartRoomPricing
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlinx.coroutines.flow.Flow

class HotelRepository(private val database: HotelDatabase) {
    private val dao = database.hotelDao()

    val rooms: Flow<List<HotelRoomEntity>> = dao.observeRooms()
    val reservations: Flow<List<ReservationEntity>> = dao.observeReservations()
    val invoices: Flow<List<InvoiceEntity>> = dao.observeInvoices()
    val roomTasks: Flow<List<RoomTaskEntity>> = dao.observeRoomTasks()
    val reviews: Flow<List<GuestReviewEntity>> = dao.observeReviews()

    suspend fun ensureSampleRooms() {
        if (dao.roomCount() == 0) {
            dao.insertRooms(HotelDatabase.defaultRooms())
        }
    }

    suspend fun createReservation(
        room: HotelRoomEntity,
        guestName: String,
        guestEmail: String,
        guestPhone: String,
        checkInDate: String,
        checkOutDate: String,
        guestCount: Int,
        occupancyRatio: Double
    ) {
        val arrival = LocalDate.parse(checkInDate)
        val departure = LocalDate.parse(checkOutDate)
        val nights = ChronoUnit.DAYS.between(arrival, departure)
        require(nights in 1..60) { "A reservation can be up to 60 nights." }
        require(guestCount in 1..room.capacity) {
            "This room accommodates up to ${room.capacity} guests."
        }
        require(HotelRules.validateReservation(
            guestName, guestEmail, guestPhone, checkInDate, checkOutDate, guestCount.toString()
        ) == null) { "Review the guest name, email, phone number, and reservation dates." }

        database.withTransaction {
            val conflicts = dao.findConflictingReservations(
                room.id, checkInDate, checkOutDate
            )
            require(conflicts.isEmpty()) { "This room was just booked for those dates." }
            val now = System.currentTimeMillis()
            val id = UUID.randomUUID().toString()
            val rate = SmartRoomPricing.rateKes(
                room.nightlyRateKes,
                arrival,
                occupancyRatio.coerceIn(0.0, 1.0),
                ChronoUnit.DAYS.between(LocalDate.now(), arrival)
            )
            val reservation = ReservationEntity(
                id = id,
                guestName = guestName.trim(),
                guestEmail = guestEmail.trim(),
                guestPhone = guestPhone.trim(),
                roomId = room.id,
                roomNumber = room.roomNumber,
                roomName = room.name,
                checkInDate = checkInDate,
                checkOutDate = checkOutDate,
                guestCount = guestCount,
                nightlyRateKes = rate,
                createdAt = now
            )
            val invoiceNumber = "IMN-${LocalDate.now().year}-${UUID.randomUUID()
                .toString().take(6).uppercase()}"
            val invoice = InvoiceEntity(
                id = UUID.randomUUID().toString(),
                reservationId = id,
                invoiceNumber = invoiceNumber,
                amountKes = reservation.totalKes,
                updatedAt = now
            )
            dao.insertReservationAndInvoice(reservation, invoice)
        }
    }

    suspend fun updateReservationStatus(reservation: ReservationEntity, status: String) {
        val now = System.currentTimeMillis()
        when (status) {
            ReservationStatus.CHECKED_IN -> require(
                reservation.status == ReservationStatus.CONFIRMED
            ) { "Only a confirmed reservation can be checked in." }
            ReservationStatus.CHECKED_OUT -> require(
                reservation.status == ReservationStatus.CHECKED_IN
            ) { "Only an active stay can be checked out." }
            ReservationStatus.CANCELLED -> require(
                reservation.status == ReservationStatus.CONFIRMED
            ) { "An active or completed stay cannot be cancelled here." }
            else -> throw IllegalArgumentException("Unsupported reservation status.")
        }

        database.withTransaction {
            dao.updateReservationStatus(
                id = reservation.id,
                status = status,
                checkInTime = if (status == ReservationStatus.CHECKED_IN) now
                else reservation.checkedInAt,
                checkOutTime = if (status == ReservationStatus.CHECKED_OUT) now
                else reservation.checkedOutAt
            )
            if (status == ReservationStatus.CHECKED_OUT) {
                dao.insertRoomTask(
                    RoomTaskEntity(
                        id = UUID.randomUUID().toString(),
                        roomId = reservation.roomId,
                        roomNumber = reservation.roomNumber,
                        taskType = "Housekeeping",
                        notes = "Turnover clean after ${reservation.guestName}'s stay."
                    )
                )
                dao.updateRoomCondition(reservation.roomId, RoomCondition.NEEDS_CLEANING)
            }
        }
    }

    suspend fun recordPayment(
        reservationId: String,
        amountKes: Long,
        method: String,
        reference: String
    ) {
        require(amountKes > 0) { "Payment amount must be greater than zero." }
        require(method in setOf(
            PaymentMethod.MANUAL, PaymentMethod.MPESA,
            PaymentMethod.AIRTEL_MONEY, PaymentMethod.BANK
        )) { "Choose a supported payment method." }
        require(reference.length <= 60) { "Payment reference must be 60 characters or fewer." }
        database.withTransaction {
            val invoice = dao.findInvoice(reservationId)
                ?: throw IllegalArgumentException("No invoice exists for this reservation.")
            require(amountKes <= invoice.amountKes - invoice.paidAmountKes) {
                "Payment exceeds the remaining invoice balance."
            }
            if (method in setOf(PaymentMethod.MPESA, PaymentMethod.AIRTEL_MONEY)) {
                require(reference.isNotBlank()) {
                    "Enter the provider transaction reference after confirming payment."
                }
            }
            val newPaidAmount = invoice.paidAmountKes + amountKes
            val status = when {
                newPaidAmount >= invoice.amountKes -> PaymentStatus.PAID
                newPaidAmount > 0 -> PaymentStatus.PART_PAID
                else -> PaymentStatus.UNPAID
            }
            val combinedReference = listOf(
                invoice.transactionReference.takeIf(String::isNotBlank),
                reference.trim().takeIf(String::isNotBlank)
            ).filterNotNull().joinToString(", ").take(200)
            dao.updateInvoicePayment(
                reservationId = reservationId,
                paidAmountKes = newPaidAmount,
                status = status,
                method = method,
                reference = combinedReference,
                updatedAt = System.currentTimeMillis()
            )
        }
    }

    suspend fun addRoomTask(
        room: HotelRoomEntity,
        taskType: String,
        notes: String
    ) {
        require(taskType in setOf("Housekeeping", "Maintenance")) {
            "Choose housekeeping or maintenance."
        }
        require(notes.trim().length <= 240) { "Task notes must be 240 characters or fewer." }
        database.withTransaction {
            dao.insertRoomTask(
                RoomTaskEntity(
                    id = UUID.randomUUID().toString(),
                    roomId = room.id,
                    roomNumber = room.roomNumber,
                    taskType = taskType,
                    notes = notes.trim()
                )
            )
            dao.updateRoomCondition(
                room.id,
                if (taskType == "Maintenance") RoomCondition.MAINTENANCE
                else RoomCondition.NEEDS_CLEANING
            )
        }
    }

    suspend fun updateRoomTask(task: RoomTaskEntity, status: String) {
        require(status in setOf(
            RoomTaskStatus.OPEN, RoomTaskStatus.IN_PROGRESS, RoomTaskStatus.DONE
        )) { "Choose a valid task status." }
        database.withTransaction {
            dao.updateRoomTaskStatus(task.id, status)
            if (status == RoomTaskStatus.DONE) {
                val remainingTasks = dao.unfinishedTaskCount(task.roomId)
                if (remainingTasks == 0) {
                    dao.updateRoomCondition(task.roomId, RoomCondition.READY)
                } else if (dao.hasOpenMaintenanceTask(task.roomId)) {
                    dao.updateRoomCondition(task.roomId, RoomCondition.MAINTENANCE)
                } else {
                    dao.updateRoomCondition(task.roomId, RoomCondition.NEEDS_CLEANING)
                }
            }
        }
    }

    suspend fun addReview(
        reservation: ReservationEntity,
        rating: Int,
        comment: String
    ) {
        require(rating in 1..5) { "Review rating must be between 1 and 5." }
        require(comment.trim().length in 5..1000) {
            "Review comments must be 5 to 1,000 characters."
        }
        dao.insertReview(
            GuestReviewEntity(
                id = UUID.randomUUID().toString(),
                reservationId = reservation.id,
                guestName = reservation.guestName,
                comment = comment.trim(),
                rating = rating,
                sentiment = ReviewSentimentAnalyzer.analyze(comment, rating)
            )
        )
    }
}
