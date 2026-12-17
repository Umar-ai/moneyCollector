package com.umar.openendedhigh

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.umar.openendedhigh.databinding.ActivityAddTransferBinding
import java.math.BigDecimal

/**
 * Form to add or edit a SAR -> PKR money transfer record.
 * Uses BigDecimal for all amounts, fees, and exchange rates.
 */
class AddTransferActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddTransferBinding
    private lateinit var prefsManager: PrefsManager

    private var editingTransfer: Transfer? = null
    private var selectedIsoDate: String = MoneyUtils.todayIsoDate()

    private val serviceOptions = listOf(
        "STC Pay",
        "Al Rajhi Tahweel",
        "Remitly",
        "Western Union",
        "Meezan Bank",
        "Roshan Digital / Bank",
        "Other"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.enableEdgeToEdge(window)
        binding = ActivityAddTransferBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.addTransferRoot) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        prefsManager = PrefsManager(this)
        binding.toolbar.setNavigationOnClickListener { finish() }

        setupServiceDropdown()
        setupDatePicker()
        setupLivePkrCalculation()
        loadTransferIfEditing()

        binding.btnSaveTransfer.setOnClickListener {
            validateAndConfirm()
        }
    }

    private fun setupServiceDropdown() {
        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, serviceOptions)
        binding.actvService.setAdapter(adapter)
        binding.actvService.setText(serviceOptions.first(), false)
    }

    private fun setupDatePicker() {
        updateDateDisplay()
        binding.etDate.setOnClickListener {
            val picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText(R.string.hint_date)
                .setSelection(MoneyUtils.isoDateToUtcMillis(selectedIsoDate))
                .build()

            picker.addOnPositiveButtonClickListener { utcMillis ->
                selectedIsoDate = MoneyUtils.utcMillisToIsoDate(utcMillis)
                updateDateDisplay()
            }
            picker.show(supportFragmentManager, "transfer_date_picker")
        }
    }

    private fun updateDateDisplay() {
        binding.etDate.setText(MoneyUtils.formatDisplayDate(selectedIsoDate))
    }

    private fun setupLivePkrCalculation() {
        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                recalculatePkrPreview()
            }
        }
        binding.etSarAmount.addTextChangedListener(watcher)
        binding.etFeeSar.addTextChangedListener(watcher)
        binding.etRate.addTextChangedListener(watcher)

        // Pre-fill default reference rate for new transfers
        binding.etRate.setText(prefsManager.getReferenceRate().toPlainString())
        recalculatePkrPreview()
    }

    private fun recalculatePkrPreview() {
        val sar = MoneyUtils.parseDecimal(binding.etSarAmount.text?.toString()) ?: BigDecimal.ZERO
        val fee = MoneyUtils.parseDecimal(binding.etFeeSar.text?.toString()) ?: BigDecimal.ZERO
        val rate = MoneyUtils.parseDecimal(binding.etRate.text?.toString()) ?: BigDecimal.ZERO

        val netPkr = MoneyUtils.calculateNetPkr(sar, fee, rate)
        binding.tvCalculatedPkr.text = MoneyUtils.formatPkr(netPkr)
    }

    private fun loadTransferIfEditing() {
        val editId = intent.getStringExtra(EXTRA_TRANSFER_ID) ?: return
        val existing = prefsManager.getTransferById(editId) ?: return
        editingTransfer = existing

        binding.toolbar.title = getString(R.string.title_edit_transfer)
        binding.btnSaveTransfer.text = getString(R.string.btn_update_transfer)

        binding.etRecipient.setText(existing.recipient)
        binding.actvService.setText(existing.service, false)
        selectedIsoDate = existing.date
        updateDateDisplay()
        binding.etSarAmount.setText(existing.sarAmount.toPlainString())
        binding.etFeeSar.setText(existing.feeSar.toPlainString())
        binding.etRate.setText(existing.exchangeRate.toPlainString())
        binding.etNote.setText(existing.note)
        recalculatePkrPreview()
    }

    private fun validateAndConfirm() {
        val recipient = binding.etRecipient.text?.toString()?.trim().orEmpty()
        val service = binding.actvService.text?.toString()?.trim().orEmpty()
        val sarAmount = MoneyUtils.parseDecimal(binding.etSarAmount.text?.toString())
        val feeText = binding.etFeeSar.text?.toString()?.trim().orEmpty()
        val feeSar = if (feeText.isEmpty()) BigDecimal.ZERO else MoneyUtils.parseDecimal(feeText)
        val rate = MoneyUtils.parseDecimal(binding.etRate.text?.toString())
        val note = binding.etNote.text?.toString()?.trim().orEmpty()

        var isValid = true

        if (recipient.isBlank()) {
            binding.tilRecipient.error = getString(R.string.error_required)
            isValid = false
        } else {
            binding.tilRecipient.error = null
        }

        if (service.isBlank()) {
            binding.tilService.error = getString(R.string.error_required)
            isValid = false
        } else {
            binding.tilService.error = null
        }

        if (sarAmount == null || sarAmount <= BigDecimal.ZERO) {
            binding.tilSarAmount.error = getString(R.string.error_positive_amount)
            isValid = false
        } else {
            binding.tilSarAmount.error = null
        }

        if (feeSar == null || feeSar < BigDecimal.ZERO) {
            binding.tilFeeSar.error = getString(R.string.error_non_negative_fee)
            isValid = false
        } else if (sarAmount != null && feeSar >= sarAmount) {
            binding.tilFeeSar.error = getString(R.string.error_fee_exceeds_amount)
            isValid = false
        } else {
            binding.tilFeeSar.error = null
        }

        if (rate == null || rate <= BigDecimal.ZERO) {
            binding.tilRate.error = getString(R.string.error_positive_amount)
            isValid = false
        } else {
            binding.tilRate.error = null
        }

        if (!isValid || sarAmount == null || feeSar == null || rate == null) return

        val calculatedPkr = MoneyUtils.calculateNetPkr(sarAmount, feeSar, rate)

        val summary = buildString {
            appendLine("Recipient: $recipient")
            appendLine("Service: $service")
            appendLine("Date: ${MoneyUtils.formatDisplayDate(selectedIsoDate)}")
            appendLine("Sent: ${MoneyUtils.formatSar(sarAmount)} (Fee: ${MoneyUtils.formatSar(feeSar)})")
            appendLine("Rate: 1 SAR = ${MoneyUtils.formatRate(rate)} PKR")
            append("Net PKR Received: ${MoneyUtils.formatPkr(calculatedPkr)}")
        }

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.confirm_save_transfer_title)
            .setMessage(summary)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.save) { _, _ ->
                saveTransfer(
                    recipient = recipient,
                    service = service,
                    sarAmount = sarAmount,
                    feeSar = feeSar,
                    rate = rate,
                    pkrAmount = calculatedPkr,
                    note = note
                )
            }
            .show()
    }

    private fun saveTransfer(
        recipient: String,
        service: String,
        sarAmount: BigDecimal,
        feeSar: BigDecimal,
        rate: BigDecimal,
        pkrAmount: BigDecimal,
        note: String
    ) {
        val current = editingTransfer
        if (current != null) {
            val updated = current.copy(
                recipient = recipient,
                service = service,
                date = selectedIsoDate,
                sarAmount = sarAmount,
                feeSar = feeSar,
                exchangeRate = rate,
                pkrAmount = pkrAmount,
                note = note
            )
            prefsManager.updateTransfer(updated)
            NotificationHelper.showTransferSavedNotification(this, updated)
            Toast.makeText(this, R.string.transfer_updated_msg, Toast.LENGTH_SHORT).show()
        } else {
            val newTransfer = Transfer(
                recipient = recipient,
                service = service,
                date = selectedIsoDate,
                sarAmount = sarAmount,
                feeSar = feeSar,
                exchangeRate = rate,
                pkrAmount = pkrAmount,
                note = note,
                createdBy = prefsManager.getDisplayUserTag()
            )
            prefsManager.addTransfer(newTransfer)
            NotificationHelper.showTransferSavedNotification(this, newTransfer)
            Toast.makeText(this, R.string.transfer_saved_msg, Toast.LENGTH_SHORT).show()
        }

        // Reset 80% warning flag if new transfer brings total spent under 80%
        if (prefsManager.getSpentPercentage() < 80) {
            prefsManager.set80PercentAlertSent(false)
        }
        finish()
    }

    companion object {
        const val EXTRA_TRANSFER_ID = "extra_transfer_id"
    }
}
