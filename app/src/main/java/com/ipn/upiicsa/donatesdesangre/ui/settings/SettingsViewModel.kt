package com.ipn.upiicsa.donatesdesangre.ui.settings

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ipn.upiicsa.donatesdesangre.DonatesApp
import com.ipn.upiicsa.donatesdesangre.util.Validators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = (application as DonatesApp).repository
    private val uid = repo.getCurrentUid() ?: ""

    val userProfile = repo.getUserFlow(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val isDarkMode = repo.prefs.darkModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage

    fun toggleDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            repo.prefs.setDarkMode(enabled)
            AppCompatDelegate.setDefaultNightMode(
                if (enabled) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
            )
        }
    }

    fun updateProfile(nombre: String, telefono: String, tipoSangre: String) {
        if (!Validators.isValidName(nombre) || !Validators.isValidPhone(telefono)) {
            _statusMessage.value = "Datos inválidos. Verifica nombre y teléfono (10 dígitos)."
            return
        }
        viewModelScope.launch {
            repo.saveUserProfile(nombre, telefono, tipoSangre).fold(
                onSuccess = { _statusMessage.value = "Datos actualizados correctamente." },
                onFailure = { _statusMessage.value = "Error: ${it.localizedMessage}" }
            )
        }
    }

    fun changePassword(newPassword: String) {
        if (!Validators.validatePassword(newPassword).isValid) {
            _statusMessage.value = "La contraseña no cumple con los requisitos de seguridad."
            return
        }
        viewModelScope.launch {
            repo.updatePassword(newPassword).fold(
                onSuccess = { _statusMessage.value = "Contraseña actualizada con éxito." },
                onFailure = { _statusMessage.value = "Error al cambiar contraseña: ${it.localizedMessage}" }
            )
        }
    }

    fun logout() = repo.logout()
    fun clearMessage() { _statusMessage.value = null }
}
