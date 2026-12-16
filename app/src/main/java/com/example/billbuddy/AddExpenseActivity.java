package com.example.billbuddy;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

/**
 * Creates a new expense, or edits / deletes an existing one when started with an "expense" extra.
 */
public class AddExpenseActivity extends AppCompatActivity {

    public static final String EXTRA_EXPENSE = "expense";
    public static final String EXTRA_GROUP_ID = "groupId";

    private EditText etAmount;
    private TextInputEditText etTitle, etDate, etNotes;
    private TextInputLayout tilTitle, tilGroup, tilPaidBy;
    private MaterialAutoCompleteTextView actGroup, actPaidBy;
    private ChipGroup chipGroupCategory, chipGroupSplit;
    private TextView tvPerPerson, tvSplitHint;
    private MaterialButton btnSave;

    private FirebaseFirestore db;
    private final List<Group> groups = new ArrayList<>();
    private Group selectedGroup;
    private String selectedPaidBy;
    private long selectedDate = MaterialDatePicker.todayInUtcMilliseconds();

    /** Non-null when editing. */
    private Expense editingExpense;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_expense);

        db = FirebaseFirestore.getInstance();
        editingExpense = (Expense) getIntent().getSerializableExtra(EXTRA_EXPENSE);

        etAmount = findViewById(R.id.etAmount);
        etTitle = findViewById(R.id.etTitle);
        etDate = findViewById(R.id.etDate);
        etNotes = findViewById(R.id.etNotes);
        tilTitle = findViewById(R.id.tilTitle);
        tilGroup = findViewById(R.id.tilGroup);
        tilPaidBy = findViewById(R.id.tilPaidBy);
        actGroup = findViewById(R.id.actGroup);
        actPaidBy = findViewById(R.id.actPaidBy);
        chipGroupCategory = findViewById(R.id.chipGroupCategory);
        chipGroupSplit = findViewById(R.id.chipGroupSplit);
        tvPerPerson = findViewById(R.id.tvPerPerson);
        tvSplitHint = findViewById(R.id.tvSplitHint);
        btnSave = findViewById(R.id.btnSaveExpense);
        ImageButton btnBack = findViewById(R.id.btnBack);
        ImageButton btnDelete = findViewById(R.id.btnDeleteExpense);
        TextView tvCurrency = findViewById(R.id.tvCurrencySymbol);

        tvCurrency.setText(UiUtils.currencySymbol(this));
        btnBack.setOnClickListener(v -> finish());

        buildCategoryChips();
        etDate.setText(UiUtils.formatDate(selectedDate));
        etDate.setOnClickListener(v -> showDatePicker());

        etAmount.addTextChangedListener(new SimpleWatcher(this::updatePerPerson));

        actGroup.setOnItemClickListener((parent, view, position, id) -> {
            tilGroup.setError(null);
            onGroupSelected(groups.get(position), null, null);
        });
        actPaidBy.setOnItemClickListener((parent, view, position, id) -> {
            tilPaidBy.setError(null);
            selectedPaidBy = (String) parent.getItemAtPosition(position);
        });

        if (editingExpense != null) {
            ((TextView) findViewById(R.id.tvExpenseScreenTitle)).setText("Edit expense");
            btnSave.setText("Update expense");
            btnDelete.setVisibility(View.VISIBLE);
            btnDelete.setOnClickListener(v -> confirmDelete());
            prefillFromExpense();
        }

        btnSave.setOnClickListener(v -> saveExpense());
        loadGroups();
    }

    // ---------- Setup ----------

    private void buildCategoryChips() {
        for (String category : Expense.CATEGORIES) {
            Chip chip = new Chip(this);
            chip.setText(Expense.emojiFor(category) + "  " + category);
            chip.setTag(category);
            chip.setCheckable(true);
            chip.setCheckedIconVisible(false);
            chip.setId(View.generateViewId());
            chipGroupCategory.addView(chip);
            if ("Other".equals(category)) chip.setChecked(true);
        }
    }

    private void prefillFromExpense() {
        Expense e = editingExpense;
        etAmount.setText(String.format(java.util.Locale.US, "%.2f", e.getAmount()));
        etTitle.setText(e.getTitle());
        etNotes.setText(e.getNotes());
        selectedDate = e.getDate() > 0 ? e.getDate() : selectedDate;
        etDate.setText(UiUtils.formatDate(selectedDate));
        for (int i = 0; i < chipGroupCategory.getChildCount(); i++) {
            Chip chip = (Chip) chipGroupCategory.getChildAt(i);
            if (chip.getTag().equals(e.getCategory())) chip.setChecked(true);
        }
    }

    private void loadGroups() {
        String uid = UiUtils.currentUid();
        db.collection("groups").whereArrayContains("memberUids", uid).get()
                .addOnSuccessListener(snapshot -> {
                    groups.clear();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        Group g = doc.toObject(Group.class);
                        if (g != null) groups.add(g);
                    }
                    if (groups.isEmpty()) {
                        Toast.makeText(this, "Create a group first, then add expenses to it", Toast.LENGTH_LONG).show();
                        finish();
                        return;
                    }
                    List<String> names = new ArrayList<>();
                    for (Group g : groups) names.add(g.getName());
                    actGroup.setSimpleItems(names.toArray(new String[0]));

                    String preselectId = editingExpense != null
                            ? editingExpense.getGroupId()
                            : getIntent().getStringExtra(EXTRA_GROUP_ID);
                    Group preselect = null;
                    for (Group g : groups) {
                        if (g.getId().equals(preselectId)) preselect = g;
                    }
                    if (preselect == null && groups.size() == 1) preselect = groups.get(0);

                    if (preselect != null) {
                        actGroup.setText(preselect.getName(), false);
                        if (editingExpense != null) {
                            onGroupSelected(preselect, editingExpense.getPaidBy(), editingExpense.getSplitAmong());
                        } else {
                            onGroupSelected(preselect, null, null);
                        }
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Couldn't load groups: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    /**
     * Populates "paid by" and split chips for the chosen group.
     * When editing, keeps the original payer / participants even if they were later removed from the group.
     */
    private void onGroupSelected(Group group, String paidBy, List<String> split) {
        selectedGroup = group;
        List<String> members = new ArrayList<>(group.getMembers() != null ? group.getMembers() : new ArrayList<>());
        if (paidBy != null && !members.contains(paidBy)) members.add(paidBy);
        if (split != null) {
            for (String s : split) if (!members.contains(s)) members.add(s);
        }

        actPaidBy.setSimpleItems(members.toArray(new String[0]));
        if (paidBy != null) {
            selectedPaidBy = paidBy;
        } else if (selectedPaidBy == null || !members.contains(selectedPaidBy)) {
            // Default payer: the member name linked to this account in a shared group, else the first member
            String me = group.nameOf(UiUtils.currentUid());
            selectedPaidBy = me != null && members.contains(me) ? me : (members.isEmpty() ? null : members.get(0));
        }
        actPaidBy.setText(selectedPaidBy != null ? selectedPaidBy : "", false);

        chipGroupSplit.removeAllViews();
        for (String member : members) {
            Chip chip = new Chip(this);
            chip.setText(member);
            chip.setCheckable(true);
            chip.setChecked(split == null || split.contains(member));
            chip.setOnCheckedChangeListener((c, checked) -> updatePerPerson());
            chipGroupSplit.addView(chip);
        }
        tvSplitHint.setVisibility(members.isEmpty() ? View.VISIBLE : View.GONE);
        updatePerPerson();
    }

    private void showDatePicker() {
        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText("Expense date")
                .setSelection(selectedDate)
                .build();
        picker.addOnPositiveButtonClickListener(selection -> {
            selectedDate = selection;
            etDate.setText(UiUtils.formatDate(selectedDate));
        });
        picker.show(getSupportFragmentManager(), "date");
    }

    // ---------- Helpers ----------

    private List<String> selectedParticipants() {
        List<String> list = new ArrayList<>();
        for (int i = 0; i < chipGroupSplit.getChildCount(); i++) {
            Chip chip = (Chip) chipGroupSplit.getChildAt(i);
            if (chip.isChecked()) list.add(chip.getText().toString());
        }
        return list;
    }

    private double parsedAmount() {
        try {
            return Double.parseDouble(etAmount.getText().toString().trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void updatePerPerson() {
        int n = selectedParticipants().size();
        double amount = parsedAmount();
        if (n == 0 || amount <= 0) {
            tvPerPerson.setVisibility(View.GONE);
        } else {
            tvPerPerson.setVisibility(View.VISIBLE);
            tvPerPerson.setText(UiUtils.money(this, amount / n) + " each");
        }
    }

    private String selectedCategory() {
        int id = chipGroupCategory.getCheckedChipId();
        Chip chip = id != View.NO_ID ? findViewById(id) : null;
        return chip != null ? (String) chip.getTag() : "Other";
    }

    // ---------- Save / delete ----------

    private void saveExpense() {
        double amount = parsedAmount();
        String title = etTitle.getText() != null ? etTitle.getText().toString().trim() : "";
        String notes = etNotes.getText() != null ? etNotes.getText().toString().trim() : "";
        List<String> participants = selectedParticipants();

        if (amount <= 0) {
            etAmount.setError("Enter an amount greater than 0");
            etAmount.requestFocus();
            return;
        }
        if (TextUtils.isEmpty(title)) {
            tilTitle.setError("Give this expense a name");
            etTitle.requestFocus();
            return;
        }
        tilTitle.setError(null);
        if (selectedGroup == null) {
            tilGroup.setError("Choose a group");
            return;
        }
        if (TextUtils.isEmpty(selectedPaidBy)) {
            tilPaidBy.setError("Who paid?");
            return;
        }
        if (participants.isEmpty()) {
            Toast.makeText(this, "Select at least one person to split with", Toast.LENGTH_SHORT).show();
            return;
        }

        String id = editingExpense != null ? editingExpense.getId() : db.collection("expenses").document().getId();
        long createdAt = editingExpense != null ? editingExpense.getCreatedAt() : System.currentTimeMillis();
        String createdBy = editingExpense != null && !TextUtils.isEmpty(editingExpense.getCreatedBy())
                ? editingExpense.getCreatedBy() : UiUtils.currentUid();

        Expense expense = new Expense(id, selectedGroup.getId(), selectedGroup.getName(), title, amount,
                selectedPaidBy, participants, selectedCategory(), notes, createdBy, selectedDate, createdAt);

        btnSave.setEnabled(false);
        try {
            writeExpense(id, expense);
        } catch (Exception e) {
            btnSave.setEnabled(true);
            Toast.makeText(this, "Couldn't save: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    /** Create or update (set() overwrites the document with the same id). */
    private void writeExpense(String id, Expense expense) {
        db.collection("expenses").document(id).set(expense)
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this, editingExpense != null ? "Expense updated" : "Expense added", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    btnSave.setEnabled(true);
                    Toast.makeText(this, "Couldn't save: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void confirmDelete() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Delete expense?")
                .setMessage("\"" + editingExpense.getTitle() + "\" will be removed and balances recalculated.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (d, w) ->
                        db.collection("expenses").document(editingExpense.getId()).delete()
                                .addOnSuccessListener(unused -> {
                                    Toast.makeText(this, "Expense deleted", Toast.LENGTH_SHORT).show();
                                    finish();
                                })
                                .addOnFailureListener(e ->
                                        Toast.makeText(this, "Couldn't delete: " + e.getMessage(), Toast.LENGTH_LONG).show()))
                .show();
    }

    /** Minimal TextWatcher that runs a callback after each change. */
    static class SimpleWatcher implements TextWatcher {
        private final Runnable onChange;

        SimpleWatcher(Runnable onChange) {
            this.onChange = onChange;
        }

        @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
        @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
        @Override public void afterTextChanged(Editable s) { onChange.run(); }
    }
}
