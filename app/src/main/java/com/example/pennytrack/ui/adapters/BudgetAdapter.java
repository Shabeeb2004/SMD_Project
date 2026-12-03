package com.example.pennytrack.ui.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.pennytrack.R;
import com.example.pennytrack.models.Budget;
import com.example.pennytrack.utils.CurrencyUtils;
import com.example.pennytrack.utils.UiUtils;

import java.util.ArrayList;
import java.util.List;

public class BudgetAdapter extends RecyclerView.Adapter<BudgetAdapter.Holder> {

    public interface OnClick {
        void onClick(Budget b);
    }

    private final List<Budget> items = new ArrayList<>();
    private final OnClick listener;

    public BudgetAdapter(OnClick listener) {
        this.listener = listener;
    }

    public void submit(List<Budget> list) {
        items.clear();
        items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_budget, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        Budget b = items.get(position);
        android.content.Context c = h.itemView.getContext();
        double pct = b.amount > 0 ? b.spent / b.amount * 100 : 0;
        double remaining = b.amount - b.spent;

        h.icon.setText(b.categoryIcon == null || b.categoryIcon.isEmpty() ? "💰" : b.categoryIcon);
        h.name.setText(b.categoryName);
        h.spent.setText("Spent: " + CurrencyUtils.format(b.spent) + " / " + CurrencyUtils.format(b.amount));
        h.pct.setText(Math.round(pct) + "%");
        UiUtils.bindProgress(h.progress, pct);

        if (remaining >= 0) {
            h.remaining.setText(CurrencyUtils.format(remaining));
            h.remaining.setTextColor(ContextCompat.getColor(c, R.color.accent_green));
            h.remainingLabel.setText("remaining");
            h.remainingLabel.setTextColor(ContextCompat.getColor(c, R.color.accent_green));
        } else {
            h.remaining.setText("+" + CurrencyUtils.format(-remaining));
            h.remaining.setTextColor(ContextCompat.getColor(c, R.color.accent_red));
            h.remainingLabel.setText("over limit");
            h.remainingLabel.setTextColor(ContextCompat.getColor(c, R.color.accent_red));
        }

        // Visual warnings
        if (pct > 100) {
            h.badge.setVisibility(View.VISIBLE);
            h.badge.setText("Over limit");
            h.badge.setTextColor(ContextCompat.getColor(c, R.color.accent_red));
        } else if (pct >= 80) {
            h.badge.setVisibility(View.VISIBLE);
            h.badge.setText("Near limit");
            h.badge.setTextColor(ContextCompat.getColor(c, R.color.warning));
        } else {
            h.badge.setVisibility(View.GONE);
        }
        h.itemView.setOnClickListener(v -> listener.onClick(b));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView icon, name, badge, spent, remaining, remainingLabel, pct;
        final ProgressBar progress;

        Holder(View v) {
            super(v);
            icon = v.findViewById(R.id.tvIcon);
            name = v.findViewById(R.id.tvName);
            badge = v.findViewById(R.id.tvBadge);
            spent = v.findViewById(R.id.tvSpent);
            remaining = v.findViewById(R.id.tvRemaining);
            remainingLabel = v.findViewById(R.id.tvRemainingLabel);
            pct = v.findViewById(R.id.tvPct);
            progress = v.findViewById(R.id.progress);
        }
    }
}
