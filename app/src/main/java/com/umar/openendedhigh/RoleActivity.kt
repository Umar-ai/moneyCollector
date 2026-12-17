package com.umar.openendedhigh

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.umar.openendedhigh.databinding.ActivityRoleBinding

/**
 * Allows the user to pick their role ("Sender" or "Family Member") and enter their name.
 * Both roles share the same records stored on this phone.
 */
class RoleActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRoleBinding
    private lateinit var prefsManager: PrefsManager
    private var selectedRole: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.enableEdgeToEdge(window)

        binding = ActivityRoleBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.roleRoot) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        prefsManager = PrefsManager(this)
        prefillExistingProfile()
        setupListeners()
    }

    private fun prefillExistingProfile() {
        val savedName = prefsManager.getUserName()
        val savedRole = prefsManager.getUserRole()

        if (savedName.isNotBlank()) {
            binding.etName.setText(savedName)
        }
        if (savedRole == PrefsManager.ROLE_SENDER || savedRole == PrefsManager.ROLE_FAMILY) {
            selectRole(savedRole)
        }
    }

    private fun setupListeners() {
        binding.cardSender.setOnClickListener {
            selectRole(PrefsManager.ROLE_SENDER)
        }

        binding.cardFamily.setOnClickListener {
            selectRole(PrefsManager.ROLE_FAMILY)
        }

        binding.btnContinue.setOnClickListener {
            validateAndContinue()
        }
    }

    private fun selectRole(role: String) {
        selectedRole = role
        val greenColor = ContextCompat.getColor(this, R.color.green_primary)
        val dividerColor = ContextCompat.getColor(this, R.color.divider_color)

        val isSender = role == PrefsManager.ROLE_SENDER
        binding.cardSender.isChecked = isSender
        binding.cardFamily.isChecked = !isSender

        binding.cardSender.strokeColor = if (isSender) greenColor else dividerColor
        binding.cardFamily.strokeColor = if (!isSender) greenColor else dividerColor
    }

    private fun validateAndContinue() {
        val name = binding.etName.text?.toString()?.trim().orEmpty()

        if (selectedRole.isBlank()) {
            Toast.makeText(this, R.string.error_select_role, Toast.LENGTH_SHORT).show()
            return
        }

        if (name.isBlank()) {
            binding.tilName.error = getString(R.string.error_enter_name)
            binding.etName.requestFocus()
            return
        } else {
            binding.tilName.error = null
        }

        prefsManager.saveUserProfile(name, selectedRole)

        // Open DashboardActivity using explicit Intent and clear RoleActivity from back stack
        val intent = Intent(this, DashboardActivity::class.java).apply {
            putExtra(EXTRA_USER_NAME, name)
            putExtra(EXTRA_USER_ROLE, selectedRole)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }

    companion object {
        const val EXTRA_USER_NAME = "extra_user_name"
        const val EXTRA_USER_ROLE = "extra_user_role"
    }
}
