package com.example.recordatorios

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.recordatorios.domain.Tema
import com.example.recordatorios.ui.navegacion.AppNavegacion
import com.example.recordatorios.ui.theme.RecordatoriosTheme
import com.example.recordatorios.ui.viewmodel.ConfiguracionViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // El tema elegido se aplica a toda la app
            val configuracionViewModel: ConfiguracionViewModel = viewModel()
            val preferencias by configuracionViewModel.preferencias.collectAsStateWithLifecycle()

            RecordatoriosTheme(darkTheme = preferencias.tema == Tema.OSCURO) {
                AppNavegacion(configuracionViewModel)
            }
        }
    }
}
