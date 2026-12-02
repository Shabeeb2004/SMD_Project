package com.example.pennytrack.utils;

import android.content.Context;
import android.content.res.ColorStateList;
import android.widget.ProgressBar;

import androidx.core.content.ContextCompat;

import com.example.pennytrack.R;

public final class UiUtils {
    private UiUtils() {}

    public static int colorForPercent(Context c, double pct) {
        if (pct > 100) return ContextCompat.getColor(c, R.color.accent_red);
        if (pct >= 80) return ContextCompat.getColor(c, R.color.warning);
        return ContextCompat.getColor(c, R.color.accent_green);
    }

    public static void bindProgress(ProgressBar bar, double pct) {
        bar.setProgress((int) Math.min(100, Math.max(0, Math.round(pct))));
        bar.setProgressTintList(ColorStateList.valueOf(colorForPercent(bar.getContext(), pct)));
    }

    /** Returns the parsed amount, or -1 when the text is not a valid number. */
    public static double parseAmount(String s) {
        if (s == null) return -1;
        try {
            double v = Double.parseDouble(s.trim().replace(",", ""));
            if (Double.isNaN(v) || Double.isInfinite(v) || v > 1e12) return -1;
            return v;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    public static String amountText(double v) {
        return v == Math.floor(v) ? String.valueOf((long) v) : String.valueOf(v);
    }
}
