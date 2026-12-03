package com.example.pennytrack.ui.dialogs;

import android.app.DatePickerDialog;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.example.pennytrack.R;
import com.example.pennytrack.data.FinanceRepository;
import com.example.pennytrack.databinding.DialogTransactionBinding;
import com.example.pennytrack.models.Budget;
import com.example.pennytrack.models.Category;
import com.example.pennytrack.models.Transaction;
import com.example.pennytrack.utils.Constants;
import com.example.pennytrack.utils.CurrencyUtils;
import com.example.pennytrack.utils.DateUtils;
import com.example.pennytrack.utils.UiUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/** Add / edit form for both expenses and income. */
public final class TransactionFormDialog {

    private final Context ctx;
    private final String type;
    private final Transaction editing;
    private final FinanceRepository repo;
    private final boolean expense;

    private DialogTransactionBinding b;
    private AlertDialog dialog;
    private List<Category> categories = new ArrayList<>();
    private int lastPos = 0;
    private long dateMillis;

    public static void show(Context ctx, String type, Transaction editing) {
        new TransactionFormDialog(ctx, type, editing).open();
    }

    private TransactionFormDialog(Context ctx, String type, Transaction editing) {
        this.ctx = ctx;
        this.type = type;
        this.editing = editing;
        this.repo = FinanceRepository.get(ctx);
        this.expense = Constants.TYPE_EXPENSE.equals(type);
    }

    private void open() {
        b = DialogTransactionBinding.inflate(LayoutInflater.from(ctx));
        b.tvTitle.setText((editing == null ? "Add " : "Edit ") + (expense ? "Expense" : "Income"));

        String account = editing != null && editing.accountName != null && !editing.accountName.isEmpty()
                ? editing.accountName : repo.accountName();
        b.etAccount.setText(account);

        dateMillis = editing != null ? editing.date : System.currentTimeMillis();
        updateDateText();

        if (editing != null) {
            b.etAmount.setText(UiUtils.amountText(editing.amount));
            b.etDescription.setText(editing.description);
        }

        loadCategories(editing != null ? editing.categoryId : null);

        b.spCategory.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                if (pos == categories.size() + 1) {
                    // "+ Create new category"
                    b.spCategory.setSelection(lastPos);
                    CategoryDialog.show(ctx, type, created -> {
                        if (created != null) loadCategories(created.id);
                    });
                    return;
                }
                lastPos = pos;
                b.tvCategoryError.setVisibility(View.GONE);
                updateBudgetCard();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });

        b.tvDate.setOnClickListener(v -> pickDate());
        b.btnCancel.setOnClickListener(v -> dialog.dismiss());
        b.btnSave.setOnClickListener(v -> save());

        dialog = new MaterialAlertDialogBuilder(ctx).setView(b.getRoot()).create();
        dialog.show();
    }

    // ------------------------------------------------------------ categories
    private void loadCategories(String selectId) {
        categories = repo.categories(type);
        List<String> labels = new ArrayList<>();
        labels.add("Select category");
        int select = 0;
        for (int i = 0; i < categories.size(); i++) {
            labels.add(categories.get(i).toString());
            if (selectId != null && selectId.equals(categories.get(i).id)) select = i + 1;
        }
        labels.add("＋  Create new category");

        ArrayAdapter<String> ad = new ArrayAdapter<>(ctx, R.layout.item_spinner, labels);
        ad.setDropDownViewResource(R.layout.item_spinner_dropdown);
        b.spCategory.setAdapter(ad);
        lastPos = select;
        b.spCategory.setSelection(select);
        updateBudgetCard();
    }

    private Category selectedCategory() {
        int pos = b.spCategory.getSelectedItemPosition();
        if (pos <= 0 || pos > categories.size()) return null;
        return categories.get(pos - 1);
    }

    // ------------------------------------------------------------ date
    private void pickDate() {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(dateMillis);
        new DatePickerDialog(ctx, R.style.Theme_PennyTrack_DatePicker, (view, y, m, d) -> {
            Calendar n = Calendar.getInstance();
            n.set(y, m, d, 12, 0, 0);
            dateMillis = n.getTimeInMillis();
            updateDateText();
            updateBudgetCard();
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void updateDateText() {
        b.tvDate.setText(DateUtils.format(dateMillis));
    }

    // ------------------------------------------------------------ budget card (expenses only)
    private double previousSpent(Category cat, int month, int year) {
        double spent = repo.db().sumCategoryForMonth(repo.uid(), cat.id, month, year);
        if (editing != null && cat.id.equals(editing.categoryId)
                && DateUtils.monthOf(editing.date) == month && DateUtils.yearOf(editing.date) == year) {
            spent -= editing.amount; // do not count the transaction being edited twice
        }
        return Math.max(0, spent);
    }

    private void updateBudgetCard() {
        Category cat = selectedCategory();
        if (!expense || cat == null) {
            b.cardBudget.setVisibility(View.GONE);   // no category -> no budget shown
            return;
        }
        int m = DateUtils.monthOf(dateMillis), y = DateUtils.yearOf(dateMillis);
        Budget bud = repo.findBudget(cat.id, m, y);
        b.cardBudget.setVisibility(View.VISIBLE);
        b.tvBudgetTitle.setText("Monthly " + cat.name + " budget");

        if (bud == null) {
            b.tvBudgetValue.setText("Not set");
            b.progressBudget.setVisibility(View.GONE);
            b.tvBudgetUtil.setText("No budget for " + DateUtils.monthLabel(m, y));
            b.tvBudgetRemaining.setText("");
            return;
        }
        double spent = previousSpent(cat, m, y);
        double pct = bud.amount > 0 ? spent / bud.amount * 100 : 0;
        double remaining = bud.amount - spent;
        b.progressBudget.setVisibility(View.VISIBLE);
        b.tvBudgetValue.setText(CurrencyUtils.format(spent) + " / " + CurrencyUtils.format(bud.amount));
        UiUtils.bindProgress(b.progressBudget, pct);
        b.tvBudgetUtil.setText(Math.round(pct) + "% utilized");
        b.tvBudgetRemaining.setText(remaining >= 0
                ? CurrencyUtils.format(remaining) + " left"
                : CurrencyUtils.format(-remaining) + " over");
        b.tvBudgetRemaining.setTextColor(ContextCompat.getColor(ctx,
                remaining >= 0 ? R.color.accent_green : R.color.accent_red));
    }

    // ------------------------------------------------------------ save
    private void save() {
        boolean valid = true;

        double amount = UiUtils.parseAmount(b.etAmount.getText().toString());
        if (!(amount > 0)) {
            b.tvAmountError.setText("Enter an amount greater than 0");
            b.tvAmountError.setVisibility(View.VISIBLE);
            valid = false;
        } else {
            b.tvAmountError.setVisibility(View.GONE);
        }

        Category cat = selectedCategory();
        if (cat == null) {
            b.tvCategoryError.setVisibility(View.VISIBLE);
            valid = false;
        }
        if (!valid) return;

        Transaction t = new Transaction();
        if (editing != null) {
            t.id = editing.id;
            t.createdAt = editing.createdAt;
        }
        t.type = type;
        t.amount = amount;
        t.description = b.etDescription.getText().toString().trim();
        t.categoryId = cat.id;
        t.categoryName = cat.name;
        t.categoryIcon = cat.icon;
        t.accountName = b.etAccount.getText().toString();
        t.date = dateMillis;

        if (expense) {
            int m = DateUtils.monthOf(t.date), y = DateUtils.yearOf(t.date);
            Budget bud = repo.findBudget(cat.id, m, y);
            if (bud != null) {
                double previous = previousSpent(cat, m, y);
                double resulting = previous + amount;
                if (resulting > bud.amount) {
                    BudgetWarningDialog.show(ctx, cat.name, bud.amount, previous, resulting,
                            new BudgetWarningDialog.Listener() {
                                @Override
                                public void onChangeBudget(double newBudget) {
                                    bud.amount = newBudget;
                                    repo.saveBudget(bud);
                                    commit(t);
                                }

                                @Override
                                public void onProceed() {
                                    commit(t);
                                }

                                @Override
                                public void onCancel() {
                                    dialog.dismiss(); // discard the pending transaction
                                }
                            });
                    return;
                }
            }
        }
        commit(t);
    }

    private void commit(Transaction t) {
        repo.saveTransaction(t);
        Toast.makeText(ctx, expense ? "Expense saved" : "Income saved", Toast.LENGTH_SHORT).show();
        dialog.dismiss();
    }
}
