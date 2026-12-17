package com.umar.openendedhigh

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.view.animation.OvershootInterpolator
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.umar.openendedhigh.databinding.ActivitySplashBinding

/**
 * Entry point of GharKharch.
 * Uses the Android SplashScreen API and plays a short logo/title animation
 * before opening RoleActivity or DashboardActivity.
 */
@SuppressLint("CustomSplashScreen")
class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        // Install system splash screen before super.onCreate()
        installSplashScreen()
        super.onCreate(savedInstanceState)

        WindowCompat.enableEdgeToEdge(window)
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.splashRoot) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        playIntroAnimation()
    }

    private fun playIntroAnimation() {
        // Start slightly smaller and transparent, then animate smoothly
        binding.ivLogo.alpha = 0f
        binding.ivLogo.scaleX = 0.7f
        binding.ivLogo.scaleY = 0.7f
        binding.tvAppTitle.alpha = 0f
        binding.tvTagline.alpha = 0f

        binding.ivLogo.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(600L)
            .setInterpolator(OvershootInterpolator())
            .start()

        binding.tvAppTitle.animate()
            .alpha(1f)
            .setStartDelay(200L)
            .setDuration(450L)
            .start()

        binding.tvTagline.animate()
            .alpha(1f)
            .setStartDelay(350L)
            .setDuration(450L)
            .withEndAction {
                // Brief pause so the user sees the completed animation, then navigate
                binding.splashRoot.postDelayed({ navigateNext() }, 350L)
            }
            .start()
    }

    private fun navigateNext() {
        if (isFinishing || isDestroyed) return

        val prefs = PrefsManager(this)
        val nextIntent = if (prefs.hasUserProfile()) {
            Intent(this, DashboardActivity::class.java)
        } else {
            Intent(this, RoleActivity::class.java)
        }
        startActivity(nextIntent)
        finish()
    }
}
