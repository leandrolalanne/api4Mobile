package com.example.recordatorios.ui.navegacion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.recordatorios.data.auth.Usuario
import com.example.recordatorios.ui.screens.ConfiguracionScreen
import com.example.recordatorios.ui.screens.DetalleRecordatorioScreen
import com.example.recordatorios.ui.screens.FormularioRecordatorioScreen
import com.example.recordatorios.ui.screens.ListaRecordatoriosScreen
import com.example.recordatorios.ui.state.EstadoEnvio
import com.example.recordatorios.ui.viewmodel.ConfiguracionViewModel
import com.example.recordatorios.ui.viewmodel.DetalleRecordatorioViewModel
import com.example.recordatorios.ui.viewmodel.FormularioRecordatorioViewModel
import com.example.recordatorios.ui.viewmodel.ListaRecordatoriosViewModel

object Rutas {
    const val LISTA = "lista"
    const val CREAR = "crear"
    const val CONFIGURACION = "configuracion"
    const val ARG_ID = "id"
    const val DETALLE = "detalle/{$ARG_ID}"

    fun detalle(id: Int) = "detalle/$id"
}

@Composable
fun AppNavegacion(
    configuracionViewModel: ConfiguracionViewModel,
    usuario: Usuario,
    onCerrarSesion: () -> Unit,
    navController: NavHostController = rememberNavController()
) {
    // La lista observa Room: al guardar, actualizar o eliminar se actualiza sola.
    // Un ViewModel por cuenta: si entra otra, no ve ni por un instante la lista anterior
    val listaViewModel: ListaRecordatoriosViewModel = viewModel(key = usuario.uid)

    NavHost(navController = navController, startDestination = Rutas.LISTA) {

        composable(Rutas.LISTA) {
            val uiState by listaViewModel.uiState.collectAsStateWithLifecycle()
            val sincronizando by listaViewModel.sincronizando.collectAsStateWithLifecycle()
            val mensaje by listaViewModel.mensaje.collectAsStateWithLifecycle()
            ListaRecordatoriosScreen(
                uiState = uiState,
                sincronizando = sincronizando,
                mensaje = mensaje,
                onMensajeMostrado = listaViewModel::onMensajeMostrado,
                onSincronizar = listaViewModel::sincronizar,
                onCrearRecordatorio = { navController.navigate(Rutas.CREAR) },
                onRecordatorioClick = { id -> navController.navigate(Rutas.detalle(id)) },
                onConfiguracion = { navController.navigate(Rutas.CONFIGURACION) },
                onSimularVacio = listaViewModel::simularVacio,
                onSimularErrorAlGuardar = listaViewModel::simularErrorAlGuardar,
                onGuardarTemaInvalido = configuracionViewModel::guardarTemaInvalido,
                onModoServidor = if (listaViewModel.usaServidorSimulado) listaViewModel::cambiarModoServidor else null,
                onLeerOtraCuenta = listaViewModel::leerOtraCuenta,
                onRestaurarDatos = listaViewModel::restaurarDatos
            )
        }

        composable(Rutas.CREAR) {
            val viewModel: FormularioRecordatorioViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            // Después de guardar se vuelve al listado sin agregar otra copia al historial
            LaunchedEffect(uiState.envio) {
                if (uiState.envio == EstadoEnvio.Exito) {
                    navController.popBackStack()
                }
            }

            FormularioRecordatorioScreen(
                uiState = uiState,
                onTituloChange = viewModel::onTituloChange,
                onDescripcionChange = viewModel::onDescripcionChange,
                onCategoriaChange = viewModel::onCategoriaChange,
                onPrioridadChange = viewModel::onPrioridadChange,
                onGuardar = viewModel::guardar,
                onCancelar = { navController.popBackStack() }
            )
        }

        composable(
            route = Rutas.DETALLE,
            arguments = listOf(navArgument(Rutas.ARG_ID) { type = NavType.IntType })
        ) { entrada ->
            // Solo viaja el id; el recordatorio se busca en el repositorio
            val id = entrada.arguments?.getInt(Rutas.ARG_ID) ?: 0
            val viewModel: DetalleRecordatorioViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val eliminado by viewModel.eliminado.collectAsStateWithLifecycle()

            LaunchedEffect(id) { viewModel.cargar(id) }
            // Se vuelve recién cuando Room terminó de eliminarlo
            LaunchedEffect(eliminado) {
                if (eliminado) navController.popBackStack()
            }

            DetalleRecordatorioScreen(
                uiState = uiState,
                onAvanzarEstado = viewModel::avanzarEstado,
                onEliminar = viewModel::eliminar,
                onVolver = { navController.popBackStack() }
            )
        }

        composable(Rutas.CONFIGURACION) {
            val preferencias by configuracionViewModel.preferencias.collectAsStateWithLifecycle()
            ConfiguracionScreen(
                preferencias = preferencias,
                email = usuario.email,
                onCerrarSesion = onCerrarSesion,
                onTemaChange = configuracionViewModel::onTemaChange,
                onMostrarCompletadosChange = configuracionViewModel::onMostrarCompletadosChange,
                onOrdenChange = configuracionViewModel::onOrdenChange,
                onSincronizacionAutomaticaChange = configuracionViewModel::onSincronizacionAutomaticaChange,
                onVolver = { navController.popBackStack() }
            )
        }
    }
}
