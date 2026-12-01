package com.ipn.upiicsa.donatesdesangre.ui.home

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.ipn.upiicsa.donatesdesangre.R
import com.ipn.upiicsa.donatesdesangre.databinding.FragmentPermissionWarningBinding

class PermissionWarningFragment : Fragment(R.layout.fragment_permission_warning) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentPermissionWarningBinding.bind(view)

        binding.btnAcceptContinue.setOnClickListener {
            findNavController().navigateUp()
        }
    }
}
