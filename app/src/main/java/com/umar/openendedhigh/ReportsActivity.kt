package com.umar.openendedhigh

import android.graphics.Color
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.formatter.PercentFormatter
import com.umar.openendedhigh.databinding.ActivityReportsBinding

/**
 * Displays financial reports and charts using MPAndroidChart:
 * - Category PieChart of expenses
 * - Monthly Sent vs Spent grouped BarChart
 * - Month with Most Savings & Top Spending Place summary cards
 */
class ReportsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityReportsBinding
    private lateinit var prefsManager: PrefsManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.enableEdgeToEdge(window)
        binding = ActivityReportsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.reportsRoot) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        prefsManager = PrefsManager(this)
        binding.toolbar.setNavigationOnClickListener { finish() }
    }

    override fun onResume() {
        super.onResume()
        loadReports()
    }

    private fun loadReports() {
        val transfers = prefsManager.getTransfers()
        val expenses = prefsManager.getExpenses()

        val monthlySummaries = ReportsCalculator.monthlySummaries(transfers, expenses)
        val bestMonth = ReportsCalculator.bestSavingsMonth(monthlySummaries)
        val topPlace = ReportsCalculator.topSpendingPlace(expenses)

        if (bestMonth != null) {
            binding.tvBestSavingsMonth.text = MoneyUtils.formatMonthLabel(bestMonth.monthKey)
            binding.tvBestSavingsAmount.text = "Saved: ${MoneyUtils.formatPkr(bestMonth.savingsPkr)}"
        } else {
            binding.tvBestSavingsMonth.text = getString(R.string.no_data_yet)
            binding.tvBestSavingsAmount.text = ""
        }

        if (topPlace != null) {
            binding.tvTopPlaceName.text = topPlace.first
            binding.tvTopPlaceAmount.text = MoneyUtils.formatPkr(topPlace.second)
        } else {
            binding.tvTopPlaceName.text = getString(R.string.no_data_yet)
            binding.tvTopPlaceAmount.text = ""
        }

        renderCategoryPieChart(expenses)
        renderMonthlyBarChart(monthlySummaries)
    }

    private fun renderCategoryPieChart(expenses: List<Expense>) {
        val categoryMap = ReportsCalculator.categoryTotals(expenses)
        if (categoryMap.isEmpty()) {
            binding.pieChartCategories.visibility = View.GONE
            binding.tvEmptyPie.visibility = View.VISIBLE
            return
        }

        binding.pieChartCategories.visibility = View.VISIBLE
        binding.tvEmptyPie.visibility = View.GONE

        // MPAndroidChart PieEntry requires Float coordinates; all money totals were computed in BigDecimal.
        val entries = categoryMap.map { (category, totalPkr) ->
            PieEntry(totalPkr.toFloat(), category)
        }

        val sliceColors = listOf(
            ContextCompat.getColor(this, R.color.green_primary),
            ContextCompat.getColor(this, R.color.gold_secondary),
            Color.parseColor("#2E8B57"),
            Color.parseColor("#E09F3E"),
            Color.parseColor("#1D6F72"),
            Color.parseColor("#7A9E7E"),
            Color.parseColor("#B5651D"),
            Color.parseColor("#4F6D7A")
        )

        val dataSet = PieDataSet(entries, "").apply {
            colors = sliceColors
            sliceSpace = 2f
            valueTextColor = Color.WHITE
            valueTextSize = 11f
        }

        val pieData = PieData(dataSet).apply {
            setValueFormatter(PercentFormatter(binding.pieChartCategories))
        }

        binding.pieChartCategories.apply {
            data = pieData
            description.isEnabled = false
            setUsePercentValues(true)
            isDrawHoleEnabled = true
            holeRadius = 45f
            transparentCircleRadius = 50f
            centerText = "Expenses"
            setCenterTextSize(14f)
            setDrawEntryLabels(false)

            legend.isWordWrapEnabled = true
            legend.horizontalAlignment = Legend.LegendHorizontalAlignment.CENTER
            animateY(700)
            invalidate()
        }
    }

    private fun renderMonthlyBarChart(summaries: List<ReportsCalculator.MonthlySummary>) {
        if (summaries.isEmpty()) {
            binding.barChartMonthly.visibility = View.GONE
            binding.tvEmptyBar.visibility = View.VISIBLE
            return
        }

        binding.barChartMonthly.visibility = View.VISIBLE
        binding.tvEmptyBar.visibility = View.GONE

        val sentEntries = mutableListOf<BarEntry>()
        val spentEntries = mutableListOf<BarEntry>()
        val monthLabels = mutableListOf<String>()

        summaries.forEachIndexed { index, summary ->
            val x = index.toFloat()
            // MPAndroidChart BarEntry requires Float coordinates; totals come from BigDecimal.
            sentEntries.add(BarEntry(x, summary.sentPkr.toFloat()))
            spentEntries.add(BarEntry(x, summary.spentPkr.toFloat()))
            monthLabels.add(MoneyUtils.formatMonthLabel(summary.monthKey))
        }

        val sentDataSet = BarDataSet(sentEntries, "Sent (PKR)").apply {
            color = ContextCompat.getColor(this@ReportsActivity, R.color.green_primary)
            valueTextSize = 10f
        }

        val spentDataSet = BarDataSet(spentEntries, "Spent (PKR)").apply {
            color = ContextCompat.getColor(this@ReportsActivity, R.color.gold_secondary)
            valueTextSize = 10f
        }

        val groupSpace = 0.20f
        val barSpace = 0.06f
        val barWidth = 0.34f // 0.20 + (0.06 + 0.34) * 2 = 1.00 per group

        val barData = BarData(sentDataSet, spentDataSet).apply {
            this.barWidth = barWidth
        }

        binding.barChartMonthly.apply {
            data = barData
            description.isEnabled = false
            setPinchZoom(false)
            setDrawGridBackground(false)
            axisRight.isEnabled = false

            axisLeft.apply {
                axisMinimum = 0f
                granularity = 1f
            }

            xAxis.apply {
                valueFormatter = IndexAxisValueFormatter(monthLabels)
                position = XAxis.XAxisPosition.BOTTOM
                granularity = 1f
                isGranularityEnabled = true
                setCenterAxisLabels(true)
                setDrawGridLines(false)
                axisMinimum = 0f
                axisMaximum = summaries.size.toFloat()
            }

            groupBars(0f, groupSpace, barSpace)
            animateY(700)
            invalidate()
        }
    }
}
