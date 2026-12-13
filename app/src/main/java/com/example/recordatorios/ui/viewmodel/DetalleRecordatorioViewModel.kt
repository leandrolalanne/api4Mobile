package com.example.recordatorios.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.recordatorios.data.Dependencias
import com.example.recordatorios.data.RepositorioRecordatorios
import com.example.recordatorios.domain.siguiente
import com.example.recordatorios.ui.state.DetalleUiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DetalleRecordatorioViewModel(
    private val repositorio: RepositorioRecordatorios = Dependencias.repositorio
) : ViewModel() {

    private val id = MutableStateFlow<Int?>(null)

    // Al observar por id, el detalle muestra el cambio apenas se guarda en Room
    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<DetalleUiState> = id.filterNotNull()
        .flatMapLatest { repositorio.observarPorId(it) }
        .map { recordatorio ->
            if (recordatorio != null) DetalleUiState.Encontrado(recordatorio) else DetalleUiState.NoEncontrado
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetalleUiState.Cargando)

    private val _eliminado = MutableStateFlow(false)
    val eliminado: StateFlow<Boolean> = _eliminado.asStateFlow()

    /** Recibe el id que llega por la navegación. */
    fun cargar(id: Int) {
        this.id.value = id
    }

    fun avanzarEstado() {
        val actual = (uiState.value as? DetalleUiState.Encontrado)?.recordatorio ?: return
        val siguiente = actual.estado.siguiente() ?: return
        viewModelScope.launch { repositorio.actualizar(actual.copy(estado = siguiente)) }
    }

    fun eliminar() {
        val actual = id.value ?: return
        viewModelScope.launch {
            repositorio.eliminar(actual)
            _eliminado.value = true
        }
    }
}
