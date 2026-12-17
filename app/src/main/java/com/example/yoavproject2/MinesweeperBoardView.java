package com.example.yoavproject2;

import android.view.View;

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

    public void resetGame(int rows, int cols,int placedbombs){
        firstMove = true;
        gameOver = false;
        gameWon = false;
        flagCount = 0;

        for(int r = 0; r < rows; r++){
            for(int c = 0; c < cols; c++){
                board[r][c] = new Tile(false);
            }
        }
    }
}
