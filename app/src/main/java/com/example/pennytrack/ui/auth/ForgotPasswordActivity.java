package com.example.pennytrack.ui.auth;

import android.os.Bundle;
import android.util.Patterns;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.pennytrack.databinding.ActivityForgotPasswordBinding;
import com.google.firebase.auth.FirebaseAuth;

public class ForgotPasswordActivity extends AppCompatActivity {

    private ActivityForgotPasswordBinding b;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityForgotPasswordBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        b.tvBack.setOnClickListener(v -> finish());
        b.btnSend.setOnClickListener(v -> {
            String email = b.etEmail.getText() == null ? "" : b.etEmail.getText().toString().trim();
            b.tilEmail.setError(null);
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                b.tilEmail.setError("Enter a valid email address");
                return;
            }
            b.btnSend.setEnabled(false);
            FirebaseAuth.getInstance().sendPasswordResetEmail(email).addOnCompleteListener(task -> {
                b.btnSend.setEnabled(true);
                if (task.isSuccessful()) {
                    Toast.makeText(this, "Reset link sent. Check your inbox.", Toast.LENGTH_LONG).show();
                    finish();
                } else {
                    String msg = task.getException() != null ? task.getException().getMessage() : "Could not send email";
                    Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
                }
            });
        });
    }
}
