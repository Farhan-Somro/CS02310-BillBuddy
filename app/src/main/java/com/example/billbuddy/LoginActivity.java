package com.example.billbuddy;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

/**
 * LoginActivity handles user authentication with Email and Password.
 * Upon successful authentication, user session state is saved to SharedPreferences,
 * and the user is redirected to HomeActivity.
 */
public class LoginActivity extends AppCompatActivity {

    public static final String PREFS_NAME = "BillBuddyPrefs";
    public static final String KEY_IS_LOGGED_IN = "isLoggedIn";
    public static final String KEY_USER_ID = "userId";
    public static final String KEY_USER_NAME = "userName";
    public static final String KEY_USER_EMAIL = "userEmail";

    private TextInputEditText etEmail, etPassword;
    private MaterialButton btnLogin;
    private TextView tvGotoSignUp;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    /**
     * Initializes views, extracts intent extras (e.g. email from SignUp), and sets click listeners.
     *
     * @param savedInstanceState Saved instance state bundle.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        tvGotoSignUp = findViewById(R.id.tvGotoSignUp);

        // Pre-fill email if passed from SignUpActivity
        if (getIntent() != null && getIntent().hasExtra("email")) {
            String passedEmail = getIntent().getStringExtra("email");
            if (passedEmail != null && etEmail != null) {
                etEmail.setText(passedEmail);
            }
        }

        btnLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                loginUser();
            }
        });

        findViewById(R.id.tvForgotPassword).setOnClickListener(v -> sendPasswordReset());

        tvGotoSignUp.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(LoginActivity.this, SignUpActivity.class);
                startActivity(intent);
            }
        });
    }

    /**
     * Validates email and password inputs and attempts Firebase login.
     */
    private void loginUser() {
        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
        // Passwords are not trimmed: spaces can be part of a real password
        String password = etPassword.getText() != null ? etPassword.getText().toString() : "";

        if (TextUtils.isEmpty(email)) {
            UiUtils.fieldError(etEmail, "Email is required");
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            UiUtils.fieldError(etEmail, "Please enter a valid email address");
            return;
        }

        if (TextUtils.isEmpty(password)) {
            UiUtils.fieldError(etPassword, "Password is required");
            return;
        }

        setLoading(true);
        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, new OnCompleteListener<AuthResult>() {
                    @Override
                    public void onComplete(@NonNull Task<AuthResult> task) {
                        if (task.isSuccessful()) {
                            FirebaseUser user = mAuth.getCurrentUser();
                            if (user != null) {
                                fetchAndSaveUserProfile(user.getUid(), user.getEmail());
                            }
                        } else {
                            setLoading(false);
                            Exception exception = task.getException();
                            String errorMsg = UiUtils.friendlyAuthError(exception, "Authentication failed");
                            Toast.makeText(LoginActivity.this, "Login failed: " + errorMsg, Toast.LENGTH_LONG).show();
                        }
                    }
                });
    }

    private void setLoading(boolean loading) {
        btnLogin.setEnabled(!loading);
        btnLogin.setText(loading ? "Logging in…" : getString(R.string.btn_login));
    }

    /**
     * Sends a Firebase password-reset email to the address in the email field.
     */
    private void sendPasswordReset() {
        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            UiUtils.fieldError(etEmail, "Enter your email above first");
            return;
        }
        mAuth.sendPasswordResetEmail(email)
                .addOnSuccessListener(unused -> Toast.makeText(this,
                        "Password reset link sent to " + email, Toast.LENGTH_LONG).show())
                .addOnFailureListener(e -> Toast.makeText(this,
                        "Couldn't send reset email: " + UiUtils.friendlyAuthError(e, "unknown error"), Toast.LENGTH_LONG).show());
    }

    /**
     * Fetches user details from Firestore and persists session preferences before entering HomeActivity.
     *
     * @param uid   Firebase user UID.
     * @param email User email address.
     */
    private void fetchAndSaveUserProfile(String uid, String email) {
        db.collection("users").document(uid).get()
                .addOnCompleteListener(new OnCompleteListener<DocumentSnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<DocumentSnapshot> task) {
                        String name = "Roommate";
                        if (task.isSuccessful() && task.getResult() != null && task.getResult().exists()) {
                            String fetchedName = task.getResult().getString("name");
                            if (!TextUtils.isEmpty(fetchedName)) {
                                name = fetchedName;
                            }
                        } else if (email != null && email.contains("@")) {
                            name = email.split("@")[0];
                        }

                        savePreferencesAndNavigate(uid, name, email);
                    }
                });
    }

    /**
     * Saves user profile details to SharedPreferences and launches HomeActivity.
     */
    private void savePreferencesAndNavigate(String uid, String name, String email) {
        SharedPreferences sharedPreferences = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putBoolean(KEY_IS_LOGGED_IN, true);
        editor.putString(KEY_USER_ID, uid);
        editor.putString(KEY_USER_NAME, name);
        editor.putString(KEY_USER_EMAIL, email);
        editor.apply();

        Toast.makeText(LoginActivity.this, "Welcome back, " + name + "!", Toast.LENGTH_SHORT).show();

        // Launch HomeActivity and clear activity backstack
        Intent intent = new Intent(LoginActivity.this, HomeActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
