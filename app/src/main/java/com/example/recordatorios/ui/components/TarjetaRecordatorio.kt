package com.example.recordatorios.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.recordatorios.R
import com.example.recordatorios.domain.Categoria
import com.example.recordatorios.domain.EstadoRecordatorio
import com.example.recordatorios.domain.EstadoSincronizacion
import com.example.recordatorios.domain.Prioridad
import com.example.recordatorios.domain.Recordatorio
import com.example.recordatorios.domain.estaVencido
import com.example.recordatorios.domain.fechaTexto
import com.example.recordatorios.domain.texto
import com.example.recordatorios.ui.theme.ColorCategoriaPorDefecto
import com.example.recordatorios.ui.theme.PrioridadAlta
import com.example.recordatorios.ui.theme.PrioridadBaja
import com.example.recordatorios.ui.theme.PrioridadMedia
import com.example.recordatorios.ui.theme.RecordatoriosTheme
import com.example.recordatorios.ui.theme.coloresPorCategoria
import java.time.LocalDate

@Composable
fun TarjetaRecordatorio(
    recordatorio: Recordatorio,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(recordatorio.titulo, style = MaterialTheme.typography.titleMedium)

            Row(verticalAlignment = Alignment.CenterVertically) {
                EtiquetaCategoria(recordatorio.categoria)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.prioridad, recordatorio.prioridad.texto()),
                    color = colorPrioridad(recordatorio.prioridad),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = recordatorio.estado.texto(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary
            )

            // Los datos opcionales se muestran solo si existen
            recordatorio.descripcion?.let {
                Text(it, style = MaterialTheme.typography.bodySmall)
            }
            recordatorio.fechaTexto()?.let { fecha ->
                Row {
                    Text(stringResource(R.string.fecha_limite, fecha), style = MaterialTheme.typography.bodySmall)
                    if (recordatorio.estaVencido()) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            stringResource(R.string.vencido),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
            recordatorio.ubicacion?.let {
                Text(it.descripcion, style = MaterialTheme.typography.bodySmall)
            }
            Text(
                text = recordatorio.sincronizacion.texto(),
                style = MaterialTheme.typography.labelSmall,
                color = colorSincronizacion(recordatorio.sincronizacion)
            )
        }
    }
}

@Composable
fun EtiquetaCategoria(categoria: Categoria, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(10.dp)
                .background(coloresPorCategoria[categoria.nombre] ?: ColorCategoriaPorDefecto, CircleShape)
        )
        Spacer(Modifier.width(6.dp))
        Text(categoria.nombre, style = MaterialTheme.typography.labelLarge)
    }
}

private fun colorPrioridad(prioridad: Prioridad): Color = when (prioridad) {
    Prioridad.Alta -> PrioridadAlta
    Prioridad.Media -> PrioridadMedia
    Prioridad.Baja -> PrioridadBaja
}

@Composable
private fun colorSincronizacion(estado: EstadoSincronizacion): Color = when (estado) {
    EstadoSincronizacion.Pendiente -> MaterialTheme.colorScheme.tertiary
    EstadoSincronizacion.Sincronizado -> MaterialTheme.colorScheme.outline
    EstadoSincronizacion.ConError -> MaterialTheme.colorScheme.error
}

@Preview(showBackground = true)
@Composable
private fun TarjetaRecordatorioPreview() {
    RecordatoriosTheme {
        TarjetaRecordatorio(
            recordatorio = Recordatorio(
                1, "Turno con el dentista", Categoria(3, "Salud"), Prioridad.Alta, EstadoRecordatorio.Pendiente,
                descripcion = "Llevar la orden de la obra social",
                fechaLimite = LocalDate.now().plusDays(7)
            ),
            onClick = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}
