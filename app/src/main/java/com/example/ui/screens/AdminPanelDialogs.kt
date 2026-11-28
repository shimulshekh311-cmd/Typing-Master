package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.DynamicLessonItem
import com.example.data.model.DynamicPassageItem
import com.example.data.model.DynamicSampleTemplate
import com.example.data.model.HouseAdItem
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.RoseError
import java.util.UUID

@Composable
fun HouseAdEditorDialog(
    initial: HouseAdItem?,
    onDismiss: () -> Unit,
    onSave: (HouseAdItem) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var subtitle by remember { mutableStateOf(initial?.subtitle ?: "") }
    var imageUrl by remember { mutableStateOf(initial?.imageUrl ?: "") }
    var targetUrl by remember { mutableStateOf(initial?.targetUrl ?: "https://") }
    var ctaText by remember { mutableStateOf(initial?.ctaText ?: "Install / Open") }
    var placement by remember { mutableStateOf(initial?.placement ?: "BOTH") }
    var weightText by remember { mutableStateOf((initial?.weightPercent ?: 50).toString()) }
    var maxImpText by remember { mutableStateOf((initial?.maxImpressions ?: 0).toString()) }
    var isActive by remember { mutableStateOf(initial?.isActive ?: true) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) "Add House Ad" else "Edit House Ad",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Product / Ad Title *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = { Text("Short Description") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = imageUrl,
                    onValueChange = { imageUrl = it },
                    label = { Text("Banner / Product Image URL (https://...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = targetUrl,
                    onValueChange = { targetUrl = it },
                    label = { Text("Clickable Target Link (https://...) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = ctaText,
                    onValueChange = { ctaText = it },
                    label = { Text("Button Text") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Placement:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("BOTH", "BANNER", "POPUP").forEach { option ->
                        val selected = placement == option
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { placement = option },
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) CyanAccent else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = option,
                                modifier = Modifier.padding(vertical = 8.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { if (it.all(Char::isDigit)) weightText = it },
                        label = { Text("Share % (1-100)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = maxImpText,
                        onValueChange = { if (it.all(Char::isDigit)) maxImpText = it },
                        label = { Text("Max Count (0=∞)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Ad Active", fontWeight = FontWeight.Medium)
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }

                if (errorText != null) {
                    Text(errorText!!, color = RoseError, style = MaterialTheme.typography.labelSmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    val cleanUrl = targetUrl.trim()
                    if (cleanTitle.isEmpty()) {
                        errorText = "Title is required"
                        return@Button
                    }
                    if (!cleanUrl.startsWith("https://") && !cleanUrl.startsWith("http://")) {
                        errorText = "Target link must start with https:// or http://"
                        return@Button
                    }
                    val weight = (weightText.toIntOrNull() ?: 50).coerceIn(1, 100)
                    val maxImp = (maxImpText.toIntOrNull() ?: 0).coerceAtLeast(0)
                    onSave(
                        HouseAdItem(
                            id = initial?.id?.ifBlank { null } ?: "ad_${UUID.randomUUID().toString().take(8)}",
                            title = cleanTitle,
                            subtitle = subtitle.trim(),
                            imageUrl = imageUrl.trim(),
                            targetUrl = cleanUrl,
                            ctaText = ctaText.trim().ifBlank { "Visit" },
                            placement = placement,
                            weightPercent = weight,
                            maxImpressions = maxImp,
                            isActive = isActive
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = CyanAccent)
            ) {
                Text("Save", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun PassageEditorDialog(
    language: String,
    initial: DynamicPassageItem?,
    onDismiss: () -> Unit,
    onSave: (DynamicPassageItem) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var content by remember { mutableStateOf(initial?.content ?: "") }
    var isActive by remember { mutableStateOf(initial?.isActive ?: true) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) "Add $language Passage" else "Edit Passage",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Passage Title *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Passage Content *") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    maxLines = 8
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Active", fontWeight = FontWeight.Medium)
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }
                if (errorText != null) {
                    Text(errorText!!, color = RoseError, style = MaterialTheme.typography.labelSmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank() || content.isBlank()) {
                        errorText = "Title and content are required"
                        return@Button
                    }
                    onSave(
                        DynamicPassageItem(
                            id = initial?.id?.ifBlank { null } ?: "p_${UUID.randomUUID().toString().take(8)}",
                            language = initial?.language ?: language,
                            title = title.trim(),
                            content = content.trim(),
                            isActive = isActive
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = CyanAccent)
            ) {
                Text("Save", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun LessonEditorDialog(
    initial: DynamicLessonItem?,
    onDismiss: () -> Unit,
    onSave: (DynamicLessonItem) -> Unit
) {
    var language by remember { mutableStateOf(initial?.language ?: "BANGLA") }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var titleBn by remember { mutableStateOf(initial?.titleBn ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var targetText by remember { mutableStateOf(initial?.targetText ?: "") }
    var difficulty by remember { mutableStateOf(initial?.difficulty ?: "BEGINNER") }
    var targetWpmText by remember { mutableStateOf((initial?.targetWpm ?: 25).toString()) }
    var isActive by remember { mutableStateOf(initial?.isActive ?: true) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) "Add Practice Lesson" else "Edit Practice Lesson",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("BANGLA", "ENGLISH").forEach { lang ->
                        val selected = language == lang
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { language = lang },
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) CyanAccent else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = lang,
                                modifier = Modifier.padding(vertical = 8.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Lesson Title (EN) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = titleBn,
                    onValueChange = { titleBn = it },
                    label = { Text("Lesson Title (BN)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it },
                    label = { Text("Practice Text *") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp),
                    maxLines = 5
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("BEGINNER", "INTERMEDIATE", "ADVANCED").forEach { diff ->
                        val selected = difficulty == diff
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { difficulty = diff },
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) CyanAccent else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = diff.take(5),
                                modifier = Modifier.padding(vertical = 7.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = targetWpmText,
                    onValueChange = { if (it.all(Char::isDigit)) targetWpmText = it },
                    label = { Text("Target WPM") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Lesson Active", fontWeight = FontWeight.Medium)
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }
                if (errorText != null) {
                    Text(errorText!!, color = RoseError, style = MaterialTheme.typography.labelSmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank() || targetText.isBlank()) {
                        errorText = "Title and practice text are required"
                        return@Button
                    }
                    onSave(
                        DynamicLessonItem(
                            id = initial?.id?.ifBlank { null } ?: "lesson_${UUID.randomUUID().toString().take(8)}",
                            language = language,
                            category = initial?.category ?: "Practice",
                            categoryBn = initial?.categoryBn ?: "অনুশীলন",
                            title = title.trim(),
                            titleBn = titleBn.trim().ifBlank { title.trim() },
                            description = description.trim(),
                            descriptionBn = description.trim(),
                            targetText = targetText.trim(),
                            difficulty = difficulty,
                            targetWpm = (targetWpmText.toIntOrNull() ?: 25).coerceIn(5, 200),
                            isActive = isActive
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = CyanAccent)
            ) {
                Text("Save", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun SampleTemplateEditorDialog(
    initial: DynamicSampleTemplate?,
    onDismiss: () -> Unit,
    onSave: (DynamicSampleTemplate) -> Unit
) {
    var language by remember { mutableStateOf(initial?.language ?: "BANGLA") }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var content by remember { mutableStateOf(initial?.content ?: "") }
    var isActive by remember { mutableStateOf(initial?.isActive ?: true) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) "Add Sample Text" else "Edit Sample Text",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("BANGLA", "ENGLISH").forEach { lang ->
                        val selected = language == lang
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { language = lang },
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) CyanAccent else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = lang,
                                modifier = Modifier.padding(vertical = 8.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Sample Title *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Sample Text Content *") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    maxLines = 6
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Active", fontWeight = FontWeight.Medium)
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }
                if (errorText != null) {
                    Text(errorText!!, color = RoseError, style = MaterialTheme.typography.labelSmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank() || content.isBlank()) {
                        errorText = "Title and content are required"
                        return@Button
                    }
                    onSave(
                        DynamicSampleTemplate(
                            id = initial?.id?.ifBlank { null } ?: "tmpl_${UUID.randomUUID().toString().take(8)}",
                            language = language,
                            title = title.trim(),
                            content = content.trim(),
                            isActive = isActive
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = CyanAccent)
            ) {
                Text("Save", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
