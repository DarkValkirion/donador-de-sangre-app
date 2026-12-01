package com.ipn.upiicsa.donatesdesangre.ui.donate

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.ipn.upiicsa.donatesdesangre.data.local.SolicitudEntity
import com.ipn.upiicsa.donatesdesangre.databinding.ItemRequestCardBinding

class DonateAdapter(
    private val onClick: (SolicitudEntity) -> Unit
) : ListAdapter<SolicitudEntity, DonateAdapter.ViewHolder>(DiffCallback) {

    class ViewHolder(val binding: ItemRequestCardBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemRequestCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = getItem(position)
        holder.binding.tvBloodBadge.text = item.tipoSangre
        holder.binding.tvPatientName.text = "Paciente: ${item.nombrePaciente}"
        holder.binding.tvHospital.text = "Hospital: ${item.hospital}"
        holder.binding.tvFolio.text = "Folio: ${item.folio}"
        holder.itemView.setOnClickListener { onClick(item) }
    }

    companion object DiffCallback : DiffUtil.ItemCallback<SolicitudEntity>() {
        override fun areItemsTheSame(oldItem: SolicitudEntity, newItem: SolicitudEntity) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: SolicitudEntity, newItem: SolicitudEntity) = oldItem == newItem
    }
}
