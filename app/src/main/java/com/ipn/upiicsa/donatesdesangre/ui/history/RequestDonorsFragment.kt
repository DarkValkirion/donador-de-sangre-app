package com.ipn.upiicsa.donatesdesangre.ui.history

import android.os.Bundle
import android.view.View
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.ipn.upiicsa.donatesdesangre.R
import com.ipn.upiicsa.donatesdesangre.databinding.FragmentRequestDonorsBinding
import com.ipn.upiicsa.donatesdesangre.util.DateUtils
import kotlinx.coroutines.launch

class RequestDonorsFragment : Fragment(R.layout.fragment_request_donors) {
    private val viewModel: HistoryViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentRequestDonorsBinding.bind(view)
        val solicitudId = arguments?.getString("solicitudId") ?: return

        binding.rvDonors.layoutManager = LinearLayoutManager(requireContext())

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.getDonorsForRequest(solicitudId).collect { donors ->
                binding.rvDonors.adapter = SimpleHistoryAdapter(
                    items = donors.map {
                        Triple(
                            it.id,
                            "${it.nombreDonador} (${it.tipoSangreDonador})",
                            "Postulado: ${DateUtils.formatSteppedTime(it.fechaCreacion)} • Estado: ${it.estado}"
                        )
                    },
                    onClick = { donationId ->
                        findNavController().navigate(
                            R.id.action_requestDonors_to_donorDetail,
                            bundleOf("donationId" to donationId)
                        )
                    }
                )
            }
        }
    }
}
