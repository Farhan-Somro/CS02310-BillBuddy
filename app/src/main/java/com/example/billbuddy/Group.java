package com.example.billbuddy;

import com.google.firebase.firestore.Exclude;

import java.io.Serializable;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Model class representing a Roommate/Household Group in Firestore collection "groups".
 * Implements Serializable to allow passing instance via Intent extras.
 *
 * Sharing: every group has an {@code inviteCode}. Accounts that join with the code are added to
 * {@code memberUids} (who may see the group) and {@code memberLinks} (which member name each account is).
 */
public class Group implements Serializable {

    /** Letters and digits without look-alikes (no 0/O, 1/I/L) so codes are easy to read out. */
    private static final String CODE_ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
    public static final int CODE_LENGTH = 6;

    private String id;
    private String name;
    private List<String> members;
    private String createdBy;
    private long createdAt;
    private String inviteCode;
    private List<String> memberUids;
    private HashMap<String, String> memberLinks;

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

    /** Random 6-character invite code, e.g. "X7K2QP". */
    public static String newInviteCode() {
        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < CODE_LENGTH; i++) {
            sb.append(CODE_ALPHABET.charAt(random.nextInt(CODE_ALPHABET.length())));
        }
        return sb.toString();
    }

    /** True if the signed-in account created this group (only the owner may delete it). */
    @Exclude
    public boolean isOwnedBy(String uid) {
        return uid != null && uid.equals(createdBy);
    }

    /** Number of BillBuddy accounts that can see this group. */
    @Exclude
    public int accountCount() {
        return memberUids != null ? memberUids.size() : 0;
    }

    /** The member name linked to this account, or null if it has not picked one. */
    @Exclude
    public String nameOf(String uid) {
        return memberLinks != null ? memberLinks.get(uid) : null;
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

    public String getInviteCode() {
        return inviteCode;
    }

    public void setInviteCode(String inviteCode) {
        this.inviteCode = inviteCode;
    }

    public List<String> getMemberUids() {
        return memberUids != null ? memberUids : new ArrayList<>();
    }

    public void setMemberUids(List<String> memberUids) {
        this.memberUids = memberUids;
    }

    public Map<String, String> getMemberLinks() {
        return memberLinks != null ? memberLinks : new HashMap<>();
    }

    public void setMemberLinks(Map<String, String> memberLinks) {
        this.memberLinks = memberLinks != null ? new HashMap<>(memberLinks) : null;
    }
}
