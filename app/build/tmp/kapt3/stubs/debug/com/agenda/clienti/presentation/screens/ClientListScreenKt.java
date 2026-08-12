package com.agenda.clienti.presentation.screens;

@kotlin.Metadata(mv = {1, 9, 0}, k = 2, xi = 48, d1 = {"\u0000.\n\u0000\n\u0002\u0010\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u000b\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0004\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\u001aB\u0010\u0000\u001a\u00020\u00012\u0006\u0010\u0002\u001a\u00020\u00032\u0006\u0010\u0004\u001a\u00020\u00052\f\u0010\u0006\u001a\b\u0012\u0004\u0012\u00020\u00010\u00072\f\u0010\b\u001a\b\u0012\u0004\u0012\u00020\u00010\u00072\f\u0010\t\u001a\b\u0012\u0004\u0012\u00020\u00010\u0007H\u0007\u001a8\u0010\n\u001a\u00020\u00012\u0006\u0010\u000b\u001a\u00020\f2\u0006\u0010\r\u001a\u00020\u000e2\b\b\u0002\u0010\u0004\u001a\u00020\u00052\u0014\b\u0002\u0010\u000f\u001a\u000e\u0012\u0004\u0012\u00020\u0003\u0012\u0004\u0012\u00020\u00010\u0010H\u0007\u00a8\u0006\u0011"}, d2 = {"ClientItem", "", "client", "Lcom/agenda/clienti/domain/model/Client;", "selectMode", "", "onSelect", "Lkotlin/Function0;", "onEdit", "onDelete", "ClientListScreen", "navController", "Landroidx/navigation/NavController;", "clientViewModel", "Lcom/agenda/clienti/presentation/viewmodel/ClientViewModel;", "onClientSelected", "Lkotlin/Function1;", "app_debug"})
@kotlin.OptIn(markerClass = {androidx.compose.material3.ExperimentalMaterial3Api.class})
public final class ClientListScreenKt {
    
    @androidx.compose.runtime.Composable
    public static final void ClientListScreen(@org.jetbrains.annotations.NotNull
    androidx.navigation.NavController navController, @org.jetbrains.annotations.NotNull
    com.agenda.clienti.presentation.viewmodel.ClientViewModel clientViewModel, boolean selectMode, @org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function1<? super com.agenda.clienti.domain.model.Client, kotlin.Unit> onClientSelected) {
    }
    
    @androidx.compose.runtime.Composable
    public static final void ClientItem(@org.jetbrains.annotations.NotNull
    com.agenda.clienti.domain.model.Client client, boolean selectMode, @org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function0<kotlin.Unit> onSelect, @org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function0<kotlin.Unit> onEdit, @org.jetbrains.annotations.NotNull
    kotlin.jvm.functions.Function0<kotlin.Unit> onDelete) {
    }
}