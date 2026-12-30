package com.agenda.clienti.presentation.screens.calendar

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.agenda.clienti.domain.model.Appointment
import com.agenda.clienti.presentation.screens.DateOnlyPickerDialog
import com.agenda.clienti.utils.SettingsPreferences
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

internal fun findContiguousRange(
    targetDate: LocalDate,
    allBlockedDates: Set<String>
): Set<LocalDate> {
    if (targetDate.toString() !in allBlockedDates) return emptySet()
    val result = mutableSetOf(targetDate)
    var cursor = targetDate.minusDays(1)
    while (cursor.toString() in allBlockedDates) {
        result.add(cursor)
        cursor = cursor.minusDays(1)
    }
    cursor = targetDate.plusDays(1)
    while (cursor.toString() in allBlockedDates) {
        result.add(cursor)
        cursor = cursor.plusDays(1)
    }
    return result
}

internal fun filterVisibleNonWorkingDates(
    allBlockedDates: Set<String>,
    referenceDate: LocalDate,
    filterToMonth: Boolean
): List<String> {
    if (!filterToMonth) return allBlockedDates.sorted()

    val targetMonth = YearMonth.from(referenceDate)
    val parsedBlocked = allBlockedDates.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }
    val monthBlocked = parsedBlocked.filter { YearMonth.from(it) == targetMonth }

    val visible = mutableSetOf<LocalDate>()
    visible.addAll(monthBlocked)

    // Includi eventuali periodi contigui a cavallo del mese corrente (mese precedente o successivo)
    monthBlocked.forEach { dayInMonth ->
        visible.addAll(findContiguousRange(dayInMonth, allBlockedDates))
    }

    // Se l'utente ha selezionato direttamente una data bloccata, assicurati di includere tutto il suo blocco contiguo
    visible.addAll(findContiguousRange(referenceDate, allBlockedDates))

    return visible.map { it.toString() }.sorted()
}

/**
 * Dialog condiviso per impostare un intervallo di giorni non lavorativi (es. ferie)
 * e visualizzare/rimuovere le date bloccate.
 */
@Composable
fun NonWorkingDaysDialog(
    nonWorkingDays: Set<String>,
    appointments: List<Appointment>,
    initialDate: LocalDate = LocalDate.now(),
    filterToMonth: Boolean = false,
    onAddDates: (Set<String>) -> Unit,
    onRemoveDate: (String) -> Unit,
    onRemoveDates: ((Set<String>) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val initialContiguous = remember(initialDate, nonWorkingDays, filterToMonth) {
        if (filterToMonth) findContiguousRange(initialDate, nonWorkingDays) else emptySet()
    }

    var startDate by remember { mutableStateOf(initialContiguous.minOrNull() ?: initialDate) }
    var endDate by remember { mutableStateOf(initialContiguous.maxOrNull() ?: initialDate) }
    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }
    var pendingDatesWithConflicts by remember { mutableStateOf<Pair<Set<String>, Int>?>(null) }

    val displayFormatter = remember {
        DateTimeFormatter.ofPattern("dd/MM/yyyy (EEE)", Locale.ITALIAN)
    }
    val shortFormatter = remember {
        DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ITALIAN)
    }
    val monthTitleFormatter = remember {
        DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ITALIAN)
    }

    val sortedDates = remember(nonWorkingDays, initialDate, filterToMonth) {
        filterVisibleNonWorkingDates(nonWorkingDays, initialDate, filterToMonth)
    }

    val hasCrossMonthDates = remember(sortedDates, initialDate, filterToMonth) {
        if (!filterToMonth) false
        else {
            val targetMonth = YearMonth.from(initialDate)
            sortedDates.any { iso ->
                runCatching { YearMonth.from(LocalDate.parse(iso)) != targetMonth }.getOrDefault(false)
            }
        }
    }

    val currentRange = remember(startDate, endDate) {
        SettingsPreferences.expandDateRange(startDate, endDate)
    }
    val blockedInSelectedRange = remember(currentRange, nonWorkingDays) {
        currentRange.filter { it in nonWorkingDays }.toSet()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.EventBusy,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = {
            Text(
                text = "Giorni non lavorativi",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Seleziona una data o un periodo di chiusura (es. ferie):",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedCard(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { pickingStart = true },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "Dal",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.DateRange,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = startDate.format(shortFormatter),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    OutlinedCard(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { pickingEnd = true },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "Al",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.DateRange,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = endDate.format(shortFormatter),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        val range = SettingsPreferences.expandDateRange(startDate, endDate)
                        if (range.isNotEmpty()) {
                            val existingCount = appointments.count { appt ->
                                SettingsPreferences.timestampToIsoDate(appt.dataOra) in range
                            }
                            if (existingCount > 0) {
                                pendingDatesWithConflicts = range to existingCount
                            } else {
                                onAddDates(range)
                            }
                        }
                    },
                    enabled = !endDate.isBefore(startDate),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (startDate == endDate) "Blocca giorno selezionato"
                        else "Blocca periodo selezionato"
                    )
                }

                if (blockedInSelectedRange.size > 1) {
                    OutlinedButton(
                        onClick = {
                            if (onRemoveDates != null) {
                                onRemoveDates(blockedInSelectedRange)
                            } else {
                                blockedInSelectedRange.forEach { onRemoveDate(it) }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text("Sblocca intero periodo (${blockedInSelectedRange.size} giorni)")
                    }
                }

                HorizontalDivider()

                val listHeader = if (filterToMonth) {
                    val monthName = initialDate.format(monthTitleFormatter)
                        .replaceFirstChar { it.titlecase(Locale.ITALIAN) }
                    if (hasCrossMonthDates) {
                        "Date bloccate — $monthName e periodo contiguo (${sortedDates.size}):"
                    } else {
                        "Date bloccate — $monthName (${sortedDates.size}):"
                    }
                } else {
                    "Date bloccate (${sortedDates.size}):"
                }

                Text(
                    text = listHeader,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )

                if (sortedDates.isEmpty()) {
                    Text(
                        text = if (filterToMonth) "Nessun giorno non lavorativo per questo mese."
                        else "Nessun giorno non lavorativo impostato.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(sortedDates, key = { it }) { dateIso ->
                            val parsedLabel = remember(dateIso) {
                                runCatching {
                                    LocalDate.parse(dateIso).format(displayFormatter)
                                }.getOrDefault(dateIso)
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = parsedLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    IconButton(
                                        onClick = { onRemoveDate(dateIso) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Rimuovi giorno non lavorativo",
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Chiudi")
            }
        }
    )

    if (pickingStart) {
        DateOnlyPickerDialog(
            onDismissRequest = { pickingStart = false },
            onDateSelected = { year, month, day ->
                val chosen = LocalDate.of(year, month + 1, day)
                startDate = chosen
                if (endDate.isBefore(chosen)) {
                    endDate = chosen
                }
                pickingStart = false
            },
            initialYear = startDate.year,
            initialMonth = startDate.monthValue - 1,
            initialDay = startDate.dayOfMonth
        )
    }

    if (pickingEnd) {
        DateOnlyPickerDialog(
            onDismissRequest = { pickingEnd = false },
            onDateSelected = { year, month, day ->
                val chosen = LocalDate.of(year, month + 1, day)
                endDate = if (chosen.isBefore(startDate)) startDate else chosen
                pickingEnd = false
            },
            initialYear = endDate.year,
            initialMonth = endDate.monthValue - 1,
            initialDay = endDate.dayOfMonth
        )
    }

    pendingDatesWithConflicts?.let { (dates, count) ->
        AlertDialog(
            onDismissRequest = { pendingDatesWithConflicts = null },
            title = { Text("Appuntamenti già presenti") },
            text = {
                Text(
                    "Nel periodo selezionato sono già presenti $count appuntamenti. " +
                        "Vuoi comunque impostare questi giorni come non lavorativi? " +
                        "Gli appuntamenti esistenti resteranno visibili e gestibili, ma non sarà possibile inserirne di nuovi."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddDates(dates)
                        pendingDatesWithConflicts = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Conferma")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDatesWithConflicts = null }) {
                    Text("Annulla")
                }
            }
        )
    }
}
