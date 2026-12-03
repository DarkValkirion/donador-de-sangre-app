package com.ipn.upiicsa.donatesdesangre.ui.history

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.ipn.upiicsa.donatesdesangre.R
import com.ipn.upiicsa.donatesdesangre.data.local.DonacionEntity
import com.ipn.upiicsa.donatesdesangre.databinding.FragmentDonorDetailBinding
import kotlinx.coroutines.launch

class DonorDetailFragment : Fragment(R.layout.fragment_donor_detail) {
    private val viewModel: HistoryViewModel by viewModels()
    private var currentDonation: DonacionEntity? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentDonorDetailBinding.bind(view)
        val donationId = arguments?.getString("donationId") ?: return

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.getDonationFlow(donationId).collect { don ->
                currentDonation = don
                if (don != null) {
                    binding.tvDonorName.text = "Donador: ${don.nombreDonador}"
                    binding.tvDonorPhone.text = "Teléfono: ${don.telefonoDonador}"
                    binding.tvDonorBlood.text = "Tipo de sangre: ${don.tipoSangreDonador}"
                    binding.tvDonationStatus.text = "Estado: ${don.estado}"

                    val isPending = don.estado == "EN_ESPERA"
                    binding.btnAcceptDonation.isVisible = isPending
                    binding.btnRejectDonation.isVisible = isPending
                }
            }
        }

        binding.btnAcceptDonation.setOnClickListener {
            currentDonation?.let { don ->
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Confirmar donación")
                    .setMessage("¿Estás seguro de que deseas aceptar esta donación?")
                    .setPositiveButton("Aceptar") { _, _ ->
                        viewModel.acceptDonation(don)
                        Toast.makeText(requireContext(), "Donación aceptada y solicitud completada.", Toast.LENGTH_SHORT).show()
                    }
                    .setNegativeButton("Cancelar", null)
                    .show()
            }
        }

        binding.btnRejectDonation.setOnClickListener {
            currentDonation?.let { don ->
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Confirmar rechazo")
                    .setMessage("¿Estás seguro de que deseas rechazar esta donación?")
                    .setPositiveButton("Rechazar") { _, _ ->
                        viewModel.rejectDonation(don)
                        Toast.makeText(requireContext(), "Donación rechazada.", Toast.LENGTH_SHORT).show()
                    }
                    .setNegativeButton("Cancelar", null)
                    .show()
            }
        }
    }
}
