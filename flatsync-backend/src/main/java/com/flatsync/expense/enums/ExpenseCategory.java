package com.flatsync.expense.enums;

public enum ExpenseCategory {
    RENT("Rent", "home"),
    GROCERIES("Groceries", "shopping-cart"),
    ELECTRICITY("Electricity", "zap"),
    WATER("Water", "droplets"),
    INTERNET("Internet", "wifi"),
    GAS("Gas", "flame"),
    MAINTENANCE("Maintenance", "wrench"),
    HOUSEKEEPING("Housekeeping", "sparkles"),
    FOOD_AND_DINING("Food and dining", "utensils"),
    HOUSEHOLD_SUPPLIES("Household supplies", "package"),
    REPAIRS("Repairs", "hammer"),
    FURNITURE("Furniture", "armchair"),
    ENTERTAINMENT("Entertainment", "tv"),
    OTHER("Other", "receipt");

    private final String label;
    private final String icon;

    ExpenseCategory(String label, String icon) {
        this.label = label;
        this.icon = icon;
    }

    public String getLabel() { return label; }
    public String getIcon() { return icon; }
}
