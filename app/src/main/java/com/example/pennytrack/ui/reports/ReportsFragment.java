package com.example.pennytrack.ui.reports;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.pennytrack.R;
import com.example.pennytrack.data.FinanceRepository;
import com.example.pennytrack.database.DatabaseHelper;
import com.example.pennytrack.databinding.FragmentReportsBinding;
import com.example.pennytrack.models.Budget;
import com.example.pennytrack.models.CategoryTotal;
import com.example.pennytrack.ui.dialogs.MonthYearPicker;
import com.example.pennytrack.utils.Constants;
import com.example.pennytrack.utils.CurrencyUtils;
import com.example.pennytrack.utils.DataEvents;
import com.example.pennytrack.utils.DateUtils;
import com.github.mikephil.charting.charts.BarLineChartBase;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.formatter.ValueFormatter;

import java.util.ArrayList;
import java.util.List;

public class ReportsFragment extends Fragment {

    private static final int[] PALETTE = {
            Color.parseColor("#A8E6B8"), Color.parseColor("#F4A29B"), Color.parseColor("#F2C46B"),
            Color.parseColor("#8AB4F8"), Color.parseColor("#C3A6F2"), Color.parseColor("#7FD4D0"),
            Color.parseColor("#F2A97B"), Color.parseColor("#6B6B72")};

    private FragmentReportsBinding b;
    private FinanceRepository repo;
    private int month = DateUtils.currentMonth();
    private int year = DateUtils.currentYear();

    private int cGreen, cRed, cText, cSecondary, cStroke, cGray;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle s) {
        b = FragmentReportsBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        repo = FinanceRepository.get(requireContext());
        cGreen = ContextCompat.getColor(requireContext(), R.color.accent_green);
        cRed = ContextCompat.getColor(requireContext(), R.color.accent_red);
        cText = ContextCompat.getColor(requireContext(), R.color.text_primary);
        cSecondary = ContextCompat.getColor(requireContext(), R.color.text_secondary);
        cStroke = ContextCompat.getColor(requireContext(), R.color.stroke);
        cGray = ContextCompat.getColor(requireContext(), R.color.chart_gray);

        styleAxisChart(b.chartIncomeExpense);
        styleAxisChart(b.chartLine);
        styleAxisChart(b.chartBudget);

        b.btnPrev.setOnClickListener(v -> shift(-1));
        b.btnNext.setOnClickListener(v -> shift(1));
        b.tvMonth.setOnClickListener(v -> MonthYearPicker.show(requireContext(), month, year, (m, y) -> {
            month = m;
            year = y;
            refresh();
        }));

        DataEvents.get().observe(getViewLifecycleOwner(), x -> refresh());
    }

    private void shift(int delta) {
        int[] r = DateUtils.shiftMonth(month, year, delta);
        month = r[0];
        year = r[1];
        refresh();
    }

    // ------------------------------------------------------------ chart styling
    private void styleAxisChart(BarLineChartBase<?> chart) {
        chart.getDescription().setEnabled(false);
        chart.getLegend().setEnabled(false);
        chart.getAxisRight().setEnabled(false);
        chart.setNoDataText("");
        chart.setPinchZoom(false);
        chart.setScaleEnabled(false);

        XAxis x = chart.getXAxis();
        x.setPosition(XAxis.XAxisPosition.BOTTOM);
        x.setDrawGridLines(false);
        x.setTextColor(cSecondary);
        x.setAxisLineColor(cStroke);
        x.setGranularity(1f);

        YAxis y = chart.getAxisLeft();
        y.setTextColor(cSecondary);
        y.setGridColor(cStroke);
        y.setAxisLineColor(Color.TRANSPARENT);
        y.setAxisMinimum(0f);
        y.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return CurrencyUtils.compact(value);
            }
        });
    }

    // ------------------------------------------------------------ refresh
    private void refresh() {
        if (b == null) return;
        String uid = repo.uid();
        if (uid == null) return;
        DatabaseHelper db = repo.db();

        b.tvMonth.setText(DateUtils.monthLabel(month, year));

        double income = db.sumForMonth(uid, Constants.TYPE_INCOME, month, year);
        double expense = db.sumForMonth(uid, Constants.TYPE_EXPENSE, month, year);
        double net = income - expense;

        b.tvIncome.setText(CurrencyUtils.format(income));
        b.tvExpenses.setText(CurrencyUtils.format(expense));
        b.tvNet.setText((net < 0 ? "-" : "") + CurrencyUtils.format(Math.abs(net)));

        if (income > 0) {
            long pct = Math.round(net / income * 100);
            b.tvSavedBadge.setVisibility(View.VISIBLE);
            if (net >= 0) {
                b.tvSavedBadge.setText(pct + "% saved");
                b.tvSavedBadge.setTextColor(cGreen);
            } else {
                b.tvSavedBadge.setText("Overspent");
                b.tvSavedBadge.setTextColor(cRed);
            }
        } else {
            b.tvSavedBadge.setVisibility(View.GONE);
        }

        drawIncomeVsExpense(income, expense);
        drawDistribution(db, uid, expense);
        drawTrend(db, uid);
        drawBudgetVsActual(db, uid);
    }

    // ------------------------------------------------------------ 1) Income vs Expenses
    private void drawIncomeVsExpense(double income, double expense) {
        boolean empty = income <= 0 && expense <= 0;
        b.chartIncomeExpense.setVisibility(empty ? View.GONE : View.VISIBLE);
        b.tvEmptyIE.setVisibility(empty ? View.VISIBLE : View.GONE);
        if (empty) return;

        List<BarEntry> entries = new ArrayList<>();
        entries.add(new BarEntry(0, (float) income));
        entries.add(new BarEntry(1, (float) expense));

        BarDataSet set = new BarDataSet(entries, "");
        set.setColors(cGreen, cRed);
        set.setValueTextColor(cText);
        set.setValueTextSize(11f);
        set.setValueFormatter(new ValueFormatter() {
            @Override
            public String getBarLabel(BarEntry e) {
                return "Rs. " + CurrencyUtils.compact(e.getY());
            }
        });
        BarData data = new BarData(set);
        data.setBarWidth(0.45f);

        b.chartIncomeExpense.getXAxis().setValueFormatter(new IndexAxisValueFormatter(new String[]{"Income", "Expenses"}));
        b.chartIncomeExpense.getXAxis().setLabelCount(2);
        b.chartIncomeExpense.setData(data);
        b.chartIncomeExpense.setFitBars(true);
        b.chartIncomeExpense.animateY(500);
        b.chartIncomeExpense.invalidate();
    }

    // ------------------------------------------------------------ 2) Expense distribution (donut)
    private void drawDistribution(DatabaseHelper db, String uid, double totalExpense) {
        List<CategoryTotal> totals = db.getCategoryTotals(uid, Constants.TYPE_EXPENSE,
                DateUtils.startOfMonth(month, year), DateUtils.endOfMonth(month, year));
        boolean empty = totals.isEmpty() || totalExpense <= 0;
        b.chartPie.setVisibility(empty ? View.GONE : View.VISIBLE);
        b.llLegend.setVisibility(empty ? View.GONE : View.VISIBLE);
        b.tvEmptyPie.setVisibility(empty ? View.VISIBLE : View.GONE);
        b.llLegend.removeAllViews();
        if (empty) return;

        List<PieEntry> entries = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        for (int i = 0; i < totals.size(); i++) {
            entries.add(new PieEntry((float) totals.get(i).total, totals.get(i).categoryName));
            colors.add(PALETTE[i % PALETTE.length]);
        }
        PieDataSet set = new PieDataSet(entries, "");
        set.setColors(colors);
        set.setSliceSpace(2f);
        set.setDrawValues(false);

        b.chartPie.setData(new PieData(set));
        b.chartPie.getDescription().setEnabled(false);
        b.chartPie.getLegend().setEnabled(false);
        b.chartPie.setDrawEntryLabels(false);
        b.chartPie.setDrawHoleEnabled(true);
        b.chartPie.setHoleColor(Color.TRANSPARENT);
        b.chartPie.setHoleRadius(68f);
        b.chartPie.setTransparentCircleRadius(0f);
        b.chartPie.setCenterText("Total\nRs. " + CurrencyUtils.compact(totalExpense));
        b.chartPie.setCenterTextColor(cText);
        b.chartPie.setCenterTextSize(14f);
        b.chartPie.animateY(600);
        b.chartPie.invalidate();

        // Custom legend: colour dot, category, "44% · Rs. 15,000"
        LayoutInflater inf = LayoutInflater.from(requireContext());
        for (int i = 0; i < totals.size(); i++) {
            CategoryTotal t = totals.get(i);
            View row = inf.inflate(R.layout.item_legend_row, b.llLegend, false);
            View dot = row.findViewById(R.id.vDot);
            GradientDrawable bg = (GradientDrawable) dot.getBackground().mutate();
            bg.setColor(colors.get(i));
            ((TextView) row.findViewById(R.id.tvName)).setText(t.categoryName);
            long pct = Math.round(t.total / totalExpense * 100);
            ((TextView) row.findViewById(R.id.tvValue)).setText(pct + "% · " + CurrencyUtils.format(t.total));
            b.llLegend.addView(row);
        }
    }

    // ------------------------------------------------------------ 3) Monthly spending trend (last 6 months)
    private void drawTrend(DatabaseHelper db, String uid) {
        List<Entry> points = new ArrayList<>();
        String[] labels = new String[6];
        double sum = 0;
        for (int i = 0; i < 6; i++) {
            int[] mm = DateUtils.shiftMonth(month, year, i - 5);
            double total = db.sumForMonth(uid, Constants.TYPE_EXPENSE, mm[0], mm[1]);
            sum += total;
            points.add(new Entry(i, (float) total));
            labels[i] = DateUtils.monthShort(mm[0]);
        }
        boolean empty = sum <= 0;
        b.chartLine.setVisibility(empty ? View.GONE : View.VISIBLE);
        b.tvEmptyLine.setVisibility(empty ? View.VISIBLE : View.GONE);
        if (empty) return;

        LineDataSet set = new LineDataSet(points, "");
        set.setColor(cGreen);
        set.setCircleColor(cGreen);
        set.setLineWidth(2f);
        set.setCircleRadius(4f);
        set.setDrawCircleHole(false);
        set.setDrawValues(true);
        set.setValueTextColor(cText);
        set.setValueTextSize(10f);
        set.setValueFormatter(new ValueFormatter() {
            @Override
            public String getPointLabel(Entry entry) {
                return entry.getX() == 5f ? CurrencyUtils.compact(entry.getY()) : "";
            }
        });

        b.chartLine.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));
        b.chartLine.getXAxis().setLabelCount(6);
        b.chartLine.setData(new LineData(set));
        b.chartLine.animateX(500);
        b.chartLine.invalidate();
    }

    // ------------------------------------------------------------ 4) Budget vs actual
    private void drawBudgetVsActual(DatabaseHelper db, String uid) {
        List<Budget> budgets = db.getBudgets(uid, month, year);
        boolean empty = budgets.isEmpty();
        b.chartBudget.setVisibility(empty ? View.GONE : View.VISIBLE);
        b.tvEmptyBudget.setVisibility(empty ? View.VISIBLE : View.GONE);
        if (empty) return;

        List<BarEntry> budgetEntries = new ArrayList<>();
        List<BarEntry> actualEntries = new ArrayList<>();
        List<Integer> actualColors = new ArrayList<>();
        String[] labels = new String[budgets.size()];

        for (int i = 0; i < budgets.size(); i++) {
            Budget bud = budgets.get(i);
            double spent = db.sumCategoryForMonth(uid, bud.categoryId, month, year);
            budgetEntries.add(new BarEntry(i, (float) bud.amount));
            actualEntries.add(new BarEntry(i, (float) spent));
            actualColors.add(spent > bud.amount ? cRed : cGreen);   // red when over budget
            labels[i] = bud.categoryName.length() > 7 ? bud.categoryName.substring(0, 6) + "…" : bud.categoryName;
        }

        BarDataSet budgetSet = new BarDataSet(budgetEntries, "Budget");
        budgetSet.setColor(cGray);
        budgetSet.setDrawValues(false);
        BarDataSet actualSet = new BarDataSet(actualEntries, "Actual");
        actualSet.setColors(actualColors);
        actualSet.setDrawValues(false);

        BarData data = new BarData(budgetSet, actualSet);
        float barWidth = 0.35f, barSpace = 0.05f, groupSpace = 0.2f;   // (0.35 + 0.05) * 2 + 0.2 = 1
        data.setBarWidth(barWidth);

        XAxis x = b.chartBudget.getXAxis();
        b.chartBudget.fitScreen();
        b.chartBudget.setData(data);
        x.setValueFormatter(new IndexAxisValueFormatter(labels));
        x.setCenterAxisLabels(true);
        x.setLabelCount(budgets.size());
        x.setAxisMinimum(0f);
        x.setAxisMaximum(budgets.size());
        b.chartBudget.groupBars(0f, groupSpace, barSpace);
        b.chartBudget.setDragEnabled(true);
        b.chartBudget.setVisibleXRangeMaximum(6f);
        b.chartBudget.animateY(500);
        b.chartBudget.invalidate();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}
