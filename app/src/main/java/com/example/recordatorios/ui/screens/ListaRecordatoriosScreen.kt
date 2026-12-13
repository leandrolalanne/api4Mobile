package com.example.recordatorios.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.recordatorios.R
import com.example.recordatorios.data.DatosSimulados
import com.example.recordatorios.data.remoto.ModoServidor
import com.example.recordatorios.domain.Prioridad
import com.example.recordatorios.domain.Recordatorio
import com.example.recordatorios.domain.filtrarPorPrioridad
import com.example.recordatorios.domain.pendientes
import com.example.recordatorios.ui.components.MensajeEstado
import com.example.recordatorios.ui.components.TarjetaRecordatorio
import com.example.recordatorios.ui.state.ListaUiState
import com.example.recordatorios.ui.theme.RecordatoriosTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListaRecordatoriosScreen(
    uiState: ListaUiState,
    sincronizando: Boolean,
    mensaje: String?,
    onMensajeMostrado: () -> Unit,
    onSincronizar: () -> Unit,
    onCrearRecordatorio: () -> Unit,
    onRecordatorioClick: (Int) -> Unit,
    onConfiguracion: () -> Unit,
    onSimularVacio: () -> Unit,
    onSimularErrorAlGuardar: () -> Unit,
    onGuardarTemaInvalido: () -> Unit,
    onModoServidor: ((ModoServidor) -> Unit)?,
    onLeerOtraCuenta: () -> Unit,
    onRestaurarDatos: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(mensaje) {
        if (mensaje != null) {
            snackbarHostState.showSnackbar(mensaje)
            onMensajeMostrado()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.titulo_lista)) },
                actions = {
                    IconButton(onClick = onSincronizar, enabled = !sincronizando) {
                        Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.sincronizar))
                    }
                    IconButton(onClick = onConfiguracion) {
                        Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.titulo_configuracion))
                    }
                    MenuSimulacion(
                        onSimularVacio, onSimularErrorAlGuardar, onGuardarTemaInvalido, onModoServidor,
                        onLeerOtraCuenta, onRestaurarDatos
                    )
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onCrearRecordatorio) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.nuevo_recordatorio))
            }
        }
    ) { innerPadding ->
        val modifier = Modifier.padding(innerPadding)
        when (uiState) {
            ListaUiState.Cargando ->
                MensajeEstado(stringResource(R.string.cargando_recordatorios), modifier, cargando = true)

            ListaUiState.Vacia ->
                MensajeEstado(
                    stringResource(R.string.lista_vacia),
                    modifier,
                    textoBoton = stringResource(R.string.crear_recordatorio),
                    onBotonClick = onCrearRecordatorio
                )

            is ListaUiState.Error ->
                MensajeEstado(uiState.mensaje, modifier)

            is ListaUiState.ConDatos ->
                ListaRecordatorios(uiState.recordatorios, onRecordatorioClick, modifier)
        }
    }
}

/**
 * Opciones para probar los estados de la pantalla con datos simulados.
 * @param onModoServidor null cuando no se usa el servidor simulado (con Firebase).
 */
@Composable
private fun MenuSimulacion(
    onSimularVacio: () -> Unit,
    onSimularErrorAlGuardar: () -> Unit,
    onGuardarTemaInvalido: () -> Unit,
    onModoServidor: ((ModoServidor) -> Unit)?,
    onLeerOtraCuenta: () -> Unit,
    onRestaurarDatos: () -> Unit
) {
    var abierto by remember { mutableStateOf(false) }

    IconButton(onClick = { abierto = true }) {
        Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.opciones_prueba))
    }
    DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
        val servidor = if (onModoServidor == null) emptyList() else listOf(
            R.string.servidor_error to { onModoServidor(ModoServidor.ERROR_SERVIDOR) },
            R.string.servidor_rechaza to { onModoServidor(ModoServidor.SOLICITUD_INVALIDA) },
            R.string.servidor_timeout to { onModoServidor(ModoServidor.TIMEOUT) },
            R.string.servidor_normal to { onModoServidor(ModoServidor.NORMAL) }
        )
        val opciones = listOf(
            R.string.simular_vacio to onSimularVacio,
            R.string.simular_error_guardado to onSimularErrorAlGuardar,
            R.string.guardar_tema_invalido to onGuardarTemaInvalido
        ) + servidor + listOf(
            R.string.leer_otra_cuenta to onLeerOtraCuenta,
            R.string.restaurar_datos to onRestaurarDatos
        )
        opciones.forEach { (texto, accion) ->
            DropdownMenuItem(
                text = { Text(stringResource(texto)) },
                onClick = {
                    abierto = false
                    accion()
                }
            )
        }
    }
}

@Composable
private fun ListaRecordatorios(
    recordatorios: List<Recordatorio>,
    onRecordatorioClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var soloPendientes by rememberSaveable { mutableStateOf(false) }

    val pendientes = pendientes(recordatorios)
    // El orden ya viene aplicado desde el ViewModel según las preferencias
    val visibles = if (soloPendientes) pendientes else recordatorios

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(
                        R.string.resumen,
                        recordatorios.size,
                        pendientes.size,
                        filtrarPorPrioridad(recordatorios, Prioridad.Alta).size
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = soloPendientes, onCheckedChange = { soloPendientes = it })
                    Text(stringResource(R.string.solo_pendientes), Modifier.padding(start = 8.dp))
                }
            }
        }
        if (visibles.isEmpty()) {
            item { Text(stringResource(R.string.sin_pendientes)) }
        }
        items(visibles, key = { it.id }) { recordatorio ->
            TarjetaRecordatorio(recordatorio, onClick = { onRecordatorioClick(recordatorio.id) })
        }
    }
}

@Composable
private fun ListaPreview(uiState: ListaUiState) {
    RecordatoriosTheme {
        ListaRecordatoriosScreen(uiState, false, null, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})
    }
}

@Preview(showBackground = true, name = "Con datos")
@Composable
private fun ConDatosPreview() = ListaPreview(ListaUiState.ConDatos(DatosSimulados.recordatorios))

@Preview(showBackground = true, name = "Vacía")
@Composable
private fun VaciaPreview() = ListaPreview(ListaUiState.Vacia)

@Preview(showBackground = true, name = "Error")
@Composable
private fun ErrorPreview() = ListaPreview(ListaUiState.Error("No se pudieron leer los recordatorios guardados."))
