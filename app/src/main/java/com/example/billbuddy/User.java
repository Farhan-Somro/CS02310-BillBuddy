package com.example.billbuddy;

/**
 * Model class representing a User in the BillBuddy system.
 * Stored in Firestore collection "users" to keep track of user details.
 */
public class User {
    private String uid;
    private String name;
    private String email;
    private long createdAt;

    /**
     * Default empty constructor required for Firestore deserialization.
     */
    public User() {
    }

    /**
     * Constructor with parameters to initialize a new User profile.
     *
     * @param uid       The unique Firebase Auth user ID.
     * @param name      The full name of the user.
     * @param email     The email address of the user.
     * @param createdAt Timestamp when the user account was created.
     */
    public User(String uid, String name, String email, long createdAt) {
        this.uid = uid;
        this.name = name;
        this.email = email;
        this.createdAt = createdAt;
    }

    // Getters and Setters

    public String getUid() {
        return uid;
    }

    public void setUid(String uid) {
        this.uid = uid;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }
}
