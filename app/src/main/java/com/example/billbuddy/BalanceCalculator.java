package com.example.billbuddy;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pure balance maths (no Android dependencies) so it can be unit-tested.
 * Positive net = the member should get money back; negative = the member owes money.
 */
public final class BalanceCalculator {

    /** Amounts smaller than this are treated as settled (avoids 0.0000001 rounding leftovers). */
    public static final double EPSILON = 0.005;

    private BalanceCalculator() {
    }

    /** A single suggested payment. */
    public static class Transfer {
        public final String from;
        public final String to;
        public final double amount;

        public Transfer(String from, String to, double amount) {
            this.from = from;
            this.to = to;
            this.amount = amount;
        }
    }

    /**
     * Net balance per member. Members of the group always appear (in group order),
     * plus anyone referenced by an expense who was later removed from the group.
     */
    public static LinkedHashMap<String, Double> netBalances(Collection<String> members, List<Expense> expenses) {
        LinkedHashMap<String, Double> net = new LinkedHashMap<>();
        if (members != null) {
            for (String m : members) net.put(m, 0.0);
        }
        for (Expense e : expenses) {
            List<String> split = e.getSplitAmong();
            if (split.isEmpty() || e.getPaidBy() == null) continue;
            double share = e.getAmount() / split.size();
            add(net, e.getPaidBy(), e.getAmount());
            for (String p : split) add(net, p, -share);
        }
        return net;
    }

    /** Total each member has paid for real expenses (settlements excluded). */
    public static Map<String, Double> totalPaid(List<Expense> expenses) {
        Map<String, Double> paid = new LinkedHashMap<>();
        for (Expense e : expenses) {
            if (e.isSettlement() || e.getPaidBy() == null) continue;
            add(paid, e.getPaidBy(), e.getAmount());
        }
        return paid;
    }

    /**
     * Greedy debt simplification: repeatedly match the biggest debtor with the biggest creditor.
     * Produces at most (n - 1) payments.
     */
    public static List<Transfer> settleUp(Map<String, Double> net) {
        List<String> names = new ArrayList<>();
        List<Double> amounts = new ArrayList<>();
        for (Map.Entry<String, Double> en : net.entrySet()) {
            if (Math.abs(en.getValue()) > EPSILON) {
                names.add(en.getKey());
                amounts.add(en.getValue());
            }
        }

        List<Transfer> transfers = new ArrayList<>();
        while (true) {
            int maxCred = -1, maxDebt = -1;
            for (int i = 0; i < amounts.size(); i++) {
                double a = amounts.get(i);
                if (a > EPSILON && (maxCred == -1 || a > amounts.get(maxCred))) maxCred = i;
                if (a < -EPSILON && (maxDebt == -1 || a < amounts.get(maxDebt))) maxDebt = i;
            }
            if (maxCred == -1 || maxDebt == -1) break;

            // Keep the exact amount (display rounds to cents) so recording it zeroes the balance exactly.
            double pay = Math.min(amounts.get(maxCred), -amounts.get(maxDebt));
            transfers.add(new Transfer(names.get(maxDebt), names.get(maxCred), pay));
            amounts.set(maxCred, amounts.get(maxCred) - pay);
            amounts.set(maxDebt, amounts.get(maxDebt) + pay);
        }
        return transfers;
    }

    private static void add(Map<String, Double> map, String key, double delta) {
        Double cur = map.get(key);
        map.put(key, (cur == null ? 0.0 : cur) + delta);
    }
}
