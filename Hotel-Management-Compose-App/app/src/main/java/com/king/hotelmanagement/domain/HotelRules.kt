package com.king.hotelmanagement.domain

import com.king.hotelmanagement.data.GuestReviewEntity
import com.king.hotelmanagement.data.HotelRoomEntity
import com.king.hotelmanagement.data.ReservationEntity
import com.king.hotelmanagement.data.ReservationStatus
import com.king.hotelmanagement.data.ReviewSentiment
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

object HotelRules {
    fun validateReservation(
        guestName: String,
        email: String,
        phone: String,
        checkIn: String,
        checkOut: String,
        guests: String
    ): String? {
        if (guestName.trim().length < 2) return "Enter the guest's full name."
        if (guestName.trim().length > 100) return "Guest names must be 100 characters or fewer."
        if (!email.trim().matches(Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))) {
            return "Enter a valid email address."
        }
        val digits = phone.count(Char::isDigit)
        if (!phone.trim().matches(Regex("^\\+?[0-9 ()-]+$")) || digits !in 9..15) {
            return "Enter a valid phone number with 9 to 15 digits."
        }
        val arrival = runCatching { LocalDate.parse(checkIn) }.getOrNull()
            ?: return "Choose a valid check-in date (YYYY-MM-DD)."
        val departure = runCatching { LocalDate.parse(checkOut) }.getOrNull()
            ?: return "Choose a valid check-out date (YYYY-MM-DD)."
        if (arrival.isBefore(LocalDate.now())) return "Check-in cannot be in the past."
        if (!departure.isAfter(arrival)) return "Check-out must be after check-in."
        if (ChronoUnit.DAYS.between(arrival, departure) > 60) {
            return "A reservation can be up to 60 nights."
        }
        val guestCount = guests.toIntOrNull() ?: return "Enter the number of guests."
        if (guestCount !in 1..12) return "Guest count must be between 1 and 12."
        return null
    }

    fun availableRooms(
        rooms: List<HotelRoomEntity>,
        reservations: List<ReservationEntity>,
        checkIn: LocalDate,
        checkOut: LocalDate,
        guestCount: Int
    ): List<HotelRoomEntity> = rooms.filter { room ->
        room.condition == "Ready" &&
            room.capacity >= guestCount &&
            reservations.none { reservation ->
                reservation.roomId == room.id &&
                    reservation.status != ReservationStatus.CANCELLED &&
                    overlaps(
                        checkIn,
                        checkOut,
                        LocalDate.parse(reservation.checkInDate),
                        LocalDate.parse(reservation.checkOutDate)
                    )
            }
    }

    fun overlaps(
        firstStart: LocalDate,
        firstEnd: LocalDate,
        secondStart: LocalDate,
        secondEnd: LocalDate
    ): Boolean = firstStart.isBefore(secondEnd) && firstEnd.isAfter(secondStart)
}

object SmartRoomPricing {
    fun rateKes(
        baseRateKes: Long,
        date: LocalDate,
        occupancyRatio: Double,
        daysUntilArrival: Long
    ): Long {
        val occupancyFactor = when {
            occupancyRatio >= 0.9 -> 1.25
            occupancyRatio >= 0.7 -> 1.12
            occupancyRatio < 0.3 -> 0.9
            else -> 1.0
        }
        val weekendFactor = if (
            date.dayOfWeek == DayOfWeek.FRIDAY || date.dayOfWeek == DayOfWeek.SATURDAY
        ) 1.08 else 1.0
        val advanceFactor = if (daysUntilArrival >= 30) 0.95 else 1.0
        val adjusted = (baseRateKes * occupancyFactor * weekendFactor * advanceFactor)
            .coerceIn(baseRateKes * 0.8, baseRateKes * 1.5)
        return (kotlin.math.round(adjusted / 100.0) * 100).toLong()
    }
}

data class BookingForecast(
    val occupiedRoomNights: Int,
    val availableRoomNights: Int,
    val occupancyPercent: Int,
    val bookedReservations: Int
)

object BookingPredictions {
    fun nextThirtyDays(
        rooms: List<HotelRoomEntity>,
        reservations: List<ReservationEntity>,
        today: LocalDate = LocalDate.now()
    ): BookingForecast {
        val end = today.plusDays(30)
        val capacity = rooms.count { it.condition != "Maintenance" } * 30
        val occupiedNights = reservations
            .filter { it.status != ReservationStatus.CANCELLED }
            .sumOf { reservation ->
                val start = maxOf(today, LocalDate.parse(reservation.checkInDate))
                val finish = minOf(end, LocalDate.parse(reservation.checkOutDate))
                if (finish.isAfter(start)) ChronoUnit.DAYS.between(start, finish).toInt() else 0
            }
            .coerceAtMost(capacity)
        val ratio = if (capacity == 0) 0 else occupiedNights * 100 / capacity
        val expectedRatio = (ratio + 15).coerceAtMost(95)
        val expectedBookedRooms = rooms.size * expectedRatio / 100
        return BookingForecast(
            occupiedRoomNights = occupiedNights,
            availableRoomNights = capacity,
            occupancyPercent = expectedRatio,
            bookedReservations = maxOf(
                reservations.count {
                    it.status != ReservationStatus.CANCELLED &&
                        LocalDate.parse(it.checkOutDate).isAfter(today)
                },
                expectedBookedRooms
            )
        )
    }
}

object ReviewSentimentAnalyzer {
    private val positiveWords = setOf(
        "amazing", "clean", "comfortable", "excellent", "friendly", "great", "helpful",
        "love", "lovely", "perfect", "recommend", "relaxing", "wonderful", "good",
        "nzuri", "safi", "asante", "poa"
    )
    private val negativeWords = setOf(
        "bad", "broken", "dirty", "disappointed", "expensive", "late", "noisy", "poor",
        "rude", "slow", "uncomfortable", "worst", "issue", "problem", "not",
        "mbaya", "chafu", "kechlewa"
    )

    fun analyze(comment: String, rating: Int): String {
        val words = comment.lowercase(Locale.ROOT).split(Regex("[^\\p{L}]+"))
            .filter(String::isNotBlank)
        val score = words.count(positiveWords::contains) - words.count(negativeWords::contains)
        return when {
            rating <= 2 || score <= -2 -> ReviewSentiment.NEGATIVE
            rating >= 4 && score >= 0 -> ReviewSentiment.POSITIVE
            else -> ReviewSentiment.MIXED
        }
    }
}

object HotelAssistant {
    fun reply(question: String): String {
        val query = question.trim().lowercase(Locale.ROOT)
        if (query.isBlank()) return "Ask me about rooms, check-in, checkout, invoices, or payments."
        return when {
            listOf("room", "available", "recommend").any(query::contains) ->
                "Open Room search, choose your dates and guest count, then compare ready rooms. The recommendation highlights the best fit within capacity."
            listOf("check in", "check-in", "arrival").any(query::contains) ->
                "Find the reservation in Bookings and choose Check in when the guest arrives. The check-in time is saved on this device."
            listOf("check out", "checkout", "check-out", "departure").any(query::contains) ->
                "Choose Check out on an active stay. The room is then marked as needing housekeeping."
            listOf("invoice", "payment", "mpesa", "m-pesa", "airtel").any(query::contains) ->
                "Invoices are available on each reservation. Payment methods include M-PESA and Airtel Money for staff-recorded payment entries. Live collection requires a secure merchant backend."
            listOf("clean", "housekeeping", "maintenance", "repair").any(query::contains) ->
                "Use Operations to open housekeeping and maintenance tasks. Change a task to In progress or Done; room readiness follows the open task."
            listOf("price", "pricing", "rate", "cost").any(query::contains) ->
                "Room estimates adjust the base rate using weekend dates and current occupancy. Final prices are estimates and can be reviewed by hotel staff."
            listOf("review", "sentiment", "feedback").any(query::contains) ->
                "Guest reviews are tagged with a lightweight local sentiment estimate. Check Insights to see the positive, mixed, and attention-needed counts."
            else ->
                "I can help with room availability, recommendations, reservation check-in/out, invoices, payment methods, housekeeping, room pricing, and guest reviews."
        }
    }
}

data class AnalyzedReview(val review: GuestReviewEntity, val sentiment: String)
