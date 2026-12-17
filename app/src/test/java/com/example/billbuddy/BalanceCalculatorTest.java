package com.example.billbuddy;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class BalanceCalculatorTest {

    private static Expense exp(String paidBy, double amount, String category, String... split) {
        return new Expense("id", "g", "G", "t", amount, paidBy, Arrays.asList(split), category, "", "u", 0, 0);
    }

    @Test
    public void equalSplit_netBalances() {
        List<Expense> list = new ArrayList<>();
        list.add(exp("Ali", 90, "Food", "Ali", "Sara", "Bilal"));
        Map<String, Double> net = BalanceCalculator.netBalances(Arrays.asList("Ali", "Sara", "Bilal"), list);
        assertEquals(60, net.get("Ali"), 1e-9);
        assertEquals(-30, net.get("Sara"), 1e-9);
        assertEquals(-30, net.get("Bilal"), 1e-9);
    }

    @Test
    public void settleUp_minimalTransfers() {
        List<Expense> list = new ArrayList<>();
        list.add(exp("Ali", 90, "Food", "Ali", "Sara", "Bilal"));
        list.add(exp("Sara", 30, "Food", "Ali", "Sara", "Bilal"));
        List<BalanceCalculator.Transfer> t = BalanceCalculator.settleUp(
                BalanceCalculator.netBalances(Arrays.asList("Ali", "Sara", "Bilal"), list));
        // Ali +50, Sara -10, Bilal -40
        assertEquals(2, t.size());
        assertEquals("Bilal", t.get(0).from);
        assertEquals("Ali", t.get(0).to);
        assertEquals(40, t.get(0).amount, 1e-9);
        assertEquals("Sara", t.get(1).from);
        assertEquals(10, t.get(1).amount, 1e-9);
    }

    @Test
    public void recordingSettlements_clearsAllBalances_evenWithThirds() {
        List<String> members = Arrays.asList("A", "B", "C");
        List<Expense> list = new ArrayList<>();
        list.add(exp("A", 10, "Food", "A", "B", "C"));
        for (BalanceCalculator.Transfer t : BalanceCalculator.settleUp(BalanceCalculator.netBalances(members, list))) {
            list.add(exp(t.from, t.amount, Expense.CATEGORY_SETTLEMENT, t.to));
        }
        assertTrue(BalanceCalculator.settleUp(BalanceCalculator.netBalances(members, list)).isEmpty());
        for (double v : BalanceCalculator.netBalances(members, list).values()) {
            assertEquals(0, v, BalanceCalculator.EPSILON);
        }
    }

    @Test
    public void totalPaid_excludesSettlements() {
        List<Expense> list = new ArrayList<>();
        list.add(exp("A", 10, "Food", "A", "B"));
        list.add(exp("B", 5, Expense.CATEGORY_SETTLEMENT, "A"));
        Map<String, Double> paid = BalanceCalculator.totalPaid(list);
        assertEquals(10, paid.get("A"), 1e-9);
        assertTrue(!paid.containsKey("B"));
    }

    @Test
    public void removedMember_stillAppears() {
        List<Expense> list = new ArrayList<>();
        list.add(exp("Old", 20, "Food", "Old", "A"));
        Map<String, Double> net = BalanceCalculator.netBalances(Arrays.asList("A"), list);
        assertEquals(10, net.get("Old"), 1e-9);
        assertEquals(-10, net.get("A"), 1e-9);
    }
}
