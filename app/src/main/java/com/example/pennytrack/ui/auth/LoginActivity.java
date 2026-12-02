package com.example.pennytrack.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.pennytrack.data.FinanceRepository;
import com.example.pennytrack.databinding.ActivityLoginBinding;
import com.example.pennytrack.sync.CloudSync;
import com.example.pennytrack.ui.MainActivity;
import com.google.firebase.auth.FirebaseAuth;

public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding b;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() != null) {
            FinanceRepository.get(this).ensureLocalSetup();
            goMain();
            return;
        }
        b = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        b.btnLogin.setOnClickListener(v -> login());
        b.tvForgot.setOnClickListener(v -> startActivity(new Intent(this, ForgotPasswordActivity.class)));
        b.tvRegister.setOnClickListener(v -> startActivity(new Intent(this, RegisterActivity.class)));
    }

    private void login() {
        String email = b.etEmail.getText() == null ? "" : b.etEmail.getText().toString().trim();
        String pass = b.etPassword.getText() == null ? "" : b.etPassword.getText().toString();
        b.tilEmail.setError(null);
        b.tilPassword.setError(null);

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            b.tilEmail.setError("Enter a valid email address");
            return;
        }
        if (pass.length() < 6) {
            b.tilPassword.setError("Password must be at least 6 characters");
            return;
        }

        setLoading(true);
        auth.signInWithEmailAndPassword(email, pass).addOnCompleteListener(task -> {
            if (!task.isSuccessful()) {
                setLoading(false);
                String msg = task.getException() != null ? task.getException().getMessage() : "Login failed";
                Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
                return;
            }
            String uid = auth.getCurrentUser().getUid();
            // Download this user's data from Firebase into SQLite (works on a new device too)
            new CloudSync(this, uid).pullAll((ok, error) -> {
                if (!ok) {
                    Toast.makeText(this, "Offline - showing data stored on this device", Toast.LENGTH_SHORT).show();
                }
                FinanceRepository.get(this).ensureLocalSetup();
                setLoading(false);
                goMain();
            });
        });
    }

    private void setLoading(boolean loading) {
        b.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        b.btnLogin.setEnabled(!loading);
    }

    private void goMain() {
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }
}
