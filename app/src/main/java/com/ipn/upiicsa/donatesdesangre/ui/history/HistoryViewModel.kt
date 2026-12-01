package com.ipn.upiicsa.donatesdesangre.ui.history

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ipn.upiicsa.donatesdesangre.DonatesApp
import com.ipn.upiicsa.donatesdesangre.data.local.DonacionEntity
import com.ipn.upiicsa.donatesdesangre.data.local.SolicitudEntity
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class MyDonationWithRequest(
    val donacion: DonacionEntity,
    val solicitud: SolicitudEntity?
)

class HistoryViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = (application as DonatesApp).repository
    private val uid = repo.getCurrentUid() ?: ""

    val myRequests = repo.getMyRequests(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val myDonations = repo.getMyDonations(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun getDonorsForRequest(requestId: String) = repo.getDonorsForRequest(requestId)
    fun getDonationFlow(donationId: String) = repo.getDonationByIdFlow(donationId)

    fun getDonationWithRequestFlow(donationId: String): Flow<MyDonationWithRequest?> =
        repo.getDonationByIdFlow(donationId).map { don ->
            if (don == null) null
            else MyDonationWithRequest(don, repo.getRequestById(don.idSolicitud))
        }

    fun acceptDonation(donacion: DonacionEntity) {
        viewModelScope.launch { repo.acceptDonation(donacion) }
    }

    fun rejectDonation(donacion: DonacionEntity) {
        viewModelScope.launch { repo.rejectDonation(donacion) }
    }
}
