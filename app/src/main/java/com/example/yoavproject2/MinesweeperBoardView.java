package com.example.yoavproject2;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.util.AttributeSet;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;



import java.util.Random;

/**
 * Custom View that renders the Minesweeper grid using Canvas and Paint,
 * manages the 2D array of `tile` objects, and executes core game algorithms:
 * - First-click safety (bombs are generated after the first tap)
 * - Neighbor bomb counting
 * - Recursive Flood Fill for empty tiles
 * - Chording (tapping a revealed number when flags match its count)
 * - Zooming & Panning (sliding the zoomed board around)
 */
public class MinesweeperBoardView extends View {

    public interface OnGameEventListener {
        void onFirstMove();
        void onFlagsChanged(int remainingBombs);
        void onGameWon();
        void onGameLost();
    }

    private int rows = 9;
    private int cols = 9;
    private int totalBombs = 10;

    private tile[][] board;
    private boolean firstMove = true;
    private boolean gameOver = false;
    private boolean gameWon = false;
    private boolean flagMode = false;
    private int flagCount = 0;

    private float zoomScale = 1.0f;
    private float panX = 0f;
    private float panY = 0f;

    private float baseTileSize;
    private float tileSize;
    private float offsetX;
    private float offsetY;

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint iconPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint boardFramePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF tileRect = new RectF();

    private final Handler touchHandler = new Handler(Looper.getMainLooper());
    private Runnable longPressRunnable;
    private boolean isLongPressTriggered = false;
    private float touchDownX, touchDownY;
    private long flagHoldDuration = 130L; // Tuned duration  for quick flag placement
    private int touchSlop;

    private OnGameEventListener listener;

    public MinesweeperBoardView(Context context) {
        super(context);
        init(context);
    }

    public MinesweeperBoardView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public MinesweeperBoardView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        fillPaint.setStyle(Paint.Style.FILL);
        borderPaint.setStyle(Paint.Style.STROKE);

        textPaint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        textPaint.setTextAlign(Paint.Align.CENTER);

        boardFramePaint.setStyle(Paint.Style.STROKE);
        boardFramePaint.setColor(Color.parseColor("#09D110"));
        boardFramePaint.setStrokeWidth(4f);

        touchSlop = android.view.ViewConfiguration.get(context).getScaledTouchSlop();

        longPressRunnable = () -> {
            isLongPressTriggered = true;
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            handleTouch(touchDownX, touchDownY, true);
        };

        resetGame(rows, cols, totalBombs);
    }

    public void setOnGameEventListener(OnGameEventListener listener) {
        this.listener = listener;
        if (listener != null) {
            listener.onFlagsChanged(totalBombs - flagCount);
        }
    }

    public void setFlagHoldDuration(long durationMs) {
        this.flagHoldDuration = Math.max(50L, durationMs);
    }

    public long getFlagHoldDuration() {
        return flagHoldDuration;
    }

    public void setFlagMode(boolean flagMode) {
        this.flagMode = flagMode;
    }

    public boolean isFlagMode() {
        return flagMode;
    }

    /**
     * Moves the zoomed board by (dx, dy) pixels, called from the bottom pan pad.
     */
    public void panBy(float dx, float dy) {
        if (zoomScale <= 1.0f) return;
        panX += dx;
        panY += dy;
        clampPan();
        invalidate();
    }

    /**
     * Updates the board zoom level (1.0f = normal fit, up to 3.0f) and keeps panning within bounds.
     */
    public void setZoomScale(float scale) {
        this.zoomScale = Math.max(1.0f, Math.min(3.0f, scale));
        if (this.zoomScale <= 1.0f) {
            panX = 0f;
            panY = 0f;
        } else {
            clampPan();
        }
        invalidate();
    }

    public void resetZoom() {
        setZoomScale(1.0f);
    }

    public float getZoomScale() {
        return zoomScale;
    }

    private void clampPan() {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        float padding = 12f;
        baseTileSize = Math.min((w - padding * 2) / cols, (h - padding * 2) / rows);
        float zoomedBoardWidth = baseTileSize * zoomScale * cols;
        float zoomedBoardHeight = baseTileSize * zoomScale * rows;

        // Allow sliding only as far as needed to bring each edge into view
        float maxPanX = Math.max(0f, (zoomedBoardWidth - (w - padding * 2)) / 2f);
        float maxPanY = Math.max(0f, (zoomedBoardHeight - (h - padding * 2)) / 2f);

        panX = Math.max(-maxPanX, Math.min(maxPanX, panX));
        panY = Math.max(-maxPanY, Math.min(maxPanY, panY));
    }

    public void resetGame(int rows, int cols, int totalBombs) {
        this.rows = rows;
        this.cols = cols;
        this.totalBombs = Math.max(1, Math.min(totalBombs, rows * cols - 9));
        this.firstMove = true;
        this.gameOver = false;
        this.gameWon = false;
        this.flagCount = 0;
        this.panX = 0f;
        this.panY = 0f;

        board = new tile[rows][cols];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                board[r][c] = new tile(false);
            }
        }

        if (listener != null) {
            listener.onFlagsChanged(this.totalBombs);
        }
        invalidate();
    }

    /**
     * Places bombs randomly AFTER the player's first tap,
     * guaranteeing the tapped cell and its 8 immediate neighbors are completely safe.
     */
    private void placeBombs(int safeRow, int safeCol) {
        Random random = new Random();
        int placed = 0;

        while (placed < totalBombs) {
            int r = random.nextInt(rows);
            int c = random.nextInt(cols);

            if (Math.abs(r - safeRow) <= 1 && Math.abs(c - safeCol) <= 1) {
                continue;
            }

            if (!board[r][c].isBomb()) {
                board[r][c].setBomb(true);
                placed++;
            }
        }

        calculateNearbyBombs();
    }

    /**
     * Counts how many bombs surround each non-bomb tile (8-directional check).
     */
    private void calculateNearbyBombs() {
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (board[r][c].isBomb()) continue;

                int count = 0;
                for (int dr = -1; dr <= 1; dr++) {
                    for (int dc = -1; dc <= 1; dc++) {
                        if (dr == 0 && dc == 0) continue;
                        int nr = r + dr;
                        int nc = c + dc;
                        if (isValid(nr, nc) && board[nr][nc].isBomb()) {
                            count++;
                        }
                    }
                }
                board[r][c].setNearbyBombs(count);
            }
        }
    }

    private boolean isValid(int r, int c) {
        return r >= 0 && r < rows && c >= 0 && c < cols;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(Color.BLACK);

        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0 || board == null) return;

        float padding = 12f;
        baseTileSize = Math.min((w - padding * 2) / cols, (h - padding * 2) / rows);
        tileSize = baseTileSize * zoomScale;

        float boardWidth = tileSize * cols;
        float boardHeight = tileSize * rows;

        clampPan();
        offsetX = (w - boardWidth) / 2f + panX;
        offsetY = (h - boardHeight) / 2f + panY;

        // Draw outer retro green border around the entire board
        canvas.drawRect(
                offsetX - 4f,
                offsetY - 4f,
                offsetX + boardWidth + 4f,
                offsetY + boardHeight + 4f,
                boardFramePaint
        );

        // Draw visible tiles
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                float left = offsetX + c * tileSize;
                float top = offsetY + r * tileSize;
                // Skip off-screen tiles when zoomed in for better performance
                if (left + tileSize < 0 || left > w || top + tileSize < 0 || top > h) {
                    continue;
                }
                tileRect.set(left, top, left + tileSize, top + tileSize);
                board[r][c].draw(canvas, tileRect, fillPaint, borderPaint, textPaint, iconPaint, gameOver);
            }
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                touchDownX = event.getX();
                touchDownY = event.getY();
                isLongPressTriggered = false;
                touchHandler.postDelayed(longPressRunnable, flagHoldDuration);
                return true;

            case MotionEvent.ACTION_MOVE:
                if (!isLongPressTriggered) {
                    float dx = Math.abs(event.getX() - touchDownX);
                    float dy = Math.abs(event.getY() - touchDownY);
                    if (dx > touchSlop || dy > touchSlop) {
                        touchHandler.removeCallbacks(longPressRunnable);
                    }
                }
                break;

            case MotionEvent.ACTION_UP:
                touchHandler.removeCallbacks(longPressRunnable);
                if (!isLongPressTriggered) {
                    handleTouch(touchDownX, touchDownY, false);
                }
                isLongPressTriggered = false;
                return true;

            case MotionEvent.ACTION_CANCEL:
                touchHandler.removeCallbacks(longPressRunnable);
                isLongPressTriggered = false;
                break;
        }
        return super.onTouchEvent(event);
    }

    private void handleTouch(float touchX, float touchY, boolean isLongPress) {
        if (gameOver || gameWon || tileSize <= 0f) return;

        int col = (int) Math.floor((touchX - offsetX) / tileSize);
        int row = (int) Math.floor((touchY - offsetY) / tileSize);

        if (!isValid(row, col)) return;

        tile tapped = board[row][col];

        boolean shouldToggleFlag = (isLongPress || flagMode) && !tapped.isRevealed();
        if (shouldToggleFlag) {
            tapped.toggleFlag();
            flagCount += tapped.isFlagged() ? 1 : -1;
            if (listener != null) {
                listener.onFlagsChanged(totalBombs - flagCount);
            }
            invalidate();
            return;
        }

        if (tapped.isFlagged()) return;

        if (tapped.isRevealed()) {
            if (tapped.getNearbyBombs() > 0) {
                attemptChord(row, col);
            }
            return;
        }

        if (firstMove) {
            firstMove = false;
            placeBombs(row, col);
            if (listener != null) {
                listener.onFirstMove();
            }
        }

        revealTile(row, col);
        checkWinCondition();
        invalidate();
    }

    /**
     * Recursive Flood Fill algorithm:
     * Reveals the target tile. If it has 0 nearby bombs, recursively reveals
     * all adjacent unrevealed, unflagged neighbors.
     */
    private void revealTile(int row, int col) {
        if (!isValid(row, col)) return;

        tile current = board[row][col];
        if (current.isRevealed() || current.isFlagged()) return;

        current.reveal();

        if (current.isBomb()) {
            current.setExploded(true);
            triggerGameOver();
            return;
        }

        if (current.getNearbyBombs() == 0) {
            for (int dr = -1; dr <= 1; dr++) {
                for (int dc = -1; dc <= 1; dc++) {
                    if (dr == 0 && dc == 0) continue;
                    revealTile(row + dr, col + dc);
                }
            }
        }
    }

    /**
     * Chording: if the number of flags around a revealed tile equals its nearbyBombs,
     * automatically reveal all remaining unflagged neighbor tiles.
     */
    private void attemptChord(int row, int col) {
        int adjacentFlags = 0;
        for (int dr = -1; dr <= 1; dr++) {
            for (int dc = -1; dc <= 1; dc++) {
                if (dr == 0 && dc == 0) continue;
                int nr = row + dr;
                int nc = col + dc;
                if (isValid(nr, nc) && board[nr][nc].isFlagged()) {
                    adjacentFlags++;
                }
            }
        }

        if (adjacentFlags == board[row][col].getNearbyBombs()) {
            for (int dr = -1; dr <= 1; dr++) {
                for (int dc = -1; dc <= 1; dc++) {
                    if (dr == 0 && dc == 0) continue;
                    int nr = row + dr;
                    int nc = col + dc;
                    if (isValid(nr, nc) && !board[nr][nc].isRevealed() && !board[nr][nc].isFlagged()) {
                        revealTile(nr, nc);
                        if (gameOver) break;
                    }
                }
                if (gameOver) break;
            }
            checkWinCondition();
            invalidate();
        }
    }

    private void triggerGameOver() {
        gameOver = true;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (board[r][c].isBomb() && !board[r][c].isFlagged()) {
                    board[r][c].reveal();
                }
            }
        }
        if (listener != null) {
            listener.onGameLost();
        }
    }

    private void checkWinCondition() {
        if (gameOver) return;

        int revealedSafeTiles = 0;
        int totalSafeTiles = (rows * cols) - totalBombs;

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (board[r][c].isRevealed() && !board[r][c].isBomb()) {
                    revealedSafeTiles++;
                }
            }
        }

        if (revealedSafeTiles == totalSafeTiles) {
            gameWon = true;
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    if (board[r][c].isBomb() && !board[r][c].isFlagged()) {
                        board[r][c].toggleFlag();
                    }
                }
            }
            flagCount = totalBombs;
            if (listener != null) {
                listener.onFlagsChanged(0);
                listener.onGameWon();
            }
        }
    }
}
