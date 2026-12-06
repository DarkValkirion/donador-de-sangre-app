package com.ipn.upiicsa.donatesdesangre

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.os.bundleOf
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupActionBarWithNavController
import com.ipn.upiicsa.donatesdesangre.databinding.ActivityMainBinding
import com.ipn.upiicsa.donatesdesangre.util.NetworkMonitor
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)

        val repo = (application as DonatesApp).repository
        val navHost = supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHost.navController

        val navGraph = navController.navInflater.inflate(R.navigation.nav_graph)
        if (repo.getCurrentUid() != null) {
            navGraph.setStartDestination(R.id.homeFragment)
        } else {
            navGraph.setStartDestination(R.id.loginFragment)
        }
        navController.setGraph(navGraph, intent?.extras)

        setupActionBarWithNavController(navController)
        lifecycleScope.launch {
            NetworkMonitor(this@MainActivity).networkStatus.collect { isOnline ->
                if (isOnline && repo.getCurrentUid() != null) {
                    repo.syncPendingChanges()
                    repo.refreshRemoteData()
                }
            }
        }

        handlePushIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handlePushIntent(intent)
    }

    private fun handlePushIntent(intent: Intent?) {
        val screen = intent?.getStringExtra("targetScreen") ?: return
        val id = intent.getStringExtra("targetId") ?: return
        val navHost = supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as? NavHostFragment
        val navController = navHost?.navController ?: return

        when (screen) {
            "DONOR_DETAIL" -> navController.navigate(
                R.id.donorDetailFragment,
                bundleOf("donationId" to id)
            )
            "DONATION_DETAIL" -> navController.navigate(
                R.id.donationDetailFragment,
                bundleOf("donationId" to id)
            )
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        val navHost = supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        return navHost.navController.navigateUp() || super.onSupportNavigateUp()
    }
}
