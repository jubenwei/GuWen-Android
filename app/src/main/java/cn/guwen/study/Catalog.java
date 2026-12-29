// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0
// Copyright (c) 2026 jubenwei
package cn.guwen.study;

import android.graphics.*;
import android.graphics.drawable.*;
import android.text.*;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.util.*;
import static cn.guwen.study.Study.*;

/** A shelf in the same order as the source presentation. */
abstract class Catalog extends Practice {
 abstract void readWork(Work w);
 int volume,kind;
 String search="";
 void resetShelf(){volume=kind=0;search="";}
 void openShelf(int term){
  int current=volume,group=kind;String word=search;
  resetShelf();volume=term;push(()->catalog(false));
  Runnable previous=back.pop();
  back.push(()->{volume=current;kind=group;search=word;previous.run();});
 }
 void resume(Task t){
  String range=db.getString("deckRange","other");
  if(t.number==0||range.equals("other")&&t.w.full()&&t.w.tasks.contains(t)){start(t.w,t.mode,t);return;}
  List<Task> l=range.equals("all")?s.deck:range.startsWith("term")?s.term(t.w.term):t.w.paper;
  runList(l,Math.max(0,l.indexOf(t)));
 }
 void bookPractice(Work w){
  Task last=s.all.get(db.getString("resume"+w.no+"_0",""));
  runList(w.paper,Math.max(0,w.paper.indexOf(last)));
 }
 void runDeck(List<Task> list){
  int i=0;while(i<list.size()&&s.status(list.get(i))==1)i++;
  runList(list,i==list.size()?0:i);
 }
 void meter(LinearLayout parent,List<Task> l,int top){
  int mastered=s.count(l,1);
  FrameLayout track=new FrameLayout(this);track.setBackground(shape(Motion.blend(surf,accent,.13f),5));
  LinearLayout.LayoutParams lp=lp(F,dp(5));lp.topMargin=dp(top);parent.addView(track,lp);
  if(mastered==0)return;
  View progress=new View(this);progress.setBackground(shape(accent,5));track.addView(progress,F,F);progress.setPivotX(0);
  float end=mastered/(float)l.size();
  if(motion()){progress.setScaleX(0);progress.animate().scaleX(end).setDuration(520).setInterpolator(Motion.EASE).start();}
  else progress.setScaleX(end);
 }
 void volumes(LinearLayout parent){
  for(int i=1;i<=6;i+=2){
   LinearLayout row=row(parent,10);
   for(int j=i;j<=i+1;j++){
    int term=j;List<Task> items=s.term(j);int n=s.count(items,1);
    LinearLayout c=tile(surf,14);flex(row,c,j==i?0:10);
    LinearLayout name=row(c,0);flex(name,text(BOOKS[j-1],16,ink,true),0);
    name.addView(withIcon(text("",1,soft,false),R.drawable.ic_chevronright,soft,15,false));
    txt(c,s.titles(j)+" 篇  ·  "+items.size()+" 题",13,soft,false,5);
    meter(c,items,12);
    c.setContentDescription(BOOKS[j-1]+"，"+s.titles(j)+"篇，已掌握"+n+"题，共"+items.size()+"题");
    click(c,()->openShelf(term));
   }
  }
 }
 void catalog(boolean asTab){
  begin(asTab?"教材书架":volume==0?"理解默写":BOOKS[volume-1],asTab?1:-1);
  LinearLayout bar=row(col,1);
  flex(bar,text("123 篇  ·  500 题",14,soft,true),0);
  String[] opts={"全部册次",BOOKS[0],BOOKS[1],BOOKS[2],BOOKS[3],BOOKS[4],BOOKS[5]};
  bar.addView(link(opts[volume]+"  ▾",()->choose("筛选册次",opts,n->{volume=n;search="";kind=0;catalog(asTab);})));
  EditText query=edit(col,"搜篇名、作者、题干或题号",search,1);
  query.setImeOptions(EditorInfo.IME_ACTION_SEARCH);query.setCompoundDrawables(icon(R.drawable.ic_search,soft,18),null,null,null);
  query.setCompoundDrawablePadding(dp(8));query.setBackground(shape(Motion.blend(bg,ink,dark?.12f:.055f),15));query.setTextSize(15);
  query.setSelection(query.length());
  LinearLayout result=box(false);
  segments(col,new String[]{"全部","课内","课外","课文研读"},kind,i->{
   if(i==kind)return;int dir=Integer.compare(i,kind);kind=i;dismissKeyboard();fill(result);arrive(result,dir);
  });
  add(col,result,0);
  Runnable filter=()->{
   String v=query.getText().toString().trim();
   if(!v.equals(search)){search=v;fill(result);}
  };
  query.addTextChangedListener(new TextWatcher(){
   public void beforeTextChanged(CharSequence t,int a,int b,int c){}
   public void onTextChanged(CharSequence t,int a,int b,int c){}
   public void afterTextChanged(Editable e){query.removeCallbacks(filter);query.postDelayed(filter,115);}
  });
  query.setOnEditorActionListener((e,id,key)->{
   query.removeCallbacks(filter);filter.run();dismissKeyboard();
   int i=number(search);if(i>0&&i<=s.deck.size()){if(kind==3)readWork(s.deck.get(i-1).w);else runList(s.deck,i-1);}return true;
  });
  query.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
   public void onViewAttachedToWindow(View v){}
   public void onViewDetachedFromWindow(View v){query.removeCallbacks(filter);}
  });
  fill(result);
 }
 int number(String input){
  if(!input.matches("[0-9]{1,4}"))return -1;
  return Integer.parseInt(input);
 }
 void fill(LinearLayout parent){
  parent.removeAllViews();int q=number(search);
  if(q>=0){
   if(q==0||q>s.deck.size()){txt(parent,"请输入 1 至 500 的题号",15,soft,false,22);return;}
   Task t=s.deck.get(q-1);
   txt(parent,"全册题号检索",13,soft,false,17);
   if(kind==3){item(parent,R.drawable.ic_bookopen,t.w.name,"第 "+t.serial()+" 题所在篇目",()->readWork(t.w));return;}
   item(parent,R.drawable.ic_penline,t.serial()+"   "+t.w.name,t.q,()->runList(s.deck,q-1));return;
  }
  if(search.isEmpty()&&kind==0){
   List<Task> items=volume==0?s.deck:s.term(volume);
   int learned=s.count(items,1);
   LinearLayout c=card(parent,12);LinearLayout r=row(c,0);
   flex(r,text("已掌握 "+learned+" / "+items.size()+" 题",15,ink,true),0);
   r.addView(link(volume==0?"全册连练 →":"本册连练 →",()->runDeck(items)));
   meter(c,items,6);
   if(volume==0){
    volumes(parent);txt(parent,"全部 123 篇均有原文、译注、知识和练习。",13,soft,false,13);return;
   }
  }
  int last=0,count=0;List<Task> hits=new ArrayList<>();
  for(Work w:s.library){
   if(volume>0&&volume!=w.term||kind==1&&w.extra||kind==2&&!w.extra)continue;
   if(!search.isEmpty()&&!w.name.contains(search)&&!w.by.contains(search)){
    for(Task t:w.paper)if(t.q.contains(search))hits.add(t);
    continue;
   }
   if(last!=w.term){txt(parent,BOOKS[w.term-1],15,accent,true,20);last=w.term;}
   count++;
   if(kind==3){
    item(parent,R.drawable.ic_bookopen,w.name,w.author()+"   ·   "+w.lines.size()+" 组译注",()->readWork(w));
    continue;
   }
   LinearLayout c=card(parent,10);
   LinearLayout title=row(c,0);flex(title,text(w.name,17,ink,true),0);
   title.addView(withIcon(text("",1,soft,false),R.drawable.ic_chevronright,soft,17,false));
   txt(c,w.author()+"   ·   "+(w.extra?"课外":"课内")+"   ·   "+w.range()+" 题",13,soft,false,7);
   LinearLayout r=row(c,5);
   flex(r,text("掌握 "+s.count(w.paper,1)+" / "+w.paper.size(),13,accent,true),0);
   if(w.full())r.addView(link("课文研读",()->readWork(w)));
   TextView practice=link("开始默写",()->bookPractice(w));practice.setBackground(shape(tint,16));padding(practice,12,6);r.addView(practice);
   click(c,()->bookPractice(w));
  }
  if(!hits.isEmpty()){
   txt(parent,"匹配的题目  ·  "+hits.size(),15,accent,true,18);
   // Expand results in batches so a common keyword doesn't inflate 500 rows per keystroke.
   more(parent,hits,0);
  }
  if(count==0&&hits.isEmpty())txt(parent,"没有找到匹配内容，试试其他关键词或切换到全部册次。",15,soft,false,20);
 }
 void more(LinearLayout p,List<Task> hits,int first){
  int end=Math.min(hits.size(),first+20);
  for(int i=first;i<end;i++){
   Task t=hits.get(i);
   item(p,R.drawable.ic_penline,t.serial()+"   "+t.w.name,t.q,()->runList(s.deck,t.number-1));
  }
  if(end<hits.size()){
   TextView load=button(p,"更多匹配题目",false,()->{});
   load.setOnClickListener(v->{p.removeView(v);more(p,hits,end);});
  }
 }
}
