package com.ipn.upiicsa.donatesdesangre.ui.history

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.ipn.upiicsa.donatesdesangre.R
import com.ipn.upiicsa.donatesdesangre.databinding.FragmentDonationDetailBinding
import kotlinx.coroutines.launch

class DonationDetailFragment : Fragment(R.layout.fragment_donation_detail) {
    private val viewModel: HistoryViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentDonationDetailBinding.bind(view)
        val donationId = arguments?.getString("donationId") ?: return

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.getDonationWithRequestFlow(donationId).collect { item ->
                val don = item?.donacion ?: return@collect
                val sol = item.solicitud

                binding.tvStatusBadge.text = "Estado de tu donación: ${don.estado}"

                if (sol != null) {
                    val privateFields = if (don.estado == "ACEPTADA") {
                        """
                        Teléfono de contacto: ${sol.telefono}
                        Información extra: ${sol.informacionExtra.ifEmpty { "Sin notas adicionales" }}
                        """.trimIndent()
                    } else {
                        "Teléfono e información adicional ocultos hasta que tu donación sea aceptada."
                    }

                    binding.tvRequestDetails.text = """
                        Solicitante: ${sol.nombreSolicitante}
                        Paciente: ${sol.nombrePaciente}
                        Tipo de sangre: ${sol.tipoSangre}
                        Hospital: ${sol.hospital}
                        $privateFields
                    """.trimIndent()
                }
            }
        }
    }
}
