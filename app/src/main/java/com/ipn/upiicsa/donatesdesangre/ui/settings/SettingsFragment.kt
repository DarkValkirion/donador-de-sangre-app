package com.ipn.upiicsa.donatesdesangre.ui.settings

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.ipn.upiicsa.donatesdesangre.R
import com.ipn.upiicsa.donatesdesangre.databinding.FragmentSettingsBinding
import com.ipn.upiicsa.donatesdesangre.util.DateUtils
import kotlinx.coroutines.launch

class SettingsFragment : Fragment(R.layout.fragment_settings) {
    private val viewModel: SettingsViewModel by viewModels()

    private val requestPermissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        Toast.makeText(requireContext(), "Estado de permisos actualizado.", Toast.LENGTH_SHORT).show()
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentSettingsBinding.bind(view)

        val bloodTypes = DateUtils.getBloodTypes()
        binding.spinnerBloodType.adapter = ArrayAdapter(
            requireContext(), android.R.layout.simple_spinner_dropdown_item, bloodTypes
        )

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.userProfile.collect { user ->
                if (user != null) {
                    binding.tvEmailReadonly.text = "Correo: ${user.correo}"
                    binding.etFullName.setText(user.nombreCompleto)
                    binding.etPhone.setText(user.telefono)
                    val idx = bloodTypes.indexOf(user.tipoSangre)
                    if (idx >= 0) binding.spinnerBloodType.setSelection(idx)
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.isDarkMode.collect { dark ->
                if (binding.switchDarkMode.isChecked != dark) {
                    binding.switchDarkMode.isChecked = dark
                }
            }
        }

        binding.switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
            viewModel.toggleDarkMode(isChecked)
        }

        binding.btnSaveAccount.setOnClickListener {
            viewModel.updateProfile(
                nombre = binding.etFullName.text.toString(),
                telefono = binding.etPhone.text.toString(),
                tipoSangre = binding.spinnerBloodType.selectedItem.toString()
            )
        }

        binding.btnChangePassword.setOnClickListener {
            viewModel.changePassword(binding.etNewPassword.text.toString())
        }

        binding.btnRequestPermissions.setOnClickListener {
            val perms = mutableListOf(Manifest.permission.ACCESS_FINE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                perms.add(Manifest.permission.POST_NOTIFICATIONS)
            }
            requestPermissionsLauncher.launch(perms.toTypedArray())
        }

        binding.btnLogout.setOnClickListener {
            viewModel.logout()
            findNavController().navigate(R.id.action_global_logout)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.statusMessage.collect { msg ->
                if (msg != null) {
                    Toast.makeText(requireContext(), msg, Toast.LENGTH_LONG).show()
                    viewModel.clearMessage()
                }
            }
        }
    }
}
