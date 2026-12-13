package com.example.recordatorios.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.recordatorios.data.Dependencias
import com.example.recordatorios.data.preferencias.RepositorioPreferencias
import com.example.recordatorios.domain.Orden
import com.example.recordatorios.domain.Preferencias
import com.example.recordatorios.domain.Tema
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ConfiguracionViewModel(
    private val repositorio: RepositorioPreferencias = Dependencias.preferencias
) : ViewModel() {

    val preferencias: StateFlow<Preferencias> = repositorio.preferencias
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Preferencias())

    // edit es suspend: se guarda dentro de viewModelScope sin bloquear la pantalla
    fun onTemaChange(tema: Tema) {
        viewModelScope.launch { repositorio.guardarTema(tema) }
    }

    fun onMostrarCompletadosChange(mostrar: Boolean) {
        viewModelScope.launch { repositorio.guardarMostrarCompletados(mostrar) }
    }

    fun onOrdenChange(orden: Orden) {
        viewModelScope.launch { repositorio.guardarOrden(orden) }
    }

    fun onSincronizacionAutomaticaChange(activada: Boolean) {
        viewModelScope.launch { repositorio.guardarSincronizacionAutomatica(activada) }
    }

    fun guardarTemaInvalido() {
        viewModelScope.launch { repositorio.guardarTemaInvalido() }
    }
}
