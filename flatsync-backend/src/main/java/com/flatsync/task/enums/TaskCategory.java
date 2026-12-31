package com.flatsync.task.enums;

public enum TaskCategory {
    KITCHEN_CLEANING("Kitchen cleaning", "cooking-pot"),
    BATHROOM_CLEANING("Bathroom cleaning", "droplets"),
    LIVING_ROOM_CLEANING("Living room cleaning", "sofa"),
    BEDROOM_CLEANING("Bedroom cleaning", "bed"),
    GARBAGE_DISPOSAL("Garbage disposal", "trash-2"),
    GROCERY_SHOPPING("Grocery shopping", "shopping-cart"),
    COOKING("Cooking", "chef-hat"),
    DISHWASHING("Dishwashing", "utensils"),
    LAUNDRY("Laundry", "shirt"),
    WATER_MANAGEMENT("Water management", "glass-water"),
    ELECTRICITY_RESPONSIBILITIES("Electricity responsibilities", "zap"),
    RENT_AND_BILL_REMINDERS("Rent and bill reminders", "receipt"),
    MAINTENANCE("Maintenance", "wrench"),
    HOUSEHOLD_SUPPLIES("Household supplies", "package"),
    OTHER("Other", "clipboard-list");

    private final String label;
    private final String icon;

    TaskCategory(String label, String icon) {
        this.label = label;
        this.icon = icon;
    }

    public String getLabel() {
        return label;
    }

    public String getIcon() {
        return icon;
    }
}
