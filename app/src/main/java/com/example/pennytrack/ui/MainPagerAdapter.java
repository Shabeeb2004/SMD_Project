package com.example.pennytrack.ui;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.example.pennytrack.ui.budget.BudgetFragment;
import com.example.pennytrack.ui.credit.CreditFragment;
import com.example.pennytrack.ui.debit.DebitFragment;
import com.example.pennytrack.ui.home.HomeFragment;
import com.example.pennytrack.ui.reports.ReportsFragment;

public class MainPagerAdapter extends FragmentStateAdapter {

    public MainPagerAdapter(@NonNull FragmentActivity activity) {
        super(activity);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        switch (position) {
            case MainActivity.TAB_CREDIT:  return new CreditFragment();
            case MainActivity.TAB_DEBIT:   return new DebitFragment();
            case MainActivity.TAB_BUDGET:  return new BudgetFragment();
            case MainActivity.TAB_REPORTS: return new ReportsFragment();
            default:                       return new HomeFragment();
        }
    }

    @Override
    public int getItemCount() {
        return 5;
    }
}
