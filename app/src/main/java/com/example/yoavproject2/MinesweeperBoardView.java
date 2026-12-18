package com.example.yoavproject2;

import android.view.View;

import java.util.Random;

public class MinesweeperBoardView extends View {
        public interface OnGameEventListner{
            void onFirstMove();
            void onFlagsChanged(int remainingBombs);
            void onGameWon();
            void OnGameLost();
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
}
