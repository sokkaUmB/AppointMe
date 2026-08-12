package com.agenda.clienti.presentation.viewmodel;

@kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000P\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0010\t\n\u0000\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\u0010 \n\u0002\u0018\u0002\n\u0002\b\u0004\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0003\n\u0002\u0010\u0002\n\u0002\b\u0005\n\u0002\u0010\u000e\n\u0002\b\u0007\u0018\u00002\u00020\u0001:\u0001$B\r\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u00a2\u0006\u0002\u0010\u0004J\u000e\u0010\u0017\u001a\u00020\u00182\u0006\u0010\u0019\u001a\u00020\rJ\u0006\u0010\u001a\u001a\u00020\u0018J\u0006\u0010\u001b\u001a\u00020\u0018J\u000e\u0010\u001c\u001a\u00020\u00182\u0006\u0010\u001d\u001a\u00020\u001eJ\u0006\u0010\u001f\u001a\u00020\u0018J\u000e\u0010 \u001a\u00020\u00182\u0006\u0010\u0019\u001a\u00020\rJ\u0016\u0010!\u001a\u00020\u00182\u0006\u0010\u0019\u001a\u00020\rH\u0082@\u00a2\u0006\u0002\u0010\"J\u000e\u0010#\u001a\u00020\u00182\u0006\u0010\u0019\u001a\u00020\rR\u000e\u0010\u0005\u001a\u00020\u0006X\u0082D\u00a2\u0006\u0002\n\u0000R\u0014\u0010\u0007\u001a\b\u0012\u0004\u0012\u00020\t0\bX\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u001d\u0010\n\u001a\u000e\u0012\n\u0012\b\u0012\u0004\u0012\u00020\r0\f0\u000b\u00a2\u0006\b\n\u0000\u001a\u0004\b\u000e\u0010\u000fR\u000e\u0010\u0010\u001a\u00020\u0006X\u0082\u000e\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0011\u001a\u00020\u0012X\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0013\u001a\u00020\u0014X\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u0017\u0010\u0015\u001a\b\u0012\u0004\u0012\u00020\t0\u000b\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0016\u0010\u000f\u00a8\u0006%"}, d2 = {"Lcom/agenda/clienti/presentation/viewmodel/AppointmentViewModel;", "Landroidx/lifecycle/ViewModel;", "application", "Landroid/app/Application;", "(Landroid/app/Application;)V", "MIN_LOADING_DURATION", "", "_uiState", "Lkotlinx/coroutines/flow/MutableStateFlow;", "Lcom/agenda/clienti/presentation/viewmodel/AppointmentViewModel$AppointmentUiState;", "appointments", "Lkotlinx/coroutines/flow/StateFlow;", "", "Lcom/agenda/clienti/domain/model/Appointment;", "getAppointments", "()Lkotlinx/coroutines/flow/StateFlow;", "loadingStartTime", "repository", "Lcom/agenda/clienti/domain/repository/AppointmentRepository;", "smsScheduler", "Lcom/agenda/clienti/sms/SmsScheduler;", "uiState", "getUiState", "addAppointment", "", "appointment", "clearError", "clearSuccess", "deleteAppointment", "id", "", "refreshAppointments", "restoreAppointment", "scheduleReminder", "(Lcom/agenda/clienti/domain/model/Appointment;Lkotlin/coroutines/Continuation;)Ljava/lang/Object;", "updateAppointment", "AppointmentUiState", "app_debug"})
public final class AppointmentViewModel extends androidx.lifecycle.ViewModel {
    @org.jetbrains.annotations.NotNull
    private final com.agenda.clienti.domain.repository.AppointmentRepository repository = null;
    @org.jetbrains.annotations.NotNull
    private final com.agenda.clienti.sms.SmsScheduler smsScheduler = null;
    @org.jetbrains.annotations.NotNull
    private final kotlinx.coroutines.flow.MutableStateFlow<com.agenda.clienti.presentation.viewmodel.AppointmentViewModel.AppointmentUiState> _uiState = null;
    @org.jetbrains.annotations.NotNull
    private final kotlinx.coroutines.flow.StateFlow<com.agenda.clienti.presentation.viewmodel.AppointmentViewModel.AppointmentUiState> uiState = null;
    @org.jetbrains.annotations.NotNull
    private final kotlinx.coroutines.flow.StateFlow<java.util.List<com.agenda.clienti.domain.model.Appointment>> appointments = null;
    private long loadingStartTime = 0L;
    private final long MIN_LOADING_DURATION = 1500L;
    
    public AppointmentViewModel(@org.jetbrains.annotations.NotNull
    android.app.Application application) {
        super();
    }
    
    @org.jetbrains.annotations.NotNull
    public final kotlinx.coroutines.flow.StateFlow<com.agenda.clienti.presentation.viewmodel.AppointmentViewModel.AppointmentUiState> getUiState() {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull
    public final kotlinx.coroutines.flow.StateFlow<java.util.List<com.agenda.clienti.domain.model.Appointment>> getAppointments() {
        return null;
    }
    
    public final void refreshAppointments() {
    }
    
    public final void addAppointment(@org.jetbrains.annotations.NotNull
    com.agenda.clienti.domain.model.Appointment appointment) {
    }
    
    public final void updateAppointment(@org.jetbrains.annotations.NotNull
    com.agenda.clienti.domain.model.Appointment appointment) {
    }
    
    public final void deleteAppointment(@org.jetbrains.annotations.NotNull
    java.lang.String id) {
    }
    
    public final void restoreAppointment(@org.jetbrains.annotations.NotNull
    com.agenda.clienti.domain.model.Appointment appointment) {
    }
    
    private final java.lang.Object scheduleReminder(com.agenda.clienti.domain.model.Appointment appointment, kotlin.coroutines.Continuation<? super kotlin.Unit> $completion) {
        return null;
    }
    
    public final void clearSuccess() {
    }
    
    public final void clearError() {
    }
    
    @kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000 \n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0010\u000b\n\u0000\n\u0002\u0010\u000e\n\u0002\b\r\n\u0002\u0010\b\n\u0002\b\u0002\b\u0086\b\u0018\u00002\u00020\u0001B%\u0012\b\b\u0002\u0010\u0002\u001a\u00020\u0003\u0012\n\b\u0002\u0010\u0004\u001a\u0004\u0018\u00010\u0005\u0012\b\b\u0002\u0010\u0006\u001a\u00020\u0003\u00a2\u0006\u0002\u0010\u0007J\t\u0010\f\u001a\u00020\u0003H\u00c6\u0003J\u000b\u0010\r\u001a\u0004\u0018\u00010\u0005H\u00c6\u0003J\t\u0010\u000e\u001a\u00020\u0003H\u00c6\u0003J)\u0010\u000f\u001a\u00020\u00002\b\b\u0002\u0010\u0002\u001a\u00020\u00032\n\b\u0002\u0010\u0004\u001a\u0004\u0018\u00010\u00052\b\b\u0002\u0010\u0006\u001a\u00020\u0003H\u00c6\u0001J\u0013\u0010\u0010\u001a\u00020\u00032\b\u0010\u0011\u001a\u0004\u0018\u00010\u0001H\u00d6\u0003J\t\u0010\u0012\u001a\u00020\u0013H\u00d6\u0001J\t\u0010\u0014\u001a\u00020\u0005H\u00d6\u0001R\u0013\u0010\u0004\u001a\u0004\u0018\u00010\u0005\u00a2\u0006\b\n\u0000\u001a\u0004\b\b\u0010\tR\u0011\u0010\u0002\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0002\u0010\nR\u0011\u0010\u0006\u001a\u00020\u0003\u00a2\u0006\b\n\u0000\u001a\u0004\b\u000b\u0010\n\u00a8\u0006\u0015"}, d2 = {"Lcom/agenda/clienti/presentation/viewmodel/AppointmentViewModel$AppointmentUiState;", "", "isLoading", "", "error", "", "success", "(ZLjava/lang/String;Z)V", "getError", "()Ljava/lang/String;", "()Z", "getSuccess", "component1", "component2", "component3", "copy", "equals", "other", "hashCode", "", "toString", "app_debug"})
    public static final class AppointmentUiState {
        private final boolean isLoading = false;
        @org.jetbrains.annotations.Nullable
        private final java.lang.String error = null;
        private final boolean success = false;
        
        public AppointmentUiState(boolean isLoading, @org.jetbrains.annotations.Nullable
        java.lang.String error, boolean success) {
            super();
        }
        
        public final boolean isLoading() {
            return false;
        }
        
        @org.jetbrains.annotations.Nullable
        public final java.lang.String getError() {
            return null;
        }
        
        public final boolean getSuccess() {
            return false;
        }
        
        public AppointmentUiState() {
            super();
        }
        
        public final boolean component1() {
            return false;
        }
        
        @org.jetbrains.annotations.Nullable
        public final java.lang.String component2() {
            return null;
        }
        
        public final boolean component3() {
            return false;
        }
        
        @org.jetbrains.annotations.NotNull
        public final com.agenda.clienti.presentation.viewmodel.AppointmentViewModel.AppointmentUiState copy(boolean isLoading, @org.jetbrains.annotations.Nullable
        java.lang.String error, boolean success) {
            return null;
        }
        
        @java.lang.Override
        public boolean equals(@org.jetbrains.annotations.Nullable
        java.lang.Object other) {
            return false;
        }
        
        @java.lang.Override
        public int hashCode() {
            return 0;
        }
        
        @java.lang.Override
        @org.jetbrains.annotations.NotNull
        public java.lang.String toString() {
            return null;
        }
    }
}