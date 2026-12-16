package com.example.yoavproject2;

import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

public class LoginActivity extends AppCompatActivity {

    private TextView tvTitle;
    private EditText edUser;
    private EditText edEmail;
    private EditText edPass;
    private EditText edConfirmPass;
    private Button btnForgotPas;
    private Button btnMainAction;
    private Button btnToggleMode;

    private boolean isSignUpMode = false;
    private final Handler retroAnimHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);

        // Bind XML views to Java objects
        tvTitle = findViewById(R.id.TvTitle);
        edUser = findViewById(R.id.EdUser);
        edEmail = findViewById(R.id.EdEmail);
        edPass = findViewById(R.id.EdPass);
        edConfirmPass = findViewById(R.id.EdConfirmPass);
        btnForgotPas = findViewById(R.id.BtnForgotPas);
        btnMainAction = findViewById(R.id.BtnMainAction);
        btnToggleMode = findViewById(R.id.BtnToggleMode);

        // Main submit button (Login or Register)
        btnMainAction.setOnClickListener(v -> validateAndSubmit());

        // Toggle button: switches between Login and Sign-Up mode
        btnToggleMode.setOnClickListener(v -> toggleMode());

        // Forgot password dialog
        btnForgotPas.setOnClickListener(v -> showForgotPasswordDialog());
    }

    /**
     * Stepped "chunk" animation for the retro arcade feel.
     * Steps alpha opacity through 0.25 -> 0.50 -> 0.75 -> 1.0 rather than smooth modern fading.
     */
    private void retroSteppedFadeIn(View view) {
        view.setVisibility(View.VISIBLE);
        view.setAlpha(0.25f);

        retroAnimHandler.postDelayed(() -> view.setAlpha(0.50f), 40);
        retroAnimHandler.postDelayed(() -> view.setAlpha(0.75f), 80);
        retroAnimHandler.postDelayed(() -> view.setAlpha(1.0f), 120);
    }

    private void toggleMode() {
        isSignUpMode = !isSignUpMode;

        // Clear previous input errors
        edUser.setError(null);
        if (edEmail != null) edEmail.setError(null);
        edPass.setError(null);
        edConfirmPass.setError(null);

        if (isSignUpMode) {
            // Switch to SIGN UP (No flicker, clean text change)
            tvTitle.setText("הרשמה");

            retroSteppedFadeIn(edEmail);
            retroSteppedFadeIn(edConfirmPass);

            btnForgotPas.setVisibility(View.GONE);
            btnMainAction.setText("הירשם");
            btnToggleMode.setText("לחשבון קיים");
        } else {
            // Switch back to LOGIN
            tvTitle.setText("כניסה");

            edEmail.setVisibility(View.GONE);
            edConfirmPass.setVisibility(View.GONE);

            retroSteppedFadeIn(btnForgotPas);
            btnMainAction.setText("כניסה");
            btnToggleMode.setText("לרישום");
        }
    }

    /**
     * Shows a clean dialog asking for the user's email to reset their password.
     */
    private void showForgotPasswordDialog() {
        EditText emailInput = new EditText(this);
        emailInput.setHint("הכנס את כתובת האימייל שלך");
        emailInput.setInputType(android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        emailInput.setTextColor(android.graphics.Color.parseColor("#09D110"));
        emailInput.setHintTextColor(android.graphics.Color.parseColor("#6609D110"));
        emailInput.setBackgroundTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#09D110")));

        // Pre-fill email if user already typed one
        if (edEmail.getVisibility() == View.VISIBLE && !edEmail.getText().toString().trim().isEmpty()) {
            emailInput.setText(edEmail.getText().toString().trim());
        }

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("איפוס סיסמה")
                .setMessage("הזן את האימייל שלך לקבלת קישור לאיפוס סיסמה:")
                .setView(emailInput)
                .setPositiveButton("שלח", null) // Set null here so we can override and prevent auto-close on error
                .setNegativeButton("ביטול", (d, which) -> d.dismiss())
                .create();

        dialog.show();

        // Custom validation on the "Send" button so dialog stays open if invalid
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(v -> {
            String email = emailInput.getText().toString().trim();
            if (email.isEmpty()) {
                emailInput.setError("נא להזין אימייל");
                return;
            }
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                emailInput.setError("כתובת אימייל לא חוקית");
                return;
            }

            // Success: email is valid
            Toast.makeText(LoginActivity.this, "הוראות איפוס נשלחו ל: " + email, Toast.LENGTH_LONG).show();
            dialog.dismiss();
        });
    }

    private void validateAndSubmit() {
        String username = edUser.getText().toString().trim();
        String password = edPass.getText().toString().trim();

        // 1. Validate Username
        if (username.isEmpty()) {
            edUser.setError("נא להזין שם משתמש");
            edUser.requestFocus();
            return;
        }

        if (username.length() > 10) {
            edUser.setError("שם משתמש לא יכול להיות ארוך מ-10 תווים");
            edUser.requestFocus();
            return;
        }

        // 2. Validate Email (In Sign-Up Mode)
        if (isSignUpMode) {
            String email = edEmail.getText().toString().trim();
            if (email.isEmpty()) {
                edEmail.setError("נא להזין אימייל");
                edEmail.requestFocus();
                return;
            }
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                edEmail.setError("כתובת אימייל לא חוקית (לדוגמה name@example.com)");
                edEmail.requestFocus();
                return;
            }
        }

        // 3. Validate Password
        if (password.isEmpty()) {
            edPass.setError("נא להזין סיסמה");
            edPass.requestFocus();
            return;
        }

        if (password.length() > 8) {
            edPass.setError("סיסמה לא יכולה להיות ארוכה מ-8 תווים");
            edPass.requestFocus();
            return;
        }

        // 4. Additional Sign-Up Validation: Confirm Password
        if (isSignUpMode) {
            String confirmPass = edConfirmPass.getText().toString().trim();
            if (confirmPass.isEmpty()) {
                edConfirmPass.setError("נא לאמת את הסיסמה");
                edConfirmPass.requestFocus();
                return;
            }

            if (!password.equals(confirmPass)) {
                edConfirmPass.setError("הסיסמאות אינן תואמות!");
                edConfirmPass.requestFocus();
                return;
            }

            Toast.makeText(this, "נרשמת בהצלחה! מתחבר...", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "התחברת בהצלחה!", Toast.LENGTH_SHORT).show();
        }

        // Navigate to HomeActivity and close LoginActivity
        Intent intent = new Intent(LoginActivity.this, HomeActivity.class);
        intent.putExtra("USERNAME", username);
        startActivity(intent);
        finish();
    }
}
