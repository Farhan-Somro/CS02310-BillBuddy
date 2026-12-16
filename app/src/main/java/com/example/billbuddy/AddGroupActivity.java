package com.example.billbuddy;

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

        db.collection("groups").document(groupId)
                .set(group)
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void aVoid) {
                        Toast.makeText(AddGroupActivity.this, "Group created successfully!", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        btnSaveGroup.setEnabled(true);
                        Toast.makeText(AddGroupActivity.this, "Failed to create group: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
    }

    static boolean containsIgnoreCase(List<String> list, String value) {
        for (String s : list) if (s.equalsIgnoreCase(value)) return true;
        return false;
    }
}
