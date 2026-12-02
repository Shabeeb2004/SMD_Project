package com.example.pennytrack.ui.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.pennytrack.R;
import com.example.pennytrack.models.Transaction;
import com.example.pennytrack.utils.Constants;
import com.example.pennytrack.utils.CurrencyUtils;
import com.example.pennytrack.utils.DateUtils;

import java.util.ArrayList;
import java.util.List;

public class TransactionAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    public interface OnClick {
        void onClick(Transaction t);
    }

    private static class Header {
        String label;
        double total;
        boolean income;
    }

    private static final int T_HEADER = 0, T_ROW = 1;

    private boolean showHeaders;
    private final OnClick listener;
    private final List<Object> items = new ArrayList<>();

    public TransactionAdapter(boolean showHeaders, OnClick listener) {
        this.showHeaders = showHeaders;
        this.listener = listener;
    }

    public void setShowHeaders(boolean show) {
        this.showHeaders = show;
    }

    public void submit(List<Transaction> list) {
        items.clear();
        long lastDay = -1;
        Header current = null;
        for (Transaction t : list) {
            if (showHeaders) {
                long day = DateUtils.startOfDay(t.date);
                if (day != lastDay) {
                    current = new Header();
                    current.label = DateUtils.dayHeader(t.date);
                    current.income = Constants.TYPE_INCOME.equals(t.type);
                    items.add(current);
                    lastDay = day;
                }
                current.total += t.amount;
            }
            items.add(t);
        }
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return items.get(position) instanceof Header ? T_HEADER : T_ROW;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inf = LayoutInflater.from(parent.getContext());
        if (viewType == T_HEADER) {
            return new HeaderHolder(inf.inflate(R.layout.item_date_header, parent, false));
        }
        return new RowHolder(inf.inflate(R.layout.item_transaction, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Object o = items.get(position);
        if (holder instanceof HeaderHolder) {
            Header h = (Header) o;
            HeaderHolder hh = (HeaderHolder) holder;
            hh.label.setText(h.label);
            hh.total.setText(CurrencyUtils.signed(h.total, h.income));
        } else {
            Transaction t = (Transaction) o;
            RowHolder r = (RowHolder) holder;
            boolean income = Constants.TYPE_INCOME.equals(t.type);
            String title = (t.description == null || t.description.trim().isEmpty()) ? t.categoryName : t.description;
            r.icon.setText(t.categoryIcon == null || t.categoryIcon.isEmpty() ? "💰" : t.categoryIcon);
            r.title.setText(title);
            r.sub.setText(t.categoryName + " • " + DateUtils.format(t.date));
            r.amount.setText(CurrencyUtils.signed(t.amount, income));
            r.amount.setTextColor(ContextCompat.getColor(r.itemView.getContext(),
                    income ? R.color.accent_green : R.color.accent_red));
            r.itemView.setOnClickListener(v -> listener.onClick(t));
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class HeaderHolder extends RecyclerView.ViewHolder {
        final TextView label, total;
        HeaderHolder(View v) {
            super(v);
            label = v.findViewById(R.id.tvLabel);
            total = v.findViewById(R.id.tvTotal);
        }
    }

    static class RowHolder extends RecyclerView.ViewHolder {
        final TextView icon, title, sub, amount;
        RowHolder(View v) {
            super(v);
            icon = v.findViewById(R.id.tvIcon);
            title = v.findViewById(R.id.tvTitle);
            sub = v.findViewById(R.id.tvSub);
            amount = v.findViewById(R.id.tvAmount);
        }
    }
}
