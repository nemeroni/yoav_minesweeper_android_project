package com.example.yoavproject2;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/**
 * Represents a single cell (tile) on the Minesweeper board.
 * Encapsulates tile state (bomb, revealed, flagged, nearby bomb count)
 * and handles rendering itself onto the Canvas.
 */
public class tile {
    private boolean isBomb;
    private int nearbyBombs;
    private boolean isRevealed;
    private boolean isFlagged;
    private boolean isExploded; // True if this specific bomb caused Game Over

    public tile() {
        this(false);
    }

    public tile(boolean isBomb) {
        this.isBomb = isBomb;
        this.nearbyBombs = 0;
        this.isRevealed = false;
        this.isFlagged = false;
        this.isExploded = false;
    }

    public void reveal() {
        this.isRevealed = true;
    }

    public boolean isRevealed() {
        return isRevealed;
    }

    public void setBomb(boolean bomb) {
        this.isBomb = bomb;
    }

    public boolean isBomb() {
        return isBomb;
    }

    public void setNearbyBombs(int num) {
        this.nearbyBombs = num;
    }

    public int getNearbyBombs() {
        return nearbyBombs;
    }

    public void toggleFlag() {
        if (!isRevealed) {
            this.isFlagged = !this.isFlagged;
        }
    }

    public boolean isFlagged() {
        return isFlagged;
    }

    public void setExploded(boolean exploded) {
        this.isExploded = exploded;
    }

    public boolean isExploded() {
        return isExploded;
    }

    /**
     * Draws this individual tile on the given Canvas inside the specified bounds.
     */
    public void draw(Canvas canvas, RectF rect, Paint fillPaint, Paint borderPaint, Paint textPaint, Paint iconPaint, boolean gameOver) {
        float padding = rect.width() * 0.06f;
        RectF inner = new RectF(
                rect.left + padding,
                rect.top + padding,
                rect.right - padding,
                rect.bottom - padding
        );

        if (isRevealed) {
            // Revealed tile background
            if (isExploded) {
                fillPaint.setColor(Color.parseColor("#8B0000")); // Dark red for exploded mine
            } else {
                fillPaint.setColor(Color.parseColor("#0A1A0A")); // Very dark retro green-black
            }
            canvas.drawRect(inner, fillPaint);

            borderPaint.setColor(Color.parseColor("#1B4D1B"));
            borderPaint.setStrokeWidth(Math.max(1f, rect.width() * 0.04f));
            canvas.drawRect(inner, borderPaint);

            if (isBomb) {
                drawBomb(canvas, inner, iconPaint);
            } else if (nearbyBombs > 0) {
                drawNumber(canvas, inner, textPaint);
            }
        } else {
            // Unrevealed tile (retro green outline & dark fill with 3D pixel bevel)
            fillPaint.setColor(Color.parseColor("#0D2B0D"));
            canvas.drawRect(inner, fillPaint);

            // Top & Left bright retro highlight
            borderPaint.setColor(Color.parseColor("#09D110"));
            borderPaint.setStrokeWidth(Math.max(2f, rect.width() * 0.06f));
            canvas.drawLine(inner.left, inner.top, inner.right, inner.top, borderPaint);
            canvas.drawLine(inner.left, inner.top, inner.left, inner.bottom, borderPaint);

            // Bottom & Right darker shadow edge
            borderPaint.setColor(Color.parseColor("#044A06"));
            canvas.drawLine(inner.left, inner.bottom, inner.right, inner.bottom, borderPaint);
            canvas.drawLine(inner.right, inner.top, inner.right, inner.bottom, borderPaint);

            if (isFlagged) {
                if (gameOver && !isBomb) {
                    // Wrongly placed flag shown as an X on Game Over
                    drawWrongFlag(canvas, inner, iconPaint);
                } else {
                    drawFlag(canvas, inner, iconPaint);
                }
            }
        }
    }

    private void drawNumber(Canvas canvas, RectF rect, Paint textPaint) {
        textPaint.setColor(getNumberColor(nearbyBombs));
        textPaint.setTextSize(rect.height() * 0.62f);
        Paint.FontMetrics fm = textPaint.getFontMetrics();
        float x = rect.centerX();
        float y = rect.centerY() - (fm.ascent + fm.descent) / 2f;
        canvas.drawText(String.valueOf(nearbyBombs), x, y, textPaint);
    }

    private void drawBomb(Canvas canvas, RectF rect, Paint iconPaint) {
        float cx = rect.centerX();
        float cy = rect.centerY();
        float radius = rect.width() * 0.24f;

        // Draw spikes
        iconPaint.setStyle(Paint.Style.STROKE);
        iconPaint.setStrokeWidth(Math.max(2f, rect.width() * 0.07f));
        iconPaint.setColor(isExploded ? Color.RED : Color.parseColor("#09D110"));
        float spike = radius * 1.45f;
        canvas.drawLine(cx - spike, cy, cx + spike, cy, iconPaint);
        canvas.drawLine(cx, cy - spike, cx, cy + spike, iconPaint);
        float diag = spike * 0.72f;
        canvas.drawLine(cx - diag, cy - diag, cx + diag, cy + diag, iconPaint);
        canvas.drawLine(cx - diag, cy + diag, cx + diag, cy - diag, iconPaint);

        // Draw core circle
        iconPaint.setStyle(Paint.Style.FILL);
        canvas.drawCircle(cx, cy, radius, iconPaint);

        // Retro pixel shine
        iconPaint.setColor(Color.WHITE);
        canvas.drawRect(cx - radius * 0.45f, cy - radius * 0.45f, cx - radius * 0.1f, cy - radius * 0.1f, iconPaint);
    }

    private void drawFlag(Canvas canvas, RectF rect, Paint iconPaint) {
        float w = rect.width();
        float h = rect.height();

        // Flag pole
        iconPaint.setStyle(Paint.Style.STROKE);
        iconPaint.setStrokeWidth(Math.max(2f, w * 0.08f));
        iconPaint.setColor(Color.parseColor("#09D110"));
        float poleX = rect.left + w * 0.35f;
        canvas.drawLine(poleX, rect.top + h * 0.2f, poleX, rect.bottom - h * 0.2f, iconPaint);

        // Flag base
        canvas.drawLine(rect.left + w * 0.22f, rect.bottom - h * 0.2f, rect.right - w * 0.25f, rect.bottom - h * 0.2f, iconPaint);

        // Red retro triangular flag
        iconPaint.setStyle(Paint.Style.FILL);
        iconPaint.setColor(Color.parseColor("#FF3B30"));
        Path flagPath = new Path();
        flagPath.moveTo(poleX, rect.top + h * 0.2f);
        flagPath.lineTo(rect.right - w * 0.2f, rect.top + h * 0.37f);
        flagPath.lineTo(poleX, rect.top + h * 0.54f);
        flagPath.close();
        canvas.drawPath(flagPath, iconPaint);
    }

    private void drawWrongFlag(Canvas canvas, RectF rect, Paint iconPaint) {
        iconPaint.setStyle(Paint.Style.STROKE);
        iconPaint.setStrokeWidth(Math.max(3f, rect.width() * 0.1f));
        iconPaint.setColor(Color.RED);
        float pad = rect.width() * 0.25f;
        canvas.drawLine(rect.left + pad, rect.top + pad, rect.right - pad, rect.bottom - pad, iconPaint);
        canvas.drawLine(rect.right - pad, rect.top + pad, rect.left + pad, rect.bottom - pad, iconPaint);
    }

    private int getNumberColor(int count) {
        switch (count) {
            case 1: return Color.parseColor("#00E5FF"); // Cyan
            case 2: return Color.parseColor("#09D110"); // Retro Green
            case 3: return Color.parseColor("#FF3B30"); // Red
            case 4: return Color.parseColor("#BB86FC"); // Purple
            case 5: return Color.parseColor("#FF9500"); // Orange
            case 6: return Color.parseColor("#00FFCC"); // Teal
            case 7: return Color.parseColor("#FF2D55"); // Pink-Red
            case 8: return Color.parseColor("#FFFFFF"); // White
            default: return Color.parseColor("#09D110");
        }
    }
}
