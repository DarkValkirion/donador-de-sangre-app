package com.ipn.upiicsa.donatesdesangre.ui.auth

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ipn.upiicsa.donatesdesangre.DonatesApp
import com.ipn.upiicsa.donatesdesangre.util.PasswordValidationResult
import com.ipn.upiicsa.donatesdesangre.util.Validators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

sealed class AuthState {
    object Idle : AuthState()
    object Loading : AuthState()
    data class Authenticated(val hasProfile: Boolean, val permissionsPrompted: Boolean) : AuthState()
    data class Message(val text: String) : AuthState()
    data class Error(val text: String) : AuthState()
}

class AuthViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = (application as DonatesApp).repository

    private val _state = MutableStateFlow<AuthState>(AuthState.Idle)
    val state: StateFlow<AuthState> = _state

    private val _passwordCheck = MutableStateFlow(Validators.validatePassword(""))
    val passwordCheck: StateFlow<PasswordValidationResult> = _passwordCheck

    fun onPasswordChanged(pwd: String) {
        _passwordCheck.value = Validators.validatePassword(pwd)
    }

    fun checkSession() {
        val uid = repo.getCurrentUid() ?: return
        viewModelScope.launch {
            val profile = repo.getUserLocal(uid)
            val prompted = repo.prefs.permissionsPromptedFlow.first()
            _state.value = AuthState.Authenticated(
                hasProfile = profile != null && profile.nombreCompleto.isNotEmpty(),
                permissionsPrompted = prompted
            )
        }
    }

    fun login(rawEmail: String, password: String) {
        val (email, validEmail) = Validators.sanitizeAndValidateEmail(rawEmail)
        if (!validEmail || password.isEmpty()) {
            _state.value = AuthState.Error("Verifica tu correo y contraseña.")
            return
        }
        _state.value = AuthState.Loading
        viewModelScope.launch {
            repo.loginUser(email, password).fold(
                onSuccess = { uid ->
                    val profile = repo.getUserLocal(uid)
                    val prompted = repo.prefs.permissionsPromptedFlow.first()
                    _state.value = AuthState.Authenticated(
                        hasProfile = profile != null && profile.nombreCompleto.isNotEmpty(),
                        permissionsPrompted = prompted
                    )
                },
                onFailure = { _state.value = AuthState.Error("Error al iniciar sesión: ${it.localizedMessage}") }
            )
        }
    }

    fun register(rawEmail: String, password: String) {
        val (email, validEmail) = Validators.sanitizeAndValidateEmail(rawEmail)
        if (!validEmail) {
            _state.value = AuthState.Error("El correo no cumple con el formato permitido.")
            return
        }
        if (!Validators.validatePassword(password).isValid) {
            _state.value = AuthState.Error("La contraseña no cumple todos los requisitos.")
            return
        }
        _state.value = AuthState.Loading
        viewModelScope.launch {
            repo.registerUser(email, password).fold(
                onSuccess = {
                    val prompted = repo.prefs.permissionsPromptedFlow.first()
                    _state.value = AuthState.Authenticated(hasProfile = false, permissionsPrompted = prompted)
                },
                onFailure = { _state.value = AuthState.Error("Error en registro: ${it.localizedMessage}") }
            )
        }
    }

    fun recoverPassword(rawEmail: String) {
        val (email, validEmail) = Validators.sanitizeAndValidateEmail(rawEmail)
        if (!validEmail) {
            _state.value = AuthState.Error("Ingresa un correo válido para recuperar tu contraseña.")
            return
        }
        _state.value = AuthState.Loading
        viewModelScope.launch {
            repo.sendPasswordReset(email).fold(
                onSuccess = { _state.value = AuthState.Message("Correo de recuperación enviado a $email") },
                onFailure = { _state.value = AuthState.Error("No se pudo enviar el correo: ${it.localizedMessage}") }
            )
        }
    }

    fun saveProfile(nombre: String, telefono: String, tipoSangre: String) {
        if (!Validators.isValidName(nombre)) {
            _state.value = AuthState.Error("El nombre solo debe contener letras.")
            return
        }
        if (!Validators.isValidPhone(telefono)) {
            _state.value = AuthState.Error("El teléfono debe tener exactamente 10 dígitos.")
            return
        }
        _state.value = AuthState.Loading
        viewModelScope.launch {
            repo.saveUserProfile(nombre, telefono, tipoSangre).fold(
                onSuccess = {
                    val prompted = repo.prefs.permissionsPromptedFlow.first()
                    _state.value = AuthState.Authenticated(hasProfile = true, permissionsPrompted = prompted)
                },
                onFailure = { _state.value = AuthState.Error("Error al guardar perfil: ${it.localizedMessage}") }
            )
        }
    }

    fun markPermissionsPrompted() {
        viewModelScope.launch { repo.prefs.setPermissionsPrompted(true) }
    }

    fun resetState() { _state.value = AuthState.Idle }
}
