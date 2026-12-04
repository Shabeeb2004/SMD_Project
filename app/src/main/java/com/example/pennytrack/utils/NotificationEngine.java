package com.example.pennytrack.utils;

import android.content.Context;

import com.example.pennytrack.data.FinanceRepository;
import com.example.pennytrack.database.DatabaseHelper;
import com.example.pennytrack.models.AppNotification;
import com.example.pennytrack.models.Budget;
import com.example.pennytrack.models.CategoryTotal;
import com.example.pennytrack.sync.CloudSync;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class NotificationEngine {

    private NotificationEngine() {}

    /** Generates any new notifications. Returns how many were created. */
    public static int run(Context ctx) {
        FinanceRepository repo = FinanceRepository.get(ctx);
        String uid = repo.uid();
        if (uid == null) return 0;
        DatabaseHelper db = repo.db();
        CloudSync cloud = new CloudSync(ctx, uid);

        int m = DateUtils.currentMonth(), y = DateUtils.currentYear();
        String monthName = DateUtils.monthLabel(m, y);
        int created = 0;

        // 1) Budget limits: 80 % reached / exceeded
        List<Budget> budgets = db.getBudgets(uid, m, y);
        for (Budget b : budgets) {
            if (b.amount <= 0) continue;
            double spent = db.sumCategoryForMonth(uid, b.categoryId, m, y);
            String suffix = ":" + b.categoryId + ":" + m + ":" + y;
            if (spent > b.amount) {
                created += add(db, cloud, uid, Constants.N_BUDGET_EXCEEDED, "BUDGET_EXCEEDED" + suffix,
                        b.categoryName + " budget exceeded",
                        "You have spent " + CurrencyUtils.format(spent) + " of your "
                                + CurrencyUtils.format(b.amount) + " " + b.categoryName
                                + " budget for " + monthName + ".");
            } else if (spent >= b.amount * Constants.WARNING_THRESHOLD) {
                created += add(db, cloud, uid, Constants.N_BUDGET_80, "BUDGET_80" + suffix,
                        b.categoryName + " budget at " + Math.round(spent / b.amount * 100) + "%",
                        "You have used " + CurrencyUtils.format(spent) + " of "
                                + CurrencyUtils.format(b.amount) + " for " + b.categoryName
                                + " in " + monthName + ".");
            }
        }

        // 2) Reminder to set monthly budgets
        if (budgets.isEmpty()) {
            created += add(db, cloud, uid, Constants.N_REMINDER, "REMINDER:" + m + ":" + y,
                    "Set your budgets for " + monthName,
                    "You have not set any category budgets for " + monthName
                            + ". Open the Budgets tab to set your spending limits.");
        }

        // 3) Insights: significant increase compared with previous month
        int[] prev = DateUtils.shiftMonth(m, y, -1);
        List<CategoryTotal> now = db.getCategoryTotals(uid, Constants.TYPE_EXPENSE,
                DateUtils.startOfMonth(m, y), DateUtils.endOfMonth(m, y));
        List<CategoryTotal> before = db.getCategoryTotals(uid, Constants.TYPE_EXPENSE,
                DateUtils.startOfMonth(prev[0], prev[1]), DateUtils.endOfMonth(prev[0], prev[1]));
        Map<String, Double> prevMap = new HashMap<>();
        for (CategoryTotal t : before) prevMap.put(t.categoryId, t.total);

        for (CategoryTotal t : now) {
            Double p = prevMap.get(t.categoryId);
            if (p == null || p <= 0) continue;
            if (t.total >= p * (1 + Constants.INSIGHT_INCREASE_RATIO)) {
                long inc = Math.round((t.total - p) / p * 100);
                created += add(db, cloud, uid, Constants.N_INSIGHT,
                        "INSIGHT:" + t.categoryId + ":" + m + ":" + y,
                        t.categoryName + " spending is up " + inc + "%",
                        "You spent " + CurrencyUtils.format(t.total) + " on " + t.categoryName
                                + " so far in " + monthName + ", compared with "
                                + CurrencyUtils.format(p) + " in "
                                + DateUtils.monthLabel(prev[0], prev[1]) + ".");
            }
        }

        if (created > 0) DataEvents.notifyChanged();
        return created;
    }

    private static int add(DatabaseHelper db, CloudSync cloud, String uid, String type, String key,
                           String title, String message) {
        AppNotification n = new AppNotification();
        n.id = UUID.randomUUID().toString();
        n.userId = uid;
        n.type = type;
        n.key = key;
        n.title = title;
        n.message = message;
        n.read = false;
        n.createdAt = System.currentTimeMillis();
        if (db.insertNotificationIfAbsent(n)) {
            cloud.push(n);
            return 1;
        }
        return 0;
    }
}
