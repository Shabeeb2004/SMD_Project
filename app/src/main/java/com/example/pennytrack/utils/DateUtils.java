package com.example.pennytrack.utils;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public final class DateUtils {

    private DateUtils() {}

    public static int currentMonth() {
        return Calendar.getInstance().get(Calendar.MONTH); // 0-11
    }

    public static int currentYear() {
        return Calendar.getInstance().get(Calendar.YEAR);
    }

    public static long startOfMonth(int month, int year) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(year, month, 1, 0, 0, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    public static long endOfMonth(int month, int year) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(startOfMonth(month, year));
        c.add(Calendar.MONTH, 1);
        return c.getTimeInMillis() - 1;
    }

    public static long startOfDay(long millis) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(millis);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    public static long endOfDay(long millis) {
        return startOfDay(millis) + 24L * 60 * 60 * 1000 - 1;
    }

    public static int monthOf(long millis) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(millis);
        return c.get(Calendar.MONTH);
    }

    public static int yearOf(long millis) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(millis);
        return c.get(Calendar.YEAR);
    }

    /** Returns {month, year} shifted by delta months (delta may be negative). */
    public static int[] shiftMonth(int month, int year, int delta) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(year, month, 1);
        c.add(Calendar.MONTH, delta);
        return new int[]{c.get(Calendar.MONTH), c.get(Calendar.YEAR)};
    }

    public static String format(long millis) {
        return new SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(new Date(millis));
    }

    public static String formatShort(long millis) {
        return new SimpleDateFormat("MMM d", Locale.getDefault()).format(new Date(millis));
    }

    public static String monthLabel(int month, int year) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(year, month, 1);
        return new SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(c.getTime());
    }

    public static String monthShort(int month) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(2000, month, 1);
        return new SimpleDateFormat("MMM", Locale.getDefault()).format(c.getTime());
    }

    /** "TODAY, NOV 3" / "YESTERDAY, NOV 2" / "OCT 31, 2026" - used as list section headers. */
    public static String dayHeader(long millis) {
        long today = startOfDay(System.currentTimeMillis());
        long day = startOfDay(millis);
        long oneDay = 24L * 60 * 60 * 1000;
        String md = new SimpleDateFormat("MMM d", Locale.getDefault()).format(new Date(millis)).toUpperCase();
        if (day == today) return "TODAY, " + md;
        if (day == today - oneDay) return "YESTERDAY, " + md;
        return new SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(new Date(millis)).toUpperCase();
    }
}
