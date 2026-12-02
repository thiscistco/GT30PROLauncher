package com.gt30pro.launcher;
public final class VoiceMoveLogicTest {
    static void expect(VoiceMoveGesture g,VoiceMoveGesture.Action... values) {
        for(VoiceMoveGesture.Action a:values) { VoiceMoveGesture.Action actual=g.poll(); if(actual!=a)throw new AssertionError("expected "+a+" got "+actual); }
        if(g.poll()!=null)throw new AssertionError("unexpected action");
    }
    public static void main(String[] args) {
        VoiceMoveGesture g=new VoiceMoveGesture(300,500,8);
        g.down(0,10,10);g.up(50,10,10);g.advance(350);expect(g);g.advance(351);expect(g,VoiceMoveGesture.Action.TAP);
        g.down(1000,10,10);g.up(1050,10,10);g.down(1150,11,10);g.advance(1649);expect(g);g.advance(1650);g.move(1660,70,40);g.up(1700,70,40);expect(g,VoiceMoveGesture.Action.DRAG_START,VoiceMoveGesture.Action.DRAG_MOVE,VoiceMoveGesture.Action.DRAG_END);g.advance(3000);expect(g);
        g.down(4000,10,10);g.advance(4500);g.up(4600,10,10);expect(g,VoiceMoveGesture.Action.HOLD_START,VoiceMoveGesture.Action.HOLD_END);
        g.down(5000,10,10);g.up(5050,10,10);g.down(5100,10,10);g.move(5200,30,10);g.advance(6000);g.up(6010,30,10);expect(g);
        g.down(7000,10,10);g.up(7050,10,10);g.down(7100,10,10);g.advance(7600);g.cancel();expect(g,VoiceMoveGesture.Action.DRAG_START,VoiceMoveGesture.Action.DRAG_CANCEL);
        g.down(8000,10,10);g.move(8501,100,10);g.up(8510,100,10);expect(g);
        g.down(9000,10,10);g.advance(9500);g.up(9510,100,10);expect(g,VoiceMoveGesture.Action.HOLD_START,VoiceMoveGesture.Action.HOLD_CANCEL);
        for(VoiceEdgePosition.Edge edge:VoiceEdgePosition.Edge.values())for(float f:new float[]{0f,.2f,.5f,.9f,1f}) {
            VoiceEdgePosition p=new VoiceEdgePosition(edge,f);VoiceEdgePosition.Point q=p.center(400,800,76,20,11);
            if(q.x<58 || q.x>342 || q.y<49 || q.y>751)throw new AssertionError("bounds");
            VoiceEdgePosition out=VoiceEdgePosition.nearest(q.x,q.y,400,800,76,20,11);
            VoiceEdgePosition.Point restored=out.center(400,800,76,20,11);
            if(Math.abs(restored.x-q.x)>.01 || Math.abs(restored.y-q.y)>.01)throw new AssertionError("edge snap");
        }
        VoiceEdgePosition.Point narrow=new VoiceEdgePosition(VoiceEdgePosition.Edge.RIGHT,.5f).center(30,50,76,20,11);
        if(narrow.x!=15 || narrow.y!=25)throw new AssertionError("small viewport");
        System.out.println("Voice gesture timing, no premature tap, cancellation and edge geometry OK");
    }
}
