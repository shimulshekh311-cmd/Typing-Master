package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.RoseError
import com.example.ui.viewmodel.TypingViewModel
import kotlinx.coroutines.delay

@Composable
fun AdminPinDialog(
    viewModel: TypingViewModel,
    isBanglaUi: Boolean,
    onDismiss: () -> Unit,
    onUnlocked: () -> Unit
) {
    val isPinAlreadySet = remember { viewModel.hasAdminPinConfigured() }
    val isVerifiedAdmin = viewModel.isVerifiedAdminUser()

    var isSetupMode by remember { mutableStateOf(!isPinAlreadySet) }
    var pinInput by remember { mutableStateOf("") }
    var confirmPinInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var failedAttempts by remember { mutableIntStateOf(0) }
    var lockoutSeconds by remember { mutableIntStateOf(0) }

    LaunchedEffect(lockoutSeconds) {
        if (lockoutSeconds > 0) {
            delay(1000L)
            lockoutSeconds--
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Admin PIN",
                    tint = CyanAccent,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = if (isSetupMode) {
                        if (isBanglaUi) "অ্যাডমিন পিন সেটআপ" else "Set Secret Admin PIN"
                    } else {
                        if (isBanglaUi) "অ্যাডমিন পিন দিন" else "Enter Admin PIN"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isSetupMode) {
                        if (isBanglaUi) {
                            "প্রথমবার অ্যাডমিন প্যানেলে প্রবেশের জন্য ৪ থেকে ৮ সংখ্যার একটি গোপন পিন সেট করুন।"
                        } else {
                            "Create a 4 to 8 digit secret PIN to protect your Admin Panel."
                        }
                    } else {
                        if (isBanglaUi) {
                            "অ্যাডমিন প্যানেল খুলতে আপনার গোপন পিন লিখুন।"
                        } else {
                            "Enter your secret PIN to access ads & content controls."
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) pinInput = it },
                    label = { Text(if (isBanglaUi) "গোপন পিন (৪-৮ সংখ্যা)" else "PIN (4-8 digits)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    enabled = lockoutSeconds == 0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_pin_input")
                )

                if (isSetupMode) {
                    OutlinedTextField(
                        value = confirmPinInput,
                        onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) confirmPinInput = it },
                        label = { Text(if (isBanglaUi) "পিন নিশ্চিত করুন" else "Confirm PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_pin_confirm_input")
                    )
                }

                if (lockoutSeconds > 0) {
                    Text(
                        text = if (isBanglaUi) {
                            "অনেকবার ভুল হয়েছে। $lockoutSeconds সেকেন্ড পর আবার চেষ্টা করুন।"
                        } else {
                            "Too many attempts. Try again in ${lockoutSeconds}s."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = RoseError
                    )
                } else if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = RoseError
                    )
                }

                if (!isSetupMode && isVerifiedAdmin) {
                    TextButton(
                        onClick = {
                            isSetupMode = true
                            pinInput = ""
                            confirmPinInput = ""
                            errorMessage = null
                        }
                    ) {
                        Text(
                            text = if (isBanglaUi) "অ্যাডমিন গুগল একাউন্ট দিয়ে পিন রিসেট করুন" else "Reset PIN (Verified Admin)",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanAccent
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = lockoutSeconds == 0,
                onClick = {
                    if (isSetupMode) {
                        when {
                            pinInput.length < 4 -> {
                                errorMessage = if (isBanglaUi) "কমপক্ষে ৪ সংখ্যার পিন দিন" else "Enter at least 4 digits"
                            }
                            pinInput != confirmPinInput -> {
                                errorMessage = if (isBanglaUi) "দুইটি পিন মেলেনি" else "PINs do not match"
                            }
                            else -> {
                                if (viewModel.setupAdminPin(pinInput)) {
                                    onUnlocked()
                                } else {
                                    errorMessage = if (isBanglaUi) "পিন সেভ করা যায়নি" else "Failed to set PIN"
                                }
                            }
                        }
                    } else {
                        if (viewModel.verifyAdminPin(pinInput)) {
                            onUnlocked()
                        } else {
                            failedAttempts++
                            pinInput = ""
                            if (failedAttempts >= 5) {
                                lockoutSeconds = 15
                                failedAttempts = 0
                            }
                            errorMessage = if (isBanglaUi) "ভুল পিন! আবার চেষ্টা করুন।" else "Incorrect PIN. Try again."
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = CyanAccent),
                modifier = Modifier.testTag("admin_pin_submit_button")
            ) {
                Text(
                    text = if (isSetupMode) {
                        if (isBanglaUi) "সেট ও প্রবেশ করুন" else "Save & Enter"
                    } else {
                        if (isBanglaUi) "প্রবেশ করুন" else "Unlock"
                    },
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(if (isBanglaUi) "বাতিল" else "Cancel")
            }
        }
    )
}
