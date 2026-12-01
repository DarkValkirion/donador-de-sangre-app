package com.ipn.upiicsa.donatesdesangre.ui.request

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ipn.upiicsa.donatesdesangre.DonatesApp
import com.ipn.upiicsa.donatesdesangre.data.local.SolicitudEntity
import com.ipn.upiicsa.donatesdesangre.data.local.UsuarioEntity
import com.ipn.upiicsa.donatesdesangre.util.Validators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

sealed class CreateRequestState {
    object Idle : CreateRequestState()
    object Loading : CreateRequestState()
    data class Success(val solicitud: SolicitudEntity) : CreateRequestState()
    data class Error(val message: String) : CreateRequestState()
}

class RequestViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = (application as DonatesApp).repository

    private val _userProfile = MutableStateFlow<UsuarioEntity?>(null)
    val userProfile: StateFlow<UsuarioEntity?> = _userProfile

    private val _state = MutableStateFlow<CreateRequestState>(CreateRequestState.Idle)
    val state: StateFlow<CreateRequestState> = _state

    var attachedLat: Double? = null
    var attachedLng: Double? = null

    init {
        val uid = repo.getCurrentUid()
        if (uid != null) {
            viewModelScope.launch {
                repo.getUserFlow(uid).collect { _userProfile.value = it }
            }
        }
    }

    fun submitRequest(paciente: String, tipoSangre: String, hospital: String, infoExtra: String) {
        if (!Validators.isValidName(paciente)) {
            _state.value = CreateRequestState.Error("Ingresa un nombre válido para el paciente.")
            return
        }
        if (hospital.trim().isEmpty()) {
            _state.value = CreateRequestState.Error("El campo hospital es obligatorio.")
            return
        }
        _state.value = CreateRequestState.Loading
        viewModelScope.launch {
            repo.createSolicitud(
                nombrePaciente = paciente,
                tipoSangre = tipoSangre,
                hospital = hospital,
                infoExtra = infoExtra,
                latitud = attachedLat,
                longitud = attachedLng
            ).fold(
                onSuccess = { _state.value = CreateRequestState.Success(it) },
                onFailure = { _state.value = CreateRequestState.Error(it.localizedMessage ?: "Error al guardar") }
            )
        }
    }
}
