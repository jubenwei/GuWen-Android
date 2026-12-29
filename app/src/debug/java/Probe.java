// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0
// Copyright (c) 2026 jubenwei
package cn.guwen.study;
import android.app.*;
import android.graphics.*;
import android.os.*;
public class Probe extends Instrumentation {
 public void onCreate(Bundle x){super.onCreate(x);start();}
 public void onStart(){
  Bundle b=new Bundle();
  try{
   Packs p=new Packs(getTargetContext());Study s=new Study(getTargetContext());
   for(Study.Work w:s.works){
    if(!w.full()||w.info.isEmpty()||w.notes.isEmpty())throw new AssertionError(w.name);
    for(int m=0;m<4;m++)if(w.forMode(m).isEmpty())throw new AssertionError(w.name+" "+m);
    for(Study.Line l:w.lines)if(l.py.length!=l.raw.length()||l.trans.isEmpty()||l.keys.isEmpty())throw new Exception(l.raw);
    for(Study.Task t:w.tasks)w.label(t.p);
   }
   b.putString("tasks",""+s.all.size());
   int[] expected={68,64,102,89,116,61};int shared=0;
   if(s.library.size()!=123||s.deck.size()!=500||s.works.size()!=123)
    throw new AssertionError("Incorrect work or task count");
   for(int n=1;n<=6;n++)if(s.term(n).size()!=expected[n-1])throw new AssertionError("Volume "+n);
   for(int i=0;i<500;i++){
    Study.Task t=s.deck.get(i);
    if(t.number!=i+1||t.w.paper.indexOf(t)<0||s.all.get(t.id)!=t||t.q.isEmpty()||t.a.isEmpty()||t.blank.isEmpty()||t.page<4)
      throw new AssertionError("Invalid task "+i);
    if(!Study.differences(t.a,Study.clean(t.a)).isEmpty())throw new AssertionError("Grading "+i);
    if(t.ix>=0)shared++;
   }
   if(shared!=39)throw new AssertionError("Legacy IDs");
   b.putString("verified","6 terms, 123 works, 500 answers, 39 shared IDs");
   if(p.ready()){
   Bitmap pic=Bitmap.createBitmap(760,260,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(pic);c.drawColor(Color.WHITE);
   Paint q=new Paint(3);q.setTextSize(80);c.drawText("国破山河在",55,100,q);c.drawText("城春草木深",55,225,q);
   b.putString("ocr",Engine.ocr(p,pic));
   }
  }catch(Throwable e){b.putString("failure",android.util.Log.getStackTraceString(e));}
  finish(-1,b);
 }
}
