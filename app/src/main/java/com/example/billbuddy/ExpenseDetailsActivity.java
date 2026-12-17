package com.example.billbuddy;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Locale;

/**
 * Read screen for one expense (the "R" of CRUD's detail view).
 * Receives the Expense through an Intent, shows every field, and offers Edit and Delete.
 * Re-reads the document from Firestore in onResume so changes made on the edit screen show up.
 */
public class ExpenseDetailsActivity extends AppCompatActivity {

    public static final String EXTRA_EXPENSE = "expense";

    /** Online banner image (loaded with Glide). Fixed Picsum photo ids chosen to match each category. */
    private static final String BANNER_URL = "https://picsum.photos/id/%d/800/440";

    private static int bannerPhotoId(String category) {
        switch (category) {
            case "Food": return 292;          // vegetables on a chopping board
            case "Groceries": return 1080;    // strawberries
            case "Rent": return 164;          // row of houses
            case "Utilities": return 1048;    // buildings
            case "Travel": return 1018;       // green hills
            case "Entertainment": return 1067; // city at sunset
            case "Shopping": return 1031;     // skyscraper
            case Expense.CATEGORY_SETTLEMENT: return 431; // coffee and a bill
            default: return 225;              // teapot
        }
    }

    private Expense expense;
    private FirebaseFirestore db;

    private ImageView ivBanner;
    private TextView tvEmoji, tvTitle, tvCategory, tvAmount, tvShare;
    private LinearLayout containerInfo, containerSplit;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_expense_details);

        db = FirebaseFirestore.getInstance();
        expense = (Expense) getIntent().getSerializableExtra(EXTRA_EXPENSE);
        if (expense == null) {
            Toast.makeText(this, "Expense not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        ivBanner = findViewById(R.id.ivBanner);
        tvEmoji = findViewById(R.id.tvDetailEmoji);
        tvTitle = findViewById(R.id.tvDetailTitle);
        tvCategory = findViewById(R.id.tvDetailCategory);
        tvAmount = findViewById(R.id.tvDetailAmount);
        tvShare = findViewById(R.id.tvDetailShare);
        containerInfo = findViewById(R.id.containerInfo);
        containerSplit = findViewById(R.id.containerSplit);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnDetailEdit).setOnClickListener(v -> openEdit());
        findViewById(R.id.btnDetailDelete).setOnClickListener(v -> confirmDelete());

        // Settlements are created from the Balances screen and can only be removed, not edited
        if (expense.isSettlement()) findViewById(R.id.btnDetailEdit).setVisibility(View.GONE);

        bind();
    }

    /** Activity lifecycle: refresh from Firestore every time the screen comes back to the front. */
    @Override
    protected void onResume() {
        super.onResume();
        if (expense == null) return;
        try {
            db.collection("expenses").document(expense.getId()).get()
                    .addOnSuccessListener(doc -> {
                        if (isFinishing()) return;
                        if (!doc.exists()) {
                            finish(); // it was deleted on the edit screen
                            return;
                        }
                        Expense fresh = doc.toObject(Expense.class);
                        if (fresh != null) {
                            expense = fresh;
                            bind();
                        }
                    });
        } catch (Exception e) {
            Toast.makeText(this, "Couldn't refresh: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void bind() {
        String category = expense.getCategory() != null ? expense.getCategory() : "Other";

        Glide.with(this)
                .load(String.format(Locale.US, BANNER_URL, bannerPhotoId(category)))
                .placeholder(R.drawable.bg_gradient_full) // local image while loading
                .error(R.drawable.bg_gradient_full)       // local image if offline
                .centerCrop()
                .into(ivBanner);

        tvEmoji.setText(Expense.emojiFor(category));
        tvTitle.setText(expense.getTitle());
        tvCategory.setText(category);
        tvAmount.setText(UiUtils.money(this, expense.getAmount()));
        int n = expense.getSplitAmong().size();
        tvShare.setText(expense.isSettlement()
                ? "Repayment"
                : UiUtils.money(this, expense.shareAmount()) + " per person · " + n + (n == 1 ? " person" : " people"));

        containerInfo.removeAllViews();
        addInfo("Group", expense.getGroupName());
        addInfo("Paid by", expense.getPaidBy());
        addInfo("Date", UiUtils.formatDate(expense.getDate()));
        addInfo("Notes", expense.getNotes() == null || expense.getNotes().isEmpty() ? "—" : expense.getNotes());

        containerSplit.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        for (String person : expense.getSplitAmong()) {
            View row = inflater.inflate(R.layout.item_member_balance, containerSplit, false);
            UiUtils.bindAvatar(row.findViewById(R.id.tvAvatar), person);
            ((TextView) row.findViewById(R.id.tvMemberName)).setText(person);
            ((TextView) row.findViewById(R.id.tvMemberPaid)).setText(
                    person.equals(expense.getPaidBy()) ? "Paid the bill" : "Owes " + expense.getPaidBy());
            ((TextView) row.findViewById(R.id.tvMemberStatus)).setText("share");
            TextView amount = row.findViewById(R.id.tvMemberBalance);
            amount.setText(UiUtils.money(this, expense.shareAmount()));
            amount.setTextColor(getColor(R.color.text_primary));
            containerSplit.addView(row);
        }
    }

    private void addInfo(String label, String value) {
        View row = LayoutInflater.from(this).inflate(R.layout.item_info_row, containerInfo, false);
        ((TextView) row.findViewById(R.id.tvInfoLabel)).setText(label);
        ((TextView) row.findViewById(R.id.tvInfoValue)).setText(value != null ? value : "—");
        containerInfo.addView(row);
    }

    private void openEdit() {
        Intent intent = new Intent(this, AddExpenseActivity.class);
        intent.putExtra(AddExpenseActivity.EXTRA_EXPENSE, expense);
        startActivity(intent);
    }

    private void confirmDelete() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(expense.isSettlement() ? "Undo settlement?" : "Delete expense?")
                .setMessage("\"" + expense.getTitle() + "\" (" + UiUtils.money(this, expense.getAmount())
                        + ") will be removed and balances recalculated.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (d, w) -> {
                    try {
                        db.collection("expenses").document(expense.getId()).delete()
                                .addOnSuccessListener(unused -> {
                                    Toast.makeText(this, "Expense deleted", Toast.LENGTH_SHORT).show();
                                    finish();
                                })
                                .addOnFailureListener(e -> Toast.makeText(this,
                                        "Couldn't delete: " + e.getMessage(), Toast.LENGTH_LONG).show());
                    } catch (Exception e) {
                        Toast.makeText(this, "Couldn't delete: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                })
                .show();
    }
}
