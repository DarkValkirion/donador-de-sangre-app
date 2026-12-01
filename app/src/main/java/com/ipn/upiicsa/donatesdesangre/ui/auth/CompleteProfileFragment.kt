package com.ipn.upiicsa.donatesdesangre.ui.auth

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.ipn.upiicsa.donatesdesangre.R
import com.ipn.upiicsa.donatesdesangre.databinding.FragmentCompleteProfileBinding
import com.ipn.upiicsa.donatesdesangre.util.DateUtils
import kotlinx.coroutines.launch

class CompleteProfileFragment : Fragment(R.layout.fragment_complete_profile) {
    private val viewModel: AuthViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentCompleteProfileBinding.bind(view)

        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, DateUtils.getBloodTypes())
        binding.spinnerBloodType.adapter = adapter

        binding.btnSaveProfile.setOnClickListener {
            viewModel.saveProfile(
                nombre = binding.etFullName.text.toString(),
                telefono = binding.etPhone.text.toString(),
                tipoSangre = binding.spinnerBloodType.selectedItem.toString()
            )
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.state.collect { state ->
                binding.progressBar.isVisible = state is AuthState.Loading
                if (state is AuthState.Authenticated && state.hasProfile) {
                    findNavController().navigate(R.id.action_completeProfile_to_home)
                } else if (state is AuthState.Error) {
                    Toast.makeText(requireContext(), state.text, Toast.LENGTH_LONG).show()
                    viewModel.resetState()
                }
            }
        }
    }
}
