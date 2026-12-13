package com.example.recordatorios.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.recordatorios.data.Dependencias
import com.example.recordatorios.data.RepositorioRecordatorios
import com.example.recordatorios.data.auth.ErrorAutenticacion
import com.example.recordatorios.data.auth.EstadoSesion
import com.example.recordatorios.data.auth.ServicioAutenticacion
import com.example.recordatorios.ui.state.LoginUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SesionViewModel(
    private val autenticacion: ServicioAutenticacion = Dependencias.autenticacion,
    private val repositorio: RepositorioRecordatorios = Dependencias.repositorio
) : ViewModel() {

    /** Lo que diga el proveedor: decide si se muestra el acceso o la app. */
    val sesion: StateFlow<EstadoSesion> = autenticacion.estado

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onEmailChange(email: String) = _uiState.update { it.copy(email = email, error = null) }

    fun onClaveChange(clave: String) = _uiState.update { it.copy(clave = clave, error = null) }

    fun onCambiarModo() = _uiState.update { it.copy(modoRegistro = !it.modoRegistro, error = null) }

    fun ingresar() {
        val estado = _uiState.value
        if (estado.cargando) return
        if (!estado.esValido) {
            // Con datos incompletos no se llama al proveedor
            _uiState.update { it.copy(intentoDeEnvio = true) }
            return
        }
        _uiState.update { it.copy(intentoDeEnvio = true, cargando = true, error = null) }
        viewModelScope.launch {
            try {
                if (estado.modoRegistro) autenticacion.registrar(estado.email, estado.clave)
                else autenticacion.iniciarSesion(estado.email, estado.clave)
                // La contraseña no queda en memoria después de usarla
                _uiState.value = LoginUiState()
            } catch (e: ErrorAutenticacion) {
                _uiState.update { it.copy(cargando = false, error = e.message) }
            }
        }
    }

    // Primero se limpian los datos de la cuenta que sale y después se cierra la sesión
    fun cerrarSesion() {
        viewModelScope.launch {
            repositorio.alCerrarSesion()
            autenticacion.cerrarSesion()
        }
    }
}
