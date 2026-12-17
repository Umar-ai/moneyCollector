package com.umar.openendedhigh

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.umar.openendedhigh.databinding.ItemCompareServiceBinding
import java.math.BigDecimal

/**
 * Ranked service comparison row using BigDecimal for net PKR received.
 */
data class CompareItem(
    val rank: Int,
    val service: ServiceRate,
    val sarInput: BigDecimal,
    val netPkr: BigDecimal
)

/**
 * RecyclerView ListAdapter with DiffUtil and ViewHolder for CompareActivity.
 */
class CompareAdapter(
    private val onServiceClick: (ServiceRate) -> Unit
) : ListAdapter<CompareItem, CompareAdapter.CompareViewHolder>(CompareDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CompareViewHolder {
        val binding = ItemCompareServiceBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return CompareViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CompareViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class CompareViewHolder(
        private val binding: ItemCompareServiceBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: CompareItem) {
            val context = binding.root.context
            val service = item.service

            binding.tvRankBadge.text = "#${item.rank}"
            binding.tvServiceName.text = service.serviceName
            binding.tvSpeed.text = "Speed: ${service.transferSpeed}"
            binding.tvFeeAndRate.text =
                "Fee: ${MoneyUtils.formatSar(service.feeSar)} • Rate: ${MoneyUtils.formatRate(service.exchangeRate)}"
            binding.tvNetPkr.text = MoneyUtils.formatPkr(item.netPkr)

            val isBest = item.rank == 1 && item.netPkr > BigDecimal.ZERO
            binding.tvBestBadge.visibility = if (isBest) View.VISIBLE else View.GONE
            binding.cardService.strokeColor = if (isBest) {
                ContextCompat.getColor(context, R.color.green_primary)
            } else {
                ContextCompat.getColor(context, R.color.divider_color)
            }
            binding.cardService.strokeWidth = if (isBest) 4 else 2

            binding.root.setOnClickListener {
                onServiceClick(service)
            }
        }
    }

    private class CompareDiffCallback : DiffUtil.ItemCallback<CompareItem>() {
        override fun areItemsTheSame(oldItem: CompareItem, newItem: CompareItem): Boolean {
            return oldItem.service.id == newItem.service.id
        }

        override fun areContentsTheSame(oldItem: CompareItem, newItem: CompareItem): Boolean {
            return oldItem == newItem
        }
    }
}
