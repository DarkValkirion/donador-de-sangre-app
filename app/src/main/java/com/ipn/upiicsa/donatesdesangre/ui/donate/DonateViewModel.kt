package com.ipn.upiicsa.donatesdesangre.ui.donate

import android.app.Application
import android.location.Location
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ipn.upiicsa.donatesdesangre.DonatesApp
import com.ipn.upiicsa.donatesdesangre.data.local.SolicitudEntity
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class DonateFilter(
    val query: String = "",
    val bloodType: String = "TODOS",
    val maxDistanceKm: Float? = null,
    val userLat: Double? = null,
    val userLng: Double? = null,
)

class DonateViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = (application as DonatesApp).repository
    private val uid = repo.getCurrentUid() ?: ""

    private val _filter = MutableStateFlow(DonateFilter())
    val filter: StateFlow<DonateFilter> = _filter

    private val _visibleLimit = MutableStateFlow(10)

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _donationActionState = MutableStateFlow<Result<Unit>?>(null)
    val donationActionState: StateFlow<Result<Unit>?> = _donationActionState

    init {
        refreshRequests()
    }

    fun refreshRequests() {
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                repo.refreshRemoteData()
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    private val allEligibleRequests: Flow<List<SolicitudEntity>> = combine(
        repo.getActiveRequestsForDonor(uid),
        repo.getDonatedRequestIdsFlow(uid)
    ) { requests, donatedIds ->
        requests.filter { it.id !in donatedIds }
    }

    val filteredRequests: StateFlow<Pair<List<SolicitudEntity>, Boolean>> = combine(
        allEligibleRequests,
        _filter,
        _visibleLimit
    ) { list, f, limit ->
        val filtered = list.filter { sol ->
            val q = f.query.trim().lowercase()
            val matchesText = q.isEmpty() ||
                sol.nombreSolicitante.lowercase().contains(q) ||
                sol.nombrePaciente.lowercase().contains(q) ||
                sol.folio.lowercase().contains(q) ||
                sol.hospital.lowercase().contains(q)

            val matchesBlood = (f.bloodType == "TODOS" || sol.tipoSangre == f.bloodType)

            val matchesDistance = if (f.maxDistanceKm != null && f.userLat != null && f.userLng != null) {
                if (sol.latitud != null && sol.longitud != null) {
                    val results = FloatArray(1)
                    Location.distanceBetween(f.userLat, f.userLng, sol.latitud, sol.longitud, results)
                    (results[0] / 1000f) <= f.maxDistanceKm
                } else false
            } else true

            matchesText && matchesBlood && matchesDistance
        }
        val hasMore = filtered.size > limit
        Pair(filtered.take(limit), hasMore)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Pair(emptyList(), false))

    fun updateFilter(newFilter: DonateFilter) {
        _filter.value = newFilter
        _visibleLimit.value = 10
    }

    fun loadMore() {
        _visibleLimit.value += 10
    }

    fun getRequestFlow(id: String) = repo.getRequestByIdFlow(id)

    fun donateToRequest(solicitud: SolicitudEntity) {
        viewModelScope.launch {
            _donationActionState.value = repo.createDonation(solicitud)
        }
    }

    fun clearActionState() { _donationActionState.value = null }
}
