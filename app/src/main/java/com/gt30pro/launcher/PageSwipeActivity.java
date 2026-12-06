package com.gt30pro.launcher;
import android.view.MotionEvent;
import android.view.View;
/** Horizontal swipes within the page body switch the Super App / drawer pair. */
abstract class PageSwipeActivity extends SwipeBackActivity {
    private float x,y; private long downTime; private int pointer=-1; private boolean candidate,intercepting,switchCandidate;
    /** Drop any pending page-swipe gesture, e.g. when a module grid starts a drag. */
    protected final void cancelPendingSwipe() { candidate=false; intercepting=false; pointer=-1; }
    protected abstract void switchPageBySwipe();
    protected abstract boolean isDrawerPage();
    protected void onPageBodySwipe(boolean left){if(left!=isDrawerPage())switchPageBySwipe();}
    private boolean hitsVoiceOverlay(View root,MotionEvent e) {
        for(String tag:new String[]{"voice_fab","voice_review_panel","voice_floating_transcript"}) {
            View overlay=root.findViewWithTag(tag);
            if(overlay!=null && overlay.isShown()) {
                int[] pos=new int[2];overlay.getLocationOnScreen(pos);
                if(e.getRawX()>=pos[0] && e.getRawX()<pos[0]+overlay.getWidth() && e.getRawY()>=pos[1] && e.getRawY()<pos[1]+overlay.getHeight()) return true;
            }
        }
        return false;
    }
    private boolean inSwitch(MotionEvent e) {
        View root=findViewById(android.R.id.content); if(root==null || hitsVoiceOverlay(root,e)) return false;
        View shared=root.findViewWithTag("shared_page_surface"); if(shared==null || !shared.isShown()) return false;
        int[] pos=new int[2]; shared.getLocationOnScreen(pos);
        return PageSwitchGeometry.contains(e.getRawX()-pos[0],e.getRawY()-pos[1],shared.getWidth(),shared.getHeight(),getResources().getDisplayMetrics().density,SharedAppearance.iconScale(this));
    }
    private boolean inPageBody(MotionEvent e) {
        View root=findViewById(android.R.id.content); if(root==null || hitsVoiceOverlay(root,e)) return false;
        View shared=root.findViewWithTag("shared_page_surface");
        if(shared!=null && shared.isShown()) {
            int[] pos=new int[2]; shared.getLocationOnScreen(pos);
            float density=getResources().getDisplayMetrics().density;
            float px=e.getRawX()-pos[0], py=e.getRawY()-pos[1];
            // Header, dock and right-edge back gesture remain independently interactive.
            return px>=0 && px<shared.getWidth()-32*density && py>=88*density && py<shared.getHeight()-68*density;
        }
        View header=root.findViewWithTag("page_switch_header");
        View dock=root.findViewWithTag(this instanceof SuperAppActivity?"super_voice_dock":"drawer_voice_dock");
        if(header==null || dock==null || dock.getHeight()<=0) return false;
        int[] hp=new int[2],dp=new int[2]; header.getLocationOnScreen(hp); dock.getLocationOnScreen(dp);
        return e.getRawY()>=hp[1]+header.getHeight() && e.getRawY()<dp[1];
    }
    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        int action=event.getActionMasked(); float threshold=64f*getResources().getDisplayMetrics().density;
        if(action==MotionEvent.ACTION_DOWN) {
            x=event.getX();y=event.getY();downTime=event.getEventTime();pointer=event.getPointerId(0);intercepting=false;switchCandidate=inSwitch(event);candidate=switchCandidate || inPageBody(event);
        } else if(action==MotionEvent.ACTION_POINTER_DOWN) {candidate=false;}
        else if(action==MotionEvent.ACTION_MOVE && candidate && !intercepting) {
            int i=event.findPointerIndex(pointer); if(i<0 || event.getEventTime()-downTime>android.view.ViewConfiguration.getLongPressTimeout())candidate=false;
            else {
                float dx=(switchCandidate?event.getX(i)-x:x-event.getX(i))*(isDrawerPage()?-1:1),dy=Math.abs(y-event.getY(i));
                float required=switchCandidate?18f*getResources().getDisplayMetrics().density:threshold;
                if(dy>threshold && dy>Math.abs(dx)) candidate=false;
                else if((switchCandidate?Math.abs(dx):(isDrawerPage()?Math.abs(dx):dx))>=required && Math.abs(dx)>dy*1.5f) {
                    MotionEvent cancel=MotionEvent.obtain(event);cancel.setAction(MotionEvent.ACTION_CANCEL);super.dispatchTouchEvent(cancel);cancel.recycle();intercepting=true;
                }
            }
        }
        if(intercepting) {
            if(action==MotionEvent.ACTION_UP) {
                float dx=(switchCandidate?event.getX()-x:x-event.getX())*(isDrawerPage()?-1:1),dy=Math.abs(y-event.getY()); float required=switchCandidate?18f*getResources().getDisplayMetrics().density:threshold; boolean ok=candidate && event.getPointerId(0)==pointer && (switchCandidate ? PageSwitchGeometry.completes(event.getX()-x,event.getY()-y,isDrawerPage(),getResources().getDisplayMetrics().density) : (isDrawerPage()?Math.abs(dx):dx)>=required && Math.abs(dx)>dy*1.5f);
                candidate=false;intercepting=false;pointer=-1;if(ok){if(switchCandidate)switchPageBySwipe();else onPageBodySwipe(event.getX()<x);}
            } else if(action==MotionEvent.ACTION_CANCEL) { candidate=false;intercepting=false;pointer=-1; }
            return true;
        }
        boolean handled=super.dispatchTouchEvent(event);
        if(action==MotionEvent.ACTION_UP || action==MotionEvent.ACTION_CANCEL) {candidate=false;pointer=-1;}
        return handled || candidate;
    }
}
