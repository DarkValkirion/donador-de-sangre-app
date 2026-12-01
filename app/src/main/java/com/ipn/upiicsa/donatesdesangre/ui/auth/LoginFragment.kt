package com.ipn.upiicsa.donatesdesangre.ui.auth

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.ipn.upiicsa.donatesdesangre.R
import com.ipn.upiicsa.donatesdesangre.databinding.FragmentLoginBinding
import kotlinx.coroutines.launch

class LoginFragment : Fragment(R.layout.fragment_login) {
    private val viewModel: AuthViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentLoginBinding.bind(view)

        viewModel.checkSession()

        binding.btnLogin.setOnClickListener {
            viewModel.login(binding.etEmail.text.toString(), binding.etPassword.text.toString())
        }

        binding.btnGoRegister.setOnClickListener {
            findNavController().navigate(R.id.action_login_to_register)
        }

        binding.tvRecoverPassword.setOnClickListener {
            viewModel.recoverPassword(binding.etEmail.text.toString())
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.state.collect { state ->
                binding.progressBar.isVisible = state is AuthState.Loading
                when (state) {
                    is AuthState.Authenticated -> {
                        if (!state.hasProfile) {
                            findNavController().navigate(R.id.action_login_to_completeProfile)
                        } else {
                            findNavController().navigate(R.id.action_login_to_home)
                        }
                    }
                    is AuthState.Message -> {
                        Toast.makeText(requireContext(), state.text, Toast.LENGTH_LONG).show()
                        viewModel.resetState()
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
}
