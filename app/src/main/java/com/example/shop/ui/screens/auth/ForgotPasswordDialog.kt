package com.example.shop.ui.screens.auth

import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.shop.data.repository.AuthRepository
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

private const val TAG = "ForgotPasswordDialog"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForgotPasswordDialog(
    onDismiss: () -> Unit,
    onSuccess: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val authRepository = remember { AuthRepository() }

    var mobile by rememberSaveable { mutableStateOf("") }
    var dob by rememberSaveable { mutableStateOf("") }
    var newPassword by rememberSaveable { mutableStateOf("") }
    var step by rememberSaveable { mutableIntStateOf(1) }
    var error by rememberSaveable { mutableStateOf("") }
    var isLoading by rememberSaveable { mutableStateOf(false) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var verifiedMobile by rememberSaveable { mutableStateOf("") }

    val datePickerState = rememberDatePickerState()

    // Handle system back button for internal dialog steps
    BackHandler(enabled = true) {
        if (step > 1) {
            step = 1
            error = ""
        } else {
            onDismiss()
        }
    }

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let {
                        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                        dob = sdf.format(Date(it))
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) { DatePicker(state = datePickerState) }
    }

    AlertDialog(
        onDismissRequest = {
            if (step > 1) {
                step = 1
                error = ""
            } else {
                onDismiss()
            }
        },
        title = {
            Text(
                when (step) {
                    1 -> "Verify Identity"
                    else -> "Set New Password"
                },
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column {
                when (step) {
                    1 -> {
                        OutlinedTextField(
                            value = mobile,
                            onValueChange = {
                                if (it.length <= 10 && it.all { ch -> ch.isDigit() }) mobile = it
                            },
                            label = { Text("Mobile Number") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Box(modifier = Modifier.fillMaxWidth().clickable { showDatePicker = true }) {
                            OutlinedTextField(
                                value = dob,
                                onValueChange = { },
                                label = { Text("Date of Birth") },
                                readOnly = true,
                                trailingIcon = {
                                    Icon(Icons.Default.DateRange, null)
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                enabled = false,
                                colors = OutlinedTextFieldDefaults.colors(
                                    disabledTextColor = MaterialTheme.colorScheme.onSurface,
                                    disabledBorderColor = MaterialTheme.colorScheme.outline,
                                    disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                    else -> {
                        OutlinedTextField(
                            value = newPassword,
                            onValueChange = { newPassword = it },
                            label = { Text("New Password (min 6 chars)") },
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
                if (error.isNotEmpty()) {
                    Text(
                        error,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when (step) {
                        1 -> {
                            val cleanMobile = mobile.trim()
                            if (cleanMobile.length == 10 && dob.isNotEmpty()) {
                                isLoading = true
                                scope.launch {
                                    authRepository.verifyIdentity(cleanMobile, dob)
                                        .onSuccess {
                                            isLoading = false
                                            verifiedMobile = cleanMobile
                                            step = 2
                                            error = ""
                                        }
                                        .onFailure { failure ->
                                            isLoading = false
                                            error = failure.message ?: "Verification failed"
                                            Log.e(TAG, "Verification error", failure)
                                        }
                                }
                            } else {
                                error = "Enter mobile and select DOB"
                            }
                        }
                        else -> {
                            val cleanPass = newPassword.trim()
                            if (cleanPass.length >= 6) {
                                isLoading = true
                                scope.launch {
                                    authRepository.resetPassword(verifiedMobile, cleanPass)
                                        .onSuccess {
                                            isLoading = false
                                            onSuccess("Password updated successfully!")
                                        }
                                        .onFailure { failure ->
                                            isLoading = false
                                            error = failure.message ?: "Password reset failed"
                                            Log.e(TAG, "Update password error", failure)
                                        }
                                }
                            } else {
                                error = "Password must be 6+ chars"
                            }
                        }
                    }
                },
                enabled = !isLoading,
                shape = RoundedCornerShape(12.dp)
            ) {
                if (isLoading) CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary)
                else Text(
                    when (step) {
                        1 -> "Verify"
                        else -> "Reset"
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = {
                if (step > 1) {
                    step = 1
                    error = ""
                } else {
                    onDismiss()
                }
            }) { Text("Cancel") }
        }
    )
}
