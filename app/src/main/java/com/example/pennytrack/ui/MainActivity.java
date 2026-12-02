package com.example.pennytrack.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.pennytrack.R;
import com.example.pennytrack.data.FinanceRepository;
import com.example.pennytrack.databinding.ActivityMainBinding;
import com.example.pennytrack.ui.auth.LoginActivity;
import com.example.pennytrack.utils.NotificationEngine;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.google.firebase.auth.FirebaseAuth;

public class MainActivity extends AppCompatActivity {

    public static final int TAB_HOME = 0;
    public static final int TAB_CREDIT = 1;
    public static final int TAB_DEBIT = 2;
    public static final int TAB_BUDGET = 3;
    public static final int TAB_REPORTS = 4;

    private static final int[] ICONS = {R.drawable.ic_home, R.drawable.ic_income,
            R.drawable.ic_expenses, R.drawable.ic_budgets, R.drawable.ic_reports};
    private static final int[] LABELS = {R.string.tab_home, R.string.tab_income,
            R.string.tab_expenses, R.string.tab_budgets, R.string.tab_reports};

    private ActivityMainBinding b;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        b = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        FinanceRepository.get(this).ensureLocalSetup();

        b.pager.setAdapter(new MainPagerAdapter(this));
        b.pager.setOffscreenPageLimit(4);
        b.pager.setUserInputEnabled(false); // navigate with the tabs only

        new TabLayoutMediator(b.tabs, b.pager, (tab, pos) -> {
            View v = LayoutInflater.from(this).inflate(R.layout.tab_item, null);
            ((ImageView) v.findViewById(R.id.ivIcon)).setImageResource(ICONS[pos]);
            ((TextView) v.findViewById(R.id.tvLabel)).setText(LABELS[pos]);
            tab.setCustomView(v);
        }).attach();

        for (int i = 0; i < b.tabs.getTabCount(); i++) {
            TabLayout.Tab t = b.tabs.getTabAt(i);
            if (t != null) styleTab(t, t.isSelected());
        }
        b.tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab tab) { styleTab(tab, true); }
            @Override public void onTabUnselected(TabLayout.Tab tab) { styleTab(tab, false); }
            @Override public void onTabReselected(TabLayout.Tab tab) { }
        });

        NotificationEngine.run(this);
    }

    private void styleTab(TabLayout.Tab tab, boolean selected) {
        View v = tab.getCustomView();
        if (v == null) return;
        int color = ContextCompat.getColor(this, selected ? R.color.accent_green : R.color.text_secondary);
        ((ImageView) v.findViewById(R.id.ivIcon)).setColorFilter(color);
        ((TextView) v.findViewById(R.id.tvLabel)).setTextColor(color);
    }

    /** Used by quick actions on the Home screen. */
    public void goToTab(int index) {
        b.pager.setCurrentItem(index, false);
    }
}
