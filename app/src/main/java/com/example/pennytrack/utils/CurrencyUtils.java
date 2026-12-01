package com.example.pennytrack.utils;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public final class CurrencyUtils {

    private CurrencyUtils() {}

    private static DecimalFormat df(String pattern) {
        return new DecimalFormat(pattern, DecimalFormatSymbols.getInstance(Locale.US));
    }

    /** 34200 -> "Rs. 34,200"  |  1250.5 -> "Rs. 1,250.5" */
    public static String format(double value) {
        String pattern = value == Math.floor(value) ? "#,##0" : "#,##0.##";
        return "Rs. " + df(pattern).format(value);
    }

    /** "+Rs. 5,000" for income, "-Rs. 2,400" for expense. */
    public static String signed(double value, boolean income) {
        return (income ? "+" : "-") + format(value);
    }

    /** 34200 -> "34.2k" (used in charts). */
    public static String compact(double value) {
        if (Math.abs(value) >= 1000) {
            return String.format(Locale.US, "%.1fk", value / 1000.0);
        }
        return String.format(Locale.US, "%.0f", value);
    }
}
