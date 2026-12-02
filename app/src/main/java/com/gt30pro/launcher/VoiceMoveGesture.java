package com.gt30pro.launcher;

import java.util.ArrayDeque;

/** Deterministic gesture state only. The host must call advance at deadlines and
 * handle/cancel actions; no microphone or overlay is started by this class. */
final class VoiceMoveGesture {
    enum Action { TAP, HOLD_START, HOLD_END, HOLD_CANCEL, DRAG_START, DRAG_MOVE, DRAG_END, DRAG_CANCEL }
    private final ArrayDeque<Action> actions=new ArrayDeque<>();
    private final long doubleTapMs,longPressMs;
    private final float slop;
    private boolean pressed,second,holding,dragging,aborted,pendingTap;
    private long downAt,pendingAt;
    private float downX,downY,tapX,tapY;
    VoiceMoveGesture(long doubleTapMs,long longPressMs,float slop) {
        this.doubleTapMs=Math.max(1,doubleTapMs);this.longPressMs=Math.max(1,longPressMs);this.slop=Math.max(0,slop);
    }
    Action poll() { return actions.pollFirst(); }
    void advance(long now) {
        if(pendingTap && !pressed && now-pendingAt>doubleTapMs) { pendingTap=false; actions.add(Action.TAP); }
        if(pressed && !aborted && !holding && !dragging && now-downAt>=longPressMs) {
            if(second) { dragging=true; actions.add(Action.DRAG_START); }
            else { holding=true; actions.add(Action.HOLD_START); }
        }
    }
    void down(long now,float x,float y) {
        if(pressed) { cancel(); }
        advance(now);
        second=pendingTap && now>=pendingAt && now-pendingAt<=doubleTapMs && distance(x,y,tapX,tapY)<=slop;
        if(pendingTap && !second) { pendingTap=false;actions.add(Action.TAP); }
        if(second) pendingTap=false;
        pressed=true;holding=false;dragging=false;aborted=false;downAt=now;downX=x;downY=y;
    }
    void move(long now,float x,float y) {
        if(!pressed)return;
        if(!dragging && distance(x,y,downX,downY)>slop) {
            if(holding) actions.add(Action.HOLD_CANCEL);
            holding=false;aborted=true; return;
        }
        advance(now);
        if(dragging) actions.add(Action.DRAG_MOVE);
    }
    void up(long now,float x,float y) {
        if(!pressed)return;
        if(!dragging && distance(x,y,downX,downY)>slop) {
            if(holding) actions.add(Action.HOLD_CANCEL);
            holding=false;aborted=true;
        }
        advance(now);
        if(dragging) actions.add(Action.DRAG_END);
        else if(holding) actions.add(Action.HOLD_END);
        else if(!aborted && distance(x,y,downX,downY)<=slop) {
            if(second) actions.add(Action.TAP);
            else {pendingTap=true;pendingAt=now;tapX=x;tapY=y;}
        }
        pressed=false;second=false;holding=false;dragging=false;aborted=false;
    }
    void cancel() {
        if(pressed && dragging) actions.add(Action.DRAG_CANCEL);
        else if(pressed && holding) actions.add(Action.HOLD_CANCEL);
        pressed=false;second=false;holding=false;dragging=false;aborted=false;pendingTap=false;
    }
    private static float distance(float x,float y,float x2,float y2) {
        return (float)Math.hypot(x-x2,y-y2);
    }
}
