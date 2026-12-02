package com.gt30pro.launcher;

/** Geometry for a voice control snapped to any screen edge. Coordinates are in the
 * containing viewport; this class does not add windows or request permissions. */
final class VoiceEdgePosition {
    enum Edge { LEFT, RIGHT, TOP, BOTTOM }
    final Edge edge;
    final float fraction;
    VoiceEdgePosition(Edge edge,float fraction) {
        this.edge=edge==null?Edge.RIGHT:edge;
        this.fraction=clamp(Float.isFinite(fraction)?fraction:1f,0f,1f);
    }
    static final class Point {
        final float x,y;
        Point(float x,float y) { this.x=x; this.y=y; }
    }
    private static float clamp(float value,float min,float max) {
        return Math.max(min,Math.min(max,value));
    }
    private static float safe(float n) { return Float.isFinite(n) ? Math.max(0,n) : 0; }
    private static float low(float length,float diameter,float margin) {
        length=safe(length); diameter=safe(diameter); margin=safe(margin);
        return Math.min(length/2f,margin+diameter/2f);
    }
    Point center(float width,float height,float diameter,float horizontalMargin,float verticalMargin) {
        width=safe(width);height=safe(height);
        float x1=low(width,diameter,horizontalMargin), x2=width-x1;
        float y1=low(height,diameter,verticalMargin), y2=height-y1;
        switch(edge) {
            case LEFT: return new Point(x1,y1+(y2-y1)*fraction);
            case RIGHT: return new Point(x2,y1+(y2-y1)*fraction);
            case TOP: return new Point(x1+(x2-x1)*fraction,y1);
            default: return new Point(x1+(x2-x1)*fraction,y2);
        }
    }
    static VoiceEdgePosition nearest(float x,float y,float width,float height,float diameter,float horizontalMargin,float verticalMargin) {
        width=safe(width);height=safe(height);
        float x1=low(width,diameter,horizontalMargin),x2=width-x1;
        float y1=low(height,diameter,verticalMargin),y2=height-y1;
        x=clamp(Float.isFinite(x)?x:x2,x1,x2); y=clamp(Float.isFinite(y)?y:y2,y1,y2);
        float[] distances={x-x1,x2-x,y-y1,y2-y};
        int best=0;for(int i=1;i<distances.length;i++)if(distances[i]<distances[best])best=i;
        Edge edge=Edge.values()[best];
        float span=(best<2 ? y2-y1 : x2-x1);
        float along=(best<2 ? y-y1 : x-x1);
        return new VoiceEdgePosition(edge,span>0 ? along/span : .5f);
    }
}
