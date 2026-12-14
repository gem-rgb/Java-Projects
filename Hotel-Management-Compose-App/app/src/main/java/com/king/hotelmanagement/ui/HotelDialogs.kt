package com.king.hotelmanagement.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.king.hotelmanagement.data.HotelRoomEntity
import com.king.hotelmanagement.data.InvoiceEntity
import com.king.hotelmanagement.data.PaymentMethod
import com.king.hotelmanagement.data.ReservationEntity
import com.king.hotelmanagement.domain.HotelRules
import java.time.LocalDate

@Composable
internal fun BookingDialog(
    room: HotelRoomEntity,
    state: com.king.hotelmanagement.HotelUiState,
    onDismiss: () -> Unit,
    onBook: (
        guestName: String,
        email: String,
        phone: String,
        arrival: String,
        departure: String,
        guests: Int
    ) -> Unit
) {
    var guestName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var arrival by remember { mutableStateOf(LocalDate.now().plusDays(1).toString()) }
    var departure by remember { mutableStateOf(LocalDate.now().plusDays(2).toString()) }
    var guests by remember { mutableStateOf("2".takeIf { room.capacity >= 2 } ?: "1") }
    var error by remember { mutableStateOf<String?>(null) }
    val occupancy = state.reservations.count {
        it.status != "Cancelled"
    }.toDouble() / state.rooms.size.coerceAtLeast(1)
    val date = runCatching { LocalDate.parse(arrival) }.getOrNull()
    val estimate = if (date != null) {
        com.king.hotelmanagement.domain.SmartRoomPricing.rateKes(
            room.nightlyRateKes,
            date,
            occupancy.coerceIn(0.0, 1.0),
            java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), date)
        )
    } else {
        room.nightlyRateKes
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Book ${room.name}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Room ${room.roomNumber} • up to ${room.capacity} guests",
                    fontWeight = FontWeight.SemiBold
                )
                Text("${formatKes(estimate)} / night • estimated dynamic rate")
                HotelTextField(guestName, { guestName = it; error = null }, "Guest full name")
                HotelTextField(email, { email = it; error = null }, "Guest email")
                HotelTextField(
                    phone,
                    { phone = it; error = null },
                    "Guest phone (Kenya)",
                    keyboardType = KeyboardType.Phone
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HotelTextField(
                        arrival,
                        { arrival = it; error = null },
                        "Check-in date",
                        modifier = Modifier.weight(1f)
                    )
                    HotelTextField(
                        departure,
                        { departure = it; error = null },
                        "Check-out",
                        modifier = Modifier.weight(1f)
                    )
                }
                HotelTextField(
                    guests,
                    { guests = it.filter(Char::isDigit).take(2); error = null },
                    "Guests",
                    keyboardType = KeyboardType.Number
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Button(onClick = {
                error = HotelRules.validateReservation(
                    guestName, email, phone, arrival, departure, guests
                ) ?: if ((guests.toIntOrNull() ?: 0) > room.capacity) {
                    "This room accommodates up to ${room.capacity} guests."
                } else if (HotelRules.availableRooms(
                        listOf(room),
                        state.reservations,
                        runCatching { LocalDate.parse(arrival) }.getOrDefault(LocalDate.MIN),
                        runCatching { LocalDate.parse(departure) }.getOrDefault(LocalDate.MIN),
                        guests.toIntOrNull() ?: 0
                    ).isEmpty()
                ) {
                    "This room is unavailable for the selected dates."
                } else {
                    null
                }
                if (error == null) {
                    onBook(
                        guestName.trim(),
                        email.trim(),
                        phone.trim(),
                        arrival,
                        departure,
                        guests.toInt()
                    )
                }
            }) { Text("Create reservation") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
internal fun PaymentDialog(
    reservation: ReservationEntity,
    invoice: InvoiceEntity,
    onDismiss: () -> Unit,
    onRecordPayment: (amount: Long, method: String, reference: String) -> Unit
) {
    val balance = (invoice.amountKes - invoice.paidAmountKes).coerceAtLeast(0)
    var amount by remember(invoice.id) { mutableStateOf(balance.toString()) }
    var method by remember(invoice.id) { mutableStateOf(PaymentMethod.MANUAL) }
    var reference by remember(invoice.id) { mutableStateOf("") }
    var error by remember(invoice.id) { mutableStateOf<String?>(null) }
    val methods = listOf(
        PaymentMethod.MANUAL,
        PaymentMethod.MPESA,
        PaymentMethod.AIRTEL_MONEY,
        PaymentMethod.BANK
    )
    val providerCollection = method == PaymentMethod.MPESA ||
        method == PaymentMethod.AIRTEL_MONEY

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Invoice ${invoice.invoiceNumber}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Invoice total: ${formatKes(invoice.amountKes)}")
                Text("Paid: ${formatKes(invoice.paidAmountKes)}")
                Text(
                    "Balance: ${formatKes(balance)}",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                HotelTextField(
                    amount,
                    { amount = it.filter(Char::isDigit).take(10); error = null },
                    "Amount received (KES)",
                    keyboardType = KeyboardType.Number
                )
                Text("Payment method", fontWeight = FontWeight.SemiBold)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    methods.forEach { option ->
                        FilterChip(
                            selected = method == option,
                            onClick = { method = option; error = null },
                            label = { Text(option) }
                        )
                    }
                }
                if (providerCollection) {
                    Text(
                        "This records a provider payment that staff have already confirmed. " +
                            "It does not initiate a live M-PESA or Airtel Money transfer; " +
                            "that requires a secure merchant backend.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                HotelTextField(
                    reference,
                    { reference = it.take(60); error = null },
                    "Transaction reference (optional)"
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Button(onClick = {
                val parsed = amount.toLongOrNull()
                error = when {
                    parsed == null || parsed <= 0 -> "Enter a payment amount greater than zero."
                    parsed > balance -> "Payment exceeds the remaining invoice balance."
                    reference.length > 60 -> "Reference must be 60 characters or fewer."
                    else -> null
                }
                if (error == null && parsed != null) {
                    onRecordPayment(parsed, method, reference.trim())
                }
            }, enabled = balance > 0) {
                Text("Record confirmed payment")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
internal fun ReviewDialog(
    reservation: ReservationEntity,
    onDismiss: () -> Unit,
    onSave: (rating: Int, comment: String) -> Unit
) {
    var rating by remember { mutableStateOf(5) }
    var comment by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Review • ${reservation.guestName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Choose a rating")
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    (1..5).forEach { star ->
                        FilterChip(
                            selected = rating == star,
                            onClick = { rating = star },
                            label = { Text("$star ★") }
                        )
                    }
                }
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it.take(1000); error = null },
                    label = { Text("Guest comments") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 5
                )
                Text(
                    "A lightweight local sentiment estimate is added automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Button(onClick = {
                error = if (comment.trim().length < 5) {
                    "Review comments must be at least 5 characters."
                } else {
                    null
                }
                if (error == null) onSave(rating, comment.trim())
            }) { Text("Save review") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@androidx.compose.material3.ExperimentalMaterial3Api
@Composable
internal fun RoomTaskDialog(
    rooms: List<HotelRoomEntity>,
    onDismiss: () -> Unit,
    onCreate: (room: HotelRoomEntity, type: String, notes: String) -> Unit
) {
    var selectedRoom by remember(rooms) { mutableStateOf(rooms.firstOrNull()) }
    var expanded by remember { mutableStateOf(false) }
    var taskType by remember { mutableStateOf("Housekeeping") }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create room task") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.material3.ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedRoom?.let {
                            "Room ${it.roomNumber} • ${it.name}"
                        }.orEmpty(),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Room") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )
                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        rooms.forEach { room ->
                            DropdownMenuItem(
                                text = { Text("Room ${room.roomNumber} • ${room.name}") },
                                onClick = {
                                    selectedRoom = room
                                    expanded = false
                                }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Housekeeping", "Maintenance").forEach { option ->
                        FilterChip(
                            selected = taskType == option,
                            onClick = { taskType = option },
                            label = { Text(option) }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(240); error = null },
                    label = { Text("Task notes") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Button(onClick = {
                error = if (selectedRoom == null) "Choose a room."
                else if (notes.trim().length > 240) "Notes are limited to 240 characters."
                else null
                if (error == null) selectedRoom?.let { onCreate(it, taskType, notes.trim()) }
            }, enabled = rooms.isNotEmpty()) { Text("Create task") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
