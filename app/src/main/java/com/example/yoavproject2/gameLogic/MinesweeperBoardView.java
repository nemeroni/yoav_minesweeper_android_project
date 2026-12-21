package com.example.yoavproject2.gameLogic;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import java.util.Random;

public class MinesweeperBoardView extends View {
        public interface OnGameEventListner{
            void onFirstMove();
            void onFlagsChanged(int remainingBombs);
            void onGameWon();
            void OnGameLost();
        }

    public MinesweeperBoardView(Context context, AttributeSet attrs){
        super(context,attrs);
        setupPaints();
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
    private Paint symbolePaint = new Paint();

    private void setupPaints(){
        tilePaint.setColor(0xFF09D110);
        tilePaint.setStyle(Paint.Style.FILL);
        tilePaint.setAntiAlias(true);

        symbolePaint.setColor(Color.BLACK);
        symbolePaint.setStyle(Paint.Style.FILL);
        symbolePaint.setAntiAlias(true);
        symbolePaint.setTextAlign(Paint.Align.CENTER);

    }

    public void resetGame(int rows, int cols,int bombCount){
        firstMove = true;
        gameOver = false;
        gameWon = false;
        totalBombs = Math.min(1,Math.max(bombCount,(cols*rows)-9));
        flagCount = 0;

        for(int r = 0; r < rows; r++){
            for(int c = 0; c < cols; c++){
                board[r][c] = new Tile(false);
            }
        }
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
    }
    private boolean isValid(int row,int col){
        if (row<0||row>=rows||col<0||col>=cols){
            return false;
        }
        return true;
    }

    @Override
    protected void onDraw(Canvas canvas){
        super.onDraw(canvas);
        if(board==null||getWidth()==0||getHeight()==0||rows==0||cols==0){return;}

        tileSize = Math.min(getWidth()/(float)cols,getHeight()/(float)rows);
        offsetX = (getWidth() - tileSize * cols) / 2f;
        offsetY = (getHeight() - tileSize * rows) / 2f;
    }
}
