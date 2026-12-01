package com.ipn.upiicsa.donatesdesangre.ui.donate

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.ipn.upiicsa.donatesdesangre.R
import com.ipn.upiicsa.donatesdesangre.data.local.SolicitudEntity
import com.ipn.upiicsa.donatesdesangre.databinding.FragmentDonateDetailBinding
import com.ipn.upiicsa.donatesdesangre.util.DateUtils
import kotlinx.coroutines.launch

class DonateDetailFragment : Fragment(R.layout.fragment_donate_detail) {
    private val viewModel: DonateViewModel by viewModels()
    private var currentSolicitud: SolicitudEntity? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentDonateDetailBinding.bind(view)
        val solicitudId = arguments?.getString("solicitudId") ?: return

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.getRequestFlow(solicitudId).collect { sol ->
                currentSolicitud = sol
                if (sol != null) {
                    binding.tvDetailInfo.text = """
                        Folio: ${sol.folio}
                        Solicitante: ${sol.nombreSolicitante}
                        Paciente: ${sol.nombrePaciente}
                        Tipo de sangre requerido: ${sol.tipoSangre}
                        Hospital: ${sol.hospital}
                        Fecha de registro: ${DateUtils.formatFullDateTime(sol.fechaCreacion)}
                    """.trimIndent()
                }
            }
        }

        binding.btnDonateConfirm.setOnClickListener {
            val sol = currentSolicitud ?: return@setOnClickListener
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Confirmar donación")
                .setMessage("¿Deseas postularte como donador para ${sol.nombrePaciente}? Tus datos de contacto serán enviados al solicitante.")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Confirmar") { _, _ ->
                    viewModel.donateToRequest(sol)
                }
                .show()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.donationActionState.collect { res ->
                res?.fold(
                    onSuccess = {
                        Toast.makeText(
                            requireContext(),
                            "¡Éxito! Tus datos fueron enviados al solicitante. Espera a que te contacten.",
                            Toast.LENGTH_LONG
                        ).show()
                        viewModel.clearActionState()
                        findNavController().navigateUp()
                    },
                    onFailure = {
                        Toast.makeText(requireContext(), it.localizedMessage, Toast.LENGTH_LONG).show()
                        viewModel.clearActionState()
                    }
                )
            }
        }
    }
}
