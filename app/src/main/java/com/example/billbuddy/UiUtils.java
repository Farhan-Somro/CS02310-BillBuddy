package com.example.billbuddy;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.text.TextUtils;
import android.widget.TextView;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Shared helpers for currency formatting, avatars and session info.
 */
public final class UiUtils {

    /** Settings live in their own file so they survive logout (which clears the session prefs). */
    private static final String SETTINGS_PREFS = "BillBuddySettings";
    private static final String KEY_CURRENCY_INDEX = "currencyIndex";
    /** Pakistani Rupee is the default currency. */
    private static final int DEFAULT_CURRENCY_INDEX = 3;

    public static final String[] CURRENCY_LABELS = {
            "$  US Dollar (USD)", "€  Euro (EUR)", "£  British Pound (GBP)", "Rs  Pakistani Rupee (PKR)",
            "₹  Indian Rupee (INR)", "¥  Japanese Yen (JPY)", "C$  Canadian Dollar (CAD)", "AED  UAE Dirham (AED)"
    };
    private static final String[] CURRENCY_SYMBOLS = {"$", "€", "£", "Rs ", "₹", "¥", "C$", "AED "};

    private static final int[] AVATAR_COLORS = {
            0xFF6366F1, 0xFF8B5CF6, 0xFFEC4899, 0xFFF59E0B, 0xFF10B981, 0xFF06B6D4, 0xFFF97316, 0xFF3B82F6
    };

    private UiUtils() {
    }

    // ---------- Currency ----------

    public static int getCurrencyIndex(Context ctx) {
        int idx = ctx.getSharedPreferences(SETTINGS_PREFS, Context.MODE_PRIVATE).getInt(KEY_CURRENCY_INDEX, DEFAULT_CURRENCY_INDEX);
        return (idx >= 0 && idx < CURRENCY_SYMBOLS.length) ? idx : DEFAULT_CURRENCY_INDEX;
    }

    public static void setCurrencyIndex(Context ctx, int index) {
        ctx.getSharedPreferences(SETTINGS_PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_CURRENCY_INDEX, index).apply();
    }

    public static String currencySymbol(Context ctx) {
        return CURRENCY_SYMBOLS[getCurrencyIndex(ctx)].trim();
    }

    public static String money(Context ctx, double amount) {
        String symbol = CURRENCY_SYMBOLS[getCurrencyIndex(ctx)];
        return symbol + String.format(Locale.US, "%,.2f", Math.abs(amount));
    }

    // ---------- Dates ----------

    /** Expense dates are stored as UTC midnight (what MaterialDatePicker returns), so format in UTC. */
    public static String formatDate(long millis) {
        return utcFormat("dd MMM yyyy").format(new Date(millis));
    }

    public static String formatShortDate(long millis) {
        return utcFormat("dd MMM").format(new Date(millis));
    }

    private static SimpleDateFormat utcFormat(String pattern) {
        SimpleDateFormat f = new SimpleDateFormat(pattern, Locale.getDefault());
        f.setTimeZone(TimeZone.getTimeZone("UTC"));
        return f;
    }

    // ---------- Avatars ----------

    public static String initials(String name) {
        if (TextUtils.isEmpty(name)) return "?";
        String[] parts = name.trim().split("\\s+");
        String first = parts[0].substring(0, 1);
        String second = parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : "";
        return (first + second).toUpperCase(Locale.getDefault());
    }

    public static int colorFor(String key) {
        int hash = key == null ? 0 : key.hashCode();
        return AVATAR_COLORS[Math.abs(hash % AVATAR_COLORS.length)];
    }

    /** Turns a TextView with @drawable/bg_circle into a coloured initials avatar. */
    public static void bindAvatar(TextView view, String name) {
        view.setText(initials(name));
        view.setTextColor(Color.WHITE);
        view.setBackgroundTintList(ColorStateList.valueOf(colorFor(name)));
    }

    // ---------- Form errors ----------

    /**
     * Shows an error inside the field's Material outline (instead of the legacy popup),
     * focuses it, and clears the error as soon as the user edits the field.
     */
    public static void fieldError(TextInputEditText field, String message) {
        TextInputLayout til = null;
        for (android.view.ViewParent p = field.getParent(); p != null; p = p.getParent()) {
            if (p instanceof TextInputLayout) {
                til = (TextInputLayout) p;
                break;
            }
        }
        if (til == null) {
            field.setError(message);
        } else {
            final TextInputLayout layout = til;
            layout.setError(message);
            field.addTextChangedListener(new AddExpenseActivity.SimpleWatcher(() -> layout.setError(null)));
        }
        field.requestFocus();
    }

    /** Turns raw Firebase errors into something a user (or developer) can act on. */
    public static String friendlyAuthError(Exception e, String fallback) {
        String msg = e != null && e.getMessage() != null ? e.getMessage() : fallback;
        if (msg.contains("API key not valid")) {
            return "Firebase isn't set up for this app yet (invalid API key in google-services.json).";
        }
        if (msg.contains("network error") || msg.contains("Unable to resolve host")) {
            return "No internet connection. Please try again.";
        }
        return msg;
    }

    // ---------- Session ----------

    /** Current Firebase uid, or empty string if signed out. */
    public static String currentUid() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return user != null ? user.getUid() : "";
    }

    public static String currentUserName(Context ctx) {
        SharedPreferences prefs = ctx.getSharedPreferences(LoginActivity.PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getString(LoginActivity.KEY_USER_NAME, "there");
    }
}
