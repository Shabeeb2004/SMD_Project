package com.example.pennytrack.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.pennytrack.models.AppNotification;
import com.example.pennytrack.models.Budget;
import com.example.pennytrack.models.Category;
import com.example.pennytrack.models.CategoryTotal;
import com.example.pennytrack.models.Transaction;
import com.example.pennytrack.models.TransactionFilter;
import com.example.pennytrack.models.UserProfile;

import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "pennytrack.db";
    private static final int DB_VERSION = 1;

    public static final String T_USERS = "users";
    public static final String T_CATEGORIES = "categories";
    public static final String T_TRANSACTIONS = "transactions";
    public static final String T_BUDGETS = "budgets";
    public static final String T_NOTIFICATIONS = "notifications";

    private static DatabaseHelper instance;

    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    private DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    // ------------------------------------------------------------------ schema

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + T_USERS + " ("
                + "uid TEXT PRIMARY KEY, name TEXT, email TEXT, gender TEXT, "
                + "age INTEGER, account_name TEXT)");

        db.execSQL("CREATE TABLE " + T_CATEGORIES + " ("
                + "id TEXT PRIMARY KEY, user_id TEXT NOT NULL, name TEXT NOT NULL, "
                + "icon TEXT, type TEXT NOT NULL, budget REAL DEFAULT 0, created_at INTEGER)");
        db.execSQL("CREATE UNIQUE INDEX idx_cat_unique ON " + T_CATEGORIES
                + " (user_id, type, name COLLATE NOCASE)");

        db.execSQL("CREATE TABLE " + T_TRANSACTIONS + " ("
                + "id TEXT PRIMARY KEY, user_id TEXT NOT NULL, type TEXT NOT NULL, "
                + "amount REAL NOT NULL, description TEXT, category_id TEXT, "
                + "category_name TEXT, category_icon TEXT, account_name TEXT, "
                + "date INTEGER NOT NULL, created_at INTEGER)");
        db.execSQL("CREATE INDEX idx_tx_user_type_date ON " + T_TRANSACTIONS
                + " (user_id, type, date)");

        db.execSQL("CREATE TABLE " + T_BUDGETS + " ("
                + "id TEXT PRIMARY KEY, user_id TEXT NOT NULL, category_id TEXT NOT NULL, "
                + "category_name TEXT, category_icon TEXT, amount REAL NOT NULL, "
                + "month INTEGER NOT NULL, year INTEGER NOT NULL)");
        // A category can only have ONE budget per month
        db.execSQL("CREATE UNIQUE INDEX idx_budget_unique ON " + T_BUDGETS
                + " (user_id, category_id, month, year)");

        db.execSQL("CREATE TABLE " + T_NOTIFICATIONS + " ("
                + "id TEXT PRIMARY KEY, user_id TEXT NOT NULL, title TEXT, message TEXT, "
                + "type TEXT, notif_key TEXT, is_read INTEGER DEFAULT 0, created_at INTEGER)");
        db.execSQL("CREATE UNIQUE INDEX idx_notif_unique ON " + T_NOTIFICATIONS
                + " (user_id, notif_key)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + T_NOTIFICATIONS);
        db.execSQL("DROP TABLE IF EXISTS " + T_BUDGETS);
        db.execSQL("DROP TABLE IF EXISTS " + T_TRANSACTIONS);
        db.execSQL("DROP TABLE IF EXISTS " + T_CATEGORIES);
        db.execSQL("DROP TABLE IF EXISTS " + T_USERS);
        onCreate(db);
    }

    // ------------------------------------------------------------------ cursor helpers

    private static String str(Cursor c, String col) {
        return c.getString(c.getColumnIndexOrThrow(col));
    }

    private static double dbl(Cursor c, String col) {
        return c.getDouble(c.getColumnIndexOrThrow(col));
    }

    private static long lng(Cursor c, String col) {
        return c.getLong(c.getColumnIndexOrThrow(col));
    }

    private static int intg(Cursor c, String col) {
        return c.getInt(c.getColumnIndexOrThrow(col));
    }

    /** Runs several writes atomically (used by cloud sync). */
    public void runInTransaction(Runnable work) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            work.run();
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    // ================================================================== USERS

    public void saveUser(UserProfile u) {
        ContentValues v = new ContentValues();
        v.put("uid", u.uid);
        v.put("name", u.name);
        v.put("email", u.email);
        v.put("gender", u.gender);
        v.put("age", u.age);
        v.put("account_name", u.accountName);
        getWritableDatabase().insertWithOnConflict(T_USERS, null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public UserProfile getUser(String uid) {
        try (Cursor c = getReadableDatabase().query(T_USERS, null, "uid=?", new String[]{uid},
                null, null, null)) {
            if (!c.moveToFirst()) return null;
            UserProfile u = new UserProfile();
            u.uid = str(c, "uid");
            u.name = str(c, "name");
            u.email = str(c, "email");
            u.gender = str(c, "gender");
            u.age = intg(c, "age");
            u.accountName = str(c, "account_name");
            return u;
        }
    }

    // ================================================================== CATEGORIES

    public boolean saveCategory(Category cat) {
        ContentValues v = new ContentValues();
        v.put("id", cat.id);
        v.put("user_id", cat.userId);
        v.put("name", cat.name);
        v.put("icon", cat.icon);
        v.put("type", cat.type);
        v.put("budget", cat.budget);
        v.put("created_at", cat.createdAt);
        return getWritableDatabase().insertWithOnConflict(T_CATEGORIES, null, v,
                SQLiteDatabase.CONFLICT_REPLACE) != -1;
    }

    public boolean categoryExists(String uid, String type, String name) {
        try (Cursor c = getReadableDatabase().query(T_CATEGORIES, new String[]{"id"},
                "user_id=? AND type=? AND name=? COLLATE NOCASE",
                new String[]{uid, type, name.trim()}, null, null, null)) {
            return c.moveToFirst();
        }
    }

    public List<Category> getCategories(String uid, String type) {
        List<Category> list = new ArrayList<>();
        try (Cursor c = getReadableDatabase().query(T_CATEGORIES, null,
                "user_id=? AND type=?", new String[]{uid, type},
                null, null, "name COLLATE NOCASE ASC")) {
            while (c.moveToNext()) list.add(mapCategory(c));
        }
        return list;
    }

    public List<Category> getAllCategories(String uid) {
        List<Category> list = new ArrayList<>();
        try (Cursor c = getReadableDatabase().query(T_CATEGORIES, null,
                "user_id=?", new String[]{uid}, null, null, null)) {
            while (c.moveToNext()) list.add(mapCategory(c));
        }
        return list;
    }

    public Category getCategory(String id) {
        try (Cursor c = getReadableDatabase().query(T_CATEGORIES, null, "id=?",
                new String[]{id}, null, null, null)) {
            return c.moveToFirst() ? mapCategory(c) : null;
        }
    }

    private Category mapCategory(Cursor c) {
        Category x = new Category();
        x.id = str(c, "id");
        x.userId = str(c, "user_id");
        x.name = str(c, "name");
        x.icon = str(c, "icon");
        x.type = str(c, "type");
        x.budget = dbl(c, "budget");
        x.createdAt = lng(c, "created_at");
        return x;
    }

    // ================================================================== TRANSACTIONS

    public boolean saveTransaction(Transaction t) {
        ContentValues v = new ContentValues();
        v.put("id", t.id);
        v.put("user_id", t.userId);
        v.put("type", t.type);
        v.put("amount", t.amount);
        v.put("description", t.description);
        v.put("category_id", t.categoryId);
        v.put("category_name", t.categoryName);
        v.put("category_icon", t.categoryIcon);
        v.put("account_name", t.accountName);
        v.put("date", t.date);
        v.put("created_at", t.createdAt);
        return getWritableDatabase().insertWithOnConflict(T_TRANSACTIONS, null, v,
                SQLiteDatabase.CONFLICT_REPLACE) != -1;
    }

    public boolean deleteTransaction(String id) {
        return getWritableDatabase().delete(T_TRANSACTIONS, "id=?", new String[]{id}) > 0;
    }

    public Transaction getTransaction(String id) {
        try (Cursor c = getReadableDatabase().query(T_TRANSACTIONS, null, "id=?",
                new String[]{id}, null, null, null)) {
            return c.moveToFirst() ? mapTransaction(c) : null;
        }
    }

    public List<Transaction> getTransactions(String uid, TransactionFilter f) {
        StringBuilder where = new StringBuilder("user_id=?");
        List<String> args = new ArrayList<>();
        args.add(uid);

        if (f.type != null) {
            where.append(" AND type=?");
            args.add(f.type);
        }
        if (f.query != null && !f.query.trim().isEmpty()) {
            where.append(" AND (description LIKE ? OR category_name LIKE ?)");
            String q = "%" + f.query.trim() + "%";
            args.add(q);
            args.add(q);
        }
        if (f.categoryId != null) {
            where.append(" AND category_id=?");
            args.add(f.categoryId);
        }
        if (f.startMillis >= 0) {
            where.append(" AND date>=?");
            args.add(String.valueOf(f.startMillis));
        }
        if (f.endMillis >= 0) {
            where.append(" AND date<=?");
            args.add(String.valueOf(f.endMillis));
        }

        String order;
        switch (f.sort) {
            case TransactionFilter.SORT_DATE_ASC:    order = "date ASC, created_at ASC"; break;
            case TransactionFilter.SORT_AMOUNT_DESC: order = "amount DESC"; break;
            case TransactionFilter.SORT_AMOUNT_ASC:  order = "amount ASC"; break;
            default:                                 order = "date DESC, created_at DESC";
        }

        List<Transaction> list = new ArrayList<>();
        try (Cursor c = getReadableDatabase().query(T_TRANSACTIONS, null, where.toString(),
                args.toArray(new String[0]), null, null, order,
                f.limit > 0 ? String.valueOf(f.limit) : null)) {
            while (c.moveToNext()) list.add(mapTransaction(c));
        }
        return list;
    }

    /**
     * SUM(amount) for a type, optionally limited to a category and a date range.
     * Pass categoryId = null for all categories and start/end = -1 for no date limit.
     */
    public double sumAmount(String uid, String type, String categoryId, long start, long end) {
        StringBuilder sql = new StringBuilder(
                "SELECT COALESCE(SUM(amount),0) FROM " + T_TRANSACTIONS
                        + " WHERE user_id=? AND type=?");
        List<String> args = new ArrayList<>();
        args.add(uid);
        args.add(type);
        if (categoryId != null) {
            sql.append(" AND category_id=?");
            args.add(categoryId);
        }
        if (start >= 0) {
            sql.append(" AND date>=?");
            args.add(String.valueOf(start));
        }
        if (end >= 0) {
            sql.append(" AND date<=?");
            args.add(String.valueOf(end));
        }
        try (Cursor c = getReadableDatabase().rawQuery(sql.toString(), args.toArray(new String[0]))) {
            return c.moveToFirst() ? c.getDouble(0) : 0;
        }
    }

    public double sumForMonth(String uid, String type, int month, int year) {
        return sumAmount(uid, type, null,
                com.example.pennytrack.utils.DateUtils.startOfMonth(month, year),
                com.example.pennytrack.utils.DateUtils.endOfMonth(month, year));
    }

    public double sumCategoryForMonth(String uid, String categoryId, int month, int year) {
        return sumAmount(uid, com.example.pennytrack.utils.Constants.TYPE_EXPENSE, categoryId,
                com.example.pennytrack.utils.DateUtils.startOfMonth(month, year),
                com.example.pennytrack.utils.DateUtils.endOfMonth(month, year));
    }

    public double sumAll(String uid, String type) {
        return sumAmount(uid, type, null, -1, -1);
    }

    /** Totals grouped by category for a date range (used by the donut chart / insights). */
    public List<CategoryTotal> getCategoryTotals(String uid, String type, long start, long end) {
        List<CategoryTotal> list = new ArrayList<>();
        String sql = "SELECT category_id, category_name, SUM(amount) AS total FROM " + T_TRANSACTIONS
                + " WHERE user_id=? AND type=? AND date>=? AND date<=?"
                + " GROUP BY category_id, category_name ORDER BY total DESC";
        try (Cursor c = getReadableDatabase().rawQuery(sql,
                new String[]{uid, type, String.valueOf(start), String.valueOf(end)})) {
            while (c.moveToNext()) {
                list.add(new CategoryTotal(c.getString(0), c.getString(1), c.getDouble(2)));
            }
        }
        return list;
    }

    public int countTransactions(String uid) {
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM " + T_TRANSACTIONS + " WHERE user_id=?", new String[]{uid})) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    private Transaction mapTransaction(Cursor c) {
        Transaction t = new Transaction();
        t.id = str(c, "id");
        t.userId = str(c, "user_id");
        t.type = str(c, "type");
        t.amount = dbl(c, "amount");
        t.description = str(c, "description");
        t.categoryId = str(c, "category_id");
        t.categoryName = str(c, "category_name");
        t.categoryIcon = str(c, "category_icon");
        t.accountName = str(c, "account_name");
        t.date = lng(c, "date");
        t.createdAt = lng(c, "created_at");
        return t;
    }

    // ================================================================== BUDGETS

    public boolean saveBudget(Budget b) {
        ContentValues v = new ContentValues();
        v.put("id", b.id);
        v.put("user_id", b.userId);
        v.put("category_id", b.categoryId);
        v.put("category_name", b.categoryName);
        v.put("category_icon", b.categoryIcon);
        v.put("amount", b.amount);
        v.put("month", b.month);
        v.put("year", b.year);
        return getWritableDatabase().insertWithOnConflict(T_BUDGETS, null, v,
                SQLiteDatabase.CONFLICT_REPLACE) != -1;
    }

    public boolean deleteBudget(String id) {
        return getWritableDatabase().delete(T_BUDGETS, "id=?", new String[]{id}) > 0;
    }

    /** Returns the single budget of a category for a month, or null. */
    public Budget getBudget(String uid, String categoryId, int month, int year) {
        try (Cursor c = getReadableDatabase().query(T_BUDGETS, null,
                "user_id=? AND category_id=? AND month=? AND year=?",
                new String[]{uid, categoryId, String.valueOf(month), String.valueOf(year)},
                null, null, null)) {
            return c.moveToFirst() ? mapBudget(c) : null;
        }
    }

    public List<Budget> getBudgets(String uid, int month, int year) {
        List<Budget> list = new ArrayList<>();
        try (Cursor c = getReadableDatabase().query(T_BUDGETS, null,
                "user_id=? AND month=? AND year=?",
                new String[]{uid, String.valueOf(month), String.valueOf(year)},
                null, null, "category_name COLLATE NOCASE ASC")) {
            while (c.moveToNext()) list.add(mapBudget(c));
        }
        return list;
    }

    public double sumBudgets(String uid, int month, int year) {
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT COALESCE(SUM(amount),0) FROM " + T_BUDGETS
                        + " WHERE user_id=? AND month=? AND year=?",
                new String[]{uid, String.valueOf(month), String.valueOf(year)})) {
            return c.moveToFirst() ? c.getDouble(0) : 0;
        }
    }

    public List<Budget> getAllBudgets(String uid) {
        List<Budget> list = new ArrayList<>();
        try (Cursor c = getReadableDatabase().query(T_BUDGETS, null, "user_id=?",
                new String[]{uid}, null, null, null)) {
            while (c.moveToNext()) list.add(mapBudget(c));
        }
        return list;
    }

    private Budget mapBudget(Cursor c) {
        Budget b = new Budget();
        b.id = str(c, "id");
        b.userId = str(c, "user_id");
        b.categoryId = str(c, "category_id");
        b.categoryName = str(c, "category_name");
        b.categoryIcon = str(c, "category_icon");
        b.amount = dbl(c, "amount");
        b.month = intg(c, "month");
        b.year = intg(c, "year");
        return b;
    }

    // ================================================================== NOTIFICATIONS

    /** Inserts only if the same key does not exist yet. Returns true when a new row was added. */
    public boolean insertNotificationIfAbsent(AppNotification n) {
        ContentValues v = new ContentValues();
        v.put("id", n.id);
        v.put("user_id", n.userId);
        v.put("title", n.title);
        v.put("message", n.message);
        v.put("type", n.type);
        v.put("notif_key", n.key);
        v.put("is_read", n.read ? 1 : 0);
        v.put("created_at", n.createdAt);
        return getWritableDatabase().insertWithOnConflict(T_NOTIFICATIONS, null, v,
                SQLiteDatabase.CONFLICT_IGNORE) != -1;
    }

    /** Used by cloud sync: overwrite by id. */
    public void saveNotification(AppNotification n) {
        ContentValues v = new ContentValues();
        v.put("id", n.id);
        v.put("user_id", n.userId);
        v.put("title", n.title);
        v.put("message", n.message);
        v.put("type", n.type);
        v.put("notif_key", n.key);
        v.put("is_read", n.read ? 1 : 0);
        v.put("created_at", n.createdAt);
        getWritableDatabase().insertWithOnConflict(T_NOTIFICATIONS, null, v,
                SQLiteDatabase.CONFLICT_REPLACE);
    }

    public boolean notificationKeyExists(String uid, String key) {
        try (Cursor c = getReadableDatabase().query(T_NOTIFICATIONS, new String[]{"id"},
                "user_id=? AND notif_key=?", new String[]{uid, key}, null, null, null)) {
            return c.moveToFirst();
        }
    }

    public List<AppNotification> getNotifications(String uid) {
        List<AppNotification> list = new ArrayList<>();
        try (Cursor c = getReadableDatabase().query(T_NOTIFICATIONS, null, "user_id=?",
                new String[]{uid}, null, null, "created_at DESC")) {
            while (c.moveToNext()) {
                AppNotification n = new AppNotification();
                n.id = str(c, "id");
                n.userId = str(c, "user_id");
                n.title = str(c, "title");
                n.message = str(c, "message");
                n.type = str(c, "type");
                n.key = str(c, "notif_key");
                n.read = intg(c, "is_read") == 1;
                n.createdAt = lng(c, "created_at");
                list.add(n);
            }
        }
        return list;
    }

    public int unreadNotificationCount(String uid) {
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM " + T_NOTIFICATIONS + " WHERE user_id=? AND is_read=0",
                new String[]{uid})) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    public void markNotificationRead(String id, boolean read) {
        ContentValues v = new ContentValues();
        v.put("is_read", read ? 1 : 0);
        getWritableDatabase().update(T_NOTIFICATIONS, v, "id=?", new String[]{id});
    }

    public void markAllNotificationsRead(String uid) {
        ContentValues v = new ContentValues();
        v.put("is_read", 1);
        getWritableDatabase().update(T_NOTIFICATIONS, v, "user_id=?", new String[]{uid});
    }

    public void deleteNotification(String id) {
        getWritableDatabase().delete(T_NOTIFICATIONS, "id=?", new String[]{id});
    }

    // ================================================================== MAINTENANCE

    /** Removes every local row of a user (called on logout / before a fresh cloud download). */
    public void clearUserData(String uid) {
        SQLiteDatabase db = getWritableDatabase();
        String[] a = {uid};
        db.delete(T_NOTIFICATIONS, "user_id=?", a);
        db.delete(T_BUDGETS, "user_id=?", a);
        db.delete(T_TRANSACTIONS, "user_id=?", a);
        db.delete(T_CATEGORIES, "user_id=?", a);
        db.delete(T_USERS, "uid=?", a);
    }
}
