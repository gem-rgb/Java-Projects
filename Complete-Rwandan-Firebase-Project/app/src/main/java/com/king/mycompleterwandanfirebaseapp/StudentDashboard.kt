package com.king.mycompleterwandanfirebaseapp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import java.util.Locale
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseException
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StudentDashboard(
    user: FirebaseUser,
    auth: FirebaseAuth,
    studentsReference: DatabaseReference
) {
    val students = remember { mutableStateListOf<Student>() }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var actionError by remember { mutableStateOf<String?>(null) }
    var editingStudent by remember { mutableStateOf<Student?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var deletingStudent by remember { mutableStateOf<Student?>(null) }

    DisposableEffect(studentsReference) {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val records = mutableListOf<Student>()
                try {
                    for (child in snapshot.children) {
                        val student = child.getValue(Student::class.java) ?: continue
                        records.add(student.copy(key = child.key ?: student.key))
                    }
                    records.sortBy { it.name.trim().lowercase(Locale.ROOT) }
                    students.clear()
                    students.addAll(records)
                    loadError = null
                } catch (exception: DatabaseException) {
                    loadError = exception.localizedMessage
                        ?: "Student records could not be read."
                } finally {
                    loading = false
                }
            }

            override fun onCancelled(error: DatabaseError) {
                loading = false
                loadError = error.message
            }
        }
        studentsReference.addValueEventListener(listener)
        onDispose { studentsReference.removeEventListener(listener) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Student records", fontWeight = FontWeight.Bold)
                        Text(
                            user.displayName?.takeIf(String::isNotBlank)
                                ?: user.email.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { auth.signOut() }) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign out")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingStudent = null
                    actionError = null
                    showEditor = true
                },
                shape = CircleShape
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add student")
            }
        }
    ) { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .padding(horizontal = 20.dp)
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                shape = RoundedCornerShape(24.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Your school overview",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Student records stay in your Firebase database.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = students.size.toString(),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 16.dp)
                    )
                }
            }

            actionError?.let {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }

            Text(
                text = "All students",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 24.dp, bottom = 10.dp)
            )

            when {
                loading -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }

                loadError != null -> Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Could not load student records.",
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = loadError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    OutlinedButton(
                        onClick = {
                            loading = true
                            loadError = null
                            studentsReference.get()
                                .addOnSuccessListener { snapshot ->
                                    try {
                                        val records = snapshot.children.mapNotNull { child ->
                                            child.getValue(Student::class.java)?.copy(
                                                key = child.key.orEmpty()
                                            )
                                        }.sortedBy { it.name.trim().lowercase(Locale.ROOT) }
                                        students.clear()
                                        students.addAll(records)
                                        loadError = null
                                    } catch (exception: DatabaseException) {
                                        loadError = exception.localizedMessage
                                            ?: "Student records could not be read."
                                    } finally {
                                        loading = false
                                    }
                                }
                                .addOnFailureListener { exception ->
                                    loading = false
                                    loadError = exception.localizedMessage
                                        ?: "Student records could not be loaded."
                                }
                        },
                        modifier = Modifier.padding(top = 12.dp)
                    ) {
                        Text("Retry")
                    }
                }

                students.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "No student records yet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Add your first student to get started.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }

                else -> LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    items(students, key = { it.key }) { student ->
                        StudentCard(
                            student = student,
                            onEdit = {
                                editingStudent = student
                                actionError = null
                                showEditor = true
                            },
                            onDelete = { deletingStudent = student }
                        )
                    }
                }
            }
        }
    }

    if (showEditor) {
        StudentEditorDialog(
            existingStudent = editingStudent,
            studentsReference = studentsReference,
            onDismiss = {
                showEditor = false
                actionError = null
            },
            onSaved = { wasEditing ->
                showEditor = false
                editingStudent = null
                actionError = null
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(
                        if (wasEditing) "Student record updated."
                        else "Student record added."
                    )
                }
            }
        )
    }

    deletingStudent?.let { student ->
        AlertDialog(
            onDismissRequest = { deletingStudent = null },
            title = { Text("Delete student?") },
            text = { Text("Delete ${student.name}'s record? This cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        studentsReference.child(student.key).removeValue()
                            .addOnCompleteListener { task ->
                                deletingStudent = null
                                if (task.isSuccessful) {
                                    actionError = null
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Student record deleted.")
                                    }
                                } else {
                                    actionError = task.exception?.localizedMessage
                                        ?: "The student record could not be deleted."
                                }
                            }
                    }
                ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deletingStudent = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun StudentCard(
    student: Student,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 14.dp, end = 8.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = student.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Admission no. ${student.adm_no}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 3.dp)
                )
                Text(
                    text = student.phone,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 5.dp)
                )
            }
            IconButton(onClick = onEdit) {
                Icon(
                    Icons.Default.Edit,
                    contentDescription = "Edit ${student.name}"
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete ${student.name}",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun StudentEditorDialog(
    existingStudent: Student?,
    studentsReference: DatabaseReference,
    onDismiss: () -> Unit,
    onSaved: (Boolean) -> Unit
) {
    var name by remember(existingStudent?.key) {
        mutableStateOf(existingStudent?.name.orEmpty())
    }
    var admissionNumber by remember(existingStudent?.key) {
        mutableStateOf(existingStudent?.adm_no.orEmpty())
    }
    var phone by remember(existingStudent?.key) {
        mutableStateOf(existingStudent?.phone.orEmpty())
    }
    var errorMessage by remember(existingStudent?.key) { mutableStateOf<String?>(null) }
    var saving by remember(existingStudent?.key) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = {
            Text(if (existingStudent == null) "Add student" else "Edit student")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMessage = null },
                    label = { Text("Full name") },
                    enabled = !saving,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = admissionNumber,
                    onValueChange = { admissionNumber = it; errorMessage = null },
                    label = { Text("Admission number") },
                    enabled = !saving,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it; errorMessage = null },
                    label = { Text("Phone number") },
                    enabled = !saving,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                errorMessage?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    errorMessage = StudentRecordRules.validationError(
                        name, admissionNumber, phone
                    )
                    if (errorMessage != null) {
                        return@Button
                    }

                    saving = true
                    studentsReference.get()
                        .addOnSuccessListener { snapshot ->
                            val normalizedAdmission = StudentRecordRules
                                .normalizeAdmissionNumber(admissionNumber)
                            val duplicate = snapshot.children.any { child ->
                                val record = child.getValue(Student::class.java)
                                record != null
                                        && child.key != existingStudent?.key
                                        && StudentRecordRules.normalizeAdmissionNumber(
                                    record.adm_no
                                ) == normalizedAdmission
                            }
                            if (duplicate) {
                                saving = false
                                errorMessage = "That admission number is already in use."
                                return@addOnSuccessListener
                            }

                            val key = existingStudent?.key?.takeIf(String::isNotBlank)
                                ?: studentsReference.push().key
                            if (key.isNullOrBlank()) {
                                saving = false
                                errorMessage = "Could not create a student record. Try again."
                                return@addOnSuccessListener
                            }

                            val student = Student(
                                name = name.trim(),
                                adm_no = admissionNumber.trim(),
                                phone = phone.trim(),
                                key = key
                            )
                            studentsReference.child(key).setValue(student)
                                .addOnCompleteListener { task ->
                                    saving = false
                                    if (task.isSuccessful) {
                                        onSaved(existingStudent != null)
                                    } else {
                                        errorMessage = task.exception?.localizedMessage
                                            ?: "The student record could not be saved."
                                    }
                                }
                        }
                        .addOnFailureListener { exception ->
                            saving = false
                            errorMessage = exception.localizedMessage
                                ?: "Student records could not be checked. Try again."
                        }
                },
                enabled = !saving
            ) {
                if (saving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Save")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !saving
            ) { Text("Cancel") }
        }
    )
}
