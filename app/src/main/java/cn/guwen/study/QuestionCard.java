// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0
// Copyright (c) 2026 jubenwei
package cn.guwen.study;

import android.content.Context;
import android.view.*;
import android.widget.LinearLayout;
import java.util.function.IntConsumer;

/** Horizontal drags belong to the prompt, not the answer editor or a vertical scroll. */
final class QuestionCard extends LinearLayout {
 private final Page page;
 private final IntConsumer pageBy;
 private final boolean previous,next;
 private final int slop;
 private float startX,startY;
 private boolean dragging,declined,settling;
 QuestionCard(Page p,boolean before,boolean after,IntConsumer change){
  super(p);page=p;previous=before;next=after;pageBy=change;
  slop=ViewConfiguration.get(p).getScaledTouchSlop();
  setOrientation(VERTICAL);setBackground(p.shape(p.surf,19));p.padding(this,16,16);
 }
 @Override public boolean onInterceptTouchEvent(MotionEvent e){
  if(settling)return true;
  switch(e.getActionMasked()){
   case MotionEvent.ACTION_DOWN:
    startX=e.getX();startY=e.getY();declined=false;dragging=false;return false;
   case MotionEvent.ACTION_MOVE:
    if(e.getPointerCount()!=1||declined)return false;
    float x=Math.abs(e.getX()-startX),y=Math.abs(e.getY()-startY);
    if(y>slop&&y>=x){declined=true;return false;}
    if(x>slop*1.25f&&x>y*1.7f){
     getParent().requestDisallowInterceptTouchEvent(true);dragging=true;return true;
    }
  }
  return false;
 }
 @Override public boolean onTouchEvent(MotionEvent e){
  if(settling)return true;
  if(!dragging){
   if(e.getActionMasked()==MotionEvent.ACTION_DOWN)return true;
   if(!onInterceptTouchEvent(e))return true;
  }
  float dx=e.getX()-startX;
  boolean can=dx>0?previous:next;
  switch(e.getActionMasked()){
   case MotionEvent.ACTION_MOVE:
    if(page.motion()){
     float drag=Math.copySign((float)Math.sqrt(Math.abs(dx)/Math.max(1f,getWidth())),dx);
     for(int i=0;i<getChildCount();i++){
      View v=getChildAt(i);v.setTranslationX(page.dp(can?40:10)*drag);
      v.setAlpha(1f-Math.min(.4f,Math.abs(drag)*.4f));
     }
    }
    break;
   case MotionEvent.ACTION_UP:
   case MotionEvent.ACTION_CANCEL:
    dragging=false;
    boolean flip=can&&e.getActionMasked()==MotionEvent.ACTION_UP&&Math.abs(dx)>Math.min(getWidth()*.24f,page.dp(90));
    int direction=dx>0?-1:1;
    if(!page.motion()){if(flip)pageBy.accept(direction);return true;}
    if(flip){
     settling=true;
     int turn=page.epoch;
     performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
     animate().translationX(-direction*page.dp(65)).alpha(0).setDuration(105).setInterpolator(Motion.EASE).withEndAction(()->{
      if(page.epoch==turn&&isAttachedToWindow())pageBy.accept(direction);
     }).start();
    }else for(int i=0;i<getChildCount();i++)
     getChildAt(i).animate().alpha(1).translationX(0).setDuration(285).setInterpolator(Motion.SPRING).start();
    break;
  }
  return true;
 }
}
