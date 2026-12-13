package com.example.recordatorios.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.recordatorios.R
import com.example.recordatorios.domain.Orden
import com.example.recordatorios.domain.Preferencias
import com.example.recordatorios.domain.Tema
import com.example.recordatorios.domain.texto
import com.example.recordatorios.ui.theme.RecordatoriosTheme

/** No conoce DataStore: recibe las preferencias y avisa los cambios con lambdas. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfiguracionScreen(
    preferencias: Preferencias,
    email: String,
    onCerrarSesion: () -> Unit,
    onTemaChange: (Tema) -> Unit,
    onMostrarCompletadosChange: (Boolean) -> Unit,
    onOrdenChange: (Orden) -> Unit,
    onSincronizacionAutomaticaChange: (Boolean) -> Unit,
    onVolver: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.titulo_configuracion)) },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.volver))
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(R.string.cuenta), style = MaterialTheme.typography.titleMedium)
            Text(email)
            OutlinedButton(onClick = onCerrarSesion) { Text(stringResource(R.string.cerrar_sesion)) }
            HorizontalDivider()
            GrupoOpciones(
                titulo = stringResource(R.string.pref_tema),
                opciones = Tema.entries,
                seleccionada = preferencias.tema,
                texto = { it.texto() },
                onSeleccion = onTemaChange
            )
            HorizontalDivider()
            OpcionSwitch(
                texto = stringResource(R.string.pref_mostrar_completados),
                activado = preferencias.mostrarCompletados,
                onCambio = onMostrarCompletadosChange
            )
            HorizontalDivider()
            GrupoOpciones(
                titulo = stringResource(R.string.pref_orden),
                opciones = Orden.entries,
                seleccionada = preferencias.orden,
                texto = { it.texto() },
                onSeleccion = onOrdenChange
            )
            HorizontalDivider()
            OpcionSwitch(
                texto = stringResource(R.string.pref_sincronizacion_automatica),
                activado = preferencias.sincronizacionAutomatica,
                onCambio = onSincronizacionAutomaticaChange
            )
        }
    }
}

@Composable
private fun <T> GrupoOpciones(
    titulo: String,
    opciones: List<T>,
    seleccionada: T,
    texto: (T) -> String,
    onSeleccion: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.selectableGroup()) {
        Text(titulo, style = MaterialTheme.typography.titleMedium)
        opciones.forEach { opcion ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(
                        selected = opcion == seleccionada,
                        onClick = { onSeleccion(opcion) },
                        role = Role.RadioButton
                    )
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = opcion == seleccionada, onClick = null)
                Text(texto(opcion), Modifier.padding(start = 8.dp))
            }
        }
    }
}

@Composable
private fun OpcionSwitch(
    texto: String,
    activado: Boolean,
    onCambio: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .toggleable(value = activado, onValueChange = onCambio, role = Role.Switch)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(texto, style = MaterialTheme.typography.titleMedium)
        Switch(checked = activado, onCheckedChange = null)
    }
}

@Preview(showBackground = true)
@Composable
private fun ConfiguracionPreview() {
    RecordatoriosTheme {
        ConfiguracionScreen(Preferencias(), "ana@correo.com", {}, {}, {}, {}, {}, {})
    }
}
