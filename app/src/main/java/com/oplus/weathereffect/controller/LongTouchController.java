package com.oplus.weathereffect.controller;

import android.view.MotionEvent;
import android.view.View;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public class LongTouchController {
    public float mDownX;
    public float mDownY;
    public LongTouchListener mListener;
    public float mMoveX;
    public float mMoveY;
    public View mView;
    public boolean mIsMoved = false;
    public boolean mIsLongTouching = false;
    public Runnable mCheckLongTouchRunnable = new Runnable() { // from class: com.oplus.weathereffect.controller.LongTouchController.1
        @Override // java.lang.Runnable
        public void run() {
            LongTouchController.this.mIsLongTouching = true;
            if (LongTouchController.this.mListener != null) {
                LongTouchController.this.mListener.onLongTouchDown();
            }
        }
    };

    public LongTouchController(View view, LongTouchListener longTouchListener) {
        this.mView = view;
        this.mListener = longTouchListener;
    }

    /* JADX WARN: Code restructure failed: missing block: B:7:0x0016, code lost:
    
        if (r6 != 3) goto L28;
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
    */
    public boolean processTouchEvent(MotionEvent motionEvent) {
        LongTouchListener longTouchListener;
        float x = motionEvent.getX();
        float y = motionEvent.getY();
        int action = motionEvent.getAction();
        if (action == 0) {
            this.mDownX = x;
            this.mDownY = y;
            this.mMoveX = x;
            this.mMoveY = y;
            this.mIsMoved = false;
            checkForLongTouch();
        } else {
            if (action != 1) {
                if (action == 2) {
                    float f = x - this.mMoveX;
                    float f2 = y - this.mMoveY;
                    this.mMoveX = x;
                    this.mMoveY = y;
                    if (this.mIsLongTouching && (longTouchListener = this.mListener) != null) {
                        longTouchListener.onLongTouchMove(x, y, f, f2);
                    }
                    if (!this.mIsMoved && (Math.abs(this.mDownX - x) > 20.0f || Math.abs(this.mDownY - y) > 20.0f)) {
                        this.mIsMoved = true;
                        removeLongTouchCallback();
                    }
                }
            }
            removeLongTouchCallback();
            LongTouchListener longTouchListener2 = this.mListener;
            if (longTouchListener2 != null) {
                longTouchListener2.onLongTouchUp();
            }
            this.mIsLongTouching = false;
        }
        return true;
    }

    public final void checkForLongTouch() {
        View view = this.mView;
        if (view != null) {
            view.postDelayed(this.mCheckLongTouchRunnable, 500L);
        }
    }

    public final void removeLongTouchCallback() {
        View view = this.mView;
        if (view != null) {
            view.removeCallbacks(this.mCheckLongTouchRunnable);
        }
    }
}
