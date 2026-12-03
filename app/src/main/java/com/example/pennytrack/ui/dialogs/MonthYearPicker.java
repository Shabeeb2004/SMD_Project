package com.example.pennytrack.ui.dialogs;

import android.content.Context;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.Spinner;

import com.example.pennytrack.R;
import com.example.pennytrack.utils.DateUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public final class MonthYearPicker {

    public interface Callback {
        void onPicked(int month, int year);
    }

    private MonthYearPicker() {}

    public static void show(Context ctx, int month, int year, Callback cb) {
        String[] months = new String[12];
        for (int i = 0; i < 12; i++) months[i] = DateUtils.monthLabel(i, 2000).split(" ")[0];

        int thisYear = DateUtils.currentYear();
        int firstYear = Math.min(thisYear - 5, year);
        int count = Math.max(thisYear + 2, year) - firstYear + 1;
        String[] years = new String[count];
        for (int i = 0; i < count; i++) years[i] = String.valueOf(firstYear + i);

        Spinner spMonth = makeSpinner(ctx, months);
        Spinner spYear = makeSpinner(ctx, years);
        spMonth.setSelection(month);
        spYear.setSelection(year - firstYear);

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        int pad = (int) (20 * ctx.getResources().getDisplayMetrics().density);
        row.setPadding(pad, pad, pad, 0);
        row.addView(spMonth, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.3f));
        row.addView(spYear, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        final int base = firstYear;
        new MaterialAlertDialogBuilder(ctx)
                .setTitle("Select month and year")
                .setView(row)
                .setPositiveButton("OK", (d, w) ->
                        cb.onPicked(spMonth.getSelectedItemPosition(), base + spYear.getSelectedItemPosition()))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private static Spinner makeSpinner(Context ctx, String[] items) {
        Spinner sp = new Spinner(ctx);
        ArrayAdapter<String> ad = new ArrayAdapter<>(ctx, R.layout.item_spinner, items);
        ad.setDropDownViewResource(R.layout.item_spinner_dropdown);
        sp.setAdapter(ad);
        sp.setPopupBackgroundResource(R.color.card);
        return sp;
    }
}
