package com.archieapps.maratona.ui.component

import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private fun LocalDate.toMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

private fun Long.toDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateRangeDialog(
    initialFrom: LocalDate?,
    initialTo: LocalDate?,
    onConfirm: (LocalDate, LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val state = rememberDateRangePickerState(
        initialSelectedStartDateMillis = initialFrom?.toMillis(),
        initialSelectedEndDateMillis = initialTo?.toMillis(),
    )
    val start = state.selectedStartDateMillis?.toDate()
    val end = state.selectedEndDateMillis?.toDate() ?: start

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            MaratonaTextButton(
                onClick = {
                    if (start != null && end != null) onConfirm(start, end)
                },
                enabled = start != null,
            ) {
                Text("Aplicar")
            }
        },
        dismissButton = {
            MaratonaTextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        },
    ) {
        DateRangePicker(state = state)
    }
}
