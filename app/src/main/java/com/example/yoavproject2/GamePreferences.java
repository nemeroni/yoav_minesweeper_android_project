package com.example.yoavproject2;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import java.util.Locale;

/**
 * Stores and manages two separate preference groups using SharedPreferences:
 * 1. Board settings: rows, columns, and mine density.
 * 2. User experience (UX) settings: flag hold duration (with room for future options).
 */
public class GamePreferences {

    private static final String PREFS_NAME = "minesweeper_prefs";
    private static final String KEY_ROWS = "rows";
    private static final String KEY_COLS = "cols";
    private static final String KEY_DENSITY = "density";
    private static final String KEY_FLAG_HOLD_MS = "flag_hold_ms";

    private static final int DEFAULT_ROWS = 9;
    private static final int DEFAULT_COLS = 9;
    private static final int DEFAULT_DENSITY = 12;
    private static final long DEFAULT_FLAG_HOLD_MS = 200L;

    private static final int MIN_SIZE = 5;
    private static final int MIN_DENSITY = 5;
    private static final int MIN_FLAG_HOLD_MS = 50;
    private static final int FLAG_HOLD_STEP_MS = 10;

    private static SharedPreferences getPrefs(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static int getRows(Context context) {
        return getPrefs(context).getInt(KEY_ROWS, DEFAULT_ROWS);
    }

    public static int getCols(Context context) {
        return getPrefs(context).getInt(KEY_COLS, DEFAULT_COLS);
    }

    public static int getDensity(Context context) {
        return getPrefs(context).getInt(KEY_DENSITY, DEFAULT_DENSITY);
    }

    public static long getFlagHoldDuration(Context context) {
        return getPrefs(context).getLong(KEY_FLAG_HOLD_MS, DEFAULT_FLAG_HOLD_MS);
    }

    public static int calculateBombCount(int rows, int cols, int densityPercent) {
        int rawBombs = Math.round((rows * cols) * (densityPercent / 100f));
        return Math.max(1, Math.min(rawBombs, rows * cols - 9));
    }

    /**
     * Dialog 1: Board Configuration (size & mine density).
     * Shown before starting a game from HomeActivity or when switching boards inside GameActivity.
     */
    public static void showBoardSettingsDialog(Context context, Runnable onApplied) {
        showBoardSettingsDialog(context, null, onApplied);
    }

    public static void showBoardSettingsDialog(Context context, String applyButtonText, Runnable onApplied) {
        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_board_settings, null);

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
        if (applyButtonText != null && !applyButtonText.isEmpty()) {
            btnApply.setText(applyButtonText);
        }

        seekRows.setProgress(Math.max(0, Math.min(seekRows.getMax(), getRows(context) - MIN_SIZE)));
        seekCols.setProgress(Math.max(0, Math.min(seekCols.getMax(), getCols(context) - MIN_SIZE)));
        seekDensity.setProgress(Math.max(0, Math.min(seekDensity.getMax(), getDensity(context) - MIN_DENSITY)));

        Runnable updateLabels = () -> {
            int rows = seekRows.getProgress() + MIN_SIZE;
            int cols = seekCols.getProgress() + MIN_SIZE;
            int density = seekDensity.getProgress() + MIN_DENSITY;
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
            seekRows.setProgress(9 - MIN_SIZE);
            seekCols.setProgress(9 - MIN_SIZE);
            seekDensity.setProgress(12 - MIN_DENSITY);
        });

        btnPresetMed.setOnClickListener(v -> {
            seekRows.setProgress(12 - MIN_SIZE);
            seekCols.setProgress(12 - MIN_SIZE);
            seekDensity.setProgress(15 - MIN_DENSITY);
        });

        btnPresetHard.setOnClickListener(v -> {
            seekRows.setProgress(16 - MIN_SIZE);
            seekCols.setProgress(16 - MIN_SIZE);
            seekDensity.setProgress(18 - MIN_DENSITY);
        });

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setView(dialogView)
                .create();

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnApply.setOnClickListener(v -> {
            int rows = seekRows.getProgress() + MIN_SIZE;
            int cols = seekCols.getProgress() + MIN_SIZE;
            int density = seekDensity.getProgress() + MIN_DENSITY;

            getPrefs(context).edit()
                    .putInt(KEY_ROWS, rows)
                    .putInt(KEY_COLS, cols)
                    .putInt(KEY_DENSITY, density)
                    .apply();

            dialog.dismiss();
            if (onApplied != null) {
                onApplied.run();
            }
        });

        dialog.show();
    }

    /**
     * Dialog 2: User Experience & Controls Options (flag hold duration, future UX settings).
     * Shown from the Options button in HomeActivity.
     */
    public static void showUserOptionsDialog(Context context, Runnable onSaved) {
        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_user_options, null);

        TextView tvFlagHoldLabel = dialogView.findViewById(R.id.TvFlagHoldLabel);
        SeekBar seekFlagHold = dialogView.findViewById(R.id.SeekFlagHold);
        Button btnCancel = dialogView.findViewById(R.id.BtnCancelOptions);
        Button btnSave = dialogView.findViewById(R.id.BtnSaveOptions);

        int savedProgress = (int) ((getFlagHoldDuration(context) - MIN_FLAG_HOLD_MS) / FLAG_HOLD_STEP_MS);
        seekFlagHold.setProgress(Math.max(0, Math.min(seekFlagHold.getMax(), savedProgress)));

        Runnable updateLabel = () -> {
            long flagHoldMs = MIN_FLAG_HOLD_MS + (long) seekFlagHold.getProgress() * FLAG_HOLD_STEP_MS;
            tvFlagHoldLabel.setText(String.format(Locale.US, "משך לחיצה להצבת דגל: %dms", flagHoldMs));
        };

        updateLabel.run();

        seekFlagHold.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                updateLabel.run();
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setView(dialogView)
                .create();

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnSave.setOnClickListener(v -> {
            long flagHoldMs = MIN_FLAG_HOLD_MS + (long) seekFlagHold.getProgress() * FLAG_HOLD_STEP_MS;

            getPrefs(context).edit()
                    .putLong(KEY_FLAG_HOLD_MS, flagHoldMs)
                    .apply();

            dialog.dismiss();
            if (onSaved != null) {
                onSaved.run();
            }
        });

        dialog.show();
    }
}
