package com.example.pennytrack.models;

public class TransactionFilter {

    public static final int SORT_DATE_DESC = 0;
    public static final int SORT_DATE_ASC = 1;
    public static final int SORT_AMOUNT_DESC = 2;   // "High to Low"
    public static final int SORT_AMOUNT_ASC = 3;

    public String type;          // null = both types
    public String query;         // matches description OR category name
    public String categoryId;    // null = all categories
    public long startMillis = -1; // -1 = no lower bound
    public long endMillis = -1;   // -1 = no upper bound
    public int sort = SORT_DATE_DESC;
    public int limit = 0;        // 0 = no limit

    public TransactionFilter() {}

    public TransactionFilter(String type) {
        this.type = type;
    }
}
