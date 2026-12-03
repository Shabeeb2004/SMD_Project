package com.example.pennytrack.ui.common;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.pennytrack.R;
import com.example.pennytrack.data.FinanceRepository;
import com.example.pennytrack.database.DatabaseHelper;
import com.example.pennytrack.databinding.FragmentTransactionsBinding;
import com.example.pennytrack.models.Category;
import com.example.pennytrack.models.Transaction;
import com.example.pennytrack.models.TransactionFilter;
import com.example.pennytrack.ui.adapters.TransactionAdapter;
import com.example.pennytrack.ui.dialogs.MonthYearPicker;
import com.example.pennytrack.ui.dialogs.TransactionDetailDialog;
import com.example.pennytrack.ui.dialogs.TransactionFormDialog;
import com.example.pennytrack.utils.Constants;
import com.example.pennytrack.utils.CurrencyUtils;
import com.example.pennytrack.utils.DataEvents;
import com.example.pennytrack.utils.DateUtils;
import com.example.pennytrack.utils.UiUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public abstract class TransactionListFragment extends Fragment {

    protected abstract String getType();

    private FragmentTransactionsBinding b;
    private FinanceRepository repo;
    private TransactionAdapter adapter;
    private boolean expense;

    // Active filters
    private String query = "";
    private Category filterCategory;
    private int[] filterMonth;       // {month, year}
    private Long filterDay;
    private int sort = TransactionFilter.SORT_DATE_DESC;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle s) {
        b = FragmentTransactionsBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        repo = FinanceRepository.get(requireContext());
        expense = Constants.TYPE_EXPENSE.equals(getType());

        b.tvTitle.setText(expense ? "Expenses" : "Income");
        b.tvSubtitle.setText(expense ? "Know where your money goes." : "Track money coming in.");
        b.tvSummaryLabel.setText(expense ? "Total spent this month" : "Total income this month");
        b.tvSummaryAmount.setTextColor(ContextCompat.getColor(requireContext(),
                expense ? R.color.accent_red : R.color.accent_green));
        b.groupBudget.setVisibility(expense ? View.VISIBLE : View.GONE);
        b.btnAdd.setText(expense ? "＋  Add expense" : "＋  Add income");
        b.etSearch.setHint(expense ? "Search expenses..." : "Search income...");
        b.tvEmpty.setText(expense ? "No expenses found." : "No income found.");

        adapter = new TransactionAdapter(true, t -> TransactionDetailDialog.show(requireContext(), t));
        b.rvTransactions.setLayoutManager(new LinearLayoutManager(requireContext()));
        b.rvTransactions.setAdapter(adapter);
        b.rvTransactions.setNestedScrollingEnabled(false);

        b.btnAdd.setOnClickListener(v -> TransactionFormDialog.show(requireContext(), getType(), null));

        b.etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int c, int d) { }
            @Override public void onTextChanged(CharSequence s, int a, int c, int d) { }
            @Override public void afterTextChanged(Editable s) {
                query = s.toString();
                load();
            }
        });

        b.btnSort.setOnClickListener(v -> showSortDialog());
        b.chipAll.setOnClickListener(v -> clearFilters());
        b.chipCategory.setOnClickListener(v -> showCategoryDialog());
        b.chipMonth.setOnClickListener(v -> showMonthPicker());
        b.chipDate.setOnClickListener(v -> showDatePicker());

        DataEvents.get().observe(getViewLifecycleOwner(), x -> load());
    }

    // ------------------------------------------------------------ filters
    private void clearFilters() {
        filterCategory = null;
        filterMonth = null;
        filterDay = null;
        sort = TransactionFilter.SORT_DATE_DESC;
        if (b.etSearch.getText().length() > 0) {
            b.etSearch.setText("");   // triggers load()
        } else {
            load();
        }
    }

    private void showSortDialog() {
        String[] items = {"Newest first", "Oldest first", "High to low", "Low to high"};
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Sort by")
                .setSingleChoiceItems(items, sort, (d, which) -> {
                    sort = which;
                    d.dismiss();
                    load();
                })
                .show();
    }

    private void showCategoryDialog() {
        List<Category> cats = repo.categories(getType());
        List<String> names = new ArrayList<>();
        names.add("All categories");
        for (Category c : cats) names.add(c.toString());
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Filter by category")
                .setItems(names.toArray(new String[0]), (d, which) -> {
                    filterCategory = which == 0 ? null : cats.get(which - 1);
                    load();
                })
                .show();
    }

    private void showMonthPicker() {
        int m = filterMonth != null ? filterMonth[0] : DateUtils.currentMonth();
        int y = filterMonth != null ? filterMonth[1] : DateUtils.currentYear();
        MonthYearPicker.show(requireContext(), m, y, (mm, yy) -> {
            filterMonth = new int[]{mm, yy};
            filterDay = null;
            load();
        });
    }

    private void showDatePicker() {
        Calendar c = Calendar.getInstance();
        if (filterDay != null) c.setTimeInMillis(filterDay);
        new DatePickerDialog(requireContext(), R.style.Theme_PennyTrack_DatePicker, (v, y, m, d) -> {
            Calendar n = Calendar.getInstance();
            n.set(y, m, d, 12, 0, 0);
            filterDay = n.getTimeInMillis();
            filterMonth = null;
            load();
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void styleChip(TextView tv, boolean active, String text) {
        tv.setText(text);
        tv.setBackgroundResource(active ? R.drawable.bg_chip_selected : R.drawable.bg_chip);
        tv.setTextColor(ContextCompat.getColor(requireContext(),
                active ? R.color.on_accent : R.color.text_primary));
    }

    private void updateChips() {
        boolean none = filterCategory == null && filterMonth == null && filterDay == null
                && query.trim().isEmpty() && sort == TransactionFilter.SORT_DATE_DESC;
        styleChip(b.chipAll, none, "All");
        styleChip(b.chipCategory, filterCategory != null,
                filterCategory != null ? filterCategory.name : "Category ▾");
        styleChip(b.chipMonth, filterMonth != null,
                filterMonth != null ? DateUtils.monthShort(filterMonth[0]) + " " + filterMonth[1] : "Month ▾");
        styleChip(b.chipDate, filterDay != null,
                filterDay != null ? DateUtils.format(filterDay) : "Date ▾");
    }

    // ------------------------------------------------------------ data
    private void load() {
        if (b == null) return;
        String uid = repo.uid();
        if (uid == null) return;
        DatabaseHelper db = repo.db();

        TransactionFilter f = new TransactionFilter(getType());
        f.query = query;
        if (filterCategory != null) f.categoryId = filterCategory.id;
        if (filterDay != null) {
            f.startMillis = DateUtils.startOfDay(filterDay);
            f.endMillis = DateUtils.endOfDay(filterDay);
        } else if (filterMonth != null) {
            f.startMillis = DateUtils.startOfMonth(filterMonth[0], filterMonth[1]);
            f.endMillis = DateUtils.endOfMonth(filterMonth[0], filterMonth[1]);
        }
        f.sort = sort;

        List<Transaction> list = db.getTransactions(uid, f);
        adapter.setShowHeaders(sort <= TransactionFilter.SORT_DATE_ASC); // date headers only when sorted by date
        adapter.submit(list);

        double total = 0;
        for (Transaction t : list) total += t.amount;
        b.tvFilteredTotal.setText("Filtered total: " + CurrencyUtils.format(total)
                + "  •  " + list.size() + (list.size() == 1 ? " transaction" : " transactions"));
        b.rvTransactions.setVisibility(list.isEmpty() ? View.GONE : View.VISIBLE);
        b.tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);

        bindSummary(db, uid);
        updateChips();
    }

    private void bindSummary(DatabaseHelper db, String uid) {
        int m = DateUtils.currentMonth(), y = DateUtils.currentYear();
        double monthTotal = db.sumForMonth(uid, getType(), m, y);
        b.tvSummaryAmount.setText(CurrencyUtils.format(monthTotal));
        if (!expense) return;

        double budget = db.sumBudgets(uid, m, y);
        double remaining = budget - monthTotal;
        double pct = budget > 0 ? monthTotal / budget * 100 : 0;
        b.tvBudgetVal.setText(budget > 0 ? CurrencyUtils.format(budget) : "Not set");
        if (budget > 0) {
            long left = Math.round(Math.max(0, 100 - pct));
            b.tvRemainingLabel.setText("Remaining (" + left + "% left)");
            b.tvRemainingVal.setText((remaining < 0 ? "-" : "") + CurrencyUtils.format(Math.abs(remaining)));
            b.tvRemainingVal.setTextColor(ContextCompat.getColor(requireContext(),
                    remaining < 0 ? R.color.accent_red : R.color.accent_green));
            b.tvUtil.setText(Math.round(pct) + "% utilized");
        } else {
            b.tvRemainingLabel.setText("Remaining");
            b.tvRemainingVal.setText("—");
            b.tvRemainingVal.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
            b.tvUtil.setText("Set a monthly budget in the Budgets tab");
        }
        UiUtils.bindProgress(b.progressBudget, pct);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}
