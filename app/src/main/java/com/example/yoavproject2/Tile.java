package com.example.yoavproject2;

import android.annotation.SuppressLint;

public class Tile {
    private boolean isBomb;
    private int nearbyBombs;
    private boolean isFlagged;
    private boolean isRevealed;
    private boolean isExploded;

    public Tile(boolean isBomb){
        this.isBomb = isBomb;
        this.nearbyBombs = 0;
        this.isFlagged = false;
        this.isExploded = false;
        this.isRevealed = false;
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
}
