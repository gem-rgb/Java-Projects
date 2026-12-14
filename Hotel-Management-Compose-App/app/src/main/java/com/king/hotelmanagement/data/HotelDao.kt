package com.king.hotelmanagement.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface HotelDao {
    @Query("SELECT * FROM hotel_rooms ORDER BY roomNumber")
    fun observeRooms(): Flow<List<HotelRoomEntity>>

    @Query("SELECT * FROM reservations ORDER BY checkInDate, guestName")
    fun observeReservations(): Flow<List<ReservationEntity>>

    @Query("SELECT * FROM invoices ORDER BY updatedAt DESC")
    fun observeInvoices(): Flow<List<InvoiceEntity>>

    @Query("SELECT * FROM invoices WHERE reservationId = :reservationId LIMIT 1")
    suspend fun findInvoice(reservationId: String): InvoiceEntity?

    @Query("SELECT * FROM room_tasks ORDER BY createdAt DESC")
    fun observeRoomTasks(): Flow<List<RoomTaskEntity>>

    @Query("SELECT * FROM guest_reviews ORDER BY createdAt DESC")
    fun observeReviews(): Flow<List<GuestReviewEntity>>

    @Query("SELECT COUNT(*) FROM hotel_rooms")
    suspend fun roomCount(): Int

    @Query("SELECT COUNT(*) FROM room_tasks WHERE roomId = :roomId AND status != 'Done'")
    suspend fun unfinishedTaskCount(roomId: Long): Int

    @Query("SELECT EXISTS(SELECT 1 FROM room_tasks WHERE roomId = :roomId AND status != 'Done' AND taskType = 'Maintenance')")
    suspend fun hasOpenMaintenanceTask(roomId: Long): Boolean

    @Query("SELECT * FROM reservations WHERE roomId = :roomId AND status != 'Cancelled' AND checkInDate < :checkOut AND checkOutDate > :checkIn")
    suspend fun findConflictingReservations(
        roomId: Long,
        checkIn: String,
        checkOut: String
    ): List<ReservationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRooms(rooms: List<HotelRoomEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReservation(reservation: ReservationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoice(invoice: InvoiceEntity)

    @Transaction
    suspend fun insertReservationAndInvoice(
        reservation: ReservationEntity,
        invoice: InvoiceEntity
    ) {
        insertReservation(reservation)
        insertInvoice(invoice)
    }

    @Transaction
    suspend fun updateReservationAndInvoice(
        reservation: ReservationEntity,
        invoice: InvoiceEntity
    ) {
        insertReservation(reservation)
        insertInvoice(invoice)
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoomTask(task: RoomTaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReview(review: GuestReviewEntity)

    @Query("UPDATE reservations SET status = :status, checkedInAt = :checkInTime, checkedOutAt = :checkOutTime WHERE id = :id")
    suspend fun updateReservationStatus(
        id: String,
        status: String,
        checkInTime: Long?,
        checkOutTime: Long?
    )

    @Query("UPDATE invoices SET paidAmountKes = :paidAmountKes, paymentStatus = :status, paymentMethod = :method, transactionReference = :reference, updatedAt = :updatedAt WHERE reservationId = :reservationId")
    suspend fun updateInvoicePayment(
        reservationId: String,
        paidAmountKes: Long,
        status: String,
        method: String,
        reference: String,
        updatedAt: Long
    )

    @Query("UPDATE room_tasks SET status = :status WHERE id = :id")
    suspend fun updateRoomTaskStatus(id: String, status: String)

    @Query("UPDATE hotel_rooms SET condition = :condition WHERE id = :id")
    suspend fun updateRoomCondition(id: Long, condition: String)
}
