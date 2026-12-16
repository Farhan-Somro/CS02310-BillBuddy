package com.example.billbuddy;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

/**
 * AddGroupActivity allows users to create a new group with roommate member names.
 */
public class AddGroupActivity extends AppCompatActivity {

    private TextInputEditText etGroupName, etGroupMembers;
    private MaterialButton btnSaveGroup;

    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    /**
     * Initializes layout views and sets up click listeners.
     *
     * @param savedInstanceState Saved instance state bundle.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_group);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        etGroupName = findViewById(R.id.etAddGroupName);
        etGroupMembers = findViewById(R.id.etAddGroupMembers);
        btnSaveGroup = findViewById(R.id.btnSaveGroup);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        btnSaveGroup.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveGroupToFirestore();
            }
        });
    }

    /**
     * Validates input fields and saves new Group document into Firestore "groups" collection.
     */
    private void saveGroupToFirestore() {
        String groupName = etGroupName.getText() != null ? etGroupName.getText().toString().trim() : "";
        String membersRaw = etGroupMembers.getText() != null ? etGroupMembers.getText().toString().trim() : "";

        if (TextUtils.isEmpty(groupName)) {
            UiUtils.fieldError(etGroupName, "Group name is required");
            return;
        }

        if (TextUtils.isEmpty(membersRaw)) {
            UiUtils.fieldError(etGroupMembers, "At least one member is required");
            return;
        }

        // Parse comma-separated member names
        String[] parts = membersRaw.split(",");
        List<String> memberList = new ArrayList<>();
        for (String part : parts) {
            String trimmed = part.trim();
            if (!TextUtils.isEmpty(trimmed) && !containsIgnoreCase(memberList, trimmed)) {
                memberList.add(trimmed);
            }
        }

        if (memberList.isEmpty()) {
            UiUtils.fieldError(etGroupMembers, "Please enter valid member names");
            return;
        }

        if (mAuth.getCurrentUser() == null) {
            Toast.makeText(this, "Please log in again", Toast.LENGTH_SHORT).show();
            return;
        }
        String groupId = db.collection("groups").document().getId();
        String currentUid = mAuth.getCurrentUser().getUid();
        btnSaveGroup.setEnabled(false);

        Group group = new Group(groupId, groupName, memberList, currentUid, System.currentTimeMillis());

        // Sharing: the creator is the first account in the group, linked to their own name if it is listed
        List<String> uids = new ArrayList<>();
        uids.add(currentUid);
        group.setMemberUids(uids);
        String myFirstName = UiUtils.currentUserName(this).trim().split("\\s+")[0];
        for (String m : memberList) {
            if (m.equalsIgnoreCase(myFirstName)) {
                java.util.Map<String, String> links = new java.util.HashMap<>();
                links.put(currentUid, m);
                group.setMemberLinks(links);
                break;
            }
        }
        createWithUniqueCode(group, 0);
    }

    /** Picks an unused invite code, saves the group, then saves invites/{code}. */
    private void createWithUniqueCode(Group group, int attempt) {
        String code = Group.newInviteCode();
        db.collection("invites").document(code).get()
                .addOnSuccessListener(existing -> {
                    if (existing.exists() && attempt < 5) {
                        createWithUniqueCode(group, attempt + 1); // extremely rare collision
                        return;
                    }
                    group.setInviteCode(code);
                    db.collection("groups").document(group.getId()).set(group)
                            .continueWithTask(t -> {
                                if (!t.isSuccessful() && t.getException() != null) throw t.getException();
                                return SharedData.writeInvite(db, code, group);
                            })
                            .addOnSuccessListener(unused -> {
                                Toast.makeText(this, "Group created! Share code " + code + " with your roommates",
                                        Toast.LENGTH_LONG).show();
                                finish();
                            })
                            .addOnFailureListener(this::onCreateFailed);
                })
                .addOnFailureListener(this::onCreateFailed);
    }

    private void onCreateFailed(@NonNull Exception e) {
        btnSaveGroup.setEnabled(true);
        Toast.makeText(this, "Failed to create group: " + e.getMessage(), Toast.LENGTH_LONG).show();
    }

    static boolean containsIgnoreCase(List<String> list, String value) {
        for (String s : list) if (s.equalsIgnoreCase(value)) return true;
        return false;
    }
}
