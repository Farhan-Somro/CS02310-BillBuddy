package com.example.billbuddy;

import android.content.DialogInterface;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.List;

/**
 * EditGroupActivity allows users to modify existing group details or delete a group with confirmation.
 */
public class EditGroupActivity extends AppCompatActivity {

    private TextInputEditText etGroupName, etGroupMembers;
    private MaterialButton btnUpdateGroup, btnDeleteGroup;

    private FirebaseFirestore db;
    private Group currentGroup;

    /**
     * Initializes views and populates existing group details.
     *
     * @param savedInstanceState Saved instance state bundle.
     */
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

        if (currentGroup != null) {
            etGroupName.setText(currentGroup.getName());
            if (currentGroup.getMembers() != null) {
                etGroupMembers.setText(TextUtils.join(", ", currentGroup.getMembers()));
            }
        }

        btnUpdateGroup.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                updateGroupInFirestore();
            }
        });

        btnDeleteGroup.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showDeleteConfirmationDialog();
            }
        });
    }

    /**
     * Updates Group document attributes in Firestore "groups" collection.
     */
    private void updateGroupInFirestore() {
        if (currentGroup == null) return;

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

        String[] parts = membersRaw.split(",");
        List<String> memberList = new ArrayList<>();
        for (String part : parts) {
            String trimmed = part.trim();
            if (!TextUtils.isEmpty(trimmed) && !AddGroupActivity.containsIgnoreCase(memberList, trimmed)) {
                memberList.add(trimmed);
            }
        }

        if (memberList.isEmpty()) {
            UiUtils.fieldError(etGroupMembers, "Please enter valid member names");
            return;
        }

        currentGroup.setName(name);
        currentGroup.setMembers(memberList);

        db.collection("groups").document(currentGroup.getId())
                .set(currentGroup)
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void aVoid) {
                        Toast.makeText(EditGroupActivity.this, "Group updated successfully!", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        Toast.makeText(EditGroupActivity.this, "Failed to update group: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
    }

    /**
     * Displays an AlertDialog confirming whether the user wants to delete the selected group.
     */
    private void showDeleteConfirmationDialog() {
        if (currentGroup == null) return;

        new MaterialAlertDialogBuilder(this)
                .setTitle("Delete group?")
                .setMessage("'" + currentGroup.getName() + "' and all of its expenses will be permanently deleted.")
                .setPositiveButton("Delete", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        deleteGroupFromFirestore();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    /**
     * Removes the Group document from Firestore.
     */
    private void deleteGroupFromFirestore() {
        if (currentGroup == null) return;
        btnDeleteGroup.setEnabled(false);

        // Delete the group's expenses together with the group so nothing is left orphaned.
        db.collection("expenses")
                .whereEqualTo("createdBy", currentGroup.getCreatedBy())
                .whereEqualTo("groupId", currentGroup.getId())
                .get()
                .addOnSuccessListener(snapshot -> {
                    WriteBatch batch = db.batch();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        batch.delete(doc.getReference());
                    }
                    batch.delete(db.collection("groups").document(currentGroup.getId()));
                    batch.commit()
                            .addOnSuccessListener(unused -> {
                                Toast.makeText(EditGroupActivity.this, "Group deleted", Toast.LENGTH_SHORT).show();
                                finish();
                            })
                            .addOnFailureListener(this::onDeleteFailed);
                })
                .addOnFailureListener(this::onDeleteFailed);
    }

    private void onDeleteFailed(@NonNull Exception e) {
        btnDeleteGroup.setEnabled(true);
        Toast.makeText(EditGroupActivity.this, "Error deleting group: " + e.getMessage(), Toast.LENGTH_LONG).show();
    }
}
