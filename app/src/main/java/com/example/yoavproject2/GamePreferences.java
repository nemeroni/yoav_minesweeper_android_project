package com.example.yoavproject2;

import android.content.Context;

import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;

public class GamePreferences {
    private static final String PREF_NAME = "MinesweeperPrefs";
    private static final String KEY_ROWS = "rows";
    private static final String KEY_COLS = "cols";
    private static final String KEY_DENSITY = "density";
    private static final String KEY_FLAG_HOLD_DURATION = "flag_hold_duration";

    public static int getRows(Context context) {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getInt(KEY_ROWS, 9);
    }

    public static int getCols(Context context) {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getInt(KEY_COLS, 9);
    }

    public static int getDensity(Context context) {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getInt(KEY_DENSITY, 12);
    }

    public static long getFlagHoldDuration(Context context) {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getLong(KEY_FLAG_HOLD_DURATION, 200L);
    }

    public static void saveSettings(Context context, int rows, int cols, int density, long flagHoldDuration) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
                .putInt(KEY_ROWS, rows)
                .putInt(KEY_COLS, cols)
                .putInt(KEY_DENSITY, density)
                .putLong(KEY_FLAG_HOLD_DURATION, flagHoldDuration)
                .apply();
    }

    public static int calculateBombCount(int rows, int cols, int densityPercent) {
        int rawBombs = Math.round((rows * cols) * (densityPercent / 100f));
        return Math.max(1, Math.min(rawBombs, rows * cols - 9));
    }

    public static void showBoardSettingsDialog(AppCompatActivity activity, Runnable onSettingsApplied) {
        View dialogView = LayoutInflater.from(activity).inflate(R.layout.dialog_board_settings, null);

        TextView tvRowsLabel = dialogView.findViewById(R.id.TvRowsLabel);
        TextView tvColsLabel = dialogView.findViewById(R.id.TvColsLabel);
        TextView tvDensityLabel = dialogView.findViewById(R.id.TvDensityLabel);
        TextView tvFlagHoldLabel = dialogView.findViewById(R.id.TvFlagHoldLabel);

        SeekBar seekRows = dialogView.findViewById(R.id.SeekRows);
        SeekBar seekCols = dialogView.findViewById(R.id.SeekCols);
        SeekBar seekDensity = dialogView.findViewById(R.id.SeekDensity);
        SeekBar seekFlagHold = dialogView.findViewById(R.id.SeekFlagHold);

        Button btnPresetEasy = dialogView.findViewById(R.id.BtnPresetEasy);
        Button btnPresetMed = dialogView.findViewById(R.id.BtnPresetMed);
        Button btnPresetHard = dialogView.findViewById(R.id.BtnPresetHard);
        Button btnCancel = dialogView.findViewById(R.id.BtnCancelSettings);
        Button btnApply = dialogView.findViewById(R.id.BtnApplySettings);

        final int minSize = 5;
        final int minDensity = 5;

        int currentRows = getRows(activity);
        int currentCols = getCols(activity);
        int currentDensity = getDensity(activity);
        long currentHold = getFlagHoldDuration(activity);

        seekRows.setProgress(currentRows - minSize);
        seekCols.setProgress(currentCols - minSize);
        seekDensity.setProgress(currentDensity - minDensity);
        seekFlagHold.setProgress((int) Math.max(0, Math.min(35, (currentHold - 50L) / 10L)));

        Runnable updateLabels = () -> {
            int rows = seekRows.getProgress() + minSize;
            int cols = seekCols.getProgress() + minSize;
            int density = seekDensity.getProgress() + minDensity;
            long holdMs = 50L + seekFlagHold.getProgress() * 10L;
            int bombCount = calculateBombCount(rows, cols, density);

            tvRowsLabel.setText(String.format(Locale.US, "שורות: %d", rows));
            tvColsLabel.setText(String.format(Locale.US, "עמודות: %d", cols));
            tvDensityLabel.setText(String.format(Locale.US, "צפיפות מוקשים: %d%% (%d מוקשים)", density, bombCount));
            tvFlagHoldLabel.setText(String.format(Locale.US, "משך לחיצה לדגל: %dms", holdMs));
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
        seekFlagHold.setOnSeekBarChangeListener(sliderListener);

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

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setView(dialogView)
                .create();

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnApply.setOnClickListener(v -> {
            int newRows = seekRows.getProgress() + minSize;
            int newCols = seekCols.getProgress() + minSize;
            int newDensity = seekDensity.getProgress() + minDensity;
            long newHold = 50L + seekFlagHold.getProgress() * 10L;
            saveSettings(activity, newRows, newCols, newDensity, newHold);
            dialog.dismiss();
            if (onSettingsApplied != null) {
                onSettingsApplied.run();
            }
        });

        dialog.show();
    }
}
