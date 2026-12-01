package com.example.pennytrack.models;

import java.io.Serializable;

public class Budget implements Serializable {
    public String id;
    public String userId;
    public String categoryId;
    public String categoryName;
    public String categoryIcon;
    public double amount;
    public int month;   // 0-11
    public int year;

    // Not stored: filled at runtime by the Budget screen
    public transient double spent;

    public Budget() {}
}
