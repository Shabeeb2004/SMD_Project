package com.example.pennytrack.ui.notifications;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.pennytrack.data.FinanceRepository;
import com.example.pennytrack.databinding.ActivityNotificationsBinding;
import com.example.pennytrack.models.AppNotification;
import com.example.pennytrack.ui.adapters.NotificationAdapter;
import com.example.pennytrack.utils.DataEvents;
import com.example.pennytrack.utils.NotificationEngine;

import java.util.List;

public class NotificationsActivity extends AppCompatActivity {

    private ActivityNotificationsBinding b;
    private FinanceRepository repo;
    private NotificationAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityNotificationsBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        repo = FinanceRepository.get(this);

        adapter = new NotificationAdapter(new NotificationAdapter.Listener() {
            @Override
            public void onToggleRead(AppNotification n) {
                repo.markNotificationRead(n, !n.read);
            }

            @Override
            public void onDelete(AppNotification n) {
                repo.deleteNotification(n);
            }
        });
        b.rvNotifications.setLayoutManager(new LinearLayoutManager(this));
        b.rvNotifications.setAdapter(adapter);

        b.btnBack.setOnClickListener(v -> finish());
        b.btnMarkAll.setOnClickListener(v -> repo.markAllNotificationsRead());

        NotificationEngine.run(this);
        DataEvents.get().observe(this, x -> load());
    }

    private void load() {
        String uid = repo.uid();
        if (uid == null) return;
        List<AppNotification> list = repo.db().getNotifications(uid);
        adapter.submit(list);
        b.rvNotifications.setVisibility(list.isEmpty() ? View.GONE : View.VISIBLE);
        b.tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
        b.btnMarkAll.setVisibility(list.isEmpty() ? View.GONE : View.VISIBLE);
    }
}
