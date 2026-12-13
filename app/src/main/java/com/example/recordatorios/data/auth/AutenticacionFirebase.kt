package com.example.recordatorios.data.auth

import android.util.Log
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

private const val TAG = "Autenticacion"

/**
 * Firebase Authentication con correo y contraseña.
 * El SDK guarda la sesión y renueva el token: la app no guarda la contraseña ni el token.
 */
class AutenticacionFirebase(private val auth: FirebaseAuth) : ServicioAutenticacion {

    private val _estado = MutableStateFlow<EstadoSesion>(EstadoSesion.Comprobando)
    override val estado: StateFlow<EstadoSesion> = _estado.asStateFlow()

    private var sesionPerdida = false

    init {
        // Se llama al registrarlo, con la sesión guardada, y después en cada cambio
        auth.addAuthStateListener { firebaseAuth ->
            val usuario = firebaseAuth.currentUser
            _estado.value = if (usuario == null) {
                EstadoSesion.SinSesion(sesionPerdida)
            } else {
                sesionPerdida = false
                EstadoSesion.Activa(Usuario(usuario.uid, usuario.email.orEmpty()))
            }
            // Solo el uid: nunca se escriben contraseñas ni tokens en Logcat
            Log.d(TAG, "Sesión: ${usuario?.uid ?: "sin sesión"}")
        }

        // La sesión guardada puede haber dejado de valer (cuenta eliminada o deshabilitada).
        // reload() lo consulta en el servidor; sin red falla con otro error y la sesión sigue
        auth.currentUser?.reload()?.addOnFailureListener { error ->
            if (error is FirebaseAuthInvalidUserException) {
                sesionPerdida = true
                auth.signOut()
            }
        }
    }

    override suspend fun iniciarSesion(email: String, clave: String) {
        traducirErrores { auth.signInWithEmailAndPassword(email.trim(), clave).await() }
    }

    override suspend fun registrar(email: String, clave: String) {
        traducirErrores { auth.createUserWithEmailAndPassword(email.trim(), clave).await() }
    }

    override fun cerrarSesion() = auth.signOut()

    private suspend fun traducirErrores(operacion: suspend () -> Unit) {
        try {
            operacion()
        } catch (e: FirebaseNetworkException) {
            throw ErrorAutenticacion("Sin conexión. Revisá la red y volvé a intentarlo.")
        } catch (e: FirebaseTooManyRequestsException) {
            throw ErrorAutenticacion("Demasiados intentos. Esperá un momento.")
        } catch (e: FirebaseAuthWeakPasswordException) {
            throw ErrorAutenticacion("La contraseña es muy débil: usá al menos 6 caracteres.")
        } catch (e: FirebaseAuthUserCollisionException) {
            throw ErrorAutenticacion("Ya existe una cuenta con ese correo.")
        } catch (e: FirebaseAuthInvalidUserException) {
            throw ErrorAutenticacion("No existe una cuenta con ese correo o está deshabilitada.")
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            // Firebase no distingue un correo inexistente de una contraseña incorrecta
            throw ErrorAutenticacion("Correo o contraseña incorrectos.")
        } catch (e: FirebaseAuthException) {
            Log.w(TAG, "Error de autenticación: ${e.errorCode}")
            throw ErrorAutenticacion("No se pudo completar la operación. Probá de nuevo.")
        }
    }
}
