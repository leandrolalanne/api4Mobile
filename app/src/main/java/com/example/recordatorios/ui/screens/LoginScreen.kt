package com.example.recordatorios.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.recordatorios.R
import com.example.recordatorios.ui.state.LoginUiState
import com.example.recordatorios.ui.theme.RecordatoriosTheme

/** Sin estado propio: todo llega en LoginUiState. No conoce Firebase. */
@Composable
fun LoginScreen(
    uiState: LoginUiState,
    sesionPerdida: Boolean,
    onEmailChange: (String) -> Unit,
    onClaveChange: (String) -> Unit,
    onIngresar: () -> Unit,
    onCambiarModo: () -> Unit
) {
    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
            Text(
                stringResource(if (uiState.modoRegistro) R.string.titulo_registro else R.string.titulo_ingreso),
                style = MaterialTheme.typography.titleMedium
            )
            if (sesionPerdida) {
                Text(stringResource(R.string.sesion_perdida), color = MaterialTheme.colorScheme.error)
            }

            OutlinedTextField(
                value = uiState.email,
                onValueChange = onEmailChange,
                label = { Text(stringResource(R.string.campo_email)) },
                isError = uiState.errorEmail != null,
                supportingText = { uiState.errorEmail?.let { Text(it) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )
            // Teclado de tipo contraseña: no la guarda en las sugerencias
            OutlinedTextField(
                value = uiState.clave,
                onValueChange = onClaveChange,
                label = { Text(stringResource(R.string.campo_clave)) },
                isError = uiState.errorClave != null,
                supportingText = { uiState.errorClave?.let { Text(it) } },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onIngresar() }),
                modifier = Modifier.fillMaxWidth()
            )

            Button(onClick = onIngresar, enabled = !uiState.cargando, modifier = Modifier.fillMaxWidth()) {
                if (uiState.cargando) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(18.dp),
                        strokeWidth = 2.dp
                    )
                }
                Text(stringResource(if (uiState.modoRegistro) R.string.crear_cuenta else R.string.ingresar))
            }

            uiState.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            TextButton(onClick = onCambiarModo, enabled = !uiState.cargando) {
                Text(stringResource(if (uiState.modoRegistro) R.string.ya_tengo_cuenta else R.string.no_tengo_cuenta))
            }
        }
    }
}

@Preview(showBackground = true, name = "Error")
@Composable
private fun LoginErrorPreview() {
    RecordatoriosTheme {
        LoginScreen(
            LoginUiState(email = "ana@correo.com", error = "Correo o contraseña incorrectos."),
            false, {}, {}, {}, {}
        )
    }
}

@Preview(showBackground = true, name = "Ingresando")
@Composable
private fun LoginCargandoPreview() {
    RecordatoriosTheme {
        LoginScreen(LoginUiState(email = "ana@correo.com", clave = "clave123", cargando = true), false, {}, {}, {}, {})
    }
}
