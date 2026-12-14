package com.king.hotelmanagement.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        HotelRoomEntity::class,
        ReservationEntity::class,
        InvoiceEntity::class,
        RoomTaskEntity::class,
        GuestReviewEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class HotelDatabase : RoomDatabase() {
    abstract fun hotelDao(): HotelDao

    companion object {
        @Volatile
        private var instance: HotelDatabase? = null

        fun getInstance(context: Context): HotelDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    HotelDatabase::class.java,
                    "imena-hotel.db"
                )
                    .build()
                    .also { instance = it }
            }

        fun defaultRooms(): List<HotelRoomEntity> = listOf(
            HotelRoomEntity(roomNumber = "101", name = "Garden Standard", category = "Standard", capacity = 2, nightlyRateKes = 8500, amenities = "Queen bed, Wi-Fi, garden view"),
            HotelRoomEntity(roomNumber = "102", name = "Garden Standard", category = "Standard", capacity = 2, nightlyRateKes = 8500, amenities = "Queen bed, Wi-Fi, garden view"),
            HotelRoomEntity(roomNumber = "203", name = "City Deluxe", category = "Deluxe", capacity = 3, nightlyRateKes = 14500, amenities = "King bed, breakfast, city view"),
            HotelRoomEntity(roomNumber = "204", name = "City Deluxe", category = "Deluxe", capacity = 3, nightlyRateKes = 14500, amenities = "King bed, breakfast, city view"),
            HotelRoomEntity(roomNumber = "301", name = "Family Suite", category = "Suite", capacity = 5, nightlyRateKes = 24500, amenities = "Two bedrooms, kitchenette, breakfast"),
            HotelRoomEntity(roomNumber = "302", name = "Family Suite", category = "Suite", capacity = 5, nightlyRateKes = 24500, amenities = "Two bedrooms, kitchenette, breakfast"),
            HotelRoomEntity(roomNumber = "401", name = "Executive Loft", category = "Executive", capacity = 2, nightlyRateKes = 32000, amenities = "Lounge, balcony, airport transfer"),
            HotelRoomEntity(roomNumber = "402", name = "Executive Loft", category = "Executive", capacity = 2, nightlyRateKes = 32000, amenities = "Lounge, balcony, airport transfer")
        )
    }
}
