package com.example.pennytrack.data;

import android.content.Context;
import android.text.TextUtils;

import com.example.pennytrack.database.DatabaseHelper;
import com.example.pennytrack.models.AppNotification;
import com.example.pennytrack.models.Budget;
import com.example.pennytrack.models.Category;
import com.example.pennytrack.models.Transaction;
import com.example.pennytrack.models.UserProfile;
import com.example.pennytrack.sync.CloudSync;
import com.example.pennytrack.utils.Constants;
import com.example.pennytrack.utils.DataEvents;
import com.example.pennytrack.utils.DateUtils;
import com.example.pennytrack.utils.NotificationEngine;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.List;
import java.util.UUID;

public class FinanceRepository {

    private static FinanceRepository instance;

    private final Context ctx;
    private final DatabaseHelper db;

    public static synchronized FinanceRepository get(Context c) {
        if (instance == null) instance = new FinanceRepository(c.getApplicationContext());
        return instance;
    }

    private FinanceRepository(Context ctx) {
        this.ctx = ctx;
        this.db = DatabaseHelper.getInstance(ctx);
    }

    public DatabaseHelper db() { return db; }

    public String uid() {
        FirebaseUser u = FirebaseAuth.getInstance().getCurrentUser();
        return u == null ? null : u.getUid();
    }

    private CloudSync cloud() {
        String u = uid();
        return u == null ? null : new CloudSync(ctx, u);
    }

    public UserProfile profile() {
        String u = uid();
        return u == null ? null : db.getUser(u);
    }

    public String accountName() {
        UserProfile p = profile();
        return (p == null || TextUtils.isEmpty(p.accountName)) ? "Main Account" : p.accountName;
    }

    // ------------------------------------------------------------ setup
    /** Makes sure a profile and default categories exist locally (e.g. after first login). */
    public void ensureLocalSetup() {
        String uid = uid();
        if (uid == null) return;
        CloudSync c = cloud();
        if (db.getUser(uid) == null) {
            FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
            String email = fu != null && fu.getEmail() != null ? fu.getEmail() : "";
            String name = email.contains("@") ? email.substring(0, email.indexOf('@')) : "User";
            UserProfile p = new UserProfile(uid, name, email, "", 0, "Main Account");
            db.saveUser(p);
            if (c != null) c.pushProfile(p);
        }
        if (db.getAllCategories(uid).isEmpty()) seedDefaultCategories();
    }

    public void seedDefaultCategories() {
        String uid = uid();
        if (uid == null) return;
        CloudSync c = cloud();
        for (String[] d : Constants.DEFAULT_EXPENSE_CATEGORIES) addCategoryRaw(uid, d[0], d[1], Constants.TYPE_EXPENSE, 0, c);
        for (String[] d : Constants.DEFAULT_INCOME_CATEGORIES) addCategoryRaw(uid, d[0], d[1], Constants.TYPE_INCOME, 0, c);
    }

    private Category addCategoryRaw(String uid, String name, String icon, String type, double budget, CloudSync c) {
        Category cat = new Category();
        cat.id = UUID.randomUUID().toString();
        cat.userId = uid;
        cat.name = name.trim();
        cat.icon = icon;
        cat.type = type;
        cat.budget = budget;
        cat.createdAt = System.currentTimeMillis();
        db.saveCategory(cat);
        if (c != null) c.push(cat);
        return cat;
    }

    // ------------------------------------------------------------ categories
    public List<Category> categories(String type) {
        return db.getCategories(uid(), type);
    }

    /** Returns null if a category with that name already exists. */
    public Category createCategory(String name, String icon, String type, double budget) {
        String uid = uid();
        if (uid == null || db.categoryExists(uid, type, name)) return null;
        CloudSync c = cloud();
        Category cat = addCategoryRaw(uid, name, icon, type, budget, c);

        if (Constants.TYPE_EXPENSE.equals(type) && budget > 0) {
            Budget b = new Budget();
            b.id = UUID.randomUUID().toString();
            b.userId = uid;
            b.categoryId = cat.id;
            b.categoryName = cat.name;
            b.categoryIcon = cat.icon;
            b.amount = budget;
            b.month = DateUtils.currentMonth();
            b.year = DateUtils.currentYear();
            db.saveBudget(b);
            if (c != null) c.push(b);
        }
        afterChange();
        return cat;
    }

    // ------------------------------------------------------------ transactions
    public void saveTransaction(Transaction t) {
        String uid = uid();
        if (uid == null) return;
        if (t.id == null) {
            t.id = UUID.randomUUID().toString();
            t.createdAt = System.currentTimeMillis();
        }
        t.userId = uid;
        db.saveTransaction(t);
        CloudSync c = cloud();
        if (c != null) c.push(t);
        afterChange();
    }

    public void deleteTransaction(Transaction t) {
        db.deleteTransaction(t.id);
        CloudSync c = cloud();
        if (c != null) c.deleteTransaction(t.id);
        afterChange();
    }

    // ------------------------------------------------------------ budgets
    public Budget findBudget(String categoryId, int month, int year) {
        return db.getBudget(uid(), categoryId, month, year);
    }

    /** Returns an error message, or null when saved. Enforces one budget per category per month. */
    public String saveBudget(Budget b) {
        String uid = uid();
        if (uid == null) return "Not signed in";
        Budget existing = db.getBudget(uid, b.categoryId, b.month, b.year);
        if (existing != null && (b.id == null || !existing.id.equals(b.id))) {
            return "A budget for " + b.categoryName + " already exists for "
                    + DateUtils.monthLabel(b.month, b.year) + ". Edit it instead.";
        }
        if (b.id == null) b.id = UUID.randomUUID().toString();
        b.userId = uid;
        db.saveBudget(b);
        CloudSync c = cloud();
        if (c != null) c.push(b);
        afterChange();
        return null;
    }

    public void deleteBudget(Budget b) {
        db.deleteBudget(b.id);
        CloudSync c = cloud();
        if (c != null) c.deleteBudget(b.id);
        afterChange();
    }

    // ------------------------------------------------------------ notifications
    public void markNotificationRead(AppNotification n, boolean read) {
        db.markNotificationRead(n.id, read);
        n.read = read;
        CloudSync c = cloud();
        if (c != null) c.push(n);
        DataEvents.notifyChanged();
    }

    public void markAllNotificationsRead() {
        String uid = uid();
        if (uid == null) return;
        db.markAllNotificationsRead(uid);
        CloudSync c = cloud();
        if (c != null) for (AppNotification n : db.getNotifications(uid)) c.push(n);
        DataEvents.notifyChanged();
    }

    public void deleteNotification(AppNotification n) {
        db.deleteNotification(n.id);
        CloudSync c = cloud();
        if (c != null) c.deleteNotification(n.id);
        DataEvents.notifyChanged();
    }

    // ------------------------------------------------------------ common
    private void afterChange() {
        NotificationEngine.run(ctx);
        DataEvents.notifyChanged();
    }
}
