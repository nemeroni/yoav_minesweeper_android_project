package com.example.yoavproject2.gameLogic;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import java.util.Random;

public class MinesweeperBoardView extends View {
        public interface onGameEventListener {
            void onFirstMove();
            void onFlagsChanged(int remainingBombs);
            void onGameWon();
            void OnGameLost();
        }

    public MinesweeperBoardView(Context context, AttributeSet attrs){
        super(context,attrs);
        setupPaints();
        resetGame(rows,cols,totalBombs);
    }

    private int rows = 9;
    private int cols = 9;
    private int totalBombs = 10;

    private Tile[][] board;
    private boolean firstMove = true;
    private boolean gameOver = false;
    private boolean gameWon = false;
    private boolean flagMode = false;
    private int flagCount = 0;

    private float tileSize=0;
    private float offsetX=0;
    private float offsetY=0;
    private Paint tilePaint = new Paint();
    private Paint symbolPaint = new Paint();
    private Paint revealedTilePaint = new Paint();


    /**game logic related methods*/
    public void resetGame(int rows, int cols,int bombCount){
        firstMove = true;
        gameOver = false;
        gameWon = false;
        totalBombs = Math.max(1,Math.min(bombCount,(cols*rows)-9));
        flagCount = 0;

        this.rows = rows;
        this.cols =cols;
        board = new Tile[rows][cols];

        for(int r = 0; r < rows; r++){
            for(int c = 0; c < cols; c++){
                board[r][c] = new Tile(false);
            }
        }
        invalidate();
    }
/**set the bombs AFTER player clicks the first tile.*/
    public void placeBombs(int startRow,int startCol){
        firstMove = false;
        int placedBombs=0;
        int colPlacement = 0;
        int rowPlacement = 0;

        Random rnd = new Random();


        while(placedBombs<totalBombs){
            colPlacement = rnd.nextInt(cols);
            rowPlacement = rnd.nextInt(rows);

            if(!board[rowPlacement][colPlacement].isBomb()&&
                    ((rowPlacement!=startRow&& rowPlacement!=startRow+1&& rowPlacement!=startRow-1)
                    ||
                    (colPlacement!=startCol&& colPlacement!=startCol+1&& colPlacement!=startCol-1))
            ){
                board[rowPlacement][colPlacement].setBomb();
                placedBombs++;
            }
        }
        calculateNearbyBombs();
    }
    public void calculateNearbyBombs(){
        int nearbyBombs= 0;
        for(int r = 0; r < rows; r++){
            for(int c = 0; c < cols; c++){
                nearbyBombs=0;
                if (!board[r][c].isBomb()){
                    for(int nr = r-1; nr< r+2;nr++){
                        for(int nc= c-1;nc<c+2;nc++){
                            if (isValid(nr,nc)){
                                if (board[nr][nc].isBomb()){
                                    nearbyBombs++;
                                }
                            }
                        }
                    }
                }
                board[r][c].setNearbyBombs(nearbyBombs);
            }
        }
        invalidate();
    }
    private boolean isValid(int row,int col){
        if (row<0||row>=rows||col<0||col>=cols){
            return false;
        }
        return true;
    }

    private void revealTile(int row,int col){
        if (!isValid(row,col)) {
            return;
        }

        Tile tile = board[row][col];
        if(tile.isRevealed()){return;}

        if(tile.isFlagged()){
            return;
        }

        if(tile.getNearbyBombs() !=0){
            tile.reveal();
            return;
        }



        tile.reveal();

        revealTile(row-1,col+1);
        revealTile(row+1,col+1);
        revealTile(row,col+1);

        revealTile(row-1,col);
        revealTile(row+1,col);

        revealTile(row-1,col-1);
        revealTile(row+1,col-1);
        revealTile(row,col-1);

    }

    /** drawing related methods */
    private void setupPaints(){
        tilePaint.setColor(0xFF09D110);
        tilePaint.setStyle(Paint.Style.FILL);
        tilePaint.setAntiAlias(true);

        symbolPaint.setColor(Color.BLACK);
        symbolPaint.setStyle(Paint.Style.FILL);
        symbolPaint.setAntiAlias(true);
        symbolPaint.setTextAlign(Paint.Align.CENTER);

        revealedTilePaint.setColor(0xFF4F4F4F);
        revealedTilePaint.setStyle(Paint.Style.FILL);
        revealedTilePaint.setAntiAlias(true);

    }

    @Override
    protected void onDraw(Canvas canvas){
        super.onDraw(canvas);
        if(board==null||getWidth()==0||getHeight()==0||rows==0||cols==0){return;}

        tileSize = Math.min(getWidth()/(float)cols,getHeight()/(float)rows);
        offsetX = (getWidth() - tileSize * cols) / 2f;
        offsetY = (getHeight() - tileSize * rows) / 2f;

        float left = 0,top=0,right=0,bottom=0;
        symbolPaint.setTextSize(tileSize* 0.5f);

        for(int r = 0; r < rows; r++){
            for(int c = 0; c < cols; c++){
                left = offsetX+ c * tileSize;
                right = left + tileSize;
                top = offsetY + r * tileSize;
                bottom = top + tileSize;
                drawTile(canvas,board[r][c],left +2f,top +2f,right -2f,bottom -2f);
            }
        }
    }
    private void drawTile(Canvas canvas, Tile tile, float left, float top, float right, float bottom) {
        float centerX = (left + right) / 2f;
        Paint.FontMetrics fm = symbolPaint.getFontMetrics();
        float centerY = (top + bottom) / 2f - (fm.ascent + fm.descent) / 2f;

        if (!tile.isRevealed()) {
            canvas.drawRect(left, top, right, bottom, tilePaint);
            if (tile.isFlagged()) {
                symbolPaint.setColor(Color.RED);
                canvas.drawText("F", centerX, centerY, symbolPaint);
            }
            return;
        }

        canvas.drawRect(left, top, right, bottom, revealedTilePaint);

        if (tile.isBomb()) {
            symbolPaint.setColor(Color.BLACK);
            canvas.drawText("B", centerX, centerY, symbolPaint);
        } else if (tile.getNearbyBombs() > 0) {
            symbolPaint.setColor(Color.BLACK);
            canvas.drawText(String.valueOf(tile.getNearbyBombs()), centerX, centerY, symbolPaint);
        }
    }



    /**touch related methods*/

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event){
        if (gameOver || gameWon || board == null || tileSize == 0) {
            return false;
        }

        if (event.getAction() != MotionEvent.ACTION_DOWN) {
            return false;
        }

        int col = (int) Math.floor((event.getX() - offsetX) / tileSize);
        int row = (int) Math.floor((event.getY() - offsetY) / tileSize);
        if (!isValid(row, col)) {
            return false;
        }

        Tile pressedTile = board[row][col];

        performClick();

        if(flagMode){
            if(!pressedTile.isRevealed()) {
                pressedTile.toggleFlag();
                if(pressedTile.isFlagged()){
                    flagCount++;
                }
                else{
                    flagCount--;
                }
            }
        }
        else{
            if(pressedTile.isFlagged()||pressedTile.isRevealed()) {
                return true;
            }
            if(firstMove){
                placeBombs(row,col);
            }

            if(pressedTile.isBomb()){
                pressedTile.reveal();
                gameOver=true;
            }

            revealTile(row,col);

        }


        invalidate();
        return true;
    }
}
