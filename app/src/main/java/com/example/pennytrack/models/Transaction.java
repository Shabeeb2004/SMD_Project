package com.example.pennytrack.models;

import java.io.Serializable;

public class Transaction implements Serializable {
    public String id;
    public String userId;
    public String type;          // INCOME or EXPENSE
    public double amount;
    public String description;
    public String categoryId;
    public String categoryName;
    public String categoryIcon;
    public String accountName;
    public long date;            // epoch millis (selected transaction date)
    public long createdAt;

    public Transaction() {}
}
