package com.example.pennytrack.models;

public class AppNotification {
    public String id;
    public String userId;
    public String title;
    public String message;
    public String type;     // see Constants.N_*
    public String key;      // de-duplication key e.g. "BUDGET_80:catId:11:2026"
    public boolean read;
    public long createdAt;

    public AppNotification() {}
}
