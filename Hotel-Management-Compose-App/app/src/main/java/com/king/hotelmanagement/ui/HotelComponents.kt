package com.king.hotelmanagement.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.unit.dp
import com.king.hotelmanagement.data.GuestReviewEntity
import com.king.hotelmanagement.data.HotelRoomEntity
import com.king.hotelmanagement.data.ReservationEntity
import com.king.hotelmanagement.data.ReservationStatus
import com.king.hotelmanagement.data.RoomTaskEntity
import com.king.hotelmanagement.data.RoomTaskStatus
import com.king.hotelmanagement.domain.HotelAssistant
import java.time.LocalDate

@Composable
internal fun HotelTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = modifier.fillMaxWidth(),
        singleLine = singleLine,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(14.dp)
    )
}

@Composable
internal fun WelcomeCard(
    roomCount: Int,
    occupiedCount: Int,
    arrivals: Int,
    onFindRoom: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(modifier = Modifier.padding(22.dp)) {
            Text(
                "Karibu to your hotel",
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "$roomCount rooms • $occupiedCount checked-in • $arrivals arriving today",
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(Modifier.height(16.dp))
            Button(onClick = onFindRoom) {
                Text("Search rooms & book")
            }
        }
    }
}

@Composable
internal fun MetricCard(
    title: String,
    value: String,
    detail: String? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                title,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelLarge
            )
            Spacer(Modifier.height(5.dp))
            Text(
                value,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            if (!detail.isNullOrBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    detail,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
internal fun QuickActionsCard(onBookings: () -> Unit, onOperations: () -> Unit) {
    Card(shape = RoundedCornerShape(22.dp)) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                "Quick actions",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onBookings, modifier = Modifier.weight(1f)) {
                    Text("Reservations")
                }
                OutlinedButton(onClick = onOperations, modifier = Modifier.weight(1f)) {
                    Text("Room tasks")
                }
            }
        }
    }
}

@Composable
internal fun RoomCard(
    room: HotelRoomEntity,
    estimateRateKes: Long,
    recommended: Boolean,
    onBook: () -> Unit
) {
    Card(shape = RoundedCornerShape(22.dp)) {
        Column(modifier = Modifier.padding(17.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        room.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Room ${room.roomNumber} • ${room.category}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (recommended) {
                    AssistChip(onClick = {}, label = { Text("Best fit") })
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                room.amenities,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(3.dp))
            Text("Up to ${room.capacity} guests • ${room.condition}")
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        formatKes(estimateRateKes),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text("per room / night • estimate", style = MaterialTheme.typography.labelSmall)
                }
                Button(onClick = onBook) { Text("Book room") }
            }
        }
    }
}

@Composable
internal fun ReservationCard(
    reservation: ReservationEntity,
    invoiceStatus: String,
    paidKes: Long,
    onInvoice: () -> Unit,
    onShareInvoice: () -> Unit,
    onReview: () -> Unit,
    onCheckIn: () -> Unit,
    onCheckOut: () -> Unit,
    onCancel: () -> Unit
) {
    var showCancelConfirmation by remember(reservation.id) { mutableStateOf(false) }
    Card(shape = RoundedCornerShape(22.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        reservation.guestName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${reservation.roomNumber} • ${reservation.roomName}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                AssistChip(onClick = {}, label = { Text(reservation.status) })
            }
            Spacer(Modifier.height(6.dp))
            Text("${reservation.checkInDate} → ${reservation.checkOutDate}")
            Text(
                "${reservation.guestCount} guests • ${formatKes(reservation.totalKes)} total",
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                "Invoice ${reservation.id.take(8).uppercase()} • $invoiceStatus • " +
                    "${formatKes(paidKes)} paid",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = onInvoice) { Text("Payment") }
                OutlinedButton(onClick = onShareInvoice) { Text("Share invoice") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                when (reservation.status) {
                    ReservationStatus.CONFIRMED -> {
                        Button(onClick = onCheckIn) { Text("Check in") }
                        TextButton(onClick = { showCancelConfirmation = true }) {
                            Text("Cancel booking")
                        }
                    }
                    ReservationStatus.CHECKED_IN -> Button(onClick = onCheckOut) {
                        Text("Check out")
                    }
                    ReservationStatus.CHECKED_OUT -> TextButton(onClick = onReview) {
                        Text("Add guest review")
                    }
                }
            }
        }
    }
    if (showCancelConfirmation) {
        AlertDialog(
            onDismissRequest = { showCancelConfirmation = false },
            title = { Text("Cancel reservation?") },
            text = { Text("Cancel the booking for ${reservation.guestName}?") },
            confirmButton = {
                TextButton(onClick = {
                    showCancelConfirmation = false
                    onCancel()
                }) { Text("Cancel reservation") }
            },
            dismissButton = {
                TextButton(onClick = { showCancelConfirmation = false }) {
                    Text("Keep booking")
                }
            }
        )
    }
}

@Composable
internal fun RoomTaskCard(task: RoomTaskEntity, onAdvance: () -> Unit) {
    Card(shape = RoundedCornerShape(20.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "${task.taskType} • Room ${task.roomNumber}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    task.notes.ifBlank { "No task notes." },
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AssistChip(onClick = {}, label = { Text(task.status) })
            }
            TextButton(
                onClick = onAdvance,
                enabled = task.status != RoomTaskStatus.DONE
            ) {
                Text(if (task.status == RoomTaskStatus.DONE) "Done" else "Advance")
            }
        }
    }
}

@Composable
internal fun ReviewCard(review: GuestReviewEntity) {
    Card(shape = RoundedCornerShape(18.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(review.guestName, fontWeight = FontWeight.SemiBold)
                Text("${review.rating}/5 • ${review.sentiment}")
            }
            Spacer(Modifier.height(6.dp))
            Text(review.comment)
            Text(
                "Local keyword-and-rating estimate",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(top = 5.dp)
            )
        }
    }
}

@Composable
internal fun EmptyCard(title: String, detail: String) {
    Card(shape = RoundedCornerShape(20.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                detail,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 5.dp)
            )
        }
    }
}

@Composable
internal fun HotelAssistantCard() {
    var question by remember { mutableStateOf("") }
    var answer by remember {
        mutableStateOf("Ask me about room availability, bookings, check-in, invoices, payments, or housekeeping.")
    }
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                "Hotel helper",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                "On-device assistant for common hotel questions.",
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(10.dp))
            HotelTextField(
                value = question,
                onValueChange = { question = it },
                label = "Ask a question"
            )
            Spacer(Modifier.height(8.dp))
            Button(onClick = { answer = HotelAssistant.reply(question) }) {
                Text("Ask")
            }
            Text(answer, modifier = Modifier.padding(top = 8.dp))
        }
    }
}
