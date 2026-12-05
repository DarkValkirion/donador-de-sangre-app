package com.ipn.upiicsa.donatesdesangre.ui.request

import android.Manifest
import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.ipn.upiicsa.donatesdesangre.R
import com.ipn.upiicsa.donatesdesangre.databinding.FragmentCreateRequestBinding
import com.ipn.upiicsa.donatesdesangre.util.DateUtils
import kotlinx.coroutines.launch

class CreateRequestFragment : Fragment(R.layout.fragment_create_request) {
    private val viewModel: RequestViewModel by viewModels()
    private var _binding: FragmentCreateRequestBinding? = null
    private val binding get() = _binding!!

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] ?: false

        if (fineGranted || coarseGranted) {
            captureCurrentGps()
        } else {
            binding.cbAttachLocation.isChecked = false
            Toast.makeText(requireContext(), "Permiso de ubicación denegado. Puedes escribir el hospital manualmente.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    private fun requestLocationPermissions() {
        locationPermissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentCreateRequestBinding.bind(view)

        binding.spinnerBloodType.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            DateUtils.getBloodTypes()
        )

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.userProfile.collect { user ->
                if (user != null) {
                    binding.etRequesterName.setText(user.nombreCompleto)
                    binding.etPhone.setText(user.telefono)
                }
            }
        }

        if (viewModel.attachedLat != null && viewModel.attachedLng != null) {
            binding.cbAttachLocation.isChecked = true
            binding.tvGpsCoords.text = "Ubicación adjunta: ${viewModel.attachedLat}, ${viewModel.attachedLng}"
            binding.tvGpsCoords.isVisible = true
        }

        binding.cbAttachLocation.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                if (hasLocationPermission()) {
                    captureCurrentGps()
                } else {
                    requestLocationPermissions()
                }
            } else {
                viewModel.attachedLat = null
                viewModel.attachedLng = null
                binding.tvGpsCoords.isVisible = false
            }
        }

        binding.btnSubmitRequest.setOnClickListener {
            viewModel.submitRequest(
                paciente = binding.etPatientName.text.toString(),
                tipoSangre = binding.spinnerBloodType.selectedItem.toString(),
                hospital = binding.etHospital.text.toString(),
                infoExtra = binding.etExtraInfo.text.toString()
            )
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.state.collect { state ->
                binding.progressBar.isVisible = state is CreateRequestState.Loading
                when (state) {
                    is CreateRequestState.Success -> {
                        val sol = state.solicitud
                        binding.formContainer.isVisible = false
                        binding.successContainer.isVisible = true
                        binding.tvSuccessFolio.text = "Folio: ${sol.folio}"
                        binding.tvSuccessDetails.text = """
                            Solicitante: ${sol.nombreSolicitante}
                            Paciente: ${sol.nombrePaciente}
                            Tipo de sangre: ${sol.tipoSangre}
                            Hospital: ${sol.hospital}
                            Teléfono: ${sol.telefono}
                            Fecha y hora: ${DateUtils.formatFullDateTime(sol.fechaCreacion)}
                        """.trimIndent()

                        binding.btnCopyFolio.setOnClickListener {
                            val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Folio", sol.folio))
                            Toast.makeText(requireContext(), "Folio copiado al portapapeles", Toast.LENGTH_SHORT).show()
                        }
                    }
                    is CreateRequestState.Error -> {
                        Toast.makeText(requireContext(), state.message, Toast.LENGTH_LONG).show()
                    }
                    else -> Unit
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun captureCurrentGps() {
        binding.tvGpsCoords.text = "Obteniendo ubicación GPS..."
        binding.tvGpsCoords.isVisible = true

        val fusedClient = LocationServices.getFusedLocationProviderClient(requireActivity())
        val priority = if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            Priority.PRIORITY_HIGH_ACCURACY
        } else {
            Priority.PRIORITY_BALANCED_POWER_ACCURACY
        }

        val cancellationTokenSource = CancellationTokenSource()
        fusedClient.getCurrentLocation(priority, cancellationTokenSource.token)
            .addOnSuccessListener { location ->
                if (location != null) {
                    viewModel.attachedLat = location.latitude
                    viewModel.attachedLng = location.longitude
                    binding.tvGpsCoords.text = "Ubicación adjunta: ${location.latitude}, ${location.longitude}"
                    binding.tvGpsCoords.isVisible = true
                } else {
                    // Fallback a lastLocation si getCurrentLocation retorna null
                    fusedClient.lastLocation.addOnSuccessListener { lastLoc ->
                        if (lastLoc != null) {
                            viewModel.attachedLat = lastLoc.latitude
                            viewModel.attachedLng = lastLoc.longitude
                            binding.tvGpsCoords.text = "Ubicación adjunta: ${lastLoc.latitude}, ${lastLoc.longitude}"
                            binding.tvGpsCoords.isVisible = true
                        } else {
                            Toast.makeText(requireContext(), "No se pudo obtener la ubicación actual. Verifica que el GPS esté activado.", Toast.LENGTH_LONG).show()
                            binding.cbAttachLocation.isChecked = false
                            binding.tvGpsCoords.isVisible = false
                        }
                    }.addOnFailureListener {
                        Toast.makeText(requireContext(), "No se pudo obtener la ubicación actual. Verifica que el GPS esté activado.", Toast.LENGTH_LONG).show()
                        binding.cbAttachLocation.isChecked = false
                        binding.tvGpsCoords.isVisible = false
                    }
                }
            }
            .addOnFailureListener {
                Toast.makeText(requireContext(), "Error al obtener ubicación. Verifica que el GPS esté activado.", Toast.LENGTH_LONG).show()
                binding.cbAttachLocation.isChecked = false
                binding.tvGpsCoords.isVisible = false
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

