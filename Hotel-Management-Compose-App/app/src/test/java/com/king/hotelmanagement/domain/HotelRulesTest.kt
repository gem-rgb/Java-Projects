package com.king.hotelmanagement.domain

import com.king.hotelmanagement.data.HotelRoomEntity
import com.king.hotelmanagement.data.ReservationEntity
import com.king.hotelmanagement.data.ReservationStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HotelRulesTest {
    @Test
    fun rejectsInvalidGuestAndStayDetails() {
        val tomorrow = LocalDate.now().plusDays(1).toString()
        val dayAfter = LocalDate.now().plusDays(2).toString()
        assertEquals(
            "Enter the guest's full name.",
            HotelRules.validateReservation("", "guest@example.com", "+254712345678",
                tomorrow, dayAfter, "2")
        )
        assertEquals(
            "Check-out must be after check-in.",
            HotelRules.validateReservation("Guest Name", "guest@example.com", "+254712345678",
                tomorrow, tomorrow, "2")
        )
        assertEquals(
            "Guest count must be between 1 and 12.",
            HotelRules.validateReservation("Guest Name", "guest@example.com", "+254712345678",
                tomorrow, dayAfter, "0")
        )
    }

    @Test
    fun roomAvailabilityUsesCheckoutAsAnExclusiveBoundary() {
        val room = HotelRoomEntity(
            id = 1,
            roomNumber = "101",
            name = "Standard",
            category = "Standard",
            capacity = 2,
            nightlyRateKes = 8500,
            amenities = "Wi-Fi"
        )
        val reservation = ReservationEntity(
            id = "booked",
            guestName = "Guest",
            guestEmail = "guest@example.com",
            guestPhone = "+254712345678",
            roomId = 1,
            roomNumber = "101",
            roomName = "Standard",
            checkInDate = "2026-12-20",
            checkOutDate = "2026-12-22",
            guestCount = 2,
            nightlyRateKes = 8500
        )

        assertTrue(
            HotelRules.availableRooms(
                listOf(room), listOf(reservation),
                LocalDate.parse("2026-12-22"), LocalDate.parse("2026-12-24"), 2
            ).isNotEmpty()
        )
        assertTrue(
            HotelRules.availableRooms(
                listOf(room), listOf(reservation),
                LocalDate.parse("2026-12-21"), LocalDate.parse("2026-12-23"), 2
            ).isEmpty()
        )
    }

    @Test
    fun cancelledStaysDoNotBlockRooms() {
        val room = HotelRoomEntity(
            id = 1,
            roomNumber = "101",
            name = "Standard",
            category = "Standard",
            capacity = 2,
            nightlyRateKes = 8500,
            amenities = "Wi-Fi"
        )
        val cancelled = ReservationEntity(
            id = "cancelled",
            guestName = "Guest",
            guestEmail = "",
            guestPhone = "",
            roomId = 1,
            roomNumber = "101",
            roomName = "Standard",
            checkInDate = "2026-12-20",
            checkOutDate = "2026-12-22",
            guestCount = 1,
            nightlyRateKes = 8500,
            status = ReservationStatus.CANCELLED
        )

        assertEquals(
            listOf(room),
            HotelRules.availableRooms(
                listOf(room), listOf(cancelled),
                LocalDate.parse("2026-12-20"), LocalDate.parse("2026-12-22"), 1
            )
        )
    }

    @Test
    fun smartPricingIsBoundedAndReflectsDemand() {
        val date = LocalDate.parse("2026-12-21")
        val base = 10000L
        val quietRate = SmartRoomPricing.rateKes(base, date, 0.1, 5)
        val busyRate = SmartRoomPricing.rateKes(base, date, 0.95, 5)

        assertTrue(quietRate >= base * 0.8)
        assertTrue(busyRate <= base * 1.5)
        assertTrue(busyRate > quietRate)
        assertEquals(
            10000L,
            SmartRoomPricing.rateKes(base, date, 0.5, 5)
        )
    }

    @Test
    fun predictionsIgnoreCancelledBookings() {
        val room = HotelRoomEntity(
            id = 1,
            roomNumber = "101",
            name = "Standard",
            category = "Standard",
            capacity = 2,
            nightlyRateKes = 8500,
            amenities = "Wi-Fi"
        )
        val cancelled = ReservationEntity(
            id = "cancelled",
            guestName = "Guest",
            guestEmail = "",
            guestPhone = "",
            roomId = 1,
            roomNumber = "101",
            roomName = "Standard",
            checkInDate = "2026-12-12",
            checkOutDate = "2026-12-16",
            guestCount = 1,
            nightlyRateKes = 8500,
            status = ReservationStatus.CANCELLED
        )
        val today = LocalDate.parse("2026-12-11")
        val forecast = BookingPredictions.nextThirtyDays(listOf(room), listOf(cancelled), today)

        assertEquals(0, forecast.occupiedRoomNights)
        assertFalse(forecast.occupancyPercent < 0)
    }

    @Test
    fun classifiesReviewsUsingRatingAndLocalKeywords() {
        assertEquals(
            "Positive",
            ReviewSentimentAnalyzer.analyze("The room was clean and staff were friendly", 5)
        )
        assertEquals(
            "Needs attention",
            ReviewSentimentAnalyzer.analyze("The room was dirty and noisy", 1)
        )
        assertEquals(
            "Mixed",
            ReviewSentimentAnalyzer.analyze("The room was okay", 3)
        )
    }

    @Test
    fun assistantAnswersCommonHotelQuestionsLocally() {
        assertTrue(
            HotelAssistant.reply("How do I check in?").contains("Check in")
        )
        assertTrue(
            HotelAssistant.reply("Can I use M-PESA?").contains("secure merchant backend")
        )
    }
}
