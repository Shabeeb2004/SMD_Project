package com.example.pennytrack.sync;

import android.content.Context;

import com.example.pennytrack.database.DatabaseHelper;
import com.example.pennytrack.models.AppNotification;
import com.example.pennytrack.models.Budget;
import com.example.pennytrack.models.Category;
import com.example.pennytrack.models.Transaction;
import com.example.pennytrack.models.TransactionFilter;
import com.example.pennytrack.models.UserProfile;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public class CloudSync {

    public interface Callback {
        void onDone(boolean success, String error);
    }

    private final String uid;
    private final DatabaseHelper db;
    private final DatabaseReference root;

    public CloudSync(Context ctx, String uid) {
        this.uid = uid;
        this.db = DatabaseHelper.getInstance(ctx);
        this.root = FirebaseDatabase.getInstance().getReference("users").child(uid);
    }

    // ---------------------------------------------------------------- upload
    public void pushProfile(UserProfile p) { root.child("profile").setValue(p); }
    public void push(Category c) { root.child("categories").child(c.id).setValue(c); }
    public void push(Transaction t) { root.child("transactions").child(t.id).setValue(t); }
    public void push(Budget b) { root.child("budgets").child(b.id).setValue(b); }
    public void push(AppNotification n) { root.child("notifications").child(n.id).setValue(n); }

    public void deleteTransaction(String id) { root.child("transactions").child(id).removeValue(); }
    public void deleteBudget(String id) { root.child("budgets").child(id).removeValue(); }
    public void deleteNotification(String id) { root.child("notifications").child(id).removeValue(); }

    /** Uploads everything stored locally for this user. */
    public void pushAll() {
        UserProfile p = db.getUser(uid);
        if (p != null) pushProfile(p);
        for (Category c : db.getAllCategories(uid)) push(c);
        for (Transaction t : db.getTransactions(uid, new TransactionFilter())) push(t);
        for (Budget b : db.getAllBudgets(uid)) push(b);
        for (AppNotification n : db.getNotifications(uid)) push(n);
    }

    // ---------------------------------------------------------------- download
    /** Replaces the local copy of this user's data with the cloud copy (if the cloud has data). */
    public void pullAll(Callback cb) {
        root.get().addOnCompleteListener(task -> {
            if (!task.isSuccessful()) {
                String msg = task.getException() != null ? task.getException().getMessage() : "Sync failed";
                cb.onDone(false, msg);
                return;
            }
            DataSnapshot snap = task.getResult();
            if (snap == null || !snap.exists()) {
                cb.onDone(true, null);
                return;
            }
            try {
                db.runInTransaction(() -> {
                    db.clearUserData(uid);

                    UserProfile p = snap.child("profile").getValue(UserProfile.class);
                    if (p != null) {
                        p.uid = uid;
                        db.saveUser(p);
                    }
                    for (DataSnapshot s : snap.child("categories").getChildren()) {
                        Category c = s.getValue(Category.class);
                        if (c != null) { c.id = s.getKey(); c.userId = uid; db.saveCategory(c); }
                    }
                    for (DataSnapshot s : snap.child("transactions").getChildren()) {
                        Transaction t = s.getValue(Transaction.class);
                        if (t != null) { t.id = s.getKey(); t.userId = uid; db.saveTransaction(t); }
                    }
                    for (DataSnapshot s : snap.child("budgets").getChildren()) {
                        Budget b = s.getValue(Budget.class);
                        if (b != null) { b.id = s.getKey(); b.userId = uid; db.saveBudget(b); }
                    }
                    for (DataSnapshot s : snap.child("notifications").getChildren()) {
                        AppNotification n = s.getValue(AppNotification.class);
                        if (n != null) { n.id = s.getKey(); n.userId = uid; db.saveNotification(n); }
                    }
                });
                cb.onDone(true, null);
            } catch (Exception e) {
                cb.onDone(false, e.getMessage());
            }
        });
    }
}
