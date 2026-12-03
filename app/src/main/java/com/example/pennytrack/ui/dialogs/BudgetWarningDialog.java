package com.example.pennytrack.ui.dialogs;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;

import androidx.appcompat.app.AlertDialog;

import com.example.pennytrack.databinding.DialogChangeBudgetBinding;
import com.example.pennytrack.utils.CurrencyUtils;
import com.example.pennytrack.utils.UiUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public final class BudgetWarningDialog {

    public interface Listener {
        void onChangeBudget(double newBudget);
        void onProceed();
        void onCancel();
    }

    private BudgetWarningDialog() {}

    public static void show(Context ctx, String category, double budget, double previous,
                            double resulting, Listener l) {
        String msg = "This expense pushes your " + category + " spending over its monthly budget.\n\n"
                + "Budget: " + CurrencyUtils.format(budget) + "\n"
                + "Spent so far: " + CurrencyUtils.format(previous) + "\n"
                + "After this expense: " + CurrencyUtils.format(resulting) + "\n"
                + "Over by: " + CurrencyUtils.format(resulting - budget);

        new MaterialAlertDialogBuilder(ctx)
                .setTitle("Budget limit exceeded")
                .setMessage(msg)
                .setCancelable(false)
                .setPositiveButton("Change Budget", (d, w) ->
                        promptNewBudget(ctx, category, budget, previous, resulting, l))
                .setNeutralButton("Proceed Anyway", (d, w) -> l.onProceed())
                .setNegativeButton("Cancel", (d, w) -> l.onCancel())
                .show();
    }

    private static void promptNewBudget(Context ctx, String category, double budget, double previous,
                                        double resulting, Listener l) {
        DialogChangeBudgetBinding b = DialogChangeBudgetBinding.inflate(LayoutInflater.from(ctx));
        b.tvInfo.setText("Current " + category + " budget: " + CurrencyUtils.format(budget)
                + "\nAfter this expense you will have spent " + CurrencyUtils.format(resulting) + ".");
        b.etNewBudget.setText(UiUtils.amountText(Math.ceil(resulting)));

        AlertDialog dialog = new MaterialAlertDialogBuilder(ctx)
                .setTitle("Increase budget")
                .setView(b.getRoot())
                .setCancelable(false)
                .setPositiveButton("Save budget", null)
                .setNegativeButton("Back", (d, w) -> show(ctx, category, budget, previous, resulting, l))
                .create();
        dialog.show();

        // Override the click so the dialog stays open when the input is invalid
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            double nb = UiUtils.parseAmount(b.etNewBudget.getText().toString());
            if (nb <= budget) {
                b.tvError.setText("New budget must be higher than " + CurrencyUtils.format(budget));
                b.tvError.setVisibility(View.VISIBLE);
                return;
            }
            dialog.dismiss();
            l.onChangeBudget(nb);
        });
    }
}
