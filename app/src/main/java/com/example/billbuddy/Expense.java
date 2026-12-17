package com.example.billbuddy;

import com.google.firebase.firestore.Exclude;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Model class representing a shared expense stored in Firestore collection "expenses".
 */
public class Expense implements Serializable {

    public static final String CATEGORY_SETTLEMENT = "Settlement";

    /** User-selectable categories (Settlement is created by the app only). */
    public static final String[] CATEGORIES = {
            "Food", "Groceries", "Rent", "Utilities", "Travel", "Entertainment", "Shopping", "Other"
    };

    private String id;
    private String groupId;
    private String groupName;
    private String title;
    private double amount;
    private String paidBy;
    private List<String> splitAmong;
    private String category;
    private String notes;
    private String createdBy;
    private long date;
    private long createdAt;

    /** Required empty constructor for Firestore deserialization. */
    public Expense() {
    }

    public Expense(String id, String groupId, String groupName, String title, double amount,
                   String paidBy, List<String> splitAmong, String category, String notes,
                   String createdBy, long date, long createdAt) {
        this.id = id;
        this.groupId = groupId;
        this.groupName = groupName;
        this.title = title;
        this.amount = amount;
        this.paidBy = paidBy;
        this.splitAmong = splitAmong;
        this.category = category;
        this.notes = notes;
        this.createdBy = createdBy;
        this.date = date;
        this.createdAt = createdAt;
    }

    /** Amount each participant owes for this expense. */
    @Exclude
    public double shareAmount() {
        int n = splitAmong != null ? splitAmong.size() : 0;
        return n == 0 ? 0 : amount / n;
    }

    @Exclude
    public boolean isSettlement() {
        return CATEGORY_SETTLEMENT.equals(category);
    }

    /** Emoji shown in the category badge. */
    public static String emojiFor(String category) {
        if (category == null) return "📦";
        switch (category) {
            case "Food": return "🍔";
            case "Groceries": return "🛒";
            case "Rent": return "🏠";
            case "Utilities": return "💡";
            case "Travel": return "✈️";
            case "Entertainment": return "🎬";
            case "Shopping": return "🛍️";
            case CATEGORY_SETTLEMENT: return "🤝";
            default: return "📦";
        }
    }

    // Getters and setters

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getGroupId() { return groupId; }
    public void setGroupId(String groupId) { this.groupId = groupId; }

    public String getGroupName() { return groupName; }
    public void setGroupName(String groupName) { this.groupName = groupName; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public String getPaidBy() { return paidBy; }
    public void setPaidBy(String paidBy) { this.paidBy = paidBy; }

    public List<String> getSplitAmong() { return splitAmong != null ? splitAmong : new ArrayList<>(); }
    public void setSplitAmong(List<String> splitAmong) { this.splitAmong = splitAmong; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }

    public long getDate() { return date; }
    public void setDate(long date) { this.date = date; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
}
