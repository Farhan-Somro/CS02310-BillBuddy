package com.example.billbuddy;

import java.io.Serializable;
import java.util.List;

/**
 * Model class representing a Roommate/Household Group in Firestore collection "groups".
 * Implements Serializable to allow passing instance via Intent extras.
 */
public class Group implements Serializable {
    private String id;
    private String name;
    private List<String> members;
    private String createdBy;
    private long createdAt;

    /**
     * Default constructor required for Firestore deserialization.
     */
    public Group() {
    }

    /**
     * Parameterized constructor for Group initialization.
     *
     * @param id        Firestore document ID.
     * @param name      Group title/name.
     * @param members   List of member names belonging to this group.
     * @param createdBy Firebase UID of the creator.
     * @param createdAt Epoch timestamp when group was created.
     */
    public Group(String id, String name, List<String> members, String createdBy, long createdAt) {
        this.id = id;
        this.name = name;
        this.members = members;
        this.createdBy = createdBy;
        this.createdAt = createdAt;
    }

    // Getters and Setters

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public List<String> getMembers() {
        return members;
    }

    public void setMembers(List<String> members) {
        this.members = members;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }
}
