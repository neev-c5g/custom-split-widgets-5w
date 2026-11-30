package kr.blackr.split.addons;

import android.content.Context;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;

/** Intercepts only decisive vertical swipes; taps remain with the add-on's controls. */
public final class PageSwipeFrame extends FrameLayout {
    public interface OnPage { boolean onMove(int delta); }
    private final float slop; private OnPage listener;private float x,y;private int pointer=-1;private boolean intercept;
    public PageSwipeFrame(Context c){super(c);slop=Math.max(24f,ViewConfiguration.get(c).getScaledTouchSlop()*2f);}
    public void setOnPage(OnPage listener){this.listener=listener;}
    private void drag(float dy){if(getChildCount()>0){android.view.View child=getChildAt(0);child.animate().cancel();child.setTranslationY(Math.max(-getHeight(),Math.min(getHeight(),dy)));}}
    @Override public boolean onInterceptTouchEvent(MotionEvent e){
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN: pointer=e.getPointerId(0);x=e.getX();y=e.getY();intercept=false;return false;
            case MotionEvent.ACTION_POINTER_DOWN: case MotionEvent.ACTION_CANCEL: pointer=-1;intercept=false;return false;
            case MotionEvent.ACTION_MOVE:
                int i=e.findPointerIndex(pointer);if(i<0)return false;
                float dx=e.getX(i)-x,dy=e.getY(i)-y;
                if(Math.abs(dy)>=slop&&Math.abs(dy)>Math.abs(dx)*1.5f){intercept=true;drag(dy);return true;}return false;
            case MotionEvent.ACTION_UP: pointer=-1;return false;
            default:return false;
        }
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        if(e.getActionMasked()==MotionEvent.ACTION_DOWN){pointer=e.getPointerId(0);x=e.getX();y=e.getY();intercept=false;return true;}
        if(e.getActionMasked()==MotionEvent.ACTION_MOVE&&!intercept){int i=e.findPointerIndex(pointer);if(i>=0){float dx=e.getX(i)-x,dy=e.getY(i)-y;intercept=Math.abs(dy)>=slop&&Math.abs(dy)>Math.abs(dx)*1.5f;}return true;}
        if(!intercept){if(e.getActionMasked()==MotionEvent.ACTION_UP||e.getActionMasked()==MotionEvent.ACTION_CANCEL)pointer=-1;return true;}
        if(e.getActionMasked()==MotionEvent.ACTION_MOVE){int i=e.findPointerIndex(pointer);if(i>=0)drag(e.getY(i)-y);return true;}
        if(e.getActionMasked()==MotionEvent.ACTION_UP){int i=e.findPointerIndex(pointer);float dy=i>=0?e.getY(i)-y:0;boolean changed=listener!=null&&Math.abs(dy)>=slop&&listener.onMove(dy<0?1:-1);android.view.View child=getChildCount()>0?getChildAt(0):null;if(child!=null){child.animate().cancel();if(changed)child.setTranslationY(dy<0?Math.max(1,getHeight()) : -Math.max(1,getHeight()));child.animate().translationY(0).setDuration(220).start();}pointer=-1;intercept=false;return true;}
        if(e.getActionMasked()==MotionEvent.ACTION_CANCEL||e.getActionMasked()==MotionEvent.ACTION_POINTER_DOWN){if(getChildCount()>0)getChildAt(0).animate().translationY(0).setDuration(160).start();pointer=-1;intercept=false;return true;}
        return true;
    }
}
