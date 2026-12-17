package com.example.billbuddy;

import androidx.annotation.NonNull;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Live view of everything the signed-in user can see: every group they are a member of
 * (including groups shared with them) and every expense in those groups.
 *
 * Firestore only lets a user read expenses of groups they belong to, so we listen to the groups first
 * ({@code memberUids array-contains uid}) and then attach one expense listener per group
 * ({@code groupId == id}). Call {@link #start} in onCreateView and {@link #stop} in onDestroyView.
 */
public class SharedData {

    public interface Listener {
        /** Called on the main thread whenever groups or expenses change. */
        void onData(List<Group> groups, List<Expense> expenses);

        void onError(String message);
    }

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final String uid = UiUtils.currentUid();
    private final Listener listener;

    private ListenerRegistration groupsReg;
    private final Map<String, ListenerRegistration> expenseRegs = new HashMap<>();
    private final Map<String, List<Expense>> expensesByGroup = new HashMap<>();
    private final List<Group> groups = new ArrayList<>();
    private boolean groupsLoaded;

    public SharedData(Listener listener) {
        this.listener = listener;
    }

    public void start() {
        upgradeOldGroups();
        groupsReg = db.collection("groups").whereArrayContains("memberUids", uid)
                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        listener.onError(error.getMessage());
                        return;
                    }
                    groups.clear();
                    if (value != null) {
                        for (DocumentSnapshot doc : value.getDocuments()) {
                            try {
                                Group g = doc.toObject(Group.class);
                                if (g != null) groups.add(g);
                            } catch (RuntimeException e) {
                                // skip a malformed document instead of crashing the screen
                            }
                        }
                    }
                    Collections.sort(groups, (a, b) -> Long.compare(b.getCreatedAt(), a.getCreatedAt()));
                    groupsLoaded = true;
                    syncExpenseListeners();
                    publish();
                });
    }

    public void stop() {
        if (groupsReg != null) groupsReg.remove();
        for (ListenerRegistration r : expenseRegs.values()) r.remove();
        expenseRegs.clear();
    }

    /** Attach a listener for each new group and detach listeners of groups we left. */
    private void syncExpenseListeners() {
        List<String> ids = new ArrayList<>();
        for (Group g : groups) ids.add(g.getId());

        Iterator<Map.Entry<String, ListenerRegistration>> it = expenseRegs.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, ListenerRegistration> e = it.next();
            if (!ids.contains(e.getKey())) {
                e.getValue().remove();
                expensesByGroup.remove(e.getKey());
                it.remove();
            }
        }
        for (String gid : ids) {
            if (expenseRegs.containsKey(gid)) continue;
            expenseRegs.put(gid, db.collection("expenses").whereEqualTo("groupId", gid)
                    .addSnapshotListener((value, error) -> {
                        if (error != null) {
                            listener.onError(error.getMessage());
                            return;
                        }
                        expensesByGroup.put(gid, toExpenses(value));
                        publish();
                    }));
        }
    }

    private static List<Expense> toExpenses(QuerySnapshot value) {
        List<Expense> list = new ArrayList<>();
        if (value == null) return list;
        for (DocumentSnapshot doc : value.getDocuments()) {
            try {
                Expense e = doc.toObject(Expense.class);
                if (e != null) list.add(e);
            } catch (RuntimeException ignored) {
                // skip malformed document
            }
        }
        return list;
    }

    /** Only report once every group's expenses have arrived, so totals don't flicker. */
    private void publish() {
        if (!groupsLoaded) return;
        for (Group g : groups) {
            if (!expensesByGroup.containsKey(g.getId())) return;
        }
        List<Expense> all = new ArrayList<>();
        for (Group g : groups) all.addAll(expensesByGroup.get(g.getId()));
        listener.onData(new ArrayList<>(groups), all);
    }

    /**
     * Groups created before sharing existed have no memberUids/inviteCode, so they would not show up
     * in the query above. Give each of them an invite code and make the creator its first member.
     */
    private void upgradeOldGroups() {
        db.collection("groups").whereEqualTo("createdBy", uid).get()
                .addOnSuccessListener(snapshot -> {
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        if (doc.contains("memberUids")) continue;
                        Group g = doc.toObject(Group.class);
                        if (g != null) enableSharing(db, g, uid);
                    }
                });
    }

    /**
     * Makes a group shareable: assigns an invite code, writes invites/{code}, and sets the owner as the
     * first member. Used for new groups and to upgrade old ones.
     */
    public static void enableSharing(@NonNull FirebaseFirestore db, @NonNull Group g, @NonNull String ownerUid) {
        String code = Group.newInviteCode();
        List<String> uids = new ArrayList<>();
        uids.add(ownerUid);
        Map<String, Object> update = new HashMap<>();
        update.put("memberUids", uids);
        update.put("inviteCode", code);
        db.collection("groups").document(g.getId()).update(update)
                .addOnSuccessListener(unused -> writeInvite(db, code, g));
    }

    /** invites/{code} lets someone who knows the code find the group to join. */
    public static com.google.android.gms.tasks.Task<Void> writeInvite(FirebaseFirestore db, String code, Group g) {
        Map<String, Object> invite = new HashMap<>();
        invite.put("groupId", g.getId());
        invite.put("groupName", g.getName());
        invite.put("members", g.getMembers());
        invite.put("createdBy", g.getCreatedBy());
        return db.collection("invites").document(code).set(invite);
    }

    /** Deletes a group, all of its expenses and its invite code in one batch (owner only). */
    public static com.google.android.gms.tasks.Task<Void> deleteGroup(FirebaseFirestore db, Group g) {
        return db.collection("expenses").whereEqualTo("groupId", g.getId()).get()
                .continueWithTask(task -> {
                    WriteBatch batch = db.batch();
                    if (task.isSuccessful() && task.getResult() != null) {
                        for (DocumentSnapshot doc : task.getResult().getDocuments()) batch.delete(doc.getReference());
                    } else if (task.getException() != null) {
                        throw task.getException();
                    }
                    if (g.getInviteCode() != null) batch.delete(db.collection("invites").document(g.getInviteCode()));
                    batch.delete(db.collection("groups").document(g.getId()));
                    return batch.commit();
                });
    }
}
