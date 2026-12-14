package com.king.hotelmanagement.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "hotel_rooms")
data class HotelRoomEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val roomNumber: String,
    val name: String,
    val category: String,
    val capacity: Int,
    val nightlyRateKes: Long,
    val amenities: String,
    val condition: String = RoomCondition.READY
)

@Entity(tableName = "reservations", indices = [androidx.room.Index(value = ["roomId"])])
data class ReservationEntity(
    @PrimaryKey val id: String,
    val guestName: String,
    val guestEmail: String,
    val guestPhone: String,
    val roomId: Long,
    val roomNumber: String,
    val roomName: String,
    val checkInDate: String,
    val checkOutDate: String,
    val guestCount: Int,
    val nightlyRateKes: Long,
    val status: String = ReservationStatus.CONFIRMED,
    val checkedInAt: Long? = null,
    val checkedOutAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    val totalKes: Long
        get() {
            val nights = runCatching {
                java.time.temporal.ChronoUnit.DAYS.between(
                    java.time.LocalDate.parse(checkInDate),
                    java.time.LocalDate.parse(checkOutDate)
                ).coerceAtLeast(0)
            }.getOrDefault(0)
            return nightlyRateKes * nights
        }
}

@Entity(
    tableName = "invoices",
    indices = [
        androidx.room.Index(value = ["reservationId"], unique = true),
        androidx.room.Index(value = ["invoiceNumber"], unique = true)
    ]
)
data class InvoiceEntity(
    @PrimaryKey val id: String,
    val reservationId: String,
    val invoiceNumber: String,
    val amountKes: Long,
    val paidAmountKes: Long = 0,
    val paymentStatus: String = PaymentStatus.UNPAID,
    val paymentMethod: String = PaymentMethod.MANUAL,
    val transactionReference: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "room_tasks", indices = [androidx.room.Index(value = ["roomId"])])
data class RoomTaskEntity(
    @PrimaryKey val id: String,
    val roomId: Long,
    val roomNumber: String,
    val taskType: String,
    val notes: String,
    val status: String = RoomTaskStatus.OPEN,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "guest_reviews",
    indices = [androidx.room.Index(value = ["reservationId"], unique = true)]
)
data class GuestReviewEntity(
    @PrimaryKey val id: String,
    val reservationId: String,
    val guestName: String,
    val comment: String,
    val rating: Int,
    val sentiment: String,
    val createdAt: Long = System.currentTimeMillis()
)

object ReservationStatus {
    const val CONFIRMED = "Confirmed"
    const val CHECKED_IN = "Checked in"
    const val CHECKED_OUT = "Checked out"
    const val CANCELLED = "Cancelled"
}

object RoomCondition {
    const val READY = "Ready"
    const val NEEDS_CLEANING = "Needs cleaning"
    const val MAINTENANCE = "Maintenance"
}

object PaymentStatus {
    const val UNPAID = "Unpaid"
    const val PART_PAID = "Part paid"
    const val PAID = "Paid"
}

object PaymentMethod {
    const val MANUAL = "Manual / cash"
    const val MPESA = "Safaricom M-PESA"
    const val AIRTEL_MONEY = "Airtel Money"
    const val BANK = "Bank transfer"
}

object RoomTaskStatus {
    const val OPEN = "Open"
    const val IN_PROGRESS = "In progress"
    const val DONE = "Done"
}

object ReviewSentiment {
    const val POSITIVE = "Positive"
    const val MIXED = "Mixed"
    const val NEGATIVE = "Needs attention"
}
