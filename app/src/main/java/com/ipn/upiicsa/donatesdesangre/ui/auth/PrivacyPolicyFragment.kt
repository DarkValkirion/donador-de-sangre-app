package com.ipn.upiicsa.donatesdesangre.ui.auth

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import com.ipn.upiicsa.donatesdesangre.R
import com.ipn.upiicsa.donatesdesangre.databinding.FragmentPrivacyPolicyBinding

class PrivacyPolicyFragment : Fragment(R.layout.fragment_privacy_policy) {
    private var _binding: FragmentPrivacyPolicyBinding? = null
    private val binding get() = _binding!!

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentPrivacyPolicyBinding.bind(view)

        binding.tvIntegralPolicyLink.setOnClickListener {
            val url = "https://docs.google.com/document/d/e/2PACX-1vT0sE7L7NOyfxl70q1asSrnrS9TkGPNNZ09r-X9Ip6hGlzU2E6dwrnCTreVEae5bjRX_EJPCNPkEr0w/pub"
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            startActivity(intent)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
