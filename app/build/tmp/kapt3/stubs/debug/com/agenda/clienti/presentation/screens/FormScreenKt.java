package com.agenda.clienti.presentation.screens;

@kotlin.Metadata(mv = {1, 9, 0}, k = 2, xi = 48, d1 = {"\u0000R\n\u0000\n\u0002\u0010\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\u0010\b\n\u0002\u0018\u0002\n\u0002\b\t\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u000e\n\u0000\n\u0002\u0010\t\n\u0002\b\u0003\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0003\n\u0002\u0010\u000b\n\u0000\u001a{\u0010\u0000\u001a\u00020\u00012\f\u0010\u0002\u001a\b\u0012\u0004\u0012\u00020\u00010\u00032K\u0010\u0004\u001aG\u0012\u0013\u0012\u00110\u0006\u00a2\u0006\f\b\u0007\u0012\b\b\b\u0012\u0004\b\b(\t\u0012\u0013\u0012\u00110\u0006\u00a2\u0006\f\b\u0007\u0012\b\b\b\u0012\u0004\b\b(\n\u0012\u0013\u0012\u00110\u0006\u00a2\u0006\f\b\u0007\u0012\b\b\b\u0012\u0004\b\b(\u000b\u0012\u0004\u0012\u00020\u00010\u00052\u0006\u0010\f\u001a\u00020\u00062\u0006\u0010\r\u001a\u00020\u00062\u0006\u0010\u000e\u001a\u00020\u0006H\u0007\u001aJ\u0010\u000f\u001a\u00020\u00012\u0006\u0010\u0010\u001a\u00020\u00112\n\b\u0002\u0010\u0012\u001a\u0004\u0018\u00010\u00132\b\b\u0002\u0010\u0014\u001a\u00020\u00152\b\b\u0002\u0010\u0016\u001a\u00020\u00132\b\b\u0002\u0010\u0017\u001a\u00020\u00132\u0006\u0010\u0018\u001a\u00020\u00192\u0006\u0010\u001a\u001a\u00020\u001bH\u0007\u001a\u001a\u0010\u001c\u001a\u000e\u0012\u0004\u0012\u00020\u0006\u0012\u0004\u0012\u00020\u00060\u001d2\u0006\u0010\t\u001a\u00020\u0006\u001a-\u0010\u001e\u001a\u00020\u001f2\u0006\u0010\u000b\u001a\u00020\u00062\u0006\u0010\n\u001a\u00020\u00062\u0006\u0010\t\u001a\u00020\u00062\u0006\u0010 \u001a\u00020\u0006H\u0007\u00a2\u0006\u0002\u0010!\u001a\u001e\u0010\"\u001a\u00020#2\u0006\u0010\u000b\u001a\u00020\u00062\u0006\u0010\n\u001a\u00020\u00062\u0006\u0010\t\u001a\u00020\u0006\u00a8\u0006$"}, d2 = {"DateOnlyPickerDialog", "", "onDismissRequest", "Lkotlin/Function0;", "onDateSelected", "Lkotlin/Function3;", "", "Lkotlin/ParameterName;", "name", "year", "month", "day", "initialYear", "initialMonth", "initialDay", "FormScreen", "navController", "Landroidx/navigation/NavController;", "appointmentId", "", "initialDate", "", "initialClientName", "initialClientPhone", "appointmentViewModel", "Lcom/agenda/clienti/presentation/viewmodel/AppointmentViewModel;", "clientViewModel", "Lcom/agenda/clienti/presentation/viewmodel/ClientViewModel;", "computeEasterDate", "Lkotlin/Pair;", "getCalendarDayColor", "Landroidx/compose/ui/graphics/Color;", "selectedDay", "(IIII)J", "isItalianHoliday", "", "app_debug"})
@kotlin.OptIn(markerClass = {androidx.compose.material3.ExperimentalMaterial3Api.class})
public final class FormScreenKt {
    
    @org.jetbrains.annotations.NotNull
    public static final kotlin.Pair<java.lang.Integer, java.lang.Integer> computeEasterDate(int year) {
        return null;
    }
    
    public static final boolean isItalianHoliday(int day, int month, int year) {
        return false;
    }
    
    @androidx.compose.runtime.Composable
    public static final long getCalendarDayColor(int day, int month, int year, int selectedDay) {
        return 0L;
    }
    
    @androidx.compose.runtime.Composable
    public static final void FormScreen(@org.jetbrains.annotations.NotNull
    androidx.navigation.NavController navController, @org.jetbrains.annotations.Nullable
    java.lang.String appointmentId, long initialDate, @org.jetbrains.annotations.NotNull
    java.lang.String initialClientName, @org.jetbrains.annotations.NotNull
    java.lang.String initialClientPhone, @org.jetbrains.annotations.NotNull
    com.agenda.clienti.presentation.viewmodel.AppointmentViewModel appointmentViewModel, @org.jetbrains.annotations.NotNull
    com.agenda.clienti.presentation.viewmodel.ClientViewModel clientViewModel) {
    }
    
    @androidx.compose.runtime.Composable
    public static final void DateOnlyPickerDialog(@org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function0<kotlin.Unit> onDismissRequest, @org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function3<? super java.lang.Integer, ? super java.lang.Integer, ? super java.lang.Integer, kotlin.Unit> onDateSelected, int initialYear, int initialMonth, int initialDay) {
    }
}