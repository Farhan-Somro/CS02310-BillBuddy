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
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

/**
 * SignUpActivity handles registration of new users with Email/Password.
 * It validates form fields, registers user in Firebase Authentication,
 * saves user profile details in Firestore, updates SharedPreferences,
 * and navigates directly to HomeActivity.
 */
public class SignUpActivity extends AppCompatActivity {

    // UI View References
    private TextInputEditText etName, etEmail, etPassword, etConfirmPassword;
    private MaterialButton btnSignUp;
    private TextView tvGotoLogin;

    // Firebase References
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    /**
     * Initializes activity views and attaches click listeners.
     *
     * @param savedInstanceState Saved instance state bundle.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sign_up);

        // Initialize Firebase services
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Bind layout views using findViewById
        etName = findViewById(R.id.etName);
        etEmail = findViewById(R.id.etEmailSignUp);
        etPassword = findViewById(R.id.etPasswordSignUp);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);
        btnSignUp = findViewById(R.id.btnSignUp);
        tvGotoLogin = findViewById(R.id.tvGotoLogin);

        // Set click listener for registration button
        btnSignUp.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                registerUser();
            }
        });

        // Set click listener to navigate back to LoginActivity
        tvGotoLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(SignUpActivity.this, LoginActivity.class);
                // Pass whatever email was typed so the user doesn't have to type it again
                String typedEmail = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
                intent.putExtra("email", typedEmail);
                startActivity(intent);
                finish();
            }
        });
    }

    /**
     * Validates form input fields and initiates Firebase user creation.
     */
    private void registerUser() {
        String name = etName.getText() != null ? etName.getText().toString().trim() : "";
        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
        String password = etPassword.getText() != null ? etPassword.getText().toString() : "";
        String confirmPassword = etConfirmPassword.getText() != null ? etConfirmPassword.getText().toString() : "";

        // Form Validation with setError()
        if (TextUtils.isEmpty(name)) {
            UiUtils.fieldError(etName, "Full name is required");
            return;
        }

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

        if (password.length() < 6) {
            UiUtils.fieldError(etPassword, "Password must be at least 6 characters long");
            return;
        }

        if (!password.equals(confirmPassword)) {
            UiUtils.fieldError(etConfirmPassword, "Passwords do not match");
            return;
        }

        // Disable button to prevent duplicate sign-up requests
        setLoadingState(true);

        // Firebase Auth user creation
        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, new OnCompleteListener<AuthResult>() {
                    @Override
                    public void onComplete(@NonNull Task<AuthResult> task) {
                        if (task.isSuccessful()) {
                            FirebaseUser firebaseUser = mAuth.getCurrentUser();
                            if (firebaseUser != null) {
                                String uid = firebaseUser.getUid();
                                saveUserToFirestore(uid, name, email);
                            } else {
                                setLoadingState(false);
                                Toast.makeText(SignUpActivity.this, "Sign Up Failed: Could not get user ID", Toast.LENGTH_LONG).show();
                            }
                        } else {
                            Exception exception = task.getException();
                            String errorMsg = UiUtils.friendlyAuthError(exception, "Registration failed");

                            setLoadingState(false);
                            Toast.makeText(SignUpActivity.this, "Sign up failed: " + errorMsg, Toast.LENGTH_LONG).show();
                        }
                    }
                });
    }

    /**
     * Saves user profile record in Firestore "users" collection and navigates to HomeActivity.
     *
     * @param uid   Firebase user identifier.
     * @param name  Full name of user.
     * @param email Email address of user.
     */
    private void saveUserToFirestore(String uid, String name, String email) {
        User user = new User(uid, name, email, System.currentTimeMillis());

        db.collection("users").document(uid)
                .set(user)
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void aVoid) {
                        completeRegistrationAndNavigate(uid, name, email);
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        // Proceed to home activity even if firestore save fails
                        completeRegistrationAndNavigate(uid, name, email);
                    }
                });
    }

    /**
     * Saves session details into SharedPreferences and navigates directly to HomeActivity.
     */
    private void completeRegistrationAndNavigate(String uid, String name, String email) {
        // Save user profile details to SharedPreferences
        SharedPreferences sharedPreferences = getSharedPreferences(LoginActivity.PREFS_NAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putBoolean(LoginActivity.KEY_IS_LOGGED_IN, true);
        editor.putString(LoginActivity.KEY_USER_ID, uid);
        editor.putString(LoginActivity.KEY_USER_NAME, name);
        editor.putString(LoginActivity.KEY_USER_EMAIL, email);
        editor.apply();

        Toast.makeText(SignUpActivity.this, "Registration Successful! Welcome, " + name, Toast.LENGTH_SHORT).show();

        // Launch HomeActivity and clear activity backstack
        Intent intent = new Intent(SignUpActivity.this, HomeActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    /**
     * Enables or disables UI elements during asynchronous sign-up operation.
     */
    private void setLoadingState(boolean isLoading) {
        if (btnSignUp != null) {
            btnSignUp.setEnabled(!isLoading);
            btnSignUp.setText(isLoading ? "Creating account…" : getString(R.string.btn_signup));
        }
    }
}

