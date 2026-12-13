package com.example.recordatorios.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.recordatorios.data.Dependencias
import com.example.recordatorios.data.RepositorioRecordatorios
import com.example.recordatorios.data.preferencias.RepositorioPreferencias
import com.example.recordatorios.domain.aplicarPreferencias
import com.example.recordatorios.ui.state.ListaUiState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ListaRecordatoriosViewModel(
    private val repositorio: RepositorioRecordatorios = Dependencias.repositorio,
    preferencias: RepositorioPreferencias = Dependencias.preferencias
) : ViewModel() {

    // La lista sale de Room y se vuelve a calcular ante cada cambio en la base o en las preferencias
    val uiState: StateFlow<ListaUiState> =
        combine(repositorio.observarRecordatorios(), preferencias.preferencias) { recordatorios, prefs ->
            if (recordatorios.isEmpty()) ListaUiState.Vacia
            else ListaUiState.ConDatos(aplicarPreferencias(recordatorios, prefs))
        }
            .catch { emit(ListaUiState.Error("No se pudieron leer los recordatorios guardados.")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ListaUiState.Cargando)

    fun simularVacio() {
        viewModelScope.launch { repositorio.vaciar() }
    }

    fun simularErrorAlGuardar() {
        repositorio.simularErrorAlGuardar()
    }

    fun restaurarDatos() {
        viewModelScope.launch { repositorio.restaurar() }
    }
}
