package com.ipn.upiicsa.donatesdesangre.ui.donate

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.ipn.upiicsa.donatesdesangre.R
import com.ipn.upiicsa.donatesdesangre.databinding.FragmentDonateListBinding
import com.ipn.upiicsa.donatesdesangre.util.DateUtils
import kotlinx.coroutines.launch

class DonateListFragment : Fragment(R.layout.fragment_donate_list) {
    private val viewModel: DonateViewModel by viewModels()

    private var pendingFilterBlood: String? = null
    private var pendingFilterMaxKm: Float? = null

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] ?: false

        if (fineGranted || coarseGranted) {
            val blood = pendingFilterBlood ?: "TODOS"
            val maxKm = pendingFilterMaxKm ?: return@registerForActivityResult
            applyLocationFilter(blood, maxKm)
        } else {
            Toast.makeText(requireContext(), "Permiso de ubicación denegado. No se puede filtrar por distancia.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    private fun requestLocationPermissions(blood: String, maxKm: Float) {
        pendingFilterBlood = blood
        pendingFilterMaxKm = maxKm
        locationPermissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentDonateListBinding.bind(view)

        val adapter = DonateAdapter { solicitud ->
            findNavController().navigate(
                R.id.action_donateList_to_donateDetail,
                bundleOf("solicitudId" to solicitud.id)
            )
        }
        binding.rvRequests.layoutManager = LinearLayoutManager(requireContext())
        binding.rvRequests.adapter = adapter

        binding.swipeRefresh.setOnRefreshListener {
            viewModel.refreshRequests()
        }

        val bloodOptions = listOf("TODOS") + DateUtils.getBloodTypes()
        binding.spinnerFilterBlood.adapter = ArrayAdapter(
            requireContext(), android.R.layout.simple_spinner_dropdown_item, bloodOptions
        )

        binding.etSearchQuery.doAfterTextChanged { text ->
            viewModel.updateFilter(viewModel.filter.value.copy(query = text?.toString() ?: ""))
        }

        binding.btnApplyFilters.setOnClickListener {
            val selectedBlood = binding.spinnerFilterBlood.selectedItem.toString()
            val maxKm = binding.etMaxDistanceKm.text.toString().toFloatOrNull()

            if (maxKm != null) {
                if (hasLocationPermission()) {
                    applyLocationFilter(selectedBlood, maxKm)
                } else {
                    requestLocationPermissions(selectedBlood, maxKm)
                }
            } else {
                viewModel.updateFilter(
                    viewModel.filter.value.copy(
                        bloodType = selectedBlood,
                        maxDistanceKm = null
                    )
                )
            }
        }

        binding.btnLoadMore.setOnClickListener {
            viewModel.loadMore()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.filteredRequests.collect { (list, hasMore) ->
                adapter.submitList(list)
                binding.btnLoadMore.isVisible = hasMore
                binding.tvEmptyState.isVisible = list.isEmpty()
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.isRefreshing.collect { refreshing ->
                binding.swipeRefresh.isRefreshing = refreshing
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun applyLocationFilter(blood: String, maxKm: Float) {
        Toast.makeText(requireContext(), "Obteniendo ubicación para filtrar...", Toast.LENGTH_SHORT).show()

        val fusedClient = LocationServices.getFusedLocationProviderClient(requireActivity())
        val priority = if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            Priority.PRIORITY_HIGH_ACCURACY
        } else {
            Priority.PRIORITY_BALANCED_POWER_ACCURACY
        }

        val cancellationTokenSource = CancellationTokenSource()
        fusedClient.getCurrentLocation(priority, cancellationTokenSource.token)
            .addOnSuccessListener { loc ->
                if (loc != null) {
                    viewModel.updateFilter(
                        viewModel.filter.value.copy(
                            bloodType = blood,
                            maxDistanceKm = maxKm,
                            userLat = loc.latitude,
                            userLng = loc.longitude
                        )
                    )
                } else {
                    // Fallback a lastLocation si getCurrentLocation retorna null
                    fusedClient.lastLocation.addOnSuccessListener { lastLoc ->
                        if (lastLoc != null) {
                            viewModel.updateFilter(
                                viewModel.filter.value.copy(
                                    bloodType = blood,
                                    maxDistanceKm = maxKm,
                                    userLat = lastLoc.latitude,
                                    userLng = lastLoc.longitude
                                )
                            )
                        } else {
                            Toast.makeText(requireContext(), "No se pudo obtener tu ubicación actual. Verifica que el GPS esté activado.", Toast.LENGTH_LONG).show()
                        }
                    }.addOnFailureListener {
                        Toast.makeText(requireContext(), "No se pudo obtener tu ubicación actual. Verifica que el GPS esté activado.", Toast.LENGTH_LONG).show()
                    }
                }
            }
            .addOnFailureListener {
                Toast.makeText(requireContext(), "Error al obtener ubicación. Verifica que el GPS esté activado.", Toast.LENGTH_LONG).show()
            }
    }
}
