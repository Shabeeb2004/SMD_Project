package com.example.pennytrack.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.pennytrack.R;
import com.example.pennytrack.data.FinanceRepository;
import com.example.pennytrack.database.DatabaseHelper;
import com.example.pennytrack.databinding.ActivityRegisterBinding;
import com.example.pennytrack.models.UserProfile;
import com.example.pennytrack.sync.CloudSync;
import com.example.pennytrack.ui.MainActivity;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;

public class RegisterActivity extends AppCompatActivity {

    private ActivityRegisterBinding b;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        auth = FirebaseAuth.getInstance();

        ArrayAdapter<String> ad = new ArrayAdapter<>(this, R.layout.item_spinner,
                new String[]{"Select gender", "Male", "Female", "Other", "Prefer not to say"});
        ad.setDropDownViewResource(R.layout.item_spinner_dropdown);
        b.spGender.setAdapter(ad);

        b.btnRegister.setOnClickListener(v -> register());
        b.tvLogin.setOnClickListener(v -> finish());
    }

    private String text(com.google.android.material.textfield.TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }

    private boolean required(TextInputLayout til, String value, String msg) {
        til.setError(null);
        if (value.isEmpty()) {
            til.setError(msg);
            return false;
        }
        return true;
    }

    private void register() {
        String name = text(b.etName);
        String email = text(b.etEmail);
        String ageStr = text(b.etAge);
        String account = text(b.etAccount);
        String pass = b.etPassword.getText() == null ? "" : b.etPassword.getText().toString();
        String confirm = b.etConfirm.getText() == null ? "" : b.etConfirm.getText().toString();

        boolean ok = true;
        ok &= required(b.tilName, name, "Name is required");
        ok &= required(b.tilAccount, account, "Account name is required");

        b.tilEmail.setError(null);
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            b.tilEmail.setError("Enter a valid email address");
            ok = false;
        }

        b.tilAge.setError(null);
        int age = 0;
        try {
            age = Integer.parseInt(ageStr);
            if (age < 10 || age > 120) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            b.tilAge.setError("Enter a valid age (10-120)");
            ok = false;
        }

        boolean genderOk = b.spGender.getSelectedItemPosition() > 0;
        b.tvGenderError.setVisibility(genderOk ? View.GONE : View.VISIBLE);
        ok &= genderOk;

        b.tilPassword.setError(null);
        if (pass.length() < 6) {
            b.tilPassword.setError("Password must be at least 6 characters");
            ok = false;
        }
        b.tilConfirm.setError(null);
        if (!pass.equals(confirm)) {
            b.tilConfirm.setError("Passwords do not match");
            ok = false;
        }
        if (!ok) return;

        final String gender = (String) b.spGender.getSelectedItem();
        final int finalAge = age;
        setLoading(true);

        auth.createUserWithEmailAndPassword(email, pass).addOnCompleteListener(task -> {
            if (!task.isSuccessful()) {
                setLoading(false);
                String msg = task.getException() != null ? task.getException().getMessage() : "Registration failed";
                Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
                return;
            }
            String uid = auth.getCurrentUser().getUid();
            UserProfile profile = new UserProfile(uid, name, email, gender, finalAge, account);
            DatabaseHelper.getInstance(this).saveUser(profile);       // local SQLite
            new CloudSync(this, uid).pushProfile(profile);             // Firebase Realtime DB
            FinanceRepository.get(this).seedDefaultCategories();       // starter categories

            setLoading(false);
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
            finish();
        });
    }

    private void setLoading(boolean loading) {
        b.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        b.btnRegister.setEnabled(!loading);
    }
}
