package com.example.yoavproject2;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.yoavproject2.gameLogic.GameActivity;

public class HomeActivity extends AppCompatActivity {

    private TextView tvWelcome;
    private Button btnPlay;
    private Button btnOptions;
    private Button btnShop;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_home);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        tvWelcome = findViewById(R.id.TvWelcome);
        btnPlay = findViewById(R.id.BtnPlay);
        btnOptions = findViewById(R.id.BtnOptions);
        btnShop = findViewById(R.id.BtnShop);

        // Display username passed from LoginActivity if available
        String username = getIntent().getStringExtra("USERNAME");
        if (username != null && !username.isEmpty()) {
            tvWelcome.setText("שלום, " + username);
        }

        btnPlay.setOnClickListener(v -> {
            GamePreferences.showBoardSettingsDialog(this, "התחל משחק", () -> {
                Intent intent = new Intent(HomeActivity.this, GameActivity.class);
                startActivity(intent);
            });
        });

        btnOptions.setOnClickListener(v -> {
            GamePreferences.showUserOptionsDialog(this, () -> {
                Toast.makeText(this, "הגדרות המשתמש נשמרו בהצלחה!", Toast.LENGTH_SHORT).show();
            });
        });

        btnShop.setOnClickListener(v -> {
            Toast.makeText(this, "החנות תתווסף בהמשך", Toast.LENGTH_SHORT).show();
        });
    }
}
