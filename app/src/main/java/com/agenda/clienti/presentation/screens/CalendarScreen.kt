@file:OptIn(ExperimentalMaterial3Api::class)

package com.agenda.clienti.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collectLatest
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.agenda.clienti.domain.model.Appointment
import com.agenda.clienti.presentation.viewmodel.AppointmentViewModel
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.*

@Composable
fun CalendarScreen(
    navController: NavController,
    viewModel: AppointmentViewModel
) {
    val appointments by viewModel.appointments.collectAsState()
    val uiState by viewModel.uiState.collectAsState()

    val today = LocalDate.now()
    var displayYear by remember { mutableStateOf(today.year) }
    var displayMonth by remember { mutableStateOf(today.monthValue - 1) }
    var showMonthPicker by remember { mutableStateOf(false) }

    var selectedYear by remember { mutableStateOf(today.year) }
    var selectedMonth by remember { mutableStateOf(today.monthValue - 1) }
    var selectedDay by remember { mutableStateOf(today.dayOfMonth) }

    var dragOffset by remember { mutableStateOf(0f) }
    val snackbarHostState = remember { SnackbarHostState() }
    var isSnackbarVisible by remember { mutableStateOf(false) }

    LaunchedEffect(snackbarHostState) {
        snapshotFlow { snackbarHostState.currentSnackbarData }
            .collectLatest { data ->
                isSnackbarVisible = data != null
            }
    }

    val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.ITALIAN)
    val timeFormat = SimpleDateFormat("HH:mm", Locale.ITALIAN)
    val monthFormat = SimpleDateFormat("MMMM yyyy", Locale.ITALIAN)

    fun getAppointmentsForDay(year: Int, month: Int, day: Int): List<Appointment> {
        return appointments.filter { appointment ->
            val appCal = Calendar.getInstance().apply { timeInMillis = appointment.dataOra }
            appCal.get(Calendar.YEAR) == year &&
            appCal.get(Calendar.MONTH) == month &&
            appCal.get(Calendar.DAY_OF_MONTH) == day
        }.sortedBy { it.dataOra }
    }

    fun getAppointmentsForMonth(year: Int, month: Int): List<Appointment> {
        return appointments.filter { appointment ->
            val appCal = Calendar.getInstance().apply { timeInMillis = appointment.dataOra }
            appCal.get(Calendar.YEAR) == year &&
            appCal.get(Calendar.MONTH) == month
        }.sortedBy { it.dataOra }
    }

    val selectedDayAppointments = remember(selectedYear, selectedMonth, selectedDay, appointments) {
        getAppointmentsForDay(selectedYear, selectedMonth, selectedDay)
    }

    val nextDayCal = Calendar.getInstance().apply {
        set(selectedYear, selectedMonth, selectedDay, 0, 0, 0)
        set(Calendar.MILLISECOND, 0)
        add(Calendar.DAY_OF_MONTH, 1)
    }
    val nextDayAppointments = remember(nextDayCal, appointments) {
        getAppointmentsForDay(
            nextDayCal.get(Calendar.YEAR),
            nextDayCal.get(Calendar.MONTH),
            nextDayCal.get(Calendar.DAY_OF_MONTH)
        )
    }

    val monthAppointments = remember(displayYear, displayMonth, appointments) {
        getAppointmentsForMonth(displayYear, displayMonth)
    }

    val nextMonthYear = if (displayMonth == 11) displayYear + 1 else displayYear
    val nextMonth = if (displayMonth == 11) 0 else displayMonth + 1
    val nextMonthAppointments = remember(nextMonthYear, nextMonth, appointments) {
        getAppointmentsForMonth(nextMonthYear, nextMonth)
    }

    fun selectDay(year: Int, month: Int, day: Int) {
        selectedYear = year
        selectedMonth = month
        selectedDay = day
    }

    fun goToPreviousMonth() {
        val newYear = if (displayMonth == 0) displayYear - 1 else displayYear
        val newMonth = if (displayMonth == 0) 11 else displayMonth - 1
        displayYear = newYear
        displayMonth = newMonth
        selectDay(newYear, newMonth, 1)
    }

    fun goToNextMonth() {
        val newYear = if (displayMonth == 11) displayYear + 1 else displayYear
        val newMonth = if (displayMonth == 11) 0 else displayMonth + 1
        displayYear = newYear
        displayMonth = newMonth
        selectDay(newYear, newMonth, 1)
    }

    fun goToToday() {
        val todayCal = Calendar.getInstance()
        displayYear = todayCal.get(Calendar.YEAR)
        displayMonth = todayCal.get(Calendar.MONTH)
        selectDay(displayYear, displayMonth, todayCal.get(Calendar.DAY_OF_MONTH))
    }

    fun onDayTap(year: Int, month: Int, day: Int) {
        selectDay(year, month, day)
        if (month != displayMonth || year != displayYear) {
            displayYear = year
            displayMonth = month
        }
    }

    fun onDayLongPress(year: Int, month: Int, day: Int) {
        val cal = Calendar.getInstance().apply {
            set(year, month, day, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        navController.navigate("form/date/${cal.timeInMillis}")
    }

    fun isToday(year: Int, month: Int, day: Int): Boolean {
        val todayCal = Calendar.getInstance()
        return todayCal.get(Calendar.YEAR) == year &&
               todayCal.get(Calendar.MONTH) == month &&
               todayCal.get(Calendar.DAY_OF_MONTH) == day
    }

    fun isSelectedDay(year: Int, month: Int, day: Int): Boolean {
        return year == selectedYear && month == selectedMonth && day == selectedDay
    }

    val selectedDayTimestamp = remember(selectedYear, selectedMonth, selectedDay) {
        Calendar.getInstance().apply {
            set(selectedYear, selectedMonth, selectedDay, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val titleDate = Calendar.getInstance().apply {
        set(displayYear, displayMonth, 1)
    }

    var showNextDay by remember { mutableStateOf(false) }
    var showMonthAppointments by remember { mutableStateOf(false) }
    var showNextMonthAppointments by remember { mutableStateOf(false) }

    val firstOfMonth = LocalDate.of(displayYear, displayMonth + 1, 1)
    val daysInMonth = firstOfMonth.lengthOfMonth()
    val dayOfWeek = firstOfMonth.dayOfWeek.value
    val firstDayOffset = dayOfWeek - 1

    val calendarGrid = remember(displayYear, displayMonth) {
        val grid = mutableListOf<List<Int?>>()
        var dayCounter = 1
        var week = mutableListOf<Int?>()

        repeat(firstDayOffset) {
            week.add(null)
        }

        while (dayCounter <= daysInMonth) {
            week.add(dayCounter)
            dayCounter++

            if (week.size == 7) {
                grid.add(week.toList())
                week = mutableListOf()
            }
        }

        if (week.isNotEmpty()) {
            while (week.size < 7) {
                week.add(null)
            }
            grid.add(week.toList())
        }

        grid
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { goToPreviousMonth() }) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Mese precedente")
                        }

                        Text(
                            text = monthFormat.format(titleDate.time).uppercase(),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { showMonthPicker = true }
                        )

                        IconButton(onClick = { goToNextMonth() }) {
                            Icon(Icons.Default.ArrowForward, contentDescription = "Mese successivo")
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { goToToday() }) {
                        Text("Oggi", fontSize = 14.sp)
                    }
                    IconButton(onClick = { navController.navigate("clients_list") }) {
                        Icon(Icons.Default.Person, contentDescription = "Rubrica")
                    }
                    IconButton(onClick = { navController.navigate("settings") }) {
                        Icon(Icons.Default.Settings, contentDescription = "Impostazioni")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                navController.navigate("form/date/${selectedDayTimestamp}")
            }) {
                Icon(Icons.Default.Add, contentDescription = "Nuovo Appuntamento")
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        val screenWidth = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp
        val cellSize = (screenWidth.value / 7).dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
        ) {
            // ========== CALENDARIO CON SWIPE ==========
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .draggable(
                        orientation = Orientation.Horizontal,
                        state = rememberDraggableState { delta ->
                            dragOffset += delta
                            if (kotlin.math.abs(dragOffset) > 200f) {
                                if (dragOffset > 0) {
                                    goToPreviousMonth()
                                } else {
                                    goToNextMonth()
                                }
                                dragOffset = 0f
                            }
                        },
                        onDragStopped = {
                            dragOffset = 0f
                        }
                    )
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        val headerColors = listOf(
                            MaterialTheme.colorScheme.onSurface,
                            MaterialTheme.colorScheme.onSurface,
                            MaterialTheme.colorScheme.onSurface,
                            MaterialTheme.colorScheme.onSurface,
                            MaterialTheme.colorScheme.onSurface,
                            MaterialTheme.colorScheme.onSurfaceVariant,
                            MaterialTheme.colorScheme.error
                        )
                        listOf("L", "M", "M", "G", "V", "S", "D").forEachIndexed { index, day ->
                            Text(
                                text = day,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(vertical = 4.dp),
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = headerColors[index]
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    calendarGrid.forEach { week ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            week.forEach { day ->
                                if (day == null) {
                                    Box(modifier = Modifier.size(cellSize))
                                } else {
                                    val dayAppointments = getAppointmentsForDay(displayYear, displayMonth, day)

                                    DayCell(
                                        day = day,
                                        year = displayYear,
                                        month = displayMonth,
                                        appointments = dayAppointments,
                                        isToday = isToday(displayYear, displayMonth, day),
                                        isSelected = isSelectedDay(displayYear, displayMonth, day),
                                        cellSize = cellSize,
                                        onTap = { onDayTap(displayYear, displayMonth, day) },
                                        onLongPress = { onDayLongPress(displayYear, displayMonth, day) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Divider(modifier = Modifier.padding(vertical = 4.dp))

            if (uiState.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            // ========== DATA SELEZIONATA ==========
            val selectedDateObj = Calendar.getInstance().apply {
                set(selectedYear, selectedMonth, selectedDay, 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "📋 ${dateFormat.format(selectedDateObj.time)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            navController.navigate("form/date/${selectedDayTimestamp}")
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Aggiungi",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Text(
                    text = "${selectedDayAppointments.size} appuntamenti",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (selectedDayAppointments.isEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "📭 Nessun appuntamento",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Premi + per aggiungerne uno",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    selectedDayAppointments.forEach { appointment ->
                        key(appointment.id) {
                            SwipeableAppointmentItem(
                                appointment = appointment,
                                timeFormat = timeFormat,
                                snackbarHostState = snackbarHostState,
                                onClick = {
                                    navController.navigate("detail/${appointment.id}")
                                },
                                onDelete = { id ->
                                    viewModel.deleteAppointment(id)
                                },
                                onRestore = { restored ->
                                    viewModel.restoreAppointment(restored)
                                }
                            )
                        }
                    }
                }
            }

            // ========== GIORNO SUCCESSIVO ==========
            Divider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))

            val nextDayDate = Calendar.getInstance().apply {
                set(selectedYear, selectedMonth, selectedDay, 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.DAY_OF_MONTH, 1)
            }

            // Verifica se il giorno selezionato è oggi
            val todayCal = Calendar.getInstance()
            val isTodaySelected = selectedYear == todayCal.get(Calendar.YEAR) &&
                                 selectedMonth == todayCal.get(Calendar.MONTH) &&
                                 selectedDay == todayCal.get(Calendar.DAY_OF_MONTH)

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clickable { showNextDay = !showNextDay },
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (showNextDay) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (showNextDay) "Nascondi" else "Espandi"
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isTodaySelected) "⏭️ Domani (${dateFormat.format(nextDayDate.time)})" else "⏭️ ${dateFormat.format(nextDayDate.time)}",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Text(
                        text = "${nextDayAppointments.size} appuntamenti",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (showNextDay) {
                if (nextDayAppointments.isEmpty()) {
                    Text(
                        text = "Nessun appuntamento per domani",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        nextDayAppointments.forEach { appointment ->
                            key(appointment.id) {
                                SwipeableAppointmentItem(
                                    appointment = appointment,
                                    timeFormat = timeFormat,
                                    snackbarHostState = snackbarHostState,
                                    onClick = {
                                        navController.navigate("detail/${appointment.id}")
                                    },
                                    onDelete = { id ->
                                        viewModel.deleteAppointment(id)
                                    },
                                    onRestore = { restored ->
                                        viewModel.restoreAppointment(restored)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // ========== MESE CORRENTE ==========
            Divider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clickable { showMonthAppointments = !showMonthAppointments },
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.3f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (showMonthAppointments) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (showMonthAppointments) "Nascondi" else "Espandi"
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "📅 ${monthFormat.format(titleDate.time)}",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Text(
                        text = "${monthAppointments.size} appuntamenti",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (showMonthAppointments) {
                if (monthAppointments.isEmpty()) {
                    Text(
                        text = "Nessun appuntamento questo mese",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        monthAppointments.forEach { appointment ->
                            key(appointment.id) {
                                SwipeableAppointmentItem(
                                    appointment = appointment,
                                    timeFormat = timeFormat,
                                    snackbarHostState = snackbarHostState,
                                    onClick = {
                                        navController.navigate("detail/${appointment.id}")
                                    },
                                    onDelete = { id ->
                                        viewModel.deleteAppointment(id)
                                    },
                                    onRestore = { restored ->
                                        viewModel.restoreAppointment(restored)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // ========== MESE SUCCESSIVO ==========
            Divider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))

            val nextMonthDate = Calendar.getInstance().apply {
                set(nextMonthYear, nextMonth, 1)
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clickable { showNextMonthAppointments = !showNextMonthAppointments },
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (showNextMonthAppointments) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (showNextMonthAppointments) "Nascondi" else "Espandi"
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "📅 ${monthFormat.format(nextMonthDate.time)}",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Text(
                        text = "${nextMonthAppointments.size} appuntamenti",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (showNextMonthAppointments) {
                if (nextMonthAppointments.isEmpty()) {
                    Text(
                        text = "Nessun appuntamento nel mese successivo",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        nextMonthAppointments.forEach { appointment ->
                            key(appointment.id) {
                                SwipeableAppointmentItem(
                                    appointment = appointment,
                                    timeFormat = timeFormat,
                                    snackbarHostState = snackbarHostState,
                                    onClick = {
                                        navController.navigate("detail/${appointment.id}")
                                    },
                                    onDelete = { id ->
                                        viewModel.deleteAppointment(id)
                                    },
                                    onRestore = { restored ->
                                        viewModel.restoreAppointment(restored)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(80.dp))
        }
    }

    // Dialog selettore mese/anno
    if (showMonthPicker) {
        var tempYear by remember { mutableStateOf(displayYear) }
        var tempMonth by remember { mutableStateOf(displayMonth) }

        AlertDialog(
            onDismissRequest = { showMonthPicker = false },
            title = { Text("Seleziona mese") },
            text = {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { tempYear-- }) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Anno precedente")
                        }
                        Text(
                            text = tempYear.toString(),
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        IconButton(onClick = { tempYear++ }) {
                            Icon(Icons.Default.ArrowForward, contentDescription = "Anno successivo")
                        }
                    }

                    Divider(modifier = Modifier.padding(vertical = 8.dp))

                    val monthNames = listOf(
                        "Gen", "Feb", "Mar", "Apr", "Mag", "Giu",
                        "Lug", "Ago", "Set", "Ott", "Nov", "Dic"
                    )

                    Column {
                        monthNames.chunked(3).forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                row.forEach { monthName ->
                                    val index = monthNames.indexOf(monthName)
                                    TextButton(
                                        onClick = {
                                            displayYear = tempYear
                                            displayMonth = index
                                            showMonthPicker = false
                                            selectDay(tempYear, index, 1)
                                        },
                                        colors = ButtonDefaults.textButtonColors(
                                            contentColor = if (index == displayMonth && tempYear == displayYear)
                                                MaterialTheme.colorScheme.primary
                                            else
                                                MaterialTheme.colorScheme.onSurface
                                        ),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = monthName,
                                            fontSize = 16.sp,
                                            fontWeight = if (index == displayMonth && tempYear == displayYear)
                                                FontWeight.Bold
                                            else
                                                FontWeight.Normal
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMonthPicker = false }) {
                    Text("Chiudi")
                }
            }
        )
    }
}

@Composable
fun DayCell(
    day: Int,
    year: Int,
    month: Int,
    appointments: List<Appointment>,
    isToday: Boolean,
    isSelected: Boolean,
    cellSize: androidx.compose.ui.unit.Dp,
    onTap: () -> Unit,
    onLongPress: () -> Unit
) {
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnLongPress by rememberUpdatedState(onLongPress)

    Box(
        modifier = Modifier
            .size(cellSize)
            .padding(2.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(
                when {
                    isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                    isToday -> MaterialTheme.colorScheme.primaryContainer
                    appointments.isNotEmpty() -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f)
                    else -> Color.Transparent
                }
            )
            .pointerInput(day, year, month) {
                detectTapGestures(
                    onTap = { currentOnTap() },
                    onLongPress = { currentOnLongPress() }
                )
            },
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(4.dp)
        ) {
            Text(
                text = day.toString(),
                fontSize = 14.sp,
                fontWeight = when {
                    isSelected -> FontWeight.Bold
                    isToday -> FontWeight.Bold
                    else -> FontWeight.Normal
                },
                color = when {
                    isSelected -> MaterialTheme.colorScheme.primary
                    isToday -> MaterialTheme.colorScheme.primary
                    else -> getCalendarDayColor(day, month, year, -1)
                }
            )

            if (appointments.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                appointments.take(2).forEach { appointment ->
                    Text(
                        text = "• ${appointment.title.take(4)}",
                        fontSize = 7.sp,
                        maxLines = 1,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (appointments.size > 2) {
                    Text(
                        text = "+${appointments.size - 2}",
                        fontSize = 6.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun SwipeableAppointmentItem(
    appointment: Appointment,
    timeFormat: SimpleDateFormat,
    snackbarHostState: SnackbarHostState,
    onDelete: (String) -> Unit,
    onRestore: (Appointment) -> Unit,
    onClick: () -> Unit
) {
    var deletedAppointment by remember { mutableStateOf<Appointment?>(null) }

    val dismissState = rememberSwipeToDismissBoxState()

    LaunchedEffect(dismissState) {
        snapshotFlow { dismissState.currentValue }
            .collectLatest { value ->
                if (value == SwipeToDismissBoxValue.EndToStart && deletedAppointment == null) {
                    deletedAppointment = appointment
                    val result = snackbarHostState.showSnackbar(
                        message = "Appuntamento eliminato",
                        actionLabel = "Annulla",
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        onRestore(appointment)
                        dismissState.reset()
                    } else {
                        onDelete(appointment.id)
                        dismissState.reset()
                    }
                    deletedAppointment = null
                }
            }
    }

    SwipeToDismissBox(
        state = dismissState,
        modifier = Modifier.fillMaxWidth(),
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            val color = when (dismissState.targetValue) {
                SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.errorContainer
                else -> MaterialTheme.colorScheme.surface
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(color)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Elimina",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(24.dp)
                )
            }
        },
        content = {
            CompactAppointmentItem(
                appointment = appointment,
                timeFormat = timeFormat,
                onClick = onClick
            )
        }
    )
}

@Composable
fun CompactAppointmentItem(
    appointment: Appointment,
    timeFormat: SimpleDateFormat,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = timeFormat.format(Date(appointment.dataOra)),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.width(50.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = appointment.title,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "👤 ${appointment.clientName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                }
            }
            if (appointment.reminderSent) {
                Text(
                    text = "✅",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
