package com.archieapps.maratona.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.archieapps.maratona.ui.component.MaratonaTextButton
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private fun parseIso(value: String): LocalDate? =
    runCatching { LocalDate.parse(value.take(10)) }.getOrNull()

fun brDate(value: String): String {
    val date = parseIso(value) ?: return ""

    return "%02d/%02d/%04d".format(date.dayOfMonth, date.monthValue, date.year)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(
    label: String,
    value: String,
    onValue: (String) -> Unit,
    modifier: Modifier = Modifier,
    clearable: Boolean = true,
) {
    var open by remember { mutableStateOf(false) }
    val selected = parseIso(value)

    if (open) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = (selected ?: LocalDate.now())
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli(),
        )

        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                MaratonaTextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            onValue(
                                Instant.ofEpochMilli(millis)
                                    .atZone(ZoneOffset.UTC)
                                    .toLocalDate()
                                    .toString(),
                            )
                        }
                        open = false
                    },
                ) {
                    Text("Escolher")
                }
            },
            dismissButton = {
                Row {
                    if (clearable && value.isNotBlank()) {
                        MaratonaTextButton(
                            onClick = {
                                onValue("")
                                open = false
                            },
                        ) {
                            Text("Limpar")
                        }
                    }
                    MaratonaTextButton(onClick = { open = false }) {
                        Text("Cancelar")
                    }
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }

    Box(modifier = modifier) {
        OutlinedTextField(
            value = brDate(value),
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(label) },
            placeholder = { Text("dd/mm/aaaa") },
            trailingIcon = {
                Icon(
                    imageVector = Icons.Filled.DateRange,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            },
            modifier = Modifier.fillMaxWidth(),
        )

        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable { open = true },
        )
    }
}
