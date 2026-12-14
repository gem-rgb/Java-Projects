package com.king.hotelmanagement.ui

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.king.hotelmanagement.HotelUiState
import com.king.hotelmanagement.HotelViewModel
import com.king.hotelmanagement.data.HotelRoomEntity
import com.king.hotelmanagement.data.ReservationEntity
import com.king.hotelmanagement.data.ReservationStatus
import com.king.hotelmanagement.data.RoomTaskEntity
import com.king.hotelmanagement.data.RoomTaskStatus
import com.king.hotelmanagement.domain.BookingPredictions
import com.king.hotelmanagement.domain.HotelRules
import com.king.hotelmanagement.domain.SmartRoomPricing
import java.time.LocalDate
import java.util.Locale
import kotlinx.coroutines.launch

private enum class HotelTab(val label: String) {
    OVERVIEW("Home"),
    ROOMS("Rooms"),
    BOOKINGS("Bookings"),
    OPERATIONS("Operations"),
    INSIGHTS("Insights")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HotelApp(viewModel: HotelViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableStateOf(HotelTab.OVERVIEW) }
    var bookingRoom by remember { mutableStateOf<HotelRoomEntity?>(null) }
    var paymentReservation by remember { mutableStateOf<ReservationEntity?>(null) }
    var reviewReservation by remember { mutableStateOf<ReservationEntity?>(null) }
    var showTaskDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    LaunchedEffect(state.notice, state.errorMessage) {
        val message = state.errorMessage ?: state.notice
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            if (state.notice != null) viewModel.clearNotice()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = when (selectedTab) {
                                HotelTab.OVERVIEW -> "IMENA"
                                else -> selectedTab.label
                            },
                            fontWeight = FontWeight.Bold
                        )
                        if (selectedTab == HotelTab.OVERVIEW) {
                            Text(
                                text = "HOTEL OPERATIONS  •  NAIROBI",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                HotelTab.values().forEach { tab ->
                    val icon = when (tab) {
                        HotelTab.OVERVIEW -> Icons.Default.Home
                        HotelTab.ROOMS -> Icons.Default.Bed
                        HotelTab.BOOKINGS -> Icons.Default.CalendarMonth
                        HotelTab.OPERATIONS -> Icons.Default.Build
                        HotelTab.INSIGHTS -> Icons.Default.Analytics
                    }
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = { Icon(icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        if (state.isLoading) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator()
                Spacer(Modifier.height(12.dp))
                Text("Preparing your hotel workspace…")
            }
        } else if (state.errorMessage != null && state.rooms.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    "Hotel data is unavailable",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(state.errorMessage.orEmpty())
            }
        } else {
            when (selectedTab) {
                HotelTab.OVERVIEW -> OverviewScreen(
                    state = state,
                    onFindRoom = { selectedTab = HotelTab.ROOMS },
                    onBookings = { selectedTab = HotelTab.BOOKINGS },
                    onOperations = { selectedTab = HotelTab.OPERATIONS },
                    modifier = Modifier.padding(padding)
                )
                HotelTab.ROOMS -> RoomSearchScreen(
                    state = state,
                    onBook = { bookingRoom = it },
                    modifier = Modifier.padding(padding)
                )
                HotelTab.BOOKINGS -> BookingManagementScreen(
                    state = state,
                    onInvoice = { paymentReservation = it },
                    onShareInvoice = { reservation ->
                        shareInvoice(
                            context,
                            reservation,
                            state.invoices.firstOrNull { it.reservationId == reservation.id },
                            onError = { message ->
                                scope.launch { snackbarHostState.showSnackbar(message) }
                            }
                        )
                    },
                    onReview = { reviewReservation = it },
                    onStatusChange = viewModel::updateReservationStatus,
                    modifier = Modifier.padding(padding)
                )
                HotelTab.OPERATIONS -> OperationsScreen(
                    state = state,
                    onAddTask = { showTaskDialog = true },
                    onUpdateTask = viewModel::updateRoomTask,
                    modifier = Modifier.padding(padding)
                )
                HotelTab.INSIGHTS -> InsightsScreen(
                    state = state,
                    modifier = Modifier.padding(padding)
                )
            }
        }
    }

    bookingRoom?.let { room ->
        BookingDialog(
            room = room,
            state = state,
            onDismiss = { bookingRoom = null },
            onBook = { guestName, email, phone, arrival, departure, guests ->
                viewModel.createReservation(
                    room, guestName, email, phone, arrival, departure, guests
                )
                bookingRoom = null
                selectedTab = HotelTab.BOOKINGS
            }
        )
    }

    paymentReservation?.let { reservation ->
        val invoice = state.invoices.firstOrNull { it.reservationId == reservation.id }
        if (invoice == null) {
            AlertDialog(
                onDismissRequest = { paymentReservation = null },
                title = { Text("Invoice unavailable") },
                text = { Text("No invoice is stored for this reservation.") },
                confirmButton = {
                    TextButton(onClick = { paymentReservation = null }) { Text("Close") }
                }
            )
        } else {
            PaymentDialog(
                reservation = reservation,
                invoice = invoice,
                onDismiss = { paymentReservation = null },
                onRecordPayment = { amount, method, reference ->
                    viewModel.recordPayment(reservation.id, amount, method, reference)
                    paymentReservation = null
                }
            )
        }
    }

    reviewReservation?.let { reservation ->
        ReviewDialog(
            reservation = reservation,
            onDismiss = { reviewReservation = null },
            onSave = { rating, comment ->
                viewModel.addReview(reservation, rating, comment)
                reviewReservation = null
            }
        )
    }

    if (showTaskDialog) {
        RoomTaskDialog(
            rooms = state.rooms,
            onDismiss = { showTaskDialog = false },
            onCreate = { room, type, notes ->
                viewModel.addRoomTask(room, type, notes)
                showTaskDialog = false
            }
        )
    }
}

@Composable
private fun OverviewScreen(
    state: HotelUiState,
    onFindRoom: () -> Unit,
    onBookings: () -> Unit,
    onOperations: () -> Unit,
    modifier: Modifier = Modifier
) {
    val forecast = BookingPredictions.nextThirtyDays(state.rooms, state.reservations)
    val today = LocalDate.now()
    val todayArrivals = state.reservations.count {
        it.status == ReservationStatus.CONFIRMED && it.checkInDate == today.toString()
    }
    val occupied = state.reservations.count {
        it.status == ReservationStatus.CHECKED_IN
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, top = 14.dp, end = 18.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            WelcomeCard(
                roomCount = state.rooms.size,
                occupiedCount = occupied,
                arrivals = todayArrivals,
                onFindRoom = onFindRoom
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard(
                    title = "Arrivals today",
                    value = todayArrivals.toString(),
                    detail = "Today's check-ins",
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Tasks open",
                    value = state.roomTasks.count { it.status != RoomTaskStatus.DONE }.toString(),
                    detail = "Cleaning & repairs",
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            MetricCard(
                title = "30-day outlook",
                value = "${forecast.occupancyPercent}%",
                detail = "${forecast.bookedReservations} expected reservations • local estimate"
            )
        }
        item {
            QuickActionsCard(onBookings = onBookings, onOperations = onOperations)
        }
        item { HotelAssistantCard() }
    }
}

@Composable
private fun RoomSearchScreen(
    state: HotelUiState,
    onBook: (HotelRoomEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var arrivalText by remember { mutableStateOf(LocalDate.now().plusDays(1).toString()) }
    var departureText by remember { mutableStateOf(LocalDate.now().plusDays(2).toString()) }
    var guestsText by remember { mutableStateOf("2") }
    var searchText by remember { mutableStateOf("") }
    val arrival = runCatching { LocalDate.parse(arrivalText) }.getOrNull()
    val departure = runCatching { LocalDate.parse(departureText) }.getOrNull()
    val guests = guestsText.toIntOrNull()?.coerceIn(1, 12) ?: 1
    val available = if (arrival != null && departure != null && departure.isAfter(arrival)) {
        HotelRules.availableRooms(state.rooms, state.reservations, arrival, departure, guests)
    } else {
        emptyList()
    }
    val query = searchText.trim().lowercase(Locale.ROOT)
    val results = available
        .filter {
            query.isBlank() || it.name.lowercase(Locale.ROOT).contains(query) ||
                it.category.lowercase(Locale.ROOT).contains(query) ||
                it.amenities.lowercase(Locale.ROOT).contains(query) ||
                it.roomNumber.lowercase(Locale.ROOT).contains(query)
        }
        .sortedWith(compareBy<HotelRoomEntity> { it.capacity - guests }.thenBy { it.nightlyRateKes })
    val occupancy = state.reservations.count {
        it.status != ReservationStatus.CANCELLED
    }.toDouble() / state.rooms.size.coerceAtLeast(1)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, top = 8.dp, end = 18.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "Find your perfect stay",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 2.dp)
            )
            Text(
                "Search live room availability and get a best-fit recommendation.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HotelTextField(
                        value = arrivalText,
                        onValueChange = { arrivalText = it },
                        label = "Check-in (YYYY-MM-DD)",
                        modifier = Modifier.weight(1f)
                    )
                    HotelTextField(
                        value = departureText,
                        onValueChange = { departureText = it },
                        label = "Check-out",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HotelTextField(
                        value = guestsText,
                        onValueChange = { guestsText = it.filter(Char::isDigit).take(2) },
                        label = "Guests",
                        modifier = Modifier.width(110.dp)
                    )
                    HotelTextField(
                        value = searchText,
                        onValueChange = { searchText = it },
                        label = "Room or amenity",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        if (arrival == null || departure == null || !departure.isAfter(arrival)) {
            item {
                Text(
                    "Enter valid dates, with check-out after check-in.",
                    color = MaterialTheme.colorScheme.error
                )
            }
        } else if (results.isEmpty()) {
            item {
                EmptyCard(
                    title = "No matching rooms",
                    detail = "Try different dates, guest counts, or search terms."
                )
            }
        } else {
            items(results.size) { index ->
                val room = results[index]
                val rate = SmartRoomPricing.rateKes(
                    room.nightlyRateKes,
                    arrival,
                    occupancy.coerceIn(0.0, 1.0),
                    java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), arrival)
                )
                RoomCard(
                    room = room,
                    estimateRateKes = rate,
                    recommended = index == 0,
                    onBook = { onBook(room) }
                )
            }
        }
    }
}

@Composable
private fun BookingManagementScreen(
    state: HotelUiState,
    onInvoice: (ReservationEntity) -> Unit,
    onShareInvoice: (ReservationEntity) -> Unit,
    onReview: (ReservationEntity) -> Unit,
    onStatusChange: (ReservationEntity, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    val normalizedQuery = query.trim().lowercase(Locale.ROOT)
    val bookings = state.reservations.filter {
        normalizedQuery.isBlank() ||
            it.guestName.lowercase(Locale.ROOT).contains(normalizedQuery) ||
            it.roomNumber.lowercase(Locale.ROOT).contains(normalizedQuery) ||
            it.id.lowercase(Locale.ROOT).contains(normalizedQuery)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, top = 10.dp, end = 18.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "Reservations",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Manage stays, arrivals, invoices, and guest feedback.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            HotelTextField(
                value = query,
                onValueChange = { query = it },
                label = "Search guest, room, or booking"
            )
        }
        if (bookings.isEmpty()) {
            item {
                EmptyCard(
                    title = "No reservations found",
                    detail = "Search for a guest or create a booking from Rooms."
                )
            }
        } else {
            items(bookings.size) { index ->
                val reservation = bookings[index]
                val invoice = state.invoices.firstOrNull {
                    it.reservationId == reservation.id
                }
                ReservationCard(
                    reservation = reservation,
                    invoiceStatus = invoice?.paymentStatus ?: "Invoice missing",
                    paidKes = invoice?.paidAmountKes ?: 0,
                    onInvoice = { onInvoice(reservation) },
                    onShareInvoice = { onShareInvoice(reservation) },
                    onReview = { onReview(reservation) },
                    onCheckIn = {
                        onStatusChange(reservation, ReservationStatus.CHECKED_IN)
                    },
                    onCheckOut = {
                        onStatusChange(reservation, ReservationStatus.CHECKED_OUT)
                    },
                    onCancel = {
                        onStatusChange(reservation, ReservationStatus.CANCELLED)
                    }
                )
            }
        }
    }
}

@Composable
private fun OperationsScreen(
    state: HotelUiState,
    onAddTask: () -> Unit,
    onUpdateTask: (RoomTaskEntity, String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, top = 10.dp, end = 18.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "Housekeeping & maintenance",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Track room turnover, cleaning, and repairs.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            Button(onClick = onAddTask, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Build, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Create room task")
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricCard(
                    title = "Needs cleaning",
                    value = state.rooms.count {
                        it.condition == "Needs cleaning"
                    }.toString(),
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Maintenance",
                    value = state.rooms.count { it.condition == "Maintenance" }.toString(),
                    modifier = Modifier.weight(1f)
                )
            }
        }
        if (state.roomTasks.isEmpty()) {
            item {
                EmptyCard(
                    title = "All clear",
                    detail = "New housekeeping tasks are added after check-out."
                )
            }
        } else {
            items(state.roomTasks.size) { index ->
                val task = state.roomTasks[index]
                RoomTaskCard(task = task, onAdvance = {
                    val next = when (task.status) {
                        RoomTaskStatus.OPEN -> RoomTaskStatus.IN_PROGRESS
                        RoomTaskStatus.IN_PROGRESS -> RoomTaskStatus.DONE
                        else -> RoomTaskStatus.OPEN
                    }
                    onUpdateTask(task, next)
                })
            }
        }
    }
}

@Composable
private fun InsightsScreen(
    state: HotelUiState,
    modifier: Modifier = Modifier
) {
    val forecast = BookingPredictions.nextThirtyDays(state.rooms, state.reservations)
    val positive = state.reviews.count { it.sentiment == "Positive" }
    val mixed = state.reviews.count { it.sentiment == "Mixed" }
    val attention = state.reviews.count { it.sentiment == "Needs attention" }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, top = 10.dp, end = 18.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "Insights & guest care",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                "On-device estimates from your locally stored hotel data.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            MetricCard(
                title = "30-day booking outlook",
                value = "${forecast.occupancyPercent}% expected occupancy",
                detail = "${forecast.occupiedRoomNights} booked room nights today; ${forecast.availableRoomNights} total room nights in the forecast window."
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricCard(
                    title = "Positive",
                    value = positive.toString(),
                    detail = "Reviews",
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Mixed",
                    value = mixed.toString(),
                    detail = "Reviews",
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Review",
                    value = attention.toString(),
                    detail = "Attention",
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            HotelAssistantCard()
        }
        if (state.reviews.isEmpty()) {
            item {
                EmptyCard(
                    title = "No guest reviews yet",
                    detail = "Add a review from a reservation to see local sentiment analysis."
                )
            }
        } else {
            items(state.reviews.size) { index ->
                ReviewCard(state.reviews[index])
            }
        }
    }
}

private fun shareInvoice(
    context: android.content.Context,
    reservation: ReservationEntity,
    invoice: com.king.hotelmanagement.data.InvoiceEntity?,
    onError: (String) -> Unit
) {
    if (invoice == null) {
        onError("No invoice is stored for this reservation.")
        return
    }
    val nights = java.time.temporal.ChronoUnit.DAYS.between(
        LocalDate.parse(reservation.checkInDate),
        LocalDate.parse(reservation.checkOutDate)
    )
    val text = """
        IMENA HOTEL — INVOICE
        Invoice: ${invoice.invoiceNumber}
        Guest: ${reservation.guestName}
        Room: ${reservation.roomNumber} • ${reservation.roomName}
        Stay: ${reservation.checkInDate} to ${reservation.checkOutDate} ($nights nights)
        Rate: ${formatKes(reservation.nightlyRateKes)} per night
        Total: ${formatKes(invoice.amountKes)}
        Paid: ${formatKes(invoice.paidAmountKes)}
        Balance: ${formatKes((invoice.amountKes - invoice.paidAmountKes).coerceAtLeast(0))}
        Status: ${invoice.paymentStatus}
    """.trimIndent()

    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Invoice ${invoice.invoiceNumber}")
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching { context.startActivity(Intent.createChooser(sendIntent, "Share invoice")) }
        .onFailure { onError(it.localizedMessage ?: "Invoice could not be shared.") }
}

internal fun formatKes(amount: Long): String =
    "KES " + String.format(Locale.US, "%,d", amount)
