package com.example.pennytrack.ui.home;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.pennytrack.R;
import com.example.pennytrack.data.FinanceRepository;
import com.example.pennytrack.database.DatabaseHelper;
import com.example.pennytrack.databinding.FragmentHomeBinding;
import com.example.pennytrack.models.Transaction;
import com.example.pennytrack.models.TransactionFilter;
import com.example.pennytrack.models.UserProfile;
import com.example.pennytrack.ui.MainActivity;
import com.example.pennytrack.ui.adapters.TransactionAdapter;
import com.example.pennytrack.ui.auth.LoginActivity;
import com.example.pennytrack.ui.dialogs.TransactionDetailDialog;
import com.example.pennytrack.ui.notifications.NotificationsActivity;
import com.example.pennytrack.utils.Constants;
import com.example.pennytrack.utils.CurrencyUtils;
import com.example.pennytrack.utils.DataEvents;
import com.example.pennytrack.utils.DateUtils;
import com.example.pennytrack.utils.UiUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;

import java.util.Calendar;
import java.util.List;

public class HomeFragment extends Fragment {

    private FragmentHomeBinding b;
    private FinanceRepository repo;
    private TransactionAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle s) {
        b = FragmentHomeBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        repo = FinanceRepository.get(requireContext());

        adapter = new TransactionAdapter(false, t -> TransactionDetailDialog.show(requireContext(), t));
        b.rvRecent.setLayoutManager(new LinearLayoutManager(requireContext()));
        b.rvRecent.setAdapter(adapter);
        b.rvRecent.setNestedScrollingEnabled(false);

        // Quick actions
        b.cardIncome.setOnClickListener(v -> goTab(MainActivity.TAB_CREDIT));
        b.cardExpenses.setOnClickListener(v -> goTab(MainActivity.TAB_DEBIT));
        b.tvSeeAll.setOnClickListener(v -> goTab(MainActivity.TAB_DEBIT));

        b.btnBell.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), NotificationsActivity.class)));
        b.btnLogout.setOnClickListener(v -> confirmLogout());

        DataEvents.get().observe(getViewLifecycleOwner(), x -> refresh());
    }

    private void goTab(int tab) {
        ((MainActivity) requireActivity()).goToTab(tab);
    }

    private void refresh() {
        if (b == null) return;
        String uid = repo.uid();
        if (uid == null) return;
        DatabaseHelper db = repo.db();
        int m = DateUtils.currentMonth(), y = DateUtils.currentYear();

        // Greeting
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        b.tvGreeting.setText(hour < 12 ? "Good morning" : hour < 17 ? "Good afternoon" : "Good evening");
        UserProfile p = repo.profile();
        b.tvName.setText(p != null && p.name != null && !p.name.isEmpty() ? p.name : "Welcome");

        // Balance = Total Income - Total Expenses
        double balance = db.sumAll(uid, Constants.TYPE_INCOME) - db.sumAll(uid, Constants.TYPE_EXPENSE);
        b.tvBalance.setText((balance < 0 ? "-" : "") + CurrencyUtils.format(Math.abs(balance)));

        double monthIncome = db.sumForMonth(uid, Constants.TYPE_INCOME, m, y);
        double monthExpense = db.sumForMonth(uid, Constants.TYPE_EXPENSE, m, y);
        double net = monthIncome - monthExpense;
        b.tvMonthNet.setText((net >= 0 ? "▲ +" : "▼ -") + CurrencyUtils.format(Math.abs(net)) + " this month");
        b.tvMonthNet.setTextColor(ContextCompat.getColor(requireContext(),
                net >= 0 ? R.color.accent_green : R.color.accent_red));
        b.tvIncome.setText(CurrencyUtils.format(monthIncome));
        b.tvExpenses.setText(CurrencyUtils.format(monthExpense));

        // Monthly spending card
        double budget = db.sumBudgets(uid, m, y);
        double remaining = budget - monthExpense;
        double pct = budget > 0 ? monthExpense / budget * 100 : 0;
        b.tvSpent.setText(CurrencyUtils.format(monthExpense));
        b.tvBudget.setText(budget > 0 ? CurrencyUtils.format(budget) : "Not set");
        b.tvSpendPct.setText(budget > 0 ? Math.round(pct) + "%" : "—");
        if (budget > 0) {
            b.tvRemaining.setText((remaining < 0 ? "-" : "") + CurrencyUtils.format(Math.abs(remaining)));
            b.tvRemaining.setTextColor(ContextCompat.getColor(requireContext(),
                    remaining < 0 ? R.color.accent_red : R.color.accent_green));
        } else {
            b.tvRemaining.setText("—");
            b.tvRemaining.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
        }
        UiUtils.bindProgress(b.progressSpend, pct);

        // Recent transactions
        TransactionFilter f = new TransactionFilter();
        f.limit = 5;
        List<Transaction> recent = db.getTransactions(uid, f);
        adapter.submit(recent);
        b.rvRecent.setVisibility(recent.isEmpty() ? View.GONE : View.VISIBLE);
        b.tvEmptyRecent.setVisibility(recent.isEmpty() ? View.VISIBLE : View.GONE);

        // Notification dot
        b.viewDot.setVisibility(db.unreadNotificationCount(uid) > 0 ? View.VISIBLE : View.GONE);
    }

    private void confirmLogout() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Log out")
                .setMessage("Your data is saved in the cloud and will be back when you log in.")
                .setPositiveButton("Log out", (d, w) -> {
                    String uid = repo.uid();
                    FirebaseAuth.getInstance().signOut();
                    if (uid != null) repo.db().clearUserData(uid);
                    Intent i = new Intent(requireContext(), LoginActivity.class);
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(i);
                    requireActivity().finish();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}
