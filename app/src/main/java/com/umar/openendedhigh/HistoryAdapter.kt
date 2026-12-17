package com.umar.openendedhigh

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.widget.ImageViewCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.umar.openendedhigh.databinding.ItemHistoryBinding

/**
 * Unified list item representing either a Transfer or an Expense in HistoryActivity.
 */
sealed class HistoryItem {
    abstract val itemId: String
    abstract val date: String
    abstract val createdAtMillis: Long

    data class TransferItem(val transfer: Transfer) : HistoryItem() {
        override val itemId: String get() = "T_${transfer.id}"
        override val date: String get() = transfer.date
        override val createdAtMillis: Long get() = transfer.createdAtMillis
    }

    data class ExpenseItem(val expense: Expense) : HistoryItem() {
        override val itemId: String get() = "E_${expense.id}"
        override val date: String get() = expense.date
        override val createdAtMillis: Long get() = expense.createdAtMillis
    }
}

/**
 * RecyclerView ListAdapter with DiffUtil and ViewHolder for Transfers & Expenses.
 */
class HistoryAdapter(
    private val onItemClick: (HistoryItem) -> Unit,
    private val onEditClick: (HistoryItem) -> Unit
) : ListAdapter<HistoryItem, HistoryAdapter.HistoryViewHolder>(HistoryDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HistoryViewHolder {
        val binding = ItemHistoryBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return HistoryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: HistoryViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class HistoryViewHolder(
        private val binding: ItemHistoryBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: HistoryItem) {
            val context = binding.root.context

            when (item) {
                is HistoryItem.TransferItem -> {
                    val t = item.transfer
                    binding.ivTypeIcon.setImageResource(R.drawable.ic_send_money)
                    binding.ivTypeIcon.setBackgroundColor(
                        ContextCompat.getColor(context, R.color.green_container)
                    )
                    ImageViewCompat.setImageTintList(
                        binding.ivTypeIcon,
                        ColorStateList.valueOf(ContextCompat.getColor(context, R.color.green_primary))
                    )

                    binding.tvTitle.text = "Transfer to ${t.recipient}"
                    binding.tvSubtitle.text = "${t.service} • ${MoneyUtils.formatSar(t.sarAmount)} @ ${MoneyUtils.formatRate(t.exchangeRate)}"
                    binding.tvMeta.text = "${MoneyUtils.formatDisplayDate(t.date)} • ${t.createdBy}"
                    binding.tvAmount.text = "+ ${MoneyUtils.formatPkr(t.pkrAmount)}"
                    binding.tvAmount.setTextColor(
                        ContextCompat.getColor(context, R.color.green_primary)
                    )
                }

                is HistoryItem.ExpenseItem -> {
                    val e = item.expense
                    binding.ivTypeIcon.setImageResource(R.drawable.ic_add_expense)
                    binding.ivTypeIcon.setBackgroundColor(
                        ContextCompat.getColor(context, R.color.gold_container)
                    )
                    ImageViewCompat.setImageTintList(
                        binding.ivTypeIcon,
                        ColorStateList.valueOf(ContextCompat.getColor(context, R.color.on_gold_container))
                    )

                    binding.tvTitle.text = "${e.category} • ${e.place}"
                    binding.tvSubtitle.text = e.note.ifBlank { "Household expense" }
                    binding.tvMeta.text = "${MoneyUtils.formatDisplayDate(e.date)} • ${e.createdBy}"
                    binding.tvAmount.text = "- ${MoneyUtils.formatPkr(e.pkrAmount)}"
                    binding.tvAmount.setTextColor(
                        ContextCompat.getColor(context, R.color.error_red)
                    )
                }
            }

            binding.root.setOnClickListener { onItemClick(item) }
            binding.btnEditItem.setOnClickListener { onEditClick(item) }
        }
    }

    private class HistoryDiffCallback : DiffUtil.ItemCallback<HistoryItem>() {
        override fun areItemsTheSame(oldItem: HistoryItem, newItem: HistoryItem): Boolean {
            return oldItem.itemId == newItem.itemId
        }

        override fun areContentsTheSame(oldItem: HistoryItem, newItem: HistoryItem): Boolean {
            return oldItem == newItem
        }
    }
}
