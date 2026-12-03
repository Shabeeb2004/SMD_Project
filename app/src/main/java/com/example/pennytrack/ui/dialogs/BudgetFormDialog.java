package com.example.pennytrack.ui.dialogs;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.example.pennytrack.R;
import com.example.pennytrack.data.FinanceRepository;
import com.example.pennytrack.databinding.DialogBudgetBinding;
import com.example.pennytrack.models.Budget;
import com.example.pennytrack.models.Category;
import com.example.pennytrack.utils.Constants;
import com.example.pennytrack.utils.DateUtils;
import com.example.pennytrack.utils.UiUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

/** Add or edit a monthly category budget. Only existing expense categories are selectable. */
public final class BudgetFormDialog {

    private BudgetFormDialog() {}

    public static void show(Context ctx, Budget editing, int defaultMonth, int defaultYear) {
        FinanceRepository repo = FinanceRepository.get(ctx);
        DialogBudgetBinding b = DialogBudgetBinding.inflate(LayoutInflater.from(ctx));
        b.tvTitle.setText(editing == null ? "Add budget" : "Edit budget");

        List<Category> cats = repo.categories(Constants.TYPE_EXPENSE);
        List<String> labels = new ArrayList<>();
        labels.add("Select category");
        int select = 0;
        for (int i = 0; i < cats.size(); i++) {
            labels.add(cats.get(i).toString());
            if (editing != null && editing.categoryId.equals(cats.get(i).id)) select = i + 1;
        }
        ArrayAdapter<String> ad = new ArrayAdapter<>(ctx, R.layout.item_spinner, labels);
        ad.setDropDownViewResource(R.layout.item_spinner_dropdown);
        b.spCategory.setAdapter(ad);
        b.spCategory.setSelection(select);

        final int[] period = {editing != null ? editing.month : defaultMonth,
                editing != null ? editing.year : defaultYear};
        b.tvPeriod.setText(DateUtils.monthLabel(period[0], period[1]));

        if (editing != null) {
            b.etAmount.setText(UiUtils.amountText(editing.amount));
            b.spCategory.setEnabled(false);    // category and month are fixed when editing
            b.spCategory.setAlpha(0.6f);
            b.tvPeriod.setAlpha(0.6f);
        } else {
            b.tvPeriod.setOnClickListener(v -> MonthYearPicker.show(ctx, period[0], period[1], (m, y) -> {
                period[0] = m;
                period[1] = y;
                b.tvPeriod.setText(DateUtils.monthLabel(m, y));
            }));
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(ctx).setView(b.getRoot()).create();
        b.btnCancel.setOnClickListener(v -> dialog.dismiss());
        b.btnSave.setOnClickListener(v -> {
            int pos = b.spCategory.getSelectedItemPosition();
            if (pos <= 0) {
                showError(b, "Select an expense category");
                return;
            }
            double amount = UiUtils.parseAmount(b.etAmount.getText().toString());
            if (!(amount > 0)) {
                showError(b, "Enter a budget amount greater than 0");
                return;
            }
            Category cat = cats.get(pos - 1);
            Budget bud = new Budget();
            if (editing != null) bud.id = editing.id;
            bud.categoryId = cat.id;
            bud.categoryName = cat.name;
            bud.categoryIcon = cat.icon;
            bud.amount = amount;
            bud.month = period[0];
            bud.year = period[1];

            String error = repo.saveBudget(bud);
            if (error != null) {
                showError(b, error);
                return;
            }
            Toast.makeText(ctx, "Budget saved", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
        });
        dialog.show();
    }

    private static void showError(DialogBudgetBinding b, String msg) {
        b.tvError.setText(msg);
        b.tvError.setVisibility(View.VISIBLE);
    }
}
