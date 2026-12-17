package com.umar.openendedhigh

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.umar.openendedhigh.databinding.ActivityHistoryBinding

/**
 * Displays all recorded Transfers and Expenses in a RecyclerView (ListAdapter + DiffUtil).
 * Supports month filtering, type filtering, tap-for-details, edit via Intent,
 * and swipe-to-delete with Snackbar Undo.
 */
class HistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHistoryBinding
    private lateinit var prefsManager: PrefsManager
    private lateinit var historyAdapter: HistoryAdapter

    // Pair of (monthKey or null for All, display label)
    private var monthOptions: List<Pair<String?, String>> = emptyList()
    private var selectedMonthKey: String? = null
    private var selectedTypeFilter: TypeFilter = TypeFilter.ALL

    private enum class TypeFilter { ALL, TRANSFERS, EXPENSES }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.enableEdgeToEdge(window)
        binding = ActivityHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.historyRoot) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        prefsManager = PrefsManager(this)
        binding.toolbar.setNavigationOnClickListener { finish() }

        setupRecyclerView()
        setupFilters()
        attachSwipeToDelete()
    }

    override fun onResume() {
        super.onResume()
        refreshMonthOptions()
        applyFiltersAndSubmit()
    }

    private fun setupRecyclerView() {
        historyAdapter = HistoryAdapter(
            onItemClick = { item -> showDetailsDialog(item) },
            onEditClick = { item -> openEditorForItem(item) }
        )
        binding.rvHistory.apply {
            layoutManager = LinearLayoutManager(this@HistoryActivity)
            adapter = historyAdapter
        }
    }

    private fun setupFilters() {
        binding.actvMonthFilter.setOnItemClickListener { _, _, position, _ ->
            selectedMonthKey = monthOptions.getOrNull(position)?.first
            applyFiltersAndSubmit()
        }

        binding.chipGroupType.setOnCheckedStateChangeListener { _, checkedIds ->
            val checkedId = checkedIds.firstOrNull()
            selectedTypeFilter = when (checkedId) {
                R.id.chipTransfers -> TypeFilter.TRANSFERS
                R.id.chipExpenses -> TypeFilter.EXPENSES
                else -> TypeFilter.ALL
            }
            applyFiltersAndSubmit()
        }
    }

    private fun refreshMonthOptions() {
        val monthKeys = (prefsManager.getTransfers().map { MoneyUtils.isoMonthKey(it.date) } +
            prefsManager.getExpenses().map { MoneyUtils.isoMonthKey(it.date) })
            .distinct()
            .sortedDescending()

        monthOptions = listOf(null to getString(R.string.all_months)) +
            monthKeys.map { key -> key to MoneyUtils.formatMonthLabel(key) }

        val labels = monthOptions.map { it.second }
        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, labels)
        binding.actvMonthFilter.setAdapter(adapter)

        // Keep existing month selection if still available; otherwise reset to All Months
        val currentOption = monthOptions.firstOrNull { it.first == selectedMonthKey }
            ?: monthOptions.first()
        selectedMonthKey = currentOption.first
        binding.actvMonthFilter.setText(currentOption.second, false)
    }

    private fun applyFiltersAndSubmit() {
        val transfers = prefsManager.getTransfers().map { HistoryItem.TransferItem(it) }
        val expenses = prefsManager.getExpenses().map { HistoryItem.ExpenseItem(it) }

        val combined = when (selectedTypeFilter) {
            TypeFilter.ALL -> transfers + expenses
            TypeFilter.TRANSFERS -> transfers
            TypeFilter.EXPENSES -> expenses
        }.filter { item ->
            selectedMonthKey == null || MoneyUtils.isoMonthKey(item.date) == selectedMonthKey
        }.sortedWith(
            compareByDescending<HistoryItem> { it.date }
                .thenByDescending { it.createdAtMillis }
        )

        historyAdapter.submitList(combined)
        binding.tvEmptyState.visibility = if (combined.isEmpty()) View.VISIBLE else View.GONE
        binding.rvHistory.visibility = if (combined.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun showDetailsDialog(item: HistoryItem) {
        val title: String
        val details: String

        when (item) {
            is HistoryItem.TransferItem -> {
                val t = item.transfer
                title = "Transfer to ${t.recipient}"
                details = buildString {
                    appendLine("Service: ${t.service}")
                    appendLine("Date: ${MoneyUtils.formatDisplayDate(t.date)}")
                    appendLine("Amount Sent: ${MoneyUtils.formatSar(t.sarAmount)}")
                    appendLine("Transfer Fee: ${MoneyUtils.formatSar(t.feeSar)}")
                    appendLine("Saved Rate: 1 SAR = ${MoneyUtils.formatRate(t.exchangeRate)} PKR")
                    appendLine("Net PKR Received: ${MoneyUtils.formatPkr(t.pkrAmount)}")
                    if (t.note.isNotBlank()) appendLine("Note: ${t.note}")
                    if (t.createdBy.isNotBlank()) append("Recorded by: ${t.createdBy}")
                }.trim()
            }

            is HistoryItem.ExpenseItem -> {
                val e = item.expense
                title = "${e.category} Expense"
                details = buildString {
                    appendLine("Amount Spent: ${MoneyUtils.formatPkr(e.pkrAmount)}")
                    appendLine("Place: ${e.place}")
                    appendLine("Date: ${MoneyUtils.formatDisplayDate(e.date)}")
                    if (e.note.isNotBlank()) appendLine("Note: ${e.note}")
                    if (e.createdBy.isNotBlank()) append("Recorded by: ${e.createdBy}")
                }.trim()
            }
        }

        MaterialAlertDialogBuilder(this)
            .setTitle(title)
            .setMessage(details)
            .setPositiveButton(R.string.close, null)
            .setNeutralButton(R.string.edit) { _, _ ->
                openEditorForItem(item)
            }
            .setNegativeButton(R.string.delete) { _, _ ->
                confirmAndDeleteItem(item)
            }
            .show()
    }

    private fun openEditorForItem(item: HistoryItem) {
        when (item) {
            is HistoryItem.TransferItem -> {
                val intent = Intent(this, AddTransferActivity::class.java).apply {
                    putExtra(AddTransferActivity.EXTRA_TRANSFER_ID, item.transfer.id)
                }
                startActivity(intent)
            }

            is HistoryItem.ExpenseItem -> {
                val intent = Intent(this, AddExpenseActivity::class.java).apply {
                    putExtra(AddExpenseActivity.EXTRA_EXPENSE_ID, item.expense.id)
                }
                startActivity(intent)
            }
        }
    }

    private fun confirmAndDeleteItem(item: HistoryItem) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.confirm_delete_title)
            .setMessage(R.string.confirm_delete_msg)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.delete) { _, _ ->
                deleteWithUndoSnackbar(item)
            }
            .show()
    }

    private fun attachSwipeToDelete() {
        val callback = object : ItemTouchHelper.SimpleCallback(
            0,
            ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT
        ) {
            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean = false

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return
                val item = historyAdapter.currentList.getOrNull(position) ?: return
                deleteWithUndoSnackbar(item)
            }
        }
        ItemTouchHelper(callback).attachToRecyclerView(binding.rvHistory)
    }

    private fun deleteWithUndoSnackbar(item: HistoryItem) {
        val messageRes = when (item) {
            is HistoryItem.TransferItem -> {
                prefsManager.deleteTransfer(item.transfer.id)
                R.string.transfer_deleted_msg
            }

            is HistoryItem.ExpenseItem -> {
                prefsManager.deleteExpense(item.expense.id)
                R.string.expense_deleted_msg
            }
        }

        if (prefsManager.getSpentPercentage() < 80) {
            prefsManager.set80PercentAlertSent(false)
        }

        refreshMonthOptions()
        applyFiltersAndSubmit()

        Snackbar.make(binding.root, messageRes, Snackbar.LENGTH_LONG)
            .setAction(R.string.undo) {
                when (item) {
                    is HistoryItem.TransferItem -> prefsManager.addTransfer(item.transfer)
                    is HistoryItem.ExpenseItem -> prefsManager.addExpense(item.expense)
                }
                refreshMonthOptions()
                applyFiltersAndSubmit()
            }
            .show()
    }
}
