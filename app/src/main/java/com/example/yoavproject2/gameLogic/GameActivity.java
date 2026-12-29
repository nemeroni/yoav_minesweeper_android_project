package com.example.yoavproject2.gameLogic;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.yoavproject2.R;

import java.util.Locale;

public class GameActivity extends AppCompatActivity {

    private MinesweeperBoardView boardView;
    private TextView tvBombsLeft;
    private TextView tvTimer;
    private Button btnReset;
    private Button btnBackHome;
    private Button btnModeToggle;
    private Button btnDifficulty;

    private int elapsedSeconds = 0;
    private final Handler timerHandler = new Handler(Looper.getMainLooper());
    private final Runnable timerRunnable = new Runnable() {
        @Override
        public void run() {
            elapsedSeconds++;
            tvTimer.setText(String.format(Locale.US, "%03d", Math.min(elapsedSeconds, 999)));
            timerHandler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_game);

        boardView = findViewById(R.id.BoardView);
        tvBombsLeft = findViewById(R.id.TvBombsLeft);
        tvTimer = findViewById(R.id.TvTimer);
        btnReset = findViewById(R.id.BtnReset);
        btnBackHome = findViewById(R.id.BtnBackHome);
        btnModeToggle = findViewById(R.id.BtnModeToggle);
        btnDifficulty = findViewById(R.id.BtnDifficulty);

        tvBombsLeft.setText("מוקשים: " + boardView.getTotalBombs());

        boardView.setOnGameEventListener(new MinesweeperBoardView.onGameEventListener() {
            @Override
            public void onFirstMove() {
                resetTimer();
                timerHandler.postDelayed(timerRunnable, 1000);
            }

            @Override
            public void onFlagsChanged(int remainingBombs) {
                tvBombsLeft.setText("מוקשים: " + remainingBombs);
            }

            @Override
            public void onGameWon() {
                stopTimer();
                showEndGameDialog("ניצחת!", "סיימת תוך " + elapsedSeconds + " שניות.");
            }

            @Override
            public void OnGameLost() {
                stopTimer();
                showEndGameDialog("נפסלת!", "לחצת על מוקש.");
            }
        });

        btnReset.setOnClickListener(v -> {
            resetTimer();
            boardView.restartGame();
        });

        btnBackHome.setOnClickListener(v -> finish());

        btnModeToggle.setOnClickListener(v -> {
            boolean flagMode = !boardView.isFlagMode();
            boardView.setFlagMode(flagMode);
            btnModeToggle.setText(flagMode ? "מצב: דגל" : "מצב: חפירה");
            btnModeToggle.setBackgroundTintList(ColorStateList.valueOf(
                    Color.parseColor(flagMode ? "#D12B2B" : "#09D110")));
            btnModeToggle.setTextColor(flagMode ? Color.WHITE : Color.BLACK);
        });

        btnDifficulty.setOnClickListener(v -> showBoardSettingsDialog());
    }

    private void showEndGameDialog(String title, String message) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("משחק חדש", (dialog, which) -> {
                    resetTimer();
                    boardView.restartGame();
                })
                .setNegativeButton("צפה בלוח", null)
                .show();
    }

    private void showBoardSettingsDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_board_settings, null);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        Button btnEasy = dialogView.findViewById(R.id.BtnPresetEasy);
        Button btnMed = dialogView.findViewById(R.id.BtnPresetMed);
        Button btnHard = dialogView.findViewById(R.id.BtnPresetHard);
        TextView tvRowsLabel = dialogView.findViewById(R.id.TvRowsLabel);
        TextView tvColsLabel = dialogView.findViewById(R.id.TvColsLabel);
        TextView tvDensityLabel = dialogView.findViewById(R.id.TvDensityLabel);
        SeekBar seekRows = dialogView.findViewById(R.id.SeekRows);
        SeekBar seekCols = dialogView.findViewById(R.id.SeekCols);
        SeekBar seekDensity = dialogView.findViewById(R.id.SeekDensity);
        Button btnCancel = dialogView.findViewById(R.id.BtnCancelSettings);
        Button btnApply = dialogView.findViewById(R.id.BtnApplySettings);

        int currentRows = boardView.getRows();
        int currentCols = boardView.getCols();
        int currentDensity = Math.round(boardView.getTotalBombs() * 100f / (currentRows * currentCols));
        seekRows.setProgress(Math.max(0, Math.min(19, currentRows - 5)));
        seekCols.setProgress(Math.max(0, Math.min(19, currentCols - 5)));
        seekDensity.setProgress(Math.max(0, Math.min(35, currentDensity - 5)));

        Runnable updateLabels = () -> {
            int r = seekRows.getProgress() + 5;
            int c = seekCols.getProgress() + 5;
            int d = seekDensity.getProgress() + 5;
            int bombs = Math.max(1, Math.min(Math.round(r * c * (d / 100f)), (r * c) - 9));
            tvRowsLabel.setText("שורות: " + r);
            tvColsLabel.setText("עמודות: " + c);
            tvDensityLabel.setText("צפיפות מוקשים: " + d + "% (" + bombs + " מוקשים)");
        };

        SeekBar.OnSeekBarChangeListener listener = new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                updateLabels.run();
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        };

        seekRows.setOnSeekBarChangeListener(listener);
        seekCols.setOnSeekBarChangeListener(listener);
        seekDensity.setOnSeekBarChangeListener(listener);
        updateLabels.run();

        btnEasy.setOnClickListener(v -> {
            seekRows.setProgress(4);
            seekCols.setProgress(4);
            seekDensity.setProgress(7);
        });
        btnMed.setOnClickListener(v -> {
            seekRows.setProgress(7);
            seekCols.setProgress(7);
            seekDensity.setProgress(10);
        });
        btnHard.setOnClickListener(v -> {
            seekRows.setProgress(11);
            seekCols.setProgress(11);
            seekDensity.setProgress(13);
        });

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnApply.setOnClickListener(v -> {
            int r = seekRows.getProgress() + 5;
            int c = seekCols.getProgress() + 5;
            int d = seekDensity.getProgress() + 5;
            int bombs = Math.max(1, Math.min(Math.round(r * c * (d / 100f)), (r * c) - 9));
            resetTimer();
            boardView.resetGame(r, c, bombs);
            btnDifficulty.setText("לוח: " + r + "x" + c + " (" + d + "%)");
            dialog.dismiss();
        });

        dialog.show();
    }

    private void stopTimer() {
        timerHandler.removeCallbacks(timerRunnable);
    }

    private void resetTimer() {
        stopTimer();
        elapsedSeconds = 0;
        tvTimer.setText("000");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopTimer();
    }
}