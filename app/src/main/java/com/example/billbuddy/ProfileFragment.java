package com.example.billbuddy;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ServerValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.HashMap;
import java.util.Map;

/**
 * Shows the user's profile and lets them change their name, currency, send feedback and log out.
 */
public class ProfileFragment extends Fragment {

    private TextView tvProfileName, tvProfileEmail, tvAvatar;
    private TextInputEditText etFeedback;
    private MaterialButton btnSubmitFeedback;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    public ProfileFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        tvProfileName = view.findViewById(R.id.tvProfileName);
        tvProfileEmail = view.findViewById(R.id.tvProfileEmail);
        tvAvatar = view.findViewById(R.id.tvProfileAvatar);
        etFeedback = view.findViewById(R.id.etFeedback);
        btnSubmitFeedback = view.findViewById(R.id.btnSubmitFeedback);

        setupCurrency(view.findViewById(R.id.actCurrency));
        loadUserProfile();

        view.findViewById(R.id.rowEditName).setOnClickListener(v -> showEditNameDialog());
        view.findViewById(R.id.btnLogout).setOnClickListener(v -> confirmLogout());
        btnSubmitFeedback.setOnClickListener(v -> submitFeedback());

        return view;
    }

    private void setupCurrency(MaterialAutoCompleteTextView act) {
        act.setSimpleItems(UiUtils.CURRENCY_LABELS);
        act.setText(UiUtils.CURRENCY_LABELS[UiUtils.getCurrencyIndex(requireContext())], false);
        act.setOnItemClickListener((parent, v, position, id) -> {
            UiUtils.setCurrencyIndex(requireContext(), position);
            Toast.makeText(getContext(), "Currency updated", Toast.LENGTH_SHORT).show();
        });
    }

    private void showName(String name) {
        tvProfileName.setText(name);
        UiUtils.bindAvatar(tvAvatar, name);
    }

    private void loadUserProfile() {
        SharedPreferences prefs = requireContext().getSharedPreferences(LoginActivity.PREFS_NAME, Context.MODE_PRIVATE);
        FirebaseUser currentUser = mAuth.getCurrentUser();

        showName(prefs.getString(LoginActivity.KEY_USER_NAME, "User"));
        String email = prefs.getString(LoginActivity.KEY_USER_EMAIL, "");
        if (TextUtils.isEmpty(email) && currentUser != null) email = currentUser.getEmail();
        tvProfileEmail.setText(email != null ? email : "");

        if (currentUser == null) return;
        db.collection("users").document(currentUser.getUid()).get()
                .addOnSuccessListener(doc -> {
                    if (!isAdded() || doc == null || !doc.exists()) return;
                    String fetchedName = doc.getString("name");
                    String fetchedEmail = doc.getString("email");
                    if (!TextUtils.isEmpty(fetchedName)) {
                        showName(fetchedName);
                        prefs.edit().putString(LoginActivity.KEY_USER_NAME, fetchedName).apply();
                    }
                    if (!TextUtils.isEmpty(fetchedEmail)) {
                        tvProfileEmail.setText(fetchedEmail);
                        prefs.edit().putString(LoginActivity.KEY_USER_EMAIL, fetchedEmail).apply();
                    }
                });
    }

    private void showEditNameDialog() {
        Context ctx = requireContext();
        TextInputLayout til = new TextInputLayout(ctx);
        TextInputEditText input = new TextInputEditText(til.getContext());
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        input.setText(tvProfileName.getText());
        input.setSelection(input.getText() != null ? input.getText().length() : 0);
        til.addView(input);
        til.setHint("Your name");

        FrameLayout wrapper = new FrameLayout(ctx);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        wrapper.setPadding(pad, pad / 2, pad, 0);
        wrapper.addView(til);

        new MaterialAlertDialogBuilder(ctx)
                .setTitle("Edit display name")
                .setView(wrapper)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (dialog, which) -> {
                    String newName = input.getText() != null ? input.getText().toString().trim() : "";
                    if (TextUtils.isEmpty(newName)) return;
                    showName(newName);
                    ctx.getSharedPreferences(LoginActivity.PREFS_NAME, Context.MODE_PRIVATE)
                            .edit().putString(LoginActivity.KEY_USER_NAME, newName).apply();

                    FirebaseUser user = mAuth.getCurrentUser();
                    if (user != null) {
                        // merge() works even if the profile document was never created
                        Map<String, Object> data = new HashMap<>();
                        data.put("name", newName);
                        data.put("uid", user.getUid());
                        data.put("email", user.getEmail());
                        db.collection("users").document(user.getUid()).set(data, SetOptions.merge());
                    }
                    Toast.makeText(ctx, "Name updated", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    /**
     * Lab 9: feedback is stored in Firebase Realtime Database under /feedback/{pushId}.
     * (Groups and expenses live in Firestore; feedback is a simple append-only log, a good fit for RTDB.)
     */
    private void submitFeedback() {
        String text = etFeedback.getText() != null ? etFeedback.getText().toString().trim() : "";
        if (TextUtils.isEmpty(text)) {
            UiUtils.fieldError(etFeedback, "Feedback cannot be empty");
            return;
        }
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            Toast.makeText(getContext(), "Please log in again", Toast.LENGTH_SHORT).show();
            return;
        }
        Map<String, Object> data = new HashMap<>();
        data.put("message", text);
        data.put("uid", user.getUid());
        data.put("email", user.getEmail());
        data.put("createdAt", ServerValue.TIMESTAMP);

        btnSubmitFeedback.setEnabled(false);
        try {
            DatabaseReference ref = FirebaseDatabase.getInstance().getReference("feedback").push();
            ref.setValue(data)
                    .addOnSuccessListener(unused -> {
                        if (!isAdded()) return;
                        btnSubmitFeedback.setEnabled(true);
                        etFeedback.setText("");
                        Toast.makeText(getContext(), "Thanks for your feedback! 💜", Toast.LENGTH_SHORT).show();
                    })
                    .addOnFailureListener(e -> {
                        if (!isAdded()) return;
                        btnSubmitFeedback.setEnabled(true);
                        Toast.makeText(getContext(), "Couldn't send feedback: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    });
        } catch (Exception e) {
            // e.g. Realtime Database URL missing from google-services.json
            btnSubmitFeedback.setEnabled(true);
            Toast.makeText(getContext(), "Couldn't send feedback: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void confirmLogout() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Log out?")
                .setMessage("You can log back in any time with your email and password.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Log out", (d, w) -> logoutUser())
                .show();
    }

    private void logoutUser() {
        mAuth.signOut();
        requireContext().getSharedPreferences(LoginActivity.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().apply();

        Intent intent = new Intent(getActivity(), LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        if (getActivity() != null) getActivity().finish();
    }
}
