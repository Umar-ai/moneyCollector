package com.umar.openendedhigh

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.umar.openendedhigh.databinding.ActivityAddExpenseBinding
import java.math.BigDecimal

/**
 * Form to add or edit a household expense in Pakistan (PKR).
 * Uses BigDecimal for exact PKR amounts.
 */
class AddExpenseActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddExpenseBinding
    private lateinit var prefsManager: PrefsManager

    private var editingExpense: Expense? = null
    private var selectedIsoDate: String = MoneyUtils.todayIsoDate()

    private val categories = listOf(
        "Groceries",
        "Bills & Utilities",
        "Rent",
        "Medical",
        "Education",
        "Transport",
        "Family & Gifts",
        "Other"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.enableEdgeToEdge(window)
        binding = ActivityAddExpenseBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.addExpenseRoot) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        prefsManager = PrefsManager(this)
        binding.toolbar.setNavigationOnClickListener { finish() }

        setupCategoryDropdown()
        setupDatePicker()
        loadExpenseIfEditing()

        binding.btnSaveExpense.setOnClickListener {
            validateAndConfirm()
        }
    }

    private fun setupCategoryDropdown() {
        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, categories)
        binding.actvCategory.setAdapter(adapter)
        binding.actvCategory.setText(categories.first(), false)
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
            picker.show(supportFragmentManager, "expense_date_picker")
        }
    }

    private fun updateDateDisplay() {
        binding.etDate.setText(MoneyUtils.formatDisplayDate(selectedIsoDate))
    }

    private fun loadExpenseIfEditing() {
        val editId = intent.getStringExtra(EXTRA_EXPENSE_ID) ?: return
        val existing = prefsManager.getExpenseById(editId) ?: return
        editingExpense = existing

        binding.toolbar.title = getString(R.string.title_edit_expense)
        binding.btnSaveExpense.text = getString(R.string.btn_update_expense)

        binding.etPkrAmount.setText(existing.pkrAmount.toPlainString())
        binding.actvCategory.setText(existing.category, false)
        binding.etPlace.setText(existing.place)
        selectedIsoDate = existing.date
        updateDateDisplay()
        binding.etNote.setText(existing.note)
    }

    private fun validateAndConfirm() {
        val pkrAmount = MoneyUtils.parseDecimal(binding.etPkrAmount.text?.toString())
        val category = binding.actvCategory.text?.toString()?.trim().orEmpty()
        val place = binding.etPlace.text?.toString()?.trim().orEmpty()
        val note = binding.etNote.text?.toString()?.trim().orEmpty()

        var isValid = true

        if (pkrAmount == null || pkrAmount <= BigDecimal.ZERO) {
            binding.tilPkrAmount.error = getString(R.string.error_positive_amount)
            isValid = false
        } else {
            binding.tilPkrAmount.error = null
        }

        if (category.isBlank()) {
            binding.tilCategory.error = getString(R.string.error_required)
            isValid = false
        } else {
            binding.tilCategory.error = null
        }

        if (place.isBlank()) {
            binding.tilPlace.error = getString(R.string.error_required)
            isValid = false
        } else {
            binding.tilPlace.error = null
        }

        if (!isValid || pkrAmount == null) return

        val summary = buildString {
            appendLine("Amount: ${MoneyUtils.formatPkr(pkrAmount)}")
            appendLine("Category: $category")
            appendLine("Place: $place")
            append("Date: ${MoneyUtils.formatDisplayDate(selectedIsoDate)}")
        }

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.confirm_save_expense_title)
            .setMessage(summary)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.save) { _, _ ->
                saveExpense(pkrAmount, category, place, note)
            }
            .show()
    }

    private fun saveExpense(
        pkrAmount: BigDecimal,
        category: String,
        place: String,
        note: String
    ) {
        val current = editingExpense
        if (current != null) {
            val updated = current.copy(
                pkrAmount = pkrAmount,
                category = category,
                place = place,
                date = selectedIsoDate,
                note = note
            )
            prefsManager.updateExpense(updated)
            NotificationHelper.showExpenseAddedNotification(this, updated)
            Toast.makeText(this, R.string.expense_updated_msg, Toast.LENGTH_SHORT).show()
        } else {
            val newExpense = Expense(
                pkrAmount = pkrAmount,
                category = category,
                place = place,
                date = selectedIsoDate,
                note = note,
                createdBy = prefsManager.getDisplayUserTag()
            )
            prefsManager.addExpense(newExpense)
            NotificationHelper.showExpenseAddedNotification(this, newExpense)
            Toast.makeText(this, R.string.expense_saved_msg, Toast.LENGTH_SHORT).show()
        }

        // Trigger 80% spent warning if threshold is reached and not already alerted
        val spentPercent = prefsManager.getSpentPercentage()
        if (prefsManager.getTotalSentPkr() > BigDecimal.ZERO &&
            spentPercent >= 80 &&
            !prefsManager.was80PercentAlertSent()
        ) {
            NotificationHelper.show80PercentBudgetWarning(
                context = this,
                spentPercent = spentPercent,
                remainingPkr = prefsManager.getRemainingBalancePkr()
            )
            prefsManager.set80PercentAlertSent(true)
        }
        finish()
    }

    companion object {
        const val EXTRA_EXPENSE_ID = "extra_expense_id"
    }
}
