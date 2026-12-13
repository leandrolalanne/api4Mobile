package com.example.recordatorios.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.recordatorios.data.Dependencias
import com.example.recordatorios.data.RepositorioRecordatorios
import com.example.recordatorios.domain.Categoria
import com.example.recordatorios.domain.EstadoRecordatorio
import com.example.recordatorios.domain.Prioridad
import com.example.recordatorios.domain.Recordatorio
import com.example.recordatorios.ui.state.EstadoEnvio
import com.example.recordatorios.ui.state.FormularioUiState
import com.example.recordatorios.validation.MAX_CARACTERES_DESCRIPCION
import com.example.recordatorios.validation.validarCategoria
import com.example.recordatorios.validation.validarDescripcion
import com.example.recordatorios.validation.validarPrioridad
import com.example.recordatorios.validation.validarTitulo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException

class FormularioRecordatorioViewModel(
    private val repositorio: RepositorioRecordatorios = Dependencias.repositorio
) : ViewModel() {

    private val _uiState = MutableStateFlow(FormularioUiState(categorias = repositorio.obtenerCategorias()))
    val uiState: StateFlow<FormularioUiState> = _uiState.asStateFlow()

    fun onTituloChange(titulo: String) {
        _uiState.update { it.copy(titulo = titulo, errorTitulo = validarTitulo(titulo)) }
    }

    fun onDescripcionChange(descripcion: String) {
        // El campo no acepta más caracteres que el máximo
        if (descripcion.length > MAX_CARACTERES_DESCRIPCION) return
        _uiState.update { it.copy(descripcion = descripcion, errorDescripcion = validarDescripcion(descripcion)) }
    }

    fun onCategoriaChange(categoria: Categoria) {
        _uiState.update { it.copy(categoria = categoria, errorCategoria = validarCategoria(categoria, it.categorias)) }
    }

    fun onPrioridadChange(prioridad: Prioridad) {
        _uiState.update { it.copy(prioridad = prioridad, errorPrioridad = null) }
    }

    fun guardar() {
        val actual = _uiState.value
        if (actual.envio == EstadoEnvio.Guardando) return

        val categoria = actual.categoria
        val prioridad = actual.prioridad
        // Se valida otra vez antes de guardar, no alcanza con deshabilitar el botón
        if (!actual.esValido || categoria == null || prioridad == null) {
            _uiState.update {
                it.copy(
                    errorTitulo = validarTitulo(it.titulo),
                    errorDescripcion = validarDescripcion(it.descripcion),
                    errorCategoria = validarCategoria(it.categoria, it.categorias),
                    errorPrioridad = validarPrioridad(it.prioridad)
                )
            }
            return
        }

        _uiState.update { it.copy(envio = EstadoEnvio.Guardando) }
        viewModelScope.launch {
            try {
                val nuevo = Recordatorio(
                    id = 0, // Room asigna el id al insertar
                    titulo = actual.titulo.trim(),
                    categoria = categoria,
                    prioridad = prioridad,
                    estado = EstadoRecordatorio.Pendiente,
                    descripcion = actual.descripcion.trim().ifBlank { null }
                )
                repositorio.guardar(nuevo)
                _uiState.update { it.copy(envio = EstadoEnvio.Exito) }
            } catch (e: IOException) {
                // Los datos del formulario se conservan para poder reintentar
                _uiState.update { it.copy(envio = EstadoEnvio.Error("No se pudo guardar el recordatorio. Probá de nuevo.")) }
            }
        }
    }
}
