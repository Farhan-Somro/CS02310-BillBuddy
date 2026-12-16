package com.example.billbuddy;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Shows each member's net balance for a group and the minimum set of payments to settle up.
 * "Mark paid" records a settlement expense, which zeroes out that debt.
 */
public class BalancesFragment extends Fragment {

    private MaterialAutoCompleteTextView actGroup;
    private View content, emptyState;
    private TextView tvEmptyTitle, tvEmptySubtitle, tvGroupTotal, tvUnsettled, tvAllSettled;
    private LinearLayout containerMembers, containerSettle;

    private FirebaseFirestore db;
    private ListenerRegistration groupsListener, expensesListener;

    private final List<Group> groups = new ArrayList<>();
    private final List<Expense> allExpenses = new ArrayList<>();
    private String selectedGroupId;
    private boolean groupsLoaded, expensesLoaded;

    public BalancesFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_balances, container, false);
        db = FirebaseFirestore.getInstance();

        actGroup = view.findViewById(R.id.actGroupBalance);
        content = view.findViewById(R.id.balancesContent);
        emptyState = view.findViewById(R.id.emptyBalances);
        tvEmptyTitle = view.findViewById(R.id.tvEmptyBalancesTitle);
        tvEmptySubtitle = view.findViewById(R.id.tvEmptyBalancesSubtitle);
        tvGroupTotal = view.findViewById(R.id.tvGroupTotal);
        tvUnsettled = view.findViewById(R.id.tvUnsettled);
        tvAllSettled = view.findViewById(R.id.tvAllSettled);
        containerMembers = view.findViewById(R.id.containerMemberBalances);
        containerSettle = view.findViewById(R.id.containerSettleUp);

        actGroup.setOnItemClickListener((parent, v, position, id) -> {
            selectedGroupId = groups.get(position).getId();
            render();
        });

        listen();
        return view;
    }

    private void listen() {
        String uid = UiUtils.currentUid();
        groupsListener = db.collection("groups").whereEqualTo("createdBy", uid)
                .addSnapshotListener((value, error) -> {
                    if (!isAdded()) return;
                    if (error != null) {
                        Toast.makeText(getContext(), "Couldn't load groups: " + error.getMessage(), Toast.LENGTH_LONG).show();
                        return;
                    }
                    groups.clear();
                    if (value != null) {
                        for (DocumentSnapshot doc : value.getDocuments()) {
                            Group g = doc.toObject(Group.class);
                            if (g != null) groups.add(g);
                        }
                    }
                    Collections.sort(groups, (a, b) -> Long.compare(b.getCreatedAt(), a.getCreatedAt()));
                    List<String> names = new ArrayList<>();
                    for (Group g : groups) names.add(g.getName());
                    actGroup.setSimpleItems(names.toArray(new String[0]));

                    if (findGroup(selectedGroupId) == null && !groups.isEmpty()) {
                        selectedGroupId = groups.get(0).getId();
                    }
                    Group sel = findGroup(selectedGroupId);
                    actGroup.setText(sel != null ? sel.getName() : "", false);
                    groupsLoaded = true;
                    render();
                });

        expensesListener = db.collection("expenses").whereEqualTo("createdBy", uid)
                .addSnapshotListener((value, error) -> {
                    if (!isAdded()) return;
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
                    expensesLoaded = true;
                    render();
                });
    }

    private Group findGroup(String id) {
        if (id == null) return null;
        for (Group g : groups) if (id.equals(g.getId())) return g;
        return null;
    }

    private void showEmpty(String title, String subtitle) {
        content.setVisibility(View.GONE);
        emptyState.setVisibility(View.VISIBLE);
        tvEmptyTitle.setText(title);
        tvEmptySubtitle.setText(subtitle);
    }

    private void render() {
        if (!groupsLoaded || !expensesLoaded) return;

        Group group = findGroup(selectedGroupId);
        if (group == null) {
            showEmpty("No groups yet", "Create a group in the Groups tab to start tracking balances.");
            return;
        }

        List<Expense> groupExpenses = new ArrayList<>();
        double total = 0;
        for (Expense e : allExpenses) {
            if (!group.getId().equals(e.getGroupId())) continue;
            groupExpenses.add(e);
            if (!e.isSettlement()) total += e.getAmount();
        }
        if (groupExpenses.isEmpty()) {
            showEmpty("No expenses in " + group.getName(), "Add an expense to this group to see who owes whom.");
            return;
        }

        content.setVisibility(View.VISIBLE);
        emptyState.setVisibility(View.GONE);

        LinkedHashMap<String, Double> net = BalanceCalculator.netBalances(group.getMembers(), groupExpenses);
        Map<String, Double> paid = BalanceCalculator.totalPaid(groupExpenses);
        List<BalanceCalculator.Transfer> transfers = BalanceCalculator.settleUp(net);

        double unsettled = 0;
        for (BalanceCalculator.Transfer t : transfers) unsettled += t.amount;
        tvGroupTotal.setText(UiUtils.money(requireContext(), total));
        tvUnsettled.setText(UiUtils.money(requireContext(), unsettled));
        tvUnsettled.setTextColor(ContextCompat.getColor(requireContext(),
                unsettled > BalanceCalculator.EPSILON ? R.color.negative : R.color.positive));

        renderMembers(net, paid);
        renderTransfers(group, transfers);
    }

    private void renderMembers(Map<String, Double> net, Map<String, Double> paid) {
        containerMembers.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(getContext());
        for (Map.Entry<String, Double> en : net.entrySet()) {
            View row = inflater.inflate(R.layout.item_member_balance, containerMembers, false);
            String name = en.getKey();
            double bal = en.getValue();
            Double p = paid.get(name);

            UiUtils.bindAvatar(row.findViewById(R.id.tvAvatar), name);
            ((TextView) row.findViewById(R.id.tvMemberName)).setText(name);
            ((TextView) row.findViewById(R.id.tvMemberPaid)).setText("Paid " + UiUtils.money(requireContext(), p == null ? 0 : p));

            TextView status = row.findViewById(R.id.tvMemberStatus);
            TextView amount = row.findViewById(R.id.tvMemberBalance);
            amount.setText(UiUtils.money(requireContext(), bal));
            int color;
            if (bal > BalanceCalculator.EPSILON) {
                status.setText("gets back");
                color = R.color.positive;
            } else if (bal < -BalanceCalculator.EPSILON) {
                status.setText("owes");
                color = R.color.negative;
            } else {
                status.setText("settled");
                amount.setText("✓");
                color = R.color.text_secondary;
            }
            amount.setTextColor(ContextCompat.getColor(requireContext(), color));
            containerMembers.addView(row);
        }
    }

    private void renderTransfers(Group group, List<BalanceCalculator.Transfer> transfers) {
        containerSettle.removeAllViews();
        tvAllSettled.setVisibility(transfers.isEmpty() ? View.VISIBLE : View.GONE);
        LayoutInflater inflater = LayoutInflater.from(getContext());
        for (BalanceCalculator.Transfer t : transfers) {
            View row = inflater.inflate(R.layout.item_settle_up, containerSettle, false);
            UiUtils.bindAvatar(row.findViewById(R.id.tvFromAvatar), t.from);
            ((TextView) row.findViewById(R.id.tvSettleText)).setText(t.from + "  →  " + t.to);
            ((TextView) row.findViewById(R.id.tvSettleAmount)).setText(UiUtils.money(requireContext(), t.amount));
            MaterialButton btn = row.findViewById(R.id.btnMarkPaid);
            btn.setOnClickListener(v -> confirmSettlement(group, t));
            containerSettle.addView(row);
        }
    }

    private void confirmSettlement(Group group, BalanceCalculator.Transfer t) {
        String amount = UiUtils.money(requireContext(), t.amount);
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Record payment?")
                .setMessage(t.from + " paid " + t.to + " " + amount + ".\nYou can undo this from the Expenses tab.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Record", (d, w) -> recordSettlement(group, t))
                .show();
    }

    private void recordSettlement(Group group, BalanceCalculator.Transfer t) {
        String id = db.collection("expenses").document().getId();
        List<String> to = new ArrayList<>();
        to.add(t.to);
        Expense settlement = new Expense(id, group.getId(), group.getName(), "Settlement", t.amount,
                t.from, to, Expense.CATEGORY_SETTLEMENT, "", UiUtils.currentUid(),
                MaterialDatePicker.todayInUtcMilliseconds(), System.currentTimeMillis());
        db.collection("expenses").document(id).set(settlement)
                .addOnSuccessListener(unused -> {
                    if (isAdded()) Toast.makeText(getContext(), "Payment recorded", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    if (isAdded()) Toast.makeText(getContext(), "Couldn't record: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (groupsListener != null) groupsListener.remove();
        if (expensesListener != null) expensesListener.remove();
    }
}
