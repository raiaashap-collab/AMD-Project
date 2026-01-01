package com.example.fitlife

import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.navigateUp
import androidx.navigation.ui.setupActionBarWithNavController
import androidx.navigation.ui.setupWithNavController
import com.example.fitlife.databinding.ActivityMainBinding
import com.example.fitlife.utils.SessionManager

class MainActivity : AppCompatActivity() {

    private lateinit var appBarConfig: AppBarConfiguration
    private lateinit var viewBinding: ActivityMainBinding
    private lateinit var navigationController: NavController
    private lateinit var authManager: SessionManager

    // Top-level destinations (no back button shown)
    private val rootDestinations = setOf(
        R.id.HomeFragment,
        R.id.RoutinesFragment,
        R.id.ChecklistFragment,
        R.id.MapFragment,
        R.id.ProfileFragment,
        R.id.LoginFragment,
        R.id.RegisterFragment
    )

    // Destinations where bottom nav should be hidden
    private val bottomNavHiddenDestinations = setOf(
        R.id.LoginFragment,
        R.id.RegisterFragment,
        R.id.AddRoutineFragment
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        viewBinding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(viewBinding.root)

        authManager = SessionManager(this)

        setSupportActionBar(viewBinding.toolbar)

        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment_content_main) as NavHostFragment
        navigationController = navHostFragment.navController

        appBarConfig = AppBarConfiguration(rootDestinations)
        setupActionBarWithNavController(navigationController, appBarConfig)
        viewBinding.bottomNavView.setupWithNavController(navigationController)

        // Check if user is logged in and navigate accordingly
        verifyAuthenticationStatus()

        // Listen for navigation changes to show/hide bottom nav and FAB
        navigationController.addOnDestinationChangedListener { _, destination, _ ->
            // Hide bottom nav for auth screens
            if (destination.id in bottomNavHiddenDestinations) {
                viewBinding.bottomNavView.visibility = View.GONE
                viewBinding.fab.visibility = View.GONE
                supportActionBar?.hide()
            } else {
                viewBinding.bottomNavView.visibility = View.VISIBLE
                supportActionBar?.show()

                // Show FAB only on Home and Routines screens
                if (destination.id == R.id.HomeFragment || destination.id == R.id.RoutinesFragment) {
                    viewBinding.fab.visibility = View.VISIBLE
                } else {
                    viewBinding.fab.visibility = View.GONE
                }
            }
        }

        // FAB click - add new routine
        viewBinding.fab.setOnClickListener {
            when (navigationController.currentDestination?.id) {
                R.id.HomeFragment -> navigationController.navigate(R.id.action_home_to_addRoutine)
                R.id.RoutinesFragment -> navigationController.navigate(R.id.action_routines_to_addRoutine)
            }
        }
    }

    private fun verifyAuthenticationStatus() {
        if (authManager.isLoggedIn()) {
            // User is logged in, navigate to home
            if (navigationController.currentDestination?.id == R.id.LoginFragment) {
                navigationController.navigate(R.id.action_LoginFragment_to_HomeFragment)
            }
        }
        // If not logged in, start destination (LoginFragment) will be shown
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_settings -> true
            else -> super.onOptionsItemSelected(item)
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        return navigationController.navigateUp(appBarConfig) || super.onSupportNavigateUp()
    }
}
