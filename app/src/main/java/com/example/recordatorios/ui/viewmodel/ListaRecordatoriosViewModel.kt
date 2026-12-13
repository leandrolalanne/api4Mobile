package com.example.recordatorios.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.recordatorios.data.Dependencias
import com.example.recordatorios.data.RepositorioRecordatorios
import com.example.recordatorios.data.preferencias.RepositorioPreferencias
import com.example.recordatorios.data.remoto.ModoServidor
import com.example.recordatorios.data.remoto.ServidorSimulado
import com.example.recordatorios.domain.ResultadoSync
import com.example.recordatorios.domain.aplicarPreferencias
import com.example.recordatorios.domain.mensaje
import com.example.recordatorios.ui.state.ListaUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ListaRecordatoriosViewModel(
    private val repositorio: RepositorioRecordatorios = Dependencias.repositorio,
    preferencias: RepositorioPreferencias = Dependencias.preferencias,
    private val servidorSimulado: ServidorSimulado? = Dependencias.servidorSimulado
) : ViewModel() {

    // La lista sale de Room y se vuelve a calcular ante cada cambio en la base o en las preferencias
    val uiState: StateFlow<ListaUiState> =
        combine(repositorio.observarRecordatorios(), preferencias.preferencias) { recordatorios, prefs ->
            if (recordatorios.isEmpty()) ListaUiState.Vacia
            else ListaUiState.ConDatos(aplicarPreferencias(recordatorios, prefs))
        }
            .catch { emit(ListaUiState.Error("No se pudieron leer los recordatorios guardados.")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ListaUiState.Cargando)

    private val _sincronizando = MutableStateFlow(false)
    val sincronizando: StateFlow<Boolean> = _sincronizando.asStateFlow()

    // Resultado de la última sincronización manual, se muestra una vez en un Snackbar
    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje.asStateFlow()

    /** La sincronización manual funciona aunque la automática esté desactivada. */
    fun sincronizar() {
        if (_sincronizando.value) return
        _sincronizando.value = true
        viewModelScope.launch {
            _mensaje.value = repositorio.sincronizar().mensaje()
            _sincronizando.value = false
        }
    }

    fun onMensajeMostrado() {
        _mensaje.value = null
    }

    val usaServidorSimulado: Boolean = servidorSimulado != null

    fun cambiarModoServidor(modo: ModoServidor) {
        servidorSimulado?.modo = modo
    }

    fun simularVacio() {
        viewModelScope.launch { repositorio.vaciar() }
    }

    fun simularErrorAlGuardar() {
        repositorio.simularErrorAlGuardar()
    }

    /** La respuesta esperada es que el servicio lo rechace, aunque la app no muestre ese botón normalmente. */
    fun leerOtraCuenta() {
        viewModelScope.launch {
            _mensaje.value = when (val resultado = repositorio.leerOtraCuenta()) {
                ResultadoSync.SinAutorizacion -> "Acceso denegado: no se pueden leer los recordatorios de otra cuenta."
                ResultadoSync.Ok -> "Se pudieron leer datos de otra cuenta: revisar las reglas de seguridad."
                else -> resultado.mensaje()
            }
        }
    }

    fun restaurarDatos() {
        viewModelScope.launch { repositorio.restaurar() }
    }
}
