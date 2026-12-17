package com.example.billbuddy;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.LinearLayout;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

/**
 * SplashActivity serves as the launcher screen for BillBuddy.
 * It displays an animated logo for 2.5 seconds and checks the Firebase user login state.
 */
public class SplashActivity extends AppCompatActivity {

    private static final int SPLASH_DURATION = 2500; // 2.5 seconds delay

    /**
     * Initializes the splash screen activity, triggers layout animation, and handles routing.
     *
     * @param savedInstanceState Saved instance state bundle.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        // Find the logo container layout
        LinearLayout logoLayout = findViewById(R.id.logoLayout);

        // Load and start scale/alpha animation from res/anim/splash_anim.xml
        Animation splashAnim = AnimationUtils.loadAnimation(this, R.anim.splash_anim);
        if (logoLayout != null) {
            logoLayout.startAnimation(splashAnim);
        }

        // Handler to post a delayed action after 2.5 seconds
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                checkAuthAndNavigate();
            }
        }, SPLASH_DURATION);
    }

    /**
     * Checks if a user is currently logged in via FirebaseAuth.
     * Navigates to HomeActivity if logged in, otherwise navigates to LoginActivity.
     */
    private void checkAuthAndNavigate() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        Intent intent;
        if (currentUser != null) {
            // User is authenticated, navigate directly to HomeActivity
            intent = new Intent(SplashActivity.this, HomeActivity.class);
        } else {
            // User is not authenticated, navigate to LoginActivity
            intent = new Intent(SplashActivity.this, LoginActivity.class);
        }
        startActivity(intent);
        finish(); // Finish SplashActivity so user cannot return to it via Back button
    }
}
