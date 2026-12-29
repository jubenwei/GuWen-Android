// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0
// Copyright (c) 2026 jubenwei
package cn.guwen.study;

import android.animation.*;
import android.graphics.Color;
import android.view.*;
import android.view.animation.*;
import android.widget.*;
import java.util.function.IntConsumer;
import java.util.WeakHashMap;

/** Native view transitions. A new navigation request always settles the previous scene first. */
final class Motion {
 static final Interpolator EASE=new PathInterpolator(.18f,.84f,.29f,1f);
 static final Interpolator GLIDE=new PathInterpolator(.26f,.78f,.17f,1f);
 static final Interpolator SPRING=new PathInterpolator(.18f,1.38f,.3f,1f);
 final Page p;
 final WeakHashMap<View,ValueAnimator> folds=new WeakHashMap<>();
 ValueAnimator scene;
 String fromLabels;
 int fromIndex;
 Motion(Page owner){p=owner;}
 void press(View v){
  if(!p.motion())return;
  StateListAnimator list=new StateListAnimator();
  list.addState(new int[]{android.R.attr.state_pressed},scale(v,.967f,90,EASE));
  list.addState(new int[0],scale(v,1,245,SPRING));v.setStateListAnimator(list);
 }
 private ObjectAnimator scale(View v,float scale,int ms,Interpolator curve){
  ObjectAnimator a=ObjectAnimator.ofPropertyValuesHolder(v,PropertyValuesHolder.ofFloat(View.SCALE_X,scale),PropertyValuesHolder.ofFloat(View.SCALE_Y,scale));
  a.setDuration(ms);a.setInterpolator(curve);return a;
 }
 void transition(LinearLayout old,LinearLayout next,int direction){
  FrameLayout stage=p.stage;
  if(scene!=null)scene.end();
  stage.removeAllViews();
  boolean slide=old!=null&&old.getWidth()>0&&direction!=0&&p.motion();
  if(!slide){stage.addView(next,Page.F,Page.F);return;}
  // Never leave the outgoing controls as touch or accessibility targets.
  old.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
  if(direction>0){stage.addView(old,Page.F,Page.F);stage.addView(next,Page.F,Page.F);}
  else{stage.addView(next,Page.F,Page.F);stage.addView(old,Page.F,Page.F);}
  final float w=stage.getWidth()-stage.getPaddingLeft()-stage.getPaddingRight();
  View top=direction>0?next:old,under=direction>0?old:next;
  top.setElevation(p.dp(9));
  ValueAnimator a=ValueAnimator.ofFloat(direction>0?0:1,direction>0?1:0);
  scene=a;a.setDuration(direction>0?335:295);a.setInterpolator(GLIDE);
  a.addUpdateListener(z->{
   float t=(float)z.getAnimatedValue();
   top.setTranslationX((1f-t)*w);under.setTranslationX(-.235f*t*w);under.setAlpha(1f-t*.21f);
  });
  a.addListener(new AnimatorListenerAdapter(){
   public void onAnimationEnd(Animator z){
    stage.removeView(old);next.setTranslationX(0);next.setAlpha(1);next.setElevation(0);scene=null;
   }
  });a.start();
 }
 void fold(View v,boolean open){
  ViewGroup.LayoutParams params=v.getLayoutParams();
  ValueAnimator previous=folds.remove(v);
  if(previous!=null)previous.cancel();
  ViewGroup parent=(ViewGroup)v.getParent();
  int width=parent==null?0:parent.getWidth()-parent.getPaddingLeft()-parent.getPaddingRight();
  if(params instanceof ViewGroup.MarginLayoutParams m)width-=m.leftMargin+m.rightMargin;
  if(!p.motion()||width<=0||!v.isLaidOut()&&parent.getWidth()==0){
   params.height=Page.W;v.setLayoutParams(params);v.setVisibility(open?View.VISIBLE:View.GONE);v.setAlpha(1);v.setTranslationY(0);return;
  }
  int start=v.getVisibility()==View.GONE?0:v.getHeight();
  v.setVisibility(View.VISIBLE);
  v.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
  int full=Math.max(1,v.getMeasuredHeight());
  ValueAnimator a=ValueAnimator.ofInt(start,open?full:0);folds.put(v,a);
  a.setDuration(open?305:215);a.setInterpolator(EASE);
  a.addUpdateListener(z->{
   params.height=(int)z.getAnimatedValue();float f=Math.min(1,params.height/(float)full);
   v.setAlpha(f);v.setTranslationY(-p.dp(7)*(1-f));v.requestLayout();
  });
  a.addListener(new AnimatorListenerAdapter(){
   public void onAnimationEnd(Animator z){
    if(folds.get(v)!=z)return;folds.remove(v);
    params.height=Page.W;v.setLayoutParams(params);v.setAlpha(1);v.setTranslationY(0);v.setVisibility(open?View.VISIBLE:View.GONE);
   }
  });a.start();
 }
 /** Sliding selection shared by navigation, book filters and input choices. */
 final class Strip extends FrameLayout {
  final int count;final View thumb;
  final LinearLayout bar;
  final TextView[] labels;
  final int[] icons;
  int displayed,previous;
  final String key;
  Strip(String[] text,int[] drawables,int current,IntConsumer onPick){
   super(p);count=text.length;icons=drawables;
   boolean dock=icons!=null;
   key=String.join("/",text);
   previous=key.equals(fromLabels)?fromIndex:current;displayed=current;
   if(key.equals(fromLabels))fromLabels=null;
   labels=new TextView[count];
   setBackground(p.shape(dock?p.surf:blend(p.bg,p.ink,p.dark?.13f:.065f),dock?26:16));
   setClipChildren(false);setClipToPadding(false);
   int pad=p.dp(dock?5:4);
   setPadding(pad,pad,pad,pad);
   thumb=new View(p);thumb.setBackground(p.shape(dock?p.tint:p.surf,dock?22:12));
   thumb.setElevation(p.dp(dock?0:1.7f));thumb.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
   addView(thumb,new FrameLayout.LayoutParams(1,1));
   bar=p.box(true);bar.setTranslationZ(p.dp(2));addView(bar,Page.F,Page.W);
   for(int i=0;i<count;i++){
    int idx=i;TextView label=p.text(text[i],dock?12:14,p.ink,true);labels[i]=label;
    label.setGravity(Gravity.CENTER);p.padding(label,1,dock?6:7);
    label.setMinHeight(p.dp(dock?50:38));
    if(!dock){label.setMaxLines(1);label.setAutoSizeTextTypeUniformWithConfiguration(10,14,1,android.util.TypedValue.COMPLEX_UNIT_SP);}
    p.flex(bar,label,0);
    p.click(label,()->{
     int from=displayed;
     if(idx!=from){
      fromLabels=key;fromIndex=from;displayed=idx;paintLabels();slide(from,idx);
      if(p.motion())performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
     }
     onPick.accept(idx);
     if(key.equals(fromLabels))fromLabels=null;
    });
   }
   paintLabels();
  }
  void paintLabels(){
   for(int i=0;i<count;i++){
    TextView label=labels[i];int color=displayed==i?p.accent:p.soft;
    label.setTextColor(color);label.setSelected(i==displayed);
    if(icons!=null)p.withIcon(label,icons[i],color,20,true);
   }
  }
  void slide(int from,int to){
   if(bar.getWidth()==0)return;
   thumb.animate().cancel();float target=labels[to].getLeft();
   if(!p.motion()||from==to){thumb.setTranslationX(target);return;}
   thumb.setTranslationX(labels[from].getLeft());thumb.setScaleX(1.05f);thumb.setScaleY(.94f);
   thumb.animate().translationX(target).scaleX(1).scaleY(1).setDuration(325).setInterpolator(GLIDE).start();
  }
  int measured;
  @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
   super.onLayout(changed,l,t,r,b);
   int w=labels[displayed].getWidth(),x=getPaddingLeft(),y=getPaddingTop();
   thumb.layout(x,y,x+w,y+bar.getHeight());
   if(measured!=w){
    measured=w;slide(previous,displayed);previous=displayed;
   }
  }
 }
 static int blend(int base,int tint,float amount){
  return Color.rgb((int)(Color.red(base)*(1-amount)+Color.red(tint)*amount),
   (int)(Color.green(base)*(1-amount)+Color.green(tint)*amount),
   (int)(Color.blue(base)*(1-amount)+Color.blue(tint)*amount));
 }
}
