package com.example.billbuddy;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * EditGroupActivity lets members rename a group, change its member list and share its invite code.
 * The owner can delete the group (with all its expenses); other members can leave it.
 */
public class EditGroupActivity extends AppCompatActivity {

    private TextInputEditText etGroupName, etGroupMembers;
    private MaterialButton btnUpdateGroup, btnDeleteGroup;

    private FirebaseFirestore db;
    private Group currentGroup;
    private boolean isOwner;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_group);

        db = FirebaseFirestore.getInstance();

        etGroupName = findViewById(R.id.etEditGroupName);
        etGroupMembers = findViewById(R.id.etEditGroupMembers);
        btnUpdateGroup = findViewById(R.id.btnUpdateGroup);
        btnDeleteGroup = findViewById(R.id.btnDeleteGroup);

        if (getIntent() != null && getIntent().hasExtra("group")) {
            currentGroup = (Group) getIntent().getSerializableExtra("group");
        }

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        if (currentGroup == null) {
            Toast.makeText(this, "Group not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        etGroupName.setText(currentGroup.getName());
        if (currentGroup.getMembers() != null) {
            etGroupMembers.setText(TextUtils.join(", ", currentGroup.getMembers()));
        }

        isOwner = currentGroup.isOwnedBy(UiUtils.currentUid());
        bindSharing();

        btnUpdateGroup.setOnClickListener(v -> updateGroupInFirestore());
        if (isOwner) {
            btnDeleteGroup.setOnClickListener(v -> showDeleteConfirmationDialog());
        } else {
            btnDeleteGroup.setText("Leave group");
            btnDeleteGroup.setOnClickListener(v -> confirmLeave());
        }
    }

    /** Shows the invite code, how many accounts share the group, and Copy / Share actions. */
    private void bindSharing() {
        TextView tvCode = findViewById(R.id.tvInviteCode);
        TextView tvShared = findViewById(R.id.tvSharedWith);
        String code = currentGroup.getInviteCode();
        tvCode.setText(code != null ? code : "······");

        int accounts = currentGroup.accountCount();
        String me = currentGroup.nameOf(UiUtils.currentUid());
        String status = accounts <= 1 ? "Only you can see this group so far."
                : accounts + " accounts can see and edit this group.";
        if (me != null) status += " You are linked as " + me + ".";
        tvShared.setText(status);

        findViewById(R.id.btnCopyCode).setOnClickListener(v -> {
            if (code == null) return;
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("BillBuddy invite code", code));
            Toast.makeText(this, "Code copied", Toast.LENGTH_SHORT).show();
        });
        findViewById(R.id.btnShareCode).setOnClickListener(v -> GroupsFragment.shareInvite(this, currentGroup));
    }

    /**
     * Updates only the name and member names, so accounts that joined in the meantime are never overwritten.
     * The invite is updated too, so new people see the current member list.
     */
    private void updateGroupInFirestore() {
        String name = etGroupName.getText() != null ? etGroupName.getText().toString().trim() : "";
        String membersRaw = etGroupMembers.getText() != null ? etGroupMembers.getText().toString().trim() : "";

        if (TextUtils.isEmpty(name)) {
            UiUtils.fieldError(etGroupName, "Group name is required");
            return;
        }
        if (TextUtils.isEmpty(membersRaw)) {
            UiUtils.fieldError(etGroupMembers, "At least one member is required");
            return;
        }

        List<String> memberList = new ArrayList<>();
        for (String part : membersRaw.split(",")) {
            String trimmed = part.trim();
            if (!TextUtils.isEmpty(trimmed) && !AddGroupActivity.containsIgnoreCase(memberList, trimmed)) {
                memberList.add(trimmed);
            }
        }
        if (memberList.isEmpty()) {
            UiUtils.fieldError(etGroupMembers, "Please enter valid member names");
            return;
        }

        Map<String, Object> changes = new HashMap<>();
        changes.put("name", name);
        changes.put("members", memberList);

        btnUpdateGroup.setEnabled(false);
        db.collection("groups").document(currentGroup.getId()).update(changes)
                .addOnSuccessListener(unused -> {
                    if (currentGroup.getInviteCode() != null) {
                        Map<String, Object> invite = new HashMap<>();
                        invite.put("groupName", name);
                        invite.put("members", memberList);
                        db.collection("invites").document(currentGroup.getInviteCode()).update(invite);
                    }
                    Toast.makeText(this, "Group updated successfully!", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    btnUpdateGroup.setEnabled(true);
                    Toast.makeText(this, "Failed to update group: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void showDeleteConfirmationDialog() {
        String extra = currentGroup.accountCount() > 1
                ? " It will also disappear for the other " + (currentGroup.accountCount() - 1) + " member(s)." : "";
        new MaterialAlertDialogBuilder(this)
                .setTitle("Delete group?")
                .setMessage("'" + currentGroup.getName() + "' and all of its expenses will be permanently deleted." + extra)
                .setPositiveButton("Delete", (d, w) -> deleteGroupFromFirestore())
                .setNegativeButton("Cancel", null)
                .show();
    }

    /** Owner only: deletes the group, its expenses and its invite code in one batch. */
    private void deleteGroupFromFirestore() {
        btnDeleteGroup.setEnabled(false);
        SharedData.deleteGroup(db, currentGroup)
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this, "Group deleted", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(this::onDeleteFailed);
    }

    private void confirmLeave() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Leave group?")
                .setMessage("You will no longer see '" + currentGroup.getName() + "' or its expenses. "
                        + "You can join again later with the invite code.")
                .setPositiveButton("Leave", (d, w) -> leaveGroup())
                .setNegativeButton("Cancel", null)
                .show();
    }

    /** Removes this account from memberUids / memberLinks (the security rules allow only this change). */
    private void leaveGroup() {
        String uid = UiUtils.currentUid();
        Map<String, Object> update = new HashMap<>();
        update.put("memberUids", FieldValue.arrayRemove(uid));
        update.put("memberLinks." + uid, FieldValue.delete());
        btnDeleteGroup.setEnabled(false);
        db.collection("groups").document(currentGroup.getId()).update(update)
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this, "You left " + currentGroup.getName(), Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(this::onDeleteFailed);
    }

    private void onDeleteFailed(@NonNull Exception e) {
        btnDeleteGroup.setEnabled(true);
        Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
    }
}
