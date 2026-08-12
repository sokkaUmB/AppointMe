package com.agenda.clienti.presentation.screens;

@kotlin.Metadata(mv = {1, 9, 0}, k = 2, xi = 48, d1 = {"\u0000Z\n\u0000\n\u0002\u0010\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0010\b\n\u0002\b\u0003\n\u0002\u0010 \n\u0000\n\u0002\u0010\u000b\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0002\b\u0006\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\u0010\u000e\n\u0002\b\u0002\u001a\u0018\u0010\u0000\u001a\u00020\u00012\u0006\u0010\u0002\u001a\u00020\u00032\u0006\u0010\u0004\u001a\u00020\u0005H\u0007\u001a&\u0010\u0006\u001a\u00020\u00012\u0006\u0010\u0007\u001a\u00020\b2\u0006\u0010\t\u001a\u00020\n2\f\u0010\u000b\u001a\b\u0012\u0004\u0012\u00020\u00010\fH\u0007\u001al\u0010\r\u001a\u00020\u00012\u0006\u0010\u000e\u001a\u00020\u000f2\u0006\u0010\u0010\u001a\u00020\u000f2\u0006\u0010\u0011\u001a\u00020\u000f2\f\u0010\u0012\u001a\b\u0012\u0004\u0012\u00020\b0\u00132\u0006\u0010\u0014\u001a\u00020\u00152\u0006\u0010\u0016\u001a\u00020\u00152\u0006\u0010\u0017\u001a\u00020\u00182\f\u0010\u0019\u001a\b\u0012\u0004\u0012\u00020\u00010\f2\f\u0010\u001a\u001a\b\u0012\u0004\u0012\u00020\u00010\fH\u0007\u00f8\u0001\u0000\u00a2\u0006\u0004\b\u001b\u0010\u001c\u001aV\u0010\u001d\u001a\u00020\u00012\u0006\u0010\u0007\u001a\u00020\b2\u0006\u0010\t\u001a\u00020\n2\u0006\u0010\u001e\u001a\u00020\u001f2\u0012\u0010 \u001a\u000e\u0012\u0004\u0012\u00020\"\u0012\u0004\u0012\u00020\u00010!2\u0012\u0010#\u001a\u000e\u0012\u0004\u0012\u00020\b\u0012\u0004\u0012\u00020\u00010!2\f\u0010\u000b\u001a\b\u0012\u0004\u0012\u00020\u00010\fH\u0007\u0082\u0002\u0007\n\u0005\b\u00a1\u001e0\u0001\u00a8\u0006$"}, d2 = {"CalendarScreen", "", "navController", "Landroidx/navigation/NavController;", "viewModel", "Lcom/agenda/clienti/presentation/viewmodel/AppointmentViewModel;", "CompactAppointmentItem", "appointment", "Lcom/agenda/clienti/domain/model/Appointment;", "timeFormat", "Ljava/text/SimpleDateFormat;", "onClick", "Lkotlin/Function0;", "DayCell", "day", "", "year", "month", "appointments", "", "isToday", "", "isSelected", "cellSize", "Landroidx/compose/ui/unit/Dp;", "onTap", "onLongPress", "DayCell-nYkSgmE", "(IIILjava/util/List;ZZFLkotlin/jvm/functions/Function0;Lkotlin/jvm/functions/Function0;)V", "SwipeableAppointmentItem", "snackbarHostState", "Landroidx/compose/material3/SnackbarHostState;", "onDelete", "Lkotlin/Function1;", "", "onRestore", "app_debug"})
@kotlin.OptIn(markerClass = {androidx.compose.material3.ExperimentalMaterial3Api.class})
public final class CalendarScreenKt {
    
    @androidx.compose.runtime.Composable
    public static final void CalendarScreen(@org.jetbrains.annotations.NotNull
    androidx.navigation.NavController navController, @org.jetbrains.annotations.NotNull
    com.agenda.clienti.presentation.viewmodel.AppointmentViewModel viewModel) {
    }
    
    @androidx.compose.runtime.Composable
    public static final void SwipeableAppointmentItem(@org.jetbrains.annotations.NotNull
    com.agenda.clienti.domain.model.Appointment appointment, @org.jetbrains.annotations.NotNull
    java.text.SimpleDateFormat timeFormat, @org.jetbrains.annotations.NotNull
    androidx.compose.material3.SnackbarHostState snackbarHostState, @org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function1<? super java.lang.String, kotlin.Unit> onDelete, @org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function1<? super com.agenda.clienti.domain.model.Appointment, kotlin.Unit> onRestore, @org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function0<kotlin.Unit> onClick) {
    }
    
    @androidx.compose.runtime.Composable
    public static final void CompactAppointmentItem(@org.jetbrains.annotations.NotNull
    com.agenda.clienti.domain.model.Appointment appointment, @org.jetbrains.annotations.NotNull
    java.text.SimpleDateFormat timeFormat, @org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function0<kotlin.Unit> onClick) {
    }
}