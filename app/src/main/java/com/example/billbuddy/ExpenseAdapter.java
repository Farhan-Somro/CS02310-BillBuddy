package com.example.billbuddy;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter for the expenses list.
 */
public class ExpenseAdapter extends RecyclerView.Adapter<ExpenseAdapter.ViewHolder> {

    public interface OnExpenseClickListener {
        void onExpenseClick(Expense expense);
    }

    private List<Expense> items = new ArrayList<>();
    private final OnExpenseClickListener listener;

    public ExpenseAdapter(OnExpenseClickListener listener) {
        this.listener = listener;
    }

    public void submit(List<Expense> list) {
        items = new ArrayList<>(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_expense, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        Expense e = items.get(position);
        Context ctx = h.itemView.getContext();

        h.tvEmoji.setText(Expense.emojiFor(e.getCategory()));
        h.tvTitle.setText(e.getTitle());
        h.tvAmount.setText(UiUtils.money(ctx, e.getAmount()));
        h.tvDate.setText(UiUtils.formatShortDate(e.getDate()));

        if (e.isSettlement()) {
            String to = e.getSplitAmong().isEmpty() ? "?" : e.getSplitAmong().get(0);
            h.tvMeta.setText(e.getPaidBy() + " paid " + to + " · " + e.getGroupName());
            h.tvEmoji.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.positive_soft)));
            h.tvAmount.setTextColor(ContextCompat.getColor(ctx, R.color.positive));
        } else {
            int n = e.getSplitAmong().size();
            h.tvMeta.setText(e.getPaidBy() + " paid · split " + n + (n == 1 ? " way" : " ways") + " · " + e.getGroupName());
            h.tvEmoji.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.brand_soft)));
            h.tvAmount.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        }

        h.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onExpenseClick(e);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvEmoji, tvTitle, tvMeta, tvAmount, tvDate;

        ViewHolder(@NonNull View v) {
            super(v);
            tvEmoji = v.findViewById(R.id.tvCategoryEmoji);
            tvTitle = v.findViewById(R.id.tvExpenseTitle);
            tvMeta = v.findViewById(R.id.tvExpenseMeta);
            tvAmount = v.findViewById(R.id.tvExpenseAmount);
            tvDate = v.findViewById(R.id.tvExpenseDate);
        }
    }
}
