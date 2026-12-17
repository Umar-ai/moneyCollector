package com.umar.openendedhigh

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.umar.openendedhigh.databinding.ActivityCompareBinding
import com.umar.openendedhigh.databinding.DialogEditServiceRateBinding
import java.math.BigDecimal

/**
 * Lets users enter a SAR amount and compare remittance services ranked by
 * net PKR received after fees. Service fees and rates are editable sample data.
 */
class CompareActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCompareBinding
    private lateinit var prefsManager: PrefsManager
    private lateinit var compareAdapter: CompareAdapter

    private var serviceRates: List<ServiceRate> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.enableEdgeToEdge(window)
        binding = ActivityCompareBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.compareRoot) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        prefsManager = PrefsManager(this)
        binding.toolbar.setNavigationOnClickListener { finish() }

        serviceRates = prefsManager.getServiceRates()
        setupRecyclerView()
        setupInputAndReset()
        recomputeAndRank()
    }

    private fun setupRecyclerView() {
        compareAdapter = CompareAdapter { service ->
            showEditServiceDialog(service)
        }
        binding.rvCompare.apply {
            layoutManager = LinearLayoutManager(this@CompareActivity)
            adapter = compareAdapter
        }
    }

    private fun setupInputAndReset() {
        binding.etCompareSar.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                recomputeAndRank()
            }
        })

        binding.btnResetRates.setOnClickListener {
            serviceRates = prefsManager.resetServiceRatesToDefault()
            recomputeAndRank()
            Snackbar.make(binding.root, R.string.sample_rates_reset_msg, Snackbar.LENGTH_SHORT).show()
        }
    }

    private fun recomputeAndRank() {
        val rawText = binding.etCompareSar.text?.toString()
        val parsed = MoneyUtils.parseDecimal(rawText)

        if (!rawText.isNullOrBlank() && (parsed == null || parsed <= BigDecimal.ZERO)) {
            binding.tilCompareSar.error = getString(R.string.error_positive_amount)
        } else {
            binding.tilCompareSar.error = null
        }

        val sarInput = if (parsed != null && parsed > BigDecimal.ZERO) parsed else BigDecimal.ZERO

        // Calculate net PKR for each service and rank highest to lowest
        val sorted = serviceRates.map { service ->
            val netPkr = MoneyUtils.calculateNetPkr(sarInput, service.feeSar, service.exchangeRate)
            service to netPkr
        }.sortedWith(
            compareByDescending<Pair<ServiceRate, BigDecimal>> { it.second }
                .thenBy { it.first.feeSar }
        )

        val rankedItems = sorted.mapIndexed { index, pair ->
            CompareItem(
                rank = index + 1,
                service = pair.first,
                sarInput = sarInput,
                netPkr = pair.second
            )
        }
        compareAdapter.submitList(rankedItems)
    }

    private fun showEditServiceDialog(service: ServiceRate) {
        val dialogBinding = DialogEditServiceRateBinding.inflate(layoutInflater)
        dialogBinding.etServiceFee.setText(service.feeSar.toPlainString())
        dialogBinding.etServiceRate.setText(service.exchangeRate.toPlainString())

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle("${getString(R.string.edit_service_rate_title)} — ${service.serviceName}")
            .setView(dialogBinding.root)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.save, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val newFee = MoneyUtils.parseDecimal(dialogBinding.etServiceFee.text?.toString())
                val newRate = MoneyUtils.parseDecimal(dialogBinding.etServiceRate.text?.toString())

                var valid = true
                if (newFee == null || newFee < BigDecimal.ZERO) {
                    dialogBinding.tilServiceFee.error = getString(R.string.error_non_negative_fee)
                    valid = false
                } else {
                    dialogBinding.tilServiceFee.error = null
                }

                if (newRate == null || newRate <= BigDecimal.ZERO) {
                    dialogBinding.tilServiceRate.error = getString(R.string.error_positive_amount)
                    valid = false
                } else {
                    dialogBinding.tilServiceRate.error = null
                }

                if (!valid || newFee == null || newRate == null) return@setOnClickListener

                serviceRates = serviceRates.map {
                    if (it.id == service.id) {
                        it.copy(feeSar = newFee, exchangeRate = newRate)
                    } else {
                        it
                    }
                }
                prefsManager.saveServiceRates(serviceRates)
                recomputeAndRank()

                Snackbar.make(
                    binding.root,
                    "Updated ${service.serviceName} sample rate",
                    Snackbar.LENGTH_SHORT
                ).show()
                dialog.dismiss()
            }
        }
        dialog.show()
    }
}
