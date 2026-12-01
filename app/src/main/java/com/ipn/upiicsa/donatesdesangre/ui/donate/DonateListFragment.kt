package com.ipn.upiicsa.donatesdesangre.ui.donate

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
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
import com.ipn.upiicsa.donatesdesangre.R
import com.ipn.upiicsa.donatesdesangre.databinding.FragmentDonateListBinding
import com.ipn.upiicsa.donatesdesangre.util.DateUtils
import kotlinx.coroutines.launch

class DonateListFragment : Fragment(R.layout.fragment_donate_list) {
    private val viewModel: DonateViewModel by viewModels()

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
                applyLocationFilter(selectedBlood, maxKm)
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
    }

    @SuppressLint("MissingPermission")
    private fun applyLocationFilter(blood: String, maxKm: Float) {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED
        ) {
            Toast.makeText(requireContext(), "Activa el permiso de ubicación en Configuración para filtrar por distancia.", Toast.LENGTH_LONG).show()
            return
        }
        LocationServices.getFusedLocationProviderClient(requireActivity()).lastLocation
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
                    Toast.makeText(requireContext(), "No se pudo obtener tu ubicación actual.", Toast.LENGTH_SHORT).show()
                }
            }
    }
}
