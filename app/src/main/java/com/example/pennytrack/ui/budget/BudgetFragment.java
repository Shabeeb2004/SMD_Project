package com.example.pennytrack.ui.budget;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.pennytrack.R;
import com.example.pennytrack.data.FinanceRepository;
import com.example.pennytrack.database.DatabaseHelper;
import com.example.pennytrack.databinding.FragmentBudgetBinding;
import com.example.pennytrack.models.Budget;
import com.example.pennytrack.ui.adapters.BudgetAdapter;
import com.example.pennytrack.ui.dialogs.BudgetFormDialog;
import com.example.pennytrack.ui.dialogs.MonthYearPicker;
import com.example.pennytrack.utils.Constants;
import com.example.pennytrack.utils.CurrencyUtils;
import com.example.pennytrack.utils.DataEvents;
import com.example.pennytrack.utils.DateUtils;
import com.example.pennytrack.utils.UiUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;

public class BudgetFragment extends Fragment {

    private FragmentBudgetBinding b;
    private FinanceRepository repo;
    private BudgetAdapter adapter;
    private int month = DateUtils.currentMonth();
    private int year = DateUtils.currentYear();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle s) {
        b = FragmentBudgetBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        repo = FinanceRepository.get(requireContext());

        adapter = new BudgetAdapter(this::showOptions);
        b.rvBudgets.setLayoutManager(new LinearLayoutManager(requireContext()));
        b.rvBudgets.setAdapter(adapter);
        b.rvBudgets.setNestedScrollingEnabled(false);

        b.btnPrev.setOnClickListener(v -> shift(-1));
        b.btnNext.setOnClickListener(v -> shift(1));
        b.tvMonth.setOnClickListener(v -> MonthYearPicker.show(requireContext(), month, year, (m, y) -> {
            month = m;
            year = y;
            refresh();
        }));
        b.btnAddBudget.setOnClickListener(v ->
                BudgetFormDialog.show(requireContext(), null, month, year));

        DataEvents.get().observe(getViewLifecycleOwner(), x -> refresh());
    }

    private void shift(int delta) {
        int[] r = DateUtils.shiftMonth(month, year, delta);
        month = r[0];
        year = r[1];
        refresh();
    }

    private void refresh() {
        if (b == null) return;
        String uid = repo.uid();
        if (uid == null) return;
        DatabaseHelper db = repo.db();

        b.tvMonth.setText(DateUtils.monthLabel(month, year));

        List<Budget> budgets = db.getBudgets(uid, month, year);
        for (Budget bud : budgets) {
            // spending = debit transactions of that category in the selected month
            bud.spent = db.sumCategoryForMonth(uid, bud.categoryId, month, year);
        }
        adapter.submit(budgets);

        double allocated = db.sumBudgets(uid, month, year);
        double totalExpenses = db.sumForMonth(uid, Constants.TYPE_EXPENSE, month, year);
        double remaining = allocated - totalExpenses;
        double pct = allocated > 0 ? totalExpenses / allocated * 100 : 0;

        b.tvAllocated.setText(CurrencyUtils.format(allocated));
        b.tvSpent.setText(CurrencyUtils.format(totalExpenses));
        b.tvRemaining.setText((remaining < 0 ? "-" : "") + CurrencyUtils.format(Math.abs(remaining)));
        b.tvRemaining.setTextColor(ContextCompat.getColor(requireContext(),
                remaining < 0 ? R.color.accent_red : R.color.accent_green));
        b.tvOverallPct.setText(Math.round(pct) + "%");
        UiUtils.bindProgress(b.progressOverall, pct);

        b.tvCategoryCount.setText(budgets.size() + (budgets.size() == 1 ? " category" : " categories"));
        b.rvBudgets.setVisibility(budgets.isEmpty() ? View.GONE : View.VISIBLE);
        b.tvEmpty.setVisibility(budgets.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void showOptions(Budget bud) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(bud.categoryName + " budget")
                .setItems(new String[]{"Edit budget", "Delete budget"}, (d, which) -> {
                    if (which == 0) {
                        BudgetFormDialog.show(requireContext(), bud, bud.month, bud.year);
                    } else {
                        new MaterialAlertDialogBuilder(requireContext())
                                .setTitle("Delete budget?")
                                .setMessage("Only this month's budget for " + bud.categoryName
                                        + " is removed. Other months are not affected.")
                                .setPositiveButton("Delete", (dd, w) -> repo.deleteBudget(bud))
                                .setNegativeButton("Cancel", null)
                                .show();
                    }
                })
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}
