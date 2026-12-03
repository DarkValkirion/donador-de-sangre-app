package com.ipn.upiicsa.donatesdesangre.ui.auth

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.ipn.upiicsa.donatesdesangre.R
import com.ipn.upiicsa.donatesdesangre.databinding.FragmentRegisterBinding
import kotlinx.coroutines.launch

class RegisterFragment : Fragment(R.layout.fragment_register) {
    private val viewModel: AuthViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentRegisterBinding.bind(view)

        binding.etPassword.setOnFocusChangeListener { _, hasFocus ->
            binding.layoutPasswordRules.isVisible = hasFocus
        }

        binding.etPassword.doAfterTextChanged { text ->
            viewModel.onPasswordChanged(text?.toString() ?: "")
        }

        binding.tvViewPrivacyPolicy.setOnClickListener {
            findNavController().navigate(R.id.action_register_to_privacyPolicy)
        }

        binding.btnRegister.setOnClickListener {
            if (!binding.cbPrivacyPolicy.isChecked) {
                Toast.makeText(requireContext(), "Debes aceptar el Aviso de Privacidad para registrarte.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val cleanEmail = binding.etEmail.text.toString().trim().lowercase()
            binding.etEmail.setText(cleanEmail)
            viewModel.register(cleanEmail, binding.etPassword.text.toString())
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.passwordCheck.collect { res ->
                updateRuleColor(binding.tvRuleLength, res.hasMinLength)
                updateRuleColor(binding.tvRuleLower, res.hasLowercase)
                updateRuleColor(binding.tvRuleUpper, res.hasUppercase)
                updateRuleColor(binding.tvRuleNumber, res.hasNumber)
                updateRuleColor(binding.tvRuleSpecial, res.hasSpecialChar)
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.state.collect { state ->
                binding.progressBar.isVisible = state is AuthState.Loading
                when (state) {
                    is AuthState.Authenticated -> {
                        findNavController().navigate(R.id.action_register_to_completeProfile)
                    }
                    is AuthState.Error -> {
                        Toast.makeText(requireContext(), state.text, Toast.LENGTH_LONG).show()
                        viewModel.resetState()
                    }
                    else -> Unit
                }
            }
        }
    }

    private fun updateRuleColor(tv: TextView, passed: Boolean) {
        tv.setTextColor(if (passed) Color.parseColor("#2E7D32") else Color.parseColor("#C62828"))
    }
}
