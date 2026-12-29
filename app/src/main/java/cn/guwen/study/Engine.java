// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0
// Copyright (c) 2026 jubenwei
package cn.guwen.study;
import android.graphics.*;
import java.util.*;
import java.nio.*;
import org.json.*;
import java.io.*;
import ai.onnxruntime.*;
final class Engine {
 static OrtEnvironment env(){return OrtEnvironment.getEnvironment();}
 static OrtSession session(Packs packs,int i)throws Exception{
  try(OrtSession.SessionOptions options=new OrtSession.SessionOptions()){
   options.setIntraOpNumThreads(2);options.setInterOpNumThreads(1);
   return env().createSession(packs.file(i).getPath(),options);
  }
 }
 static OnnxTensor input(Bitmap b,int w,int h,int content,boolean detection)throws Exception{
  Bitmap scaled=Bitmap.createScaledBitmap(b,content,h,true);
  int[] pixels=new int[content*h];scaled.getPixels(pixels,0,content,0,0,content,h);
  float[] x=new float[3*w*h],mean={.485f,.456f,.406f},sd={.229f,.224f,.225f};
  for(int ch=0;ch<3;ch++)for(int y=0;y<h;y++)for(int i=0;i<content;i++){
   float v=((pixels[y*content+i]>>(ch*8))&255)/255f;
   x[ch*h*w+y*w+i]=detection?(v-mean[ch])/sd[ch]:v*2-1;
  }
  return OnnxTensor.createTensor(env(),FloatBuffer.wrap(x),new long[]{1,3,h,w});
 }
 // Horizontal Chinese text. Project detection regions onto the vertical axis and read lines in order.
 static List<Bitmap> lines(Packs packs,Bitmap src)throws Exception{
  int sw=src.getWidth(),sh=src.getHeight();float ratio=960f/Math.max(sw,sh);
  int w=Math.max(32,Math.round(sw*ratio/32)*32),h=Math.max(32,Math.round(sh*ratio/32)*32);
  List<Bitmap> crops=new ArrayList<>();
  try(OrtSession ort=session(packs,1);OnnxTensor t=input(src,w,h,w,true);OrtSession.Result r=ort.run(Collections.singletonMap("x",t))){
   float[][] a=((float[][][][])r.get(0).getValue())[0][0];
   int first=-1,last=-1,lo=w,hi=0;
   for(int y=0;y<h+5;y++){
    int left=w,right=-1;
    if(y<h)for(int x=0;x<w;x++)if(a[y][x]>.28f){left=Math.min(left,x);right=x;}
    if(right-left>=3){
     if(first<0)first=y;last=y;lo=Math.min(lo,left);hi=Math.max(hi,right);
    }else if(first>=0&&y-last>4){
     if(last-first>=3){
      int pad=(int)((last-first+1)*.70f);
      int x0=Math.max(0,(lo-pad)*sw/w),x1=Math.min(sw,(hi+pad+1)*sw/w);
      int y0=Math.max(0,(first-pad)*sh/h),y1=Math.min(sh,(last+pad+1)*sh/h);
      if(x1>x0&&y1>y0)crops.add(Bitmap.createBitmap(src,x0,y0,x1-x0,y1-y0));
     }
     first=-1;lo=w;hi=0;
    }
    if(crops.size()>36)throw new IOException();
   }
  }
  if(crops.isEmpty())crops.add(src);return crops;
 }
 static List<Bitmap> inkLines(Bitmap pic){
  List<Bitmap> result=new ArrayList<>();int w=pic.getWidth(),h=pic.getHeight();
  int[] row=new int[w];
  for(int i=0;i<4;i++){
   int left=w,right=-1,top=h,bottom=-1;
   for(int y=i*h/4;y<(i+1)*h/4;y++){
    pic.getPixels(row,0,w,0,y,w,1);
    for(int x=0;x<w;x++)if(Color.red(row[x])<160){
     left=Math.min(x,left);right=Math.max(x,right);top=Math.min(y,top);bottom=Math.max(y,bottom);
    }
   }
   if(right<0||bottom<i*h/4+h/20||top>(i+1)*h/4-h/20)continue;
   int pad=Math.max(4,h/40);
   int height=Math.max(bottom-top+2*pad,h/5),width=right-left+2*pad;
   Bitmap line=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
   Canvas canvas=new Canvas(line);canvas.drawColor(Color.WHITE);
   int delta=(height-bottom+top)/2;
   canvas.drawBitmap(pic,new Rect(left,top,right+1,bottom+1),new Rect(pad,delta,pad+right-left+1,delta+bottom-top+1),null);
   result.add(line);
  }
  return result;
 }
 static String ocr(Packs packs,Bitmap src)throws Exception{return ocr(packs,src,false);}
 static String ocr(Packs packs,Bitmap src,boolean writing)throws Exception{
  JSONArray dict=new JSONArray(Study.read(packs.ctx,"dict.json"));StringBuilder output=new StringBuilder();
  List<Bitmap> crops=writing?inkLines(src):lines(packs,src);
  try(OrtSession ort=session(packs,0)){
   for(Bitmap crop:crops){
    int used=Math.min(1440,Math.max(8,Math.round(48f*crop.getWidth()/crop.getHeight())));
    try(OnnxTensor t=input(crop,Math.max(320,used),48,used,false);OrtSession.Result r=ort.run(Collections.singletonMap("x",t))){
     float[][] probs=((float[][][])r.get(0).getValue())[0];int prev=-1;
     StringBuilder text=new StringBuilder();
     for(float[] row:probs){
      int best=0;for(int i=1;i<row.length;i++)if(row[i]>row[best])best=i;
      if(best>0&&best!=prev&&row[best]>.18f)text.append(dict.getString(best));prev=best;
     }
     if(text.length()>0){if(output.length()>0)output.append('\n');output.append(text);}
    }
   }
  }
  return output.toString().trim();
 }
}
