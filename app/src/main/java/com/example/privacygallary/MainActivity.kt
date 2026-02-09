package com.example.privacygallary

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import com.example.privacygallary.util.ShakeDetector
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var shakeDetector: ShakeDetector
    private lateinit var navController: NavController
    private val viewModel: GalleryViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Apply Theme
        com.example.privacygallary.util.ThemeHelper.applyTheme(this)
        
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        
        // Setup Navigation
        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        navController = navHostFragment.navController

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.nav_host_fragment)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Initialize Shake Detector
        shakeDetector = ShakeDetector(this) {
            viewModel.lock()
        }
        
        // Observe Lock State for Navigation
        lifecycleScope.launch {
            viewModel.isUnlocked.collect { unlocked ->
                if (!unlocked) {
                    // Navigate to Calendar (Lock Screen) if not already there
                    val currentId = navController.currentDestination?.id
                    if (currentId != R.id.calendarFragment) {
                        navController.popBackStack(R.id.calendarFragment, true)
                        navController.navigate(R.id.calendarFragment)
                    }
                } else {
                     // Navigate to Gallery if unlocked and not there
                     val currentId = navController.currentDestination?.id
                     if (currentId != R.id.galleryFragment) {
                         navController.navigate(R.id.action_calendarHelper_to_galleryFragment)
                     }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        shakeDetector.start()
    }

    override fun onPause() {
        super.onPause()
        shakeDetector.stop()
    }
}