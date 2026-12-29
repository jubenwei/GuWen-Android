// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0
// Copyright (c) 2026 jubenwei
package cn.guwen.study;
import android.content.*;
import android.graphics.*;
import android.view.*;
import java.util.*;

final class Ink extends View {
 final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
 final ArrayList<Path> strokes=new ArrayList<>();
 Ink(Context c){super(c);setBackgroundColor(Color.WHITE);pen.setColor(0xff162c2b);pen.setStrokeCap(Paint.Cap.ROUND);pen.setStrokeJoin(Paint.Join.ROUND);pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(getResources().getDisplayMetrics().density*2.6f);}
 @Override protected void onDraw(Canvas c){
  Paint guide=new Paint();guide.setColor(0x2a417766);guide.setStrokeWidth(2);
  for(int i=1;i<4;i++)c.drawLine(0,i*getHeight()/4f,getWidth(),i*getHeight()/4f,guide);
  for(Path p:strokes)c.drawPath(p,pen);
 }
 Bitmap snapshot(){Bitmap b=Bitmap.createBitmap(getWidth(),getHeight(),Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);c.drawColor(Color.WHITE);for(Path p:strokes)c.drawPath(p,pen);return b;}
 @Override public boolean onTouchEvent(MotionEvent e){
  float x=e.getX(),y=e.getY();
  if(e.getActionMasked()==MotionEvent.ACTION_DOWN){getParent().requestDisallowInterceptTouchEvent(true);Path p=new Path();p.moveTo(x,y);p.lineTo(x+.01f,y);strokes.add(p);}
  else if(!strokes.isEmpty()){Path p=strokes.get(strokes.size()-1);for(int j=0;j<e.getHistorySize();j++)p.lineTo(e.getHistoricalX(j),e.getHistoricalY(j));p.lineTo(x,y);}
  invalidate();return true;
 }
}

// Layered landscape scales to fit the available width and uses the selected theme.
class Lake extends View {
 final Page page;
 Lake(Page p){super(p);page=p;}
 @Override protected void onDraw(Canvas c){
  float w=getWidth(),h=getHeight();Paint p=new Paint(3);
  Path bounds=new Path();bounds.addRoundRect(0,0,w,h,page.dp(20),page.dp(20),Path.Direction.CW);c.clipPath(bounds);
  p.setShader(new LinearGradient(0,0,w,h,page.tint,page.dark?0xff243140:0xfff6eed8,Shader.TileMode.CLAMP));c.drawPaint(p);p.setShader(null);
  p.setColor(page.dark?0xffefcf92:0xffde7956);c.drawCircle(.81f*w,.29f*h,h*.118f,p);
  for(int i=0;i<4;i++){
   Path r=new Path();r.moveTo(0,h);float base=.85f+.047f*i;
   for(int j=0;j<=320;j++){
    float x=j/320f;double size=(.15+Math.pow(x,3)*1.15);
    double profile=.39+.19*Math.sin(x*13+i*3.7)+.14*Math.cos(x*23+i*5.2)+.052*Math.sin(x*54+i)+.012*Math.cos(x*182);
    double y=base-(1-i*.16)*size*profile;
    r.lineTo(x*w,(float)y*h);
   }
   r.lineTo(w,h);r.close();p.setColor(page.accent);p.setAlpha(37+42*i);c.drawPath(r,p);
  }
  p.setColor(page.ink);p.setAlpha(165);p.setStrokeWidth(h*.009f);p.setStyle(Paint.Style.STROKE);
  for(int i=0;i<3;i++){float x=w*(.61f+i*.052f),y=h*(i==1?.20f:.26f+i*.015f),d=h*(.035f-i*.005f);
   Path bird=new Path();bird.moveTo(x-d,y);bird.quadTo(x-d*.4f,y,x,y+d*.5f);bird.quadTo(x+d*.23f,y-d*.23f,x+d,y-d*.35f);c.drawPath(bird,p);}
 }
}
class Ruby extends View {
 final Study.Line line;final Paint body=new Paint(3),top=new Paint(3);final int unit,lineH;
 Ruby(Page p,Study.Line l){
  super(p);line=l;float scale=getResources().getDisplayMetrics().scaledDensity;
  body.setTextSize(p.size*scale);body.setColor(p.ink);top.setColor(p.accent);top.setTextSize(scale*p.size*.53f);
  body.setTextAlign(Paint.Align.CENTER);top.setTextAlign(Paint.Align.CENTER);unit=(int)(scale*p.size*1.43);lineH=(int)(scale*p.size*2.25);
  setContentDescription(l.raw);
 }

float[] xs;int[] rows;float step;
 @Override protected void onMeasure(int ws,int hs){
  int width=MeasureSpec.getSize(ws),n=line.raw.length(),row=0;
  xs=new float[n];rows=new int[n];step=Math.min(unit,width);
  float x=0;
  for(int i=0;i<n;i++){
   boolean han=Character.isLetter(line.raw.charAt(i));
   float cell=han?step:step*.57f;
   float need=cell;
   if(han)for(int k=i+1;k<n&&!Character.isLetter(line.raw.charAt(k))&&line.raw.charAt(k)!='“';k++)need+=step*.57f;
   if(line.raw.charAt(i)=='“')need+=step;
   if(x>0&&x+need>width){row++;x=0;}
   rows[i]=row;xs[i]=x+cell*.5f;x+=cell;
  }
  setMeasuredDimension(width,lineH*(row+1));
 }
 protected void onDraw(Canvas c){
  for(int i=0;i<line.raw.length();i++){
   float x=xs[i],y=rows[i]*lineH;String ch=line.raw.substring(i,i+1),a=line.py[i];
   if(!a.equals(ch)){top.setTextScaleX(1);top.setTextScaleX(Math.min(1,step*.96f/top.measureText(a)));c.drawText(a,x,y+.30f*lineH,top);}
   c.drawText(ch,x,y+.83f*lineH,body);
  }
 }
}
