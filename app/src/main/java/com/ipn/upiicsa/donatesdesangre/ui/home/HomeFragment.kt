package com.ipn.upiicsa.donatesdesangre.ui.home

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.ipn.upiicsa.donatesdesangre.DonatesApp
import com.ipn.upiicsa.donatesdesangre.R
import com.ipn.upiicsa.donatesdesangre.databinding.FragmentHomeBinding
import com.ipn.upiicsa.donatesdesangre.ui.auth.AuthViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class HomeFragment : Fragment(R.layout.fragment_home) {
    private val authViewModel: AuthViewModel by viewModels()

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        authViewModel.markPermissionsPrompted()
        val anyDenied = results.values.any { !it }
        if (anyDenied) {
            findNavController().navigate(R.id.action_home_to_permissionWarning)
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentHomeBinding.bind(view)

        checkFirstTimePermissions()

        binding.cardRequestDonors.setOnClickListener {
            findNavController().navigate(R.id.action_home_to_createRequest)
        }
        binding.cardDonate.setOnClickListener {
            findNavController().navigate(R.id.action_home_to_donateList)
        }
        binding.cardHistory.setOnClickListener {
            findNavController().navigate(R.id.action_home_to_history)
        }
        binding.cardSettings.setOnClickListener {
            findNavController().navigate(R.id.action_home_to_settings)
        }
    }

    private fun checkFirstTimePermissions() {
        val prefs = (requireActivity().application as DonatesApp).repository.prefs
        viewLifecycleOwner.lifecycleScope.launch {
            val alreadyPrompted = prefs.permissionsPromptedFlow.first()
            if (!alreadyPrompted) {
                val perms = mutableListOf(Manifest.permission.ACCESS_FINE_LOCATION)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    perms.add(Manifest.permission.POST_NOTIFICATIONS)
                }
                val missing = perms.filter {
                    ContextCompat.checkSelfPermission(requireContext(), it) != PackageManager.PERMISSION_GRANTED
                }
                if (missing.isNotEmpty()) {
                    permissionLauncher.launch(missing.toTypedArray())
                } else {
                    authViewModel.markPermissionsPrompted()
                }
            }
        }
    }
}
