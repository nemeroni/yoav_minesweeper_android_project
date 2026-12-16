package com.example.yoavproject2;

import android.annotation.SuppressLint;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.widget.Button;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.Locale;

public class GameActivity extends AppCompatActivity implements MinesweeperBoardView.OnGameEventListener {

    private TextView tvBombsLeft;
    private TextView tvTimer;
    private TextView tvZoomLabel;
    private Button btnReset;
    private Button btnModeToggle;
    private Button btnDifficulty;
    private Button btnResetZoom;
    private SeekBar seekZoom;
    private View panPad;
    private MinesweeperBoardView boardView;

    private final Handler timerHandler = new Handler(Looper.getMainLooper());
    private int secondsElapsed = 0;
    private boolean timerRunning = false;

    // Board configuration (user-configurable size & mine density)
    private int currentRows = 9;
    private int currentCols = 9;
    private int currentDensityPercent = 12;

    // Trackpad touch state for panning on the bottom black bar
    private float lastPanTouchX;
    private float lastPanTouchY;
    private int activePointerId = MotionEvent.INVALID_POINTER_ID;

    private final Runnable timerRunnable = new Runnable() {
        @Override
        public void run() {
            if (timerRunning) {
                secondsElapsed++;
                updateTimerText();
                timerHandler.postDelayed(this, 1000);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_game);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        tvBombsLeft = findViewById(R.id.TvBombsLeft);
        tvTimer = findViewById(R.id.TvTimer);
        tvZoomLabel = findViewById(R.id.TvZoomLabel);
        btnReset = findViewById(R.id.BtnReset);
        btnModeToggle = findViewById(R.id.BtnModeToggle);
        btnDifficulty = findViewById(R.id.BtnDifficulty);
        btnResetZoom = findViewById(R.id.BtnResetZoom);
        seekZoom = findViewById(R.id.SeekZoom);
        panPad = findViewById(R.id.PanPad);
        boardView = findViewById(R.id.BoardView);

        boardView.setOnGameEventListener(this);

        btnReset.setOnClickListener(v -> startNewGame());

        btnModeToggle.setOnClickListener(v -> {
            boolean nextFlagMode = !boardView.isFlagMode();
            boardView.setFlagMode(nextFlagMode);
            if (nextFlagMode) {
                btnModeToggle.setText("מצב: דגל");
                btnModeToggle.setBackgroundColor(Color.parseColor("#FF3B30"));
                btnModeToggle.setTextColor(Color.WHITE);
            } else {
                btnModeToggle.setText("מצב: חפירה");
                btnModeToggle.setBackgroundColor(Color.parseColor("#09D110"));
                btnModeToggle.setTextColor(Color.BLACK);
            }
        });

        btnDifficulty.setOnClickListener(v -> showBoardSettingsDialog());

        // Bottom zoom SeekBar: progress 0..200 maps to 1.0x..3.0x zoom
        seekZoom.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    float scale = 1.0f + (progress / 100f);
                    boardView.setZoomScale(scale);
                    tvZoomLabel.setText(String.format(Locale.US, "זום: %.1fx", scale));
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        btnResetZoom.setOnClickListener(v -> {
            seekZoom.setProgress(0);
            boardView.resetZoom();
            tvZoomLabel.setText("זום: 1.0x");
        });

        setupPanPad();
        startNewGame();
    }

    /**
     * Opens a custom retro dialog allowing the user to pick presets or manually
     * configure board rows (5..24), columns (5..24), and mine density (5%..40%).
     */
    private void showBoardSettingsDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_board_settings, null);

        TextView tvRowsLabel = dialogView.findViewById(R.id.TvRowsLabel);
        TextView tvColsLabel = dialogView.findViewById(R.id.TvColsLabel);
        TextView tvDensityLabel = dialogView.findViewById(R.id.TvDensityLabel);

        SeekBar seekRows = dialogView.findViewById(R.id.SeekRows);
        SeekBar seekCols = dialogView.findViewById(R.id.SeekCols);
        SeekBar seekDensity = dialogView.findViewById(R.id.SeekDensity);

        Button btnPresetEasy = dialogView.findViewById(R.id.BtnPresetEasy);
        Button btnPresetMed = dialogView.findViewById(R.id.BtnPresetMed);
        Button btnPresetHard = dialogView.findViewById(R.id.BtnPresetHard);
        Button btnCancel = dialogView.findViewById(R.id.BtnCancelSettings);
        Button btnApply = dialogView.findViewById(R.id.BtnApplySettings);

        final int minSize = 5;
        final int minDensity = 5;

        seekRows.setProgress(currentRows - minSize);
        seekCols.setProgress(currentCols - minSize);
        seekDensity.setProgress(currentDensityPercent - minDensity);

        Runnable updateLabels = () -> {
            int rows = seekRows.getProgress() + minSize;
            int cols = seekCols.getProgress() + minSize;
            int density = seekDensity.getProgress() + minDensity;
            int bombCount = calculateBombCount(rows, cols, density);

            tvRowsLabel.setText(String.format(Locale.US, "שורות: %d", rows));
            tvColsLabel.setText(String.format(Locale.US, "עמודות: %d", cols));
            tvDensityLabel.setText(String.format(Locale.US, "צפיפות מוקשים: %d%% (%d מוקשים)", density, bombCount));
        };

        updateLabels.run();

        SeekBar.OnSeekBarChangeListener sliderListener = new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                updateLabels.run();
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        };

        seekRows.setOnSeekBarChangeListener(sliderListener);
        seekCols.setOnSeekBarChangeListener(sliderListener);
        seekDensity.setOnSeekBarChangeListener(sliderListener);

        btnPresetEasy.setOnClickListener(v -> {
            seekRows.setProgress(9 - minSize);
            seekCols.setProgress(9 - minSize);
            seekDensity.setProgress(12 - minDensity);
        });

        btnPresetMed.setOnClickListener(v -> {
            seekRows.setProgress(12 - minSize);
            seekCols.setProgress(12 - minSize);
            seekDensity.setProgress(15 - minDensity);
        });

        btnPresetHard.setOnClickListener(v -> {
            seekRows.setProgress(16 - minSize);
            seekCols.setProgress(16 - minSize);
            seekDensity.setProgress(18 - minDensity);
        });

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .create();

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnApply.setOnClickListener(v -> {
            currentRows = seekRows.getProgress() + minSize;
            currentCols = seekCols.getProgress() + minSize;
            currentDensityPercent = seekDensity.getProgress() + minDensity;
            dialog.dismiss();
            startNewGame();
        });

        dialog.show();
    }

    private int calculateBombCount(int rows, int cols, int densityPercent) {
        int rawBombs = Math.round((rows * cols) * (densityPercent / 100f));
        return Math.max(1, Math.min(rawBombs, rows * cols - 9));
    }

    @SuppressLint("ClickableViewAccessibility")
    private void setupPanPad() {
        ScaleGestureDetector scaleDetector = new ScaleGestureDetector(this,
                new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                    @Override
                    public boolean onScale(@NonNull ScaleGestureDetector detector) {
                        float newScale = Math.max(1.0f, Math.min(3.0f, boardView.getZoomScale() * detector.getScaleFactor()));
                        boardView.setZoomScale(newScale);
                        int progress = Math.round((newScale - 1.0f) * 100f);
                        seekZoom.setProgress(progress);
                        tvZoomLabel.setText(String.format(Locale.US, "זום: %.1fx", newScale));
                        return true;
                    }
                });

        panPad.setOnTouchListener((v, event) -> {
            scaleDetector.onTouchEvent(event);

            final int action = event.getActionMasked();
            switch (action) {
                case MotionEvent.ACTION_DOWN: {
                    final int pointerIndex = event.getActionIndex();
                    lastPanTouchX = event.getX(pointerIndex);
                    lastPanTouchY = event.getY(pointerIndex);
                    activePointerId = event.getPointerId(0);
                    return true;
                }
                case MotionEvent.ACTION_MOVE: {
                    if (!scaleDetector.isInProgress() && activePointerId != MotionEvent.INVALID_POINTER_ID) {
                        int pointerIndex = event.findPointerIndex(activePointerId);
                        if (pointerIndex >= 0) {
                            float x = event.getX(pointerIndex);
                            float y = event.getY(pointerIndex);
                            float dx = (x - lastPanTouchX) * 1.6f;
                            float dy = (y - lastPanTouchY) * 1.6f;

                            boardView.panBy(dx, dy);

                            lastPanTouchX = x;
                            lastPanTouchY = y;
                        }
                    }
                    return true;
                }
                case MotionEvent.ACTION_POINTER_UP: {
                    int pointerIndex = event.getActionIndex();
                    int pointerId = event.getPointerId(pointerIndex);
                    if (pointerId == activePointerId) {
                        int newPointerIndex = (pointerIndex == 0) ? 1 : 0;
                        lastPanTouchX = event.getX(newPointerIndex);
                        lastPanTouchY = event.getY(newPointerIndex);
                        activePointerId = event.getPointerId(newPointerIndex);
                    }
                    return true;
                }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    activePointerId = MotionEvent.INVALID_POINTER_ID;
                    return true;
            }
            return true;
        });
    }

    private void startNewGame() {
        stopTimer();
        secondsElapsed = 0;
        updateTimerText();

        seekZoom.setProgress(0);
        boardView.resetZoom();
        tvZoomLabel.setText("זום: 1.0x");

        int totalBombs = calculateBombCount(currentRows, currentCols, currentDensityPercent);
        btnDifficulty.setText(String.format(Locale.US, "לוח: %dx%d (%d%%)", currentRows, currentCols, currentDensityPercent));
        boardView.resetGame(currentRows, currentCols, totalBombs);
    }

    private void startTimer() {
        if (!timerRunning) {
            timerRunning = true;
            timerHandler.postDelayed(timerRunnable, 1000);
        }
    }

    private void stopTimer() {
        timerRunning = false;
        timerHandler.removeCallbacks(timerRunnable);
    }

    private void updateTimerText() {
        tvTimer.setText(String.format(Locale.US, "%03d", Math.min(secondsElapsed, 999)));
    }

    @Override
    public void onFirstMove() {
        startTimer();
    }

    @Override
    public void onFlagsChanged(int remainingBombs) {
        tvBombsLeft.setText("מוקשים: " + remainingBombs);
    }

    @Override
    public void onGameWon() {
        stopTimer();
        new AlertDialog.Builder(this)
                .setTitle("ניצחון!")
                .setMessage("ניקית את כל הלוח ב-" + secondsElapsed + " שניות!")
                .setPositiveButton("שחק שוב", (d, w) -> startNewGame())
                .setNegativeButton("סגור", null)
                .show();
    }

    @Override
    public void onGameLost() {
        stopTimer();
        new AlertDialog.Builder(this)
                .setTitle("בום! הפסדת")
                .setMessage("דרכת על מוקש! נסה שוב.")
                .setPositiveButton("נסה שוב", (d, w) -> startNewGame())
                .setNegativeButton("צפה בלוח", null)
                .show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopTimer();
    }
}
