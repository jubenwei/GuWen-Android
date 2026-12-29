// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0
// Copyright (c) 2026 jubenwei
package cn.guwen.study;

import android.app.*;
import android.os.*;
import android.content.*;
import android.content.res.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.view.inputmethod.*;
import android.text.*;
import android.widget.*;
import java.util.*;
import static android.view.ViewGroup.LayoutParams.*;

abstract class Page extends Activity {
 static final int F=MATCH_PARENT,W=WRAP_CONTENT;
 final String[] themes={"水墨青山","简约云蓝","护眼松绿","古典书卷","杏橙晴空","深色夜读"};
 // page, surface, text, secondary, primary, wash, cinnabar
 final String[] colors={"F6F6F0 FFFFFD 163933 60736A 176555 E2EEE6 B94332","F2F6FC FFFFFF 152946 516887 215BAC E1EDFF 9B492B","E8F1DC F5FAEB 233A21 536746 3C6334 DBE9C8 904126","F1E6CD FFF6DE 483120 745A3E 805233 ECDAB5 9D3521","FFF5ED FFFFFF 432A27 805B51 B44025 FFE5D3 9F3924","101D20 1A2A2E E8EFEB ACC3BA 8DDFCF 23433F FF9B81"};
 int bg,surf,ink,soft,accent,tint,rust,onAccent;
 Study s;SharedPreferences db;LinearLayout root,col,nav;ScrollView scroll;boolean dark;float size;
 FrameLayout stage;
 final Motion fx=new Motion(this);
 int travel,currentTab=-1;
 boolean motion(){return !db.getBoolean("reduceMotion",false)&&android.animation.ValueAnimator.areAnimatorsEnabled();}
 void unfold(View v,boolean show){fx.fold(v,show);}
 void arrive(View v,int dir){
  if(!motion())return;
  v.animate().cancel();v.setAlpha(.12f);v.setTranslationX(dp(24)*dir);v.setTranslationY(dir==0?dp(10):0);
  v.animate().alpha(1).translationX(0).translationY(0).setDuration(285).setInterpolator(Motion.EASE).start();
 }
 void pulse(View v){
  if(!motion())return;v.animate().cancel();v.setScaleX(.91f);v.setScaleY(.91f);
  v.animate().scaleX(1).scaleY(1).setDuration(340).setInterpolator(Motion.SPRING).start();
 }
 void segments(LinearLayout parent,String[] labels,int selected,java.util.function.IntConsumer action){
  add(parent,fx.new Strip(labels,null,selected,action),12);
 }
 final ArrayDeque<Runnable> back=new ArrayDeque<>();Runnable now;int epoch;int initialY;
 int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
 LinearLayout.LayoutParams lp(int w,int h){return new LinearLayout.LayoutParams(w,h);}
 void init(){
  s=new Study(this);db=s.db;palette();
  getWindow().setDecorFitsSystemWindows(false);
  getWindow().setNavigationBarContrastEnforced(false);
  stage=new FrameLayout(this);
  stage.setOnApplyWindowInsetsListener((v,in)->{
   Insets x=in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
   int margin=Math.max(0,(v.getWidth()-dp(730))/2);
   v.setPadding(x.left+margin,x.top,x.right+margin,x.bottom);return WindowInsets.CONSUMED;
  });setContentView(stage);
  if(Build.VERSION.SDK_INT>=33)getOnBackInvokedDispatcher().registerOnBackInvokedCallback(0,this::pop);
 }
 @Override public void onConfigurationChanged(Configuration c){super.onConfigurationChanged(c);stage.post(()->stage.requestApplyInsets());}
 void palette(){
  int idx=db.getInt("theme",0);String[] a=colors[idx].split(" ");dark=idx==5;
  bg=hex(a[0]);surf=hex(a[1]);ink=hex(a[2]);soft=hex(a[3]);accent=hex(a[4]);tint=hex(a[5]);rust=hex(a[6]);onAccent=dark?bg:Color.WHITE;
  size=db.getInt("size",19);
 }
 int hex(String a){return Color.parseColor("#"+a);}
 GradientDrawable shape(int fill,int r){GradientDrawable d=new GradientDrawable();d.setColor(fill);d.setCornerRadius(dp(r));return d;}
 void click(View v,Runnable r){
  v.setClickable(true);v.setFocusable(true);v.setForeground(new RippleDrawable(ColorStateList.valueOf((accent&0xffffff)|0x20000000),null,shape(Color.WHITE,15)));v.setOnClickListener(x->r.run());
  fx.press(v);
 }
 void add(LinearLayout par,View v,int top){
  LinearLayout.LayoutParams l=lp(par.getOrientation()==LinearLayout.HORIZONTAL?W:F,W);l.topMargin=dp(top);par.addView(v,l);
 }
 void flex(LinearLayout par,View v,int left){
  LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(0,W,1);l.leftMargin=dp(left);par.addView(v,l);
 }
 LinearLayout box(boolean row){LinearLayout l=new LinearLayout(this);l.setOrientation(row?0:1);if(row)l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 LinearLayout row(LinearLayout p,int top){LinearLayout r=box(true);add(p,r,top);return r;}
 LinearLayout tile(int color,int pad){LinearLayout l=box(false);l.setBackground(shape(color,17));padding(l,pad,pad);return l;}
 void padding(View v,int x,int y){v.setPadding(dp(x),dp(y),dp(x),dp(y));}
 LinearLayout card(LinearLayout p,int top){LinearLayout l=tile(surf,16);add(p,l,top);return l;}
 TextView text(CharSequence a,float n,int c,boolean bold){
  TextView t=new TextView(this);t.setText(a);t.setTextColor(c);t.setTextSize(n);t.setIncludeFontPadding(false);
  t.setLineSpacing(dp(2),1.07f);t.setGravity(Gravity.CENTER_VERTICAL);
  if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);return t;
 }
 TextView txt(LinearLayout p,CharSequence v,float n,int c,boolean b,int top){TextView t=text(v,n,c,b);add(p,t,top);return t;}
 TextView para(LinearLayout p,CharSequence v,float n,int c,int top){TextView t=txt(p,v,n,c,false,top);t.setLineSpacing(dp(5),1.18f);t.setTextIsSelectable(true);return t;}
 void heading(String v){txt(col,v,18,ink,true,22);}
 Drawable icon(int id,int c,int d){Drawable i=getDrawable(id).mutate();i.setTint(c);i.setBounds(0,0,dp(d),dp(d));return i;}
 TextView withIcon(TextView t,int id,int c,int d,boolean above){
  Drawable i=icon(id,c,d);t.setCompoundDrawables(above?null:i,above?i:null,null,null);t.setCompoundDrawablePadding(dp(above?5:7));return t;
 }
 TextView btn(String title,boolean primary,Runnable f){
  TextView t=text(title,15,primary?onAccent:accent,true);t.setGravity(Gravity.CENTER);
  t.setBackground(shape(primary?accent:tint,12));t.setMinHeight(dp(46));padding(t,11,9);click(t,f);return t;
 }
 TextView button(LinearLayout p,String a,boolean primary,Runnable f){TextView t=btn(a,primary,f);add(p,t,10);return t;}
 TextView link(String a,Runnable f){TextView t=text(a,14,accent,true);padding(t,6,6);t.setMinHeight(dp(40));t.setGravity(Gravity.CENTER);click(t,f);return t;}
 void pair(LinearLayout p,String a,Runnable x,String b,Runnable y){
  LinearLayout h=row(p,10);flex(h,btn(a,false,x),0);flex(h,btn(b,true,y),9);
 }
 EditText edit(LinearLayout par,String hint,String cur,int lines){
  EditText t=new EditText(this);t.setBackground(shape(tint,12));t.setTextColor(ink);t.setHintTextColor(soft);t.setTextSize(lines>1?18:15);t.setText(cur);t.setHint(hint);
  t.setSingleLine(lines==1);t.setMinLines(lines);t.setMaxLines(Math.max(1,lines*3));t.setGravity(Gravity.START|Gravity.TOP);padding(t,13,12);t.setLineSpacing(dp(4),1.12f);
  t.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);add(par,t,10);return t;
 }
 void item(LinearLayout par,int glyph,String title,String note,Runnable f){
  LinearLayout h=row(par,9);h.setBackground(shape(surf,15));padding(h,14,13);
  TextView icon=withIcon(text("",1,accent,false),glyph,accent,21,false);
  icon.setCompoundDrawablePadding(0);icon.setBackground(shape(tint,12));padding(icon,10,10);h.addView(icon);
  LinearLayout words=box(false);flex(h,words,12);txt(words,title,16,ink,true,0);
  if(!note.isEmpty())txt(words,note,13,soft,false,4);
  h.addView(withIcon(text("",1,soft,false),R.drawable.ic_chevronright,soft,17,false));click(h,f);
 }
 void begin(String title,int tab){
  epoch++;dismissKeyboard();LinearLayout before=root;int was=currentTab;currentTab=tab;
  root=box(false);root.setBackgroundColor(bg);stage.setBackgroundColor(bg);
  root.setClickable(true);root.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  fx.transition(before,root,travel);travel=0;
  int mask=WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
  getWindow().getInsetsController().setSystemBarsAppearance(dark?0:mask,mask);
  LinearLayout h=row(root,0);padding(h,15,7);h.setMinimumHeight(dp(58));
  if(tab<0){
   TextView b=withIcon(link("",this::pop),R.drawable.ic_chevronleft,ink,23,false);b.setContentDescription("返回");h.addView(b);
  }else if(tab==0){
   ImageView pic=new ImageView(this);pic.setImageResource(R.drawable.seal);h.addView(pic,lp(dp(37),dp(37)));
  }
  flex(h,text(title,tab<0?18:22,ink,true),tab==0?9:3);
  if(tab!=3&&!title.equals("设置")){TextView t=withIcon(link("",()->push(this::settings)),R.drawable.ic_settings,ink,21,false);t.setCompoundDrawablePadding(0);t.setContentDescription("设置");h.addView(t);}
  scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);col=box(false);
  col.setPadding(dp(17),dp(3),dp(17),dp(30));scroll.addView(col,new ScrollView.LayoutParams(F,W));root.addView(scroll,new LinearLayout.LayoutParams(F,0,1));
  if(tab>=0){
   nav=box(false);padding(nav,13,6);add(root,nav,0);
   int[] ids={R.drawable.ic_house,R.drawable.ic_library,R.drawable.ic_bookmarked,R.drawable.ic_chartcolumn};
   String[] names={"首页","书架","复习","我的"};
   Motion.Strip tabs=fx.new Strip(names,ids,tab,j->{if(j==tab){if(motion())scroll.smoothScrollTo(0,0);else scroll.scrollTo(0,0);}else tab(j);});
   tabs.setElevation(dp(3));add(nav,tabs,0);
   if(was>=0&&was!=tab)arrive(col,0);
  }
  if(initialY>0){int y=initialY;initialY=0;ScrollView sc=scroll;sc.post(()->sc.scrollTo(0,y));}
 }
 abstract void tab(int i);abstract void settings();
 void dismissKeyboard(){if(root!=null)getSystemService(InputMethodManager.class).hideSoftInputFromWindow(root.getWindowToken(),0);}
 void change(Runnable page){now=page;page.run();}
 void push(Runnable page){Runnable old=now;int y=scroll.getScrollY();back.push(()->{initialY=y;change(old);});travel=1;change(page);}
 void refresh(){initialY=scroll.getScrollY();now.run();}
 void pop(){if(back.isEmpty())moveTaskToBack(true);else {travel=-1;back.pop().run();}}
 @Override public void onBackPressed(){pop();}
 AlertDialog.Builder dialog(){return new AlertDialog.Builder(this,dark?AlertDialog.THEME_DEVICE_DEFAULT_DARK:AlertDialog.THEME_DEVICE_DEFAULT_LIGHT);}
 void notifyUser(String t){Toast.makeText(this,t,Toast.LENGTH_SHORT).show();}
 void choose(String title,String[] options,java.util.function.IntConsumer pick){
  dialog().setTitle(title).setItems(options,(d,i)->pick.accept(i)).setNegativeButton("取消",null).show();
 }
 void ask(String title,String message,String yes,Runnable run){dialog().setTitle(title).setMessage(message).setNegativeButton("取消",null).setPositiveButton(yes,(d,i)->run.run()).show();}
}
