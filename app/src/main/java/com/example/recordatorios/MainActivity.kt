package com.example.recordatorios

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.recordatorios.data.auth.EstadoSesion
import com.example.recordatorios.domain.Tema
import com.example.recordatorios.ui.components.MensajeEstado
import com.example.recordatorios.ui.navegacion.AppNavegacion
import com.example.recordatorios.ui.screens.LoginScreen
import com.example.recordatorios.ui.theme.RecordatoriosTheme
import com.example.recordatorios.ui.viewmodel.ConfiguracionViewModel
import com.example.recordatorios.ui.viewmodel.SesionViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // El tema elegido se aplica a toda la app
            val configuracionViewModel: ConfiguracionViewModel = viewModel()
            val preferencias by configuracionViewModel.preferencias.collectAsStateWithLifecycle()
            val sesionViewModel: SesionViewModel = viewModel()
            val sesion by sesionViewModel.sesion.collectAsStateWithLifecycle()

            RecordatoriosTheme(darkTheme = preferencias.tema == Tema.OSCURO) {
                // Sin sesión activa no se llega a ninguna pantalla con recordatorios
                when (val estado = sesion) {
                    EstadoSesion.Comprobando ->
                        MensajeEstado(stringResource(R.string.comprobando_sesion), cargando = true)

                    is EstadoSesion.SinSesion -> {
                        val uiState by sesionViewModel.uiState.collectAsStateWithLifecycle()
                        LoginScreen(
                            uiState = uiState,
                            sesionPerdida = estado.sesionPerdida,
                            onEmailChange = sesionViewModel::onEmailChange,
                            onClaveChange = sesionViewModel::onClaveChange,
                            onIngresar = sesionViewModel::ingresar,
                            onCambiarModo = sesionViewModel::onCambiarModo
                        )
                    }

                    is EstadoSesion.Activa ->
                        AppNavegacion(configuracionViewModel, estado.usuario, sesionViewModel::cerrarSesion)
                }
            }
        }
    }
}
