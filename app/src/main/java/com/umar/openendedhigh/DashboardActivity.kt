package com.umar.openendedhigh

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.umar.openendedhigh.databinding.ActivityDashboardBinding
import com.umar.openendedhigh.databinding.DialogEditRateBinding
import java.math.BigDecimal

/**
 * Main hub of GharKharch.
 * Displays user greeting, editable SAR-to-PKR reference rate, BigDecimal totals,
 * sets up notifications & WorkManager monthly reminders, and navigates via Intents.
 */
class DashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDashboardBinding
    private lateinit var prefsManager: PrefsManager

    private val requestNotificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (!isGranted) {
            Snackbar.make(
                binding.root,
                R.string.notification_permission_denied,
                Snackbar.LENGTH_LONG
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.enableEdgeToEdge(window)

        binding = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.dashboardRoot) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        prefsManager = PrefsManager(this)

        NotificationHelper.createNotificationChannel(this)
        NotificationHelper.scheduleMonthlyReminder(this)
        askNotificationPermissionIfNeeded()

        setupClickListeners()
    }

    override fun onResume() {
        super.onResume()
        refreshDashboard()
    }

    private fun askNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationHelper.hasNotificationPermission(this)
        ) {
            requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun refreshDashboard() {
        val name = intent.getStringExtra(RoleActivity.EXTRA_USER_NAME)
            ?.takeIf { it.isNotBlank() }
            ?: prefsManager.getUserName().ifBlank { "Guest" }

        val role = intent.getStringExtra(RoleActivity.EXTRA_USER_ROLE)
            ?.takeIf { it.isNotBlank() }
            ?: prefsManager.getUserRole().ifBlank { PrefsManager.ROLE_SENDER }

        binding.tvUserGreeting.text = "$name • $role"

        val refRate = prefsManager.getReferenceRate()
        binding.tvExchangeRate.text = "1 SAR = ${MoneyUtils.formatRate(refRate)} PKR"

        val totalSent = prefsManager.getTotalSentPkr()
        val totalSpent = prefsManager.getTotalSpentPkr()
        val remaining = prefsManager.getRemainingBalancePkr()
        val spentPercent = prefsManager.getSpentPercentage()

        binding.tvTotalSent.text = MoneyUtils.formatPkr(totalSent)
        binding.tvTotalSpent.text = MoneyUtils.formatPkr(totalSpent)
        binding.tvRemainingBalance.text = MoneyUtils.formatPkr(remaining)

        val balanceColor = if (remaining < BigDecimal.ZERO) {
            ContextCompat.getColor(this, R.color.error_red)
        } else {
            ContextCompat.getColor(this, R.color.green_primary)
        }
        binding.tvRemainingBalance.setTextColor(balanceColor)

        binding.progressBudget.progress = spentPercent.coerceIn(0, 100)
        val indicatorColor = when {
            spentPercent >= 100 -> ContextCompat.getColor(this, R.color.error_red)
            spentPercent >= 80 -> ContextCompat.getColor(this, R.color.gold_secondary)
            else -> ContextCompat.getColor(this, R.color.green_primary)
        }
        binding.progressBudget.setIndicatorColor(indicatorColor)
        binding.tvBudgetPercent.text = "$spentPercent% of received money spent"
    }

    private fun setupClickListeners() {
        binding.cardExchangeRate.setOnClickListener {
            showEditRateDialog()
        }

        binding.btnSwitchRole.setOnClickListener {
            startActivity(Intent(this, RoleActivity::class.java))
        }

        binding.btnAddTransfer.setOnClickListener {
            startActivity(Intent(this, AddTransferActivity::class.java))
        }

        binding.btnAddExpense.setOnClickListener {
            startActivity(Intent(this, AddExpenseActivity::class.java))
        }

        binding.btnHistory.setOnClickListener {
            startActivity(Intent(this, HistoryActivity::class.java))
        }

        binding.btnCompare.setOnClickListener {
            startActivity(Intent(this, CompareActivity::class.java))
        }

        binding.btnReports.setOnClickListener {
            startActivity(Intent(this, ReportsActivity::class.java))
        }

        binding.btnTestReminder.setOnClickListener {
            if (!NotificationHelper.hasNotificationPermission(this)) {
                askNotificationPermissionIfNeeded()
            } else {
                NotificationHelper.triggerTestMonthlyReminderNow(this)
                Snackbar.make(binding.root, R.string.monthly_reminder_triggered, Snackbar.LENGTH_SHORT)
                    .show()
            }
        }
    }

    private fun showEditRateDialog() {
        val dialogBinding = DialogEditRateBinding.inflate(layoutInflater)
        dialogBinding.etDialogRate.setText(prefsManager.getReferenceRate().toPlainString())

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.edit_rate_title)
            .setView(dialogBinding.root)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.save, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val parsed = MoneyUtils.parseDecimal(dialogBinding.etDialogRate.text?.toString())
                if (parsed == null || parsed <= BigDecimal.ZERO) {
                    dialogBinding.tilDialogRate.error = getString(R.string.error_positive_amount)
                } else {
                    prefsManager.saveReferenceRate(parsed)
                    refreshDashboard()
                    Snackbar.make(
                        binding.root,
                        "Reference rate updated to 1 SAR = ${MoneyUtils.formatRate(parsed)} PKR",
                        Snackbar.LENGTH_SHORT
                    ).show()
                    dialog.dismiss()
                }
            }
        }
        dialog.show()
    }
}
