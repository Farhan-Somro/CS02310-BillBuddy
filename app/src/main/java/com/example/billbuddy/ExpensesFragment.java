package com.example.billbuddy;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Lists the signed-in user's expenses with live updates, search, category filter and monthly totals.
 */
public class ExpensesFragment extends Fragment implements ExpenseAdapter.OnExpenseClickListener {

    private static final String FILTER_ALL = "All";

    private RecyclerView rvExpenses;
    private View emptyState;
    private TextView tvEmptyTitle, tvEmptySubtitle, tvMonthTotal, tvAllTimeTotal;
    private ProgressBar progress;
    private ExtendedFloatingActionButton fab;

    private ExpenseAdapter adapter;
    private final List<Expense> allExpenses = new ArrayList<>();
    private String query = "";
    private String categoryFilter = FILTER_ALL;

    private ListenerRegistration listener;

    public ExpensesFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_expenses, container, false);

        rvExpenses = view.findViewById(R.id.rvExpenses);
        emptyState = view.findViewById(R.id.emptyExpenses);
        tvEmptyTitle = view.findViewById(R.id.tvEmptyTitle);
        tvEmptySubtitle = view.findViewById(R.id.tvEmptySubtitle);
        tvMonthTotal = view.findViewById(R.id.tvMonthTotal);
        tvAllTimeTotal = view.findViewById(R.id.tvAllTimeTotal);
        progress = view.findViewById(R.id.progressExpenses);
        fab = view.findViewById(R.id.fabAddExpense);
        TextView tvGreeting = view.findViewById(R.id.tvGreeting);
        TextInputEditText etSearch = view.findViewById(R.id.etSearchExpense);
        ChipGroup chipGroup = view.findViewById(R.id.chipGroupFilter);

        String firstName = UiUtils.currentUserName(requireContext()).trim().split("\\s+")[0];
        tvGreeting.setText("Hi " + firstName + " 👋");

        adapter = new ExpenseAdapter(this);
        rvExpenses.setLayoutManager(new LinearLayoutManager(getContext()));
        rvExpenses.setAdapter(adapter);
        rvExpenses.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                if (dy > 6) fab.shrink();
                else if (dy < -6) fab.extend();
            }
        });

        buildFilterChips(chipGroup);
        etSearch.addTextChangedListener(new AddExpenseActivity.SimpleWatcher(() -> {
            query = etSearch.getText() != null ? etSearch.getText().toString().trim().toLowerCase(Locale.getDefault()) : "";
            applyFilters();
        }));

        fab.setOnClickListener(v -> startActivity(new Intent(getActivity(), AddExpenseActivity.class)));

        listenForExpenses();
        return view;
    }

    private void buildFilterChips(ChipGroup group) {
        List<String> filters = new ArrayList<>();
        filters.add(FILTER_ALL);
        Collections.addAll(filters, Expense.CATEGORIES);
        filters.add(Expense.CATEGORY_SETTLEMENT);

        for (String f : filters) {
            Chip chip = new Chip(requireContext());
            chip.setText(FILTER_ALL.equals(f) ? f : Expense.emojiFor(f) + " " + f);
            chip.setTag(f);
            chip.setCheckable(true);
            chip.setCheckedIconVisible(false);
            chip.setId(View.generateViewId());
            group.addView(chip);
            if (FILTER_ALL.equals(f)) chip.setChecked(true);
        }
        group.setOnCheckedStateChangeListener((g, ids) -> {
            if (ids.isEmpty()) return;
            Chip chip = g.findViewById(ids.get(0));
            categoryFilter = chip != null ? (String) chip.getTag() : FILTER_ALL;
            applyFilters();
        });
    }

    private void listenForExpenses() {
        listener = FirebaseFirestore.getInstance().collection("expenses")
                .whereEqualTo("createdBy", UiUtils.currentUid())
                .addSnapshotListener((value, error) -> {
                    if (!isAdded()) return;
                    progress.setVisibility(View.GONE);
                    if (error != null) {
                        Toast.makeText(getContext(), "Couldn't load expenses: " + error.getMessage(), Toast.LENGTH_LONG).show();
                        return;
                    }
                    allExpenses.clear();
                    if (value != null) {
                        for (DocumentSnapshot doc : value.getDocuments()) {
                            Expense e = doc.toObject(Expense.class);
                            if (e != null) allExpenses.add(e);
                        }
                    }
                    // Newest first (by expense date, then creation time)
                    Collections.sort(allExpenses, (a, b) -> {
                        int c = Long.compare(b.getDate(), a.getDate());
                        return c != 0 ? c : Long.compare(b.getCreatedAt(), a.getCreatedAt());
                    });
                    updateTotals();
                    applyFilters();
                });
    }

    private void updateTotals() {
        Calendar now = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        int month = now.get(Calendar.MONTH), year = now.get(Calendar.YEAR);
        Calendar c = Calendar.getInstance(TimeZone.getTimeZone("UTC"));

        double monthTotal = 0, allTotal = 0;
        for (Expense e : allExpenses) {
            if (e.isSettlement()) continue; // repayments are not spending
            allTotal += e.getAmount();
            c.setTimeInMillis(e.getDate());
            if (c.get(Calendar.MONTH) == month && c.get(Calendar.YEAR) == year) monthTotal += e.getAmount();
        }
        tvMonthTotal.setText(UiUtils.money(requireContext(), monthTotal));
        tvAllTimeTotal.setText(UiUtils.money(requireContext(), allTotal));
    }

    private void applyFilters() {
        List<Expense> filtered = new ArrayList<>();
        for (Expense e : allExpenses) {
            if (!FILTER_ALL.equals(categoryFilter) && !categoryFilter.equals(e.getCategory())) continue;
            if (!query.isEmpty() && !matches(e, query)) continue;
            filtered.add(e);
        }
        adapter.submit(filtered);

        boolean empty = filtered.isEmpty();
        emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
        if (empty) {
            if (allExpenses.isEmpty()) {
                tvEmptyTitle.setText("No expenses yet");
                tvEmptySubtitle.setText("Tap “Add expense” to record your first shared bill.");
            } else {
                tvEmptyTitle.setText("Nothing matches");
                tvEmptySubtitle.setText("Try a different search or category.");
            }
        }
    }

    private static boolean matches(Expense e, String q) {
        return contains(e.getTitle(), q) || contains(e.getPaidBy(), q)
                || contains(e.getGroupName(), q) || contains(e.getNotes(), q)
                || contains(e.getCategory(), q);
    }

    private static boolean contains(String field, String q) {
        return field != null && field.toLowerCase(Locale.getDefault()).contains(q);
    }

    /** Read: tapping a card opens its detail screen, passing the record through the Intent. */
    @Override
    public void onExpenseClick(Expense expense) {
        Intent intent = new Intent(getActivity(), ExpenseDetailsActivity.class);
        intent.putExtra(ExpenseDetailsActivity.EXTRA_EXPENSE, expense);
        startActivity(intent);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (listener != null) listener.remove();
    }
}
