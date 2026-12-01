package com.example.pennytrack.models;

public class CategoryTotal {
    public String categoryId;
    public String categoryName;
    public double total;

    public CategoryTotal(String categoryId, String categoryName, double total) {
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.total = total;
    }
}
