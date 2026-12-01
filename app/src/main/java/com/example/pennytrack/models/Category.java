package com.example.pennytrack.models;

import java.io.Serializable;

public class Category implements Serializable {
    public String id;
    public String userId;
    public String name;
    public String icon;      // emoji
    public String type;      // INCOME or EXPENSE
    public double budget;    // budget entered at creation time (expense only)
    public long createdAt;

    public Category() {}

    @Override
    public String toString() {
        // Used directly by Spinner ArrayAdapter
        return (icon == null ? "" : icon + "  ") + name;
    }
}
