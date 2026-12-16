package com.example.billbuddy;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.TextUtils;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Joins a group that someone shared: looks up invites/{code}, lets the user pick which member name
 * is theirs, then adds their account to the group's memberUids.
 */
public class JoinGroupActivity extends AppCompatActivity {

    private TextInputEditText etCode;
    private MaterialButton btnFind, btnJoin;
    private View cardFound;
    private TextView tvAvatar, tvName, tvMembers;
    private ChipGroup chipGroupWho;

    private FirebaseFirestore db;
    private String foundGroupId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_join_group);
        db = FirebaseFirestore.getInstance();

        etCode = findViewById(R.id.etCode);
        btnFind = findViewById(R.id.btnFind);
        btnJoin = findViewById(R.id.btnJoin);
        cardFound = findViewById(R.id.cardFound);
        tvAvatar = findViewById(R.id.tvFoundAvatar);
        tvName = findViewById(R.id.tvFoundName);
        tvMembers = findViewById(R.id.tvFoundMembers);
        chipGroupWho = findViewById(R.id.chipGroupWho);

        // Always show the code in capitals, max 6 characters
        etCode.setFilters(new InputFilter[]{new InputFilter.AllCaps(), new InputFilter.LengthFilter(Group.CODE_LENGTH)});

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        btnFind.setOnClickListener(v -> findGroup());
        btnJoin.setOnClickListener(v -> joinGroup());
        etCode.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                findGroup();
                return true;
            }
            return false;
        });

        // A code can also arrive through an Intent (e.g. from a shared link in future versions)
        String code = getIntent().getStringExtra("code");
        if (code != null) etCode.setText(code);
    }

    private String typedCode() {
        String c = etCode.getText() != null ? etCode.getText().toString() : "";
        return c.trim().toUpperCase(Locale.US);
    }

    /** Reads invites/{code}. Codes can be looked up one at a time but never listed. */
    private void findGroup() {
        String code = typedCode();
        if (code.length() != Group.CODE_LENGTH) {
            UiUtils.fieldError(etCode, "Codes have " + Group.CODE_LENGTH + " characters");
            return;
        }
        btnFind.setEnabled(false);
        cardFound.setVisibility(View.GONE);
        try {
            db.collection("invites").document(code).get()
                    .addOnSuccessListener(this::showInvite)
                    .addOnFailureListener(e -> {
                        btnFind.setEnabled(true);
                        Toast.makeText(this, "Couldn't check the code: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    });
        } catch (Exception e) {
            btnFind.setEnabled(true);
            Toast.makeText(this, "Couldn't check the code: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void showInvite(DocumentSnapshot invite) {
        btnFind.setEnabled(true);
        if (!invite.exists()) {
            UiUtils.fieldError(etCode, "No group found with this code");
            return;
        }
        foundGroupId = invite.getString("groupId");
        String name = invite.getString("groupName");
        @SuppressWarnings("unchecked")
        List<String> members = (List<String>) invite.get("members");
        if (members == null) members = new ArrayList<>();

        UiUtils.bindAvatar(tvAvatar, name);
        tvAvatar.setBackgroundTintList(ColorStateList.valueOf(UiUtils.colorFor(name)));
        tvName.setText(name);
        tvMembers.setText(members.size() + " members · " + TextUtils.join(", ", members));

        chipGroupWho.removeAllViews();
        String myName = UiUtils.currentUserName(this).trim().split("\\s+")[0];
        for (String m : members) {
            Chip chip = new Chip(this);
            chip.setText(m);
            chip.setCheckable(true);
            chip.setId(View.generateViewId());
            chipGroupWho.addView(chip);
            if (m.equalsIgnoreCase(myName)) chip.setChecked(true); // best guess from the profile name
        }
        cardFound.setVisibility(View.VISIBLE);
    }

    /** Adds this account to the group (allowed by the security rules only if nothing else changes). */
    private void joinGroup() {
        if (foundGroupId == null) return;
        int checked = chipGroupWho.getCheckedChipId();
        if (checked == View.NO_ID) {
            Toast.makeText(this, "Pick which member you are", Toast.LENGTH_SHORT).show();
            return;
        }
        String who = ((Chip) findViewById(checked)).getText().toString();
        String uid = UiUtils.currentUid();

        Map<String, Object> update = new HashMap<>();
        update.put("memberUids", FieldValue.arrayUnion(uid));
        update.put("memberLinks." + uid, who);

        btnJoin.setEnabled(false);
        db.collection("groups").document(foundGroupId).update(update)
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this, "Joined " + tvName.getText() + " as " + who + "!", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    btnJoin.setEnabled(true);
                    String msg = e.getMessage() != null && e.getMessage().contains("PERMISSION_DENIED")
                            ? "You are already a member of this group (or the code is no longer valid)."
                            : "Couldn't join: " + e.getMessage();
                    Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
                });
    }
}
