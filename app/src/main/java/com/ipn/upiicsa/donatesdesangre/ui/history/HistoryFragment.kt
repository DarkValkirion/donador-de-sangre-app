package com.ipn.upiicsa.donatesdesangre.ui.history

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.tabs.TabLayout
import com.ipn.upiicsa.donatesdesangre.R
import com.ipn.upiicsa.donatesdesangre.databinding.FragmentHistoryBinding
import com.ipn.upiicsa.donatesdesangre.databinding.ItemSimpleHistoryBinding
import com.ipn.upiicsa.donatesdesangre.util.DateUtils
import kotlinx.coroutines.launch

class HistoryFragment : Fragment(R.layout.fragment_history) {
    private val viewModel: HistoryViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentHistoryBinding.bind(view)
        binding.rvHistory.layoutManager = LinearLayoutManager(requireContext())

        fun showMyRequests() {
            viewLifecycleOwner.lifecycleScope.launch {
                viewModel.myRequests.collect { list ->
                    binding.rvHistory.adapter = SimpleHistoryAdapter(
                        items = list.map { Triple(it.id, "${it.nombrePaciente} (${it.tipoSangre})", "Folio: ${it.folio} • ${it.estado}") },
                        onClick = { id ->
                            findNavController().navigate(R.id.action_history_to_requestDonors, bundleOf("solicitudId" to id))
                        }
                    )
                }
            }
        }

        fun showMyDonations() {
            viewLifecycleOwner.lifecycleScope.launch {
                viewModel.myDonations.collect { list ->
                    binding.rvHistory.adapter = SimpleHistoryAdapter(
                        items = list.map {
                            Triple(
                                it.id,
                                "Donación (${it.estado})",
                                "Registrada: ${DateUtils.formatSteppedTime(it.fechaCreacion)}"
                            )
                        },
                        onClick = { id ->
                            findNavController().navigate(R.id.action_history_to_donationDetail, bundleOf("donationId" to id))
                        }
                    )
                }
            }
        }

        showMyRequests()

        binding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                if (tab?.position == 0) showMyRequests() else showMyDonations()
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })
    }
}

class SimpleHistoryAdapter(
    private val items: List<Triple<String, String, String>>,
    private val onClick: (String) -> Unit
) : RecyclerView.Adapter<SimpleHistoryAdapter.VH>() {
    class VH(val b: ItemSimpleHistoryBinding) : RecyclerView.ViewHolder(b.root)
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemSimpleHistoryBinding.inflate(LayoutInflater.from(parent.context), parent, false))
    override fun getItemCount() = items.size
    override fun onBindViewHolder(holder: VH, position: Int) {
        val (id, title, sub) = items[position]
        holder.b.tvTitle.text = title
        holder.b.tvSubtitle.text = sub
        holder.itemView.setOnClickListener { onClick(id) }
    }
}
