// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0
// Copyright (c) 2026 jubenwei
package cn.guwen.study;
import android.widget.*;
import android.text.*;
import android.view.View;
import java.util.*;
import java.util.function.Consumer;
import static cn.guwen.study.Study.*;

abstract class Practice extends Devices {
 void start(Work w,int mode,Task resume){
  List<Task> l=w.forMode(mode);
  if(resume==null)resume=s.all.get(db.getString("resume"+w.no+"_"+mode,""));
  runList(l,Math.max(0,l.indexOf(resume)));
 }
 void runList(List<Task> tasks,int index){Session runner=new Session(tasks,index);push(runner::page);}
 final class Session {
  final List<Task> source;List<Task> list;int index;
  int method=db.getInt("method",0),rec=Math.max(0,Math.min(3,db.getInt("textRec",db.getInt("rec",0)==4?3:db.getInt("rec",0)==2?1:0))),level=0,line=0;
  boolean lineRevealed;
  String given="";boolean show,marked,hints;boolean[] points;
  LinearLayout response;
  final String[] inputs={"手机输入法","手写板","拍照","纸笔"};
  final String[] ways={"渐进挖空","首字提示","逐句背诵","隐藏全文"};
  final Map<String,Boolean> results=new HashMap<>();
  final String range;
  Session(List<Task> tasks,int i){
   source=tasks;list=new ArrayList<>(tasks);index=i;
   Task first=source.get(0);
   range=source==s.deck?"all":source==first.w.paper?"work":
     first.number>0&&source.equals(s.term(first.w.term))?"term"+first.w.term:"other";
  }
  void go(int i){
   int direction=Integer.compare(i,index);
   index=i;show=marked=hints=false;points=null;given="";line=level=0;lineRevealed=false;
   now.run();arrive(col,direction);
  }
  void directory(){
   String[] names=new String[list.size()];
   for(int i=0;i<list.size();i++){Task t=list.get(i);names[i]=(s.status(t)==1?"✓  ":s.status(t)==-1?"✗  ":"○  ")+(t.number>0?t.serial():Integer.toString(i+1))+"   "+shortText(t.q,24);}
   choose("选题   ·   ✓ 已掌握   ✗ 待巩固",names,this::go);
  }
  void scope(){
   TreeMap<Integer,List<Task>> groups=new TreeMap<>();
   if(range.equals("other")&&source.stream().allMatch(t->t.w==source.get(0).w))
    for(Task t:source)groups.computeIfAbsent(t.p,k->new ArrayList<>()).add(t);
   if(groups.size()<2)groups.clear();
   List<String> names=new ArrayList<>(List.of("全部顺序练习","全部随机练习","只练未掌握的题"));
   for(int p:groups.keySet())names.add(source.get(0).w.label(p)+"    "+groups.get(p).size()+" 题");
   choose("练习范围",names.toArray(new String[0]),i->{
    ArrayList<Task> a=new ArrayList<>(i<3?source:groups.get(new ArrayList<>(groups.keySet()).get(i-3)));
    if(i==1)Collections.shuffle(a);if(i==2)a.removeIf(t->s.status(t)==1);
    if(a.isEmpty()){notifyUser("这些题都已掌握");return;}
    list=a;results.clear();go(0);
   });
  }
  void finishRound(){
   int n=0,b=0;List<Task> retry=new ArrayList<>();
   for(Task t:list)if(results.containsKey(t.id)){if(results.get(t.id))n++;else{b++;retry.add(t);}}
   var d=dialog().setTitle("本轮练习").setMessage("已掌握 "+n+" 题，待巩固 "+b+" 题，未作答 "+(list.size()-n-b)+" 题。").setNegativeButton("继续练习",null).setPositiveButton("完成",(z,i)->pop());
   if(b>0)d.setNeutralButton("重练错题",(z,i)->{list=retry;results.clear();go(0);});d.show();
  }
  void page(){
   Task t=list.get(index);Work w=t.w;int m=t.mode;
   begin(TYPES[m],-1);
   db.edit().putString("deckRange",range).putString("last",t.id).putInt("read",w.no).putString("resume"+w.no+"_"+m,t.id).apply();
   LinearLayout top=row(col,0);
   flex(top,text(w.name,16,ink,true),0);
   String key="f"+t.id;
   TextView star=link(db.getBoolean(key,false)?"★ 已收藏":"☆ 收藏",()->{});
   star.setOnClickListener(view->{
    boolean chosen=!db.getBoolean(key,false);
    db.edit().putBoolean(key,chosen).apply();
    star.setText(chosen?"★ 已收藏":"☆ 收藏");pulse(star);
   });
   top.addView(star);
   LinearLayout tools=row(col,1);
   flex(tools,link("选题  "+(index+1)+" / "+list.size()+" ▾",this::directory),0);
   flex(tools,link("范围与顺序 ▾",this::scope),0);
   LinearLayout q=new QuestionCard(Practice.this,index>0,index+1<list.size(),dir->go(index+dir));
   add(col,q,6);
   boolean fromPpt=t.number>0;
   if(fromPpt){
    LinearLayout label=row(q,0);TextView number=text("第 "+t.serial()+" 题",13,accent,true);
    number.setBackground(shape(tint,9));padding(number,8,4);label.addView(number);
    TextView where=text(BOOKS[w.term-1]+"  ·  PPT "+t.page+" 页",12,soft,false);
    where.setGravity(android.view.Gravity.END|android.view.Gravity.CENTER_VERTICAL);flex(label,where,4);
   }else txt(q,w.label(t.p)+"    ·    "+(m==1?"翻译下面的句子":m==0?"根据提示写出原句":m==2?"按原文顺序默写":"选择背诵方式"),13,accent,true,0);
   para(q,t.q,size,ink,10);
   if(fromPpt&&!show){
    TextView spaces=txt(q,t.blank,15,accent,false,10);spaces.setLineSpacing(dp(4),1.15f);
    spaces.setContentDescription("按原题标点填写，共 "+clean(t.a).length()+" 字");
   }
   response=box(false);add(col,response,0);
   if(show)answer(t);
   else if(m==3)recite(t);
   else {
    if(m==0||m==2){
     TextView hintButton=link(hints?"收起首字提示":"首字提示",()->{});
     add(q,hintButton,2);
     TextView help=para(q,hint(t.a),16,soft,5);help.setVisibility(hints?View.VISIBLE:View.GONE);
     hintButton.setOnClickListener(view->{
      hints=!hints;hintButton.setText(hints?"收起首字提示":"首字提示");unfold(help,hints);
     });
    }else para(q,"先独立翻译，再对照得分点自评。",14,soft,10);
    LinearLayout area=box(false);
    segments(response,inputs,method,choice->{
     int direction=Integer.compare(choice,method);
     if(direction==0){
      if(choice==0&&area.getChildAt(0) instanceof EditText e)keyboard(e);
      return;
     }
     dismissKeyboard();
     method=choice;db.edit().putInt("method",method).apply();
     area.removeAllViews();writeArea(area,t,method==0);arrive(area,direction);
    });
    add(response,area,0);writeArea(area,t,false);
   }
   LinearLayout bottom=row(col,12);
   if(index>0)flex(bottom,link("上一题",()->go(index-1)),0);
   if(marked)flex(bottom,link("再练一次",()->go(index)),0);
   if(index+1<list.size())flex(bottom,link("下一题",()->go(index+1)),0);
   flex(bottom,link("本轮总结",this::finishRound),0);
  }
  void writeArea(LinearLayout area,Task t,boolean focus){
   if(method==3){
    para(area,"请先写在纸上，完成后对照参考答案自行评价。",16,soft,15);
    button(area,"查看参考答案",true,()->reveal(t,""));
   }else entry(area,t,focus);
  }
  void keyboard(EditText input){
   if(!input.isFocused())input.setSelection(input.length());
   input.requestFocus();
   input.postDelayed(()->{
    if(input.isAttachedToWindow()&&input.isFocused()){
     getSystemService(android.view.inputmethod.InputMethodManager.class).showSoftInput(input,0);
     input.postDelayed(()->{
      if(input.isAttachedToWindow()&&input.isFocused())
       input.requestRectangleOnScreen(new android.graphics.Rect(0,0,input.getWidth(),input.getHeight()));
     },250);
    }
   },130);
  }
  void entry(LinearLayout area,Task t,boolean focus){
   EditText input=edit(area,method==0?"点此用手机自带输入法作答…":"识别后会填入这里，也可直接输入",db.getString("d"+t.id,""),t.mode==2?5:3);
   if(focus)keyboard(input);
   input.addTextChangedListener(new TextWatcher(){
    public void beforeTextChanged(CharSequence x,int a,int b,int c){}
    public void onTextChanged(CharSequence x,int a,int b,int c){}
    public void afterTextChanged(Editable e){
     if(input.isAttachedToWindow()&&!show)db.edit().putString("d"+t.id,e.toString()).apply();
    }
   });
   Consumer<String> fill=v->{input.append(v);input.setSelection(input.length());};
   if(method==1)button(area,"打开手写板",false,()->hand(fill));
   else if(method==2)button(area,"拍照或选择图片",false,()->photo(fill));
   if(t.mode!=1)txt(area,"批改忽略标点与空格，按去掉标点后的字序标错。",13,soft,false,10);
   button(area,t.mode==1?"对照译文和得分点":"确认作答并批改",true,()->{
    String x=input.getText().toString().trim();
    if(clean(x).isEmpty()){notifyUser("请先完成作答");return;}reveal(t,x);
   });
  }
  void recite(Task t){
   button(col,ways[rec]+"    ▾    切换方式",false,()->choose("背诵方式",ways,i->{rec=i;line=0;lineRevealed=false;db.edit().putInt("textRec",i).apply();now.run();}));
   if(rec==0){
    segments(col,new String[]{"少量","多处","全空","原文"},level,i->{int dir=Integer.compare(i,level);level=i;refresh();arrive(col.getChildAt(col.getChildCount()-3),dir);});
    para(card(col,10),mask(t.a,level),size,ink,0);
   }else if(rec==1)para(card(col,10),hint(t.a),size,ink,0);
   else if(rec==2){
    List<Integer> nums=new ArrayList<>();
    for(int i=0;i<t.w.lines.size();i++)if(t.p==0||t.w.lines.get(i).p==t.p)nums.add(i);
    int ix=nums.get(line);LinearLayout c=card(col,10);
    Line current=t.w.lines.get(ix);
    txt(c,"第 "+(line+1)+" / "+nums.size()+" 句",13,soft,false,0);
    para(c,current.trans,16,soft,9);
    para(c,lineRevealed?current.raw:hint(current.raw),size,ink,10);
    button(c,lineRevealed?"收起原句":"核对原句",false,()->{lineRevealed=!lineRevealed;refresh();});
    LinearLayout h=row(c,4);if(line>0)flex(h,link("上一句",()->{line--;lineRevealed=false;refresh();}),0);
    if(line+1<nums.size())flex(h,link("下一句",()->{line++;lineRevealed=false;refresh();}),0);
   }else para(col,"原文已隐藏。请独立背诵，完成后核对。",16,soft,16);
   button(col,"展开原文自评",true,()->reveal(t,""));
  }
  void reveal(Task t,String x){
   if(show)return;given=x;show=true;
   if(t.mode!=1&&!x.isEmpty())save(t,clean(x).equals(clean(t.a)));else {now.run();arrive(response,0);}
  }
  void save(Task t,boolean ok){
   if(marked)return;marked=true;s.mark(t,ok);results.put(t.id,ok);now.run();arrive(response,0);
   if(motion())root.performHapticFeedback(ok?android.view.HapticFeedbackConstants.CONFIRM:android.view.HapticFeedbackConstants.CLOCK_TICK);
  }
  void answer(Task t){
   if(marked){
    boolean ok=s.status(t)>0;int color=ok?accent:rust;
    LinearLayout banner=row(response,13);banner.setBackground(shape(Motion.blend(surf,color,.10f),15));padding(banner,13,12);
    TextView mark=withIcon(text("",1,color,false),ok?R.drawable.ic_circlecheck:R.drawable.ic_circlealert,color,22,false);
    banner.addView(mark);flex(banner,text(ok?"已掌握":"已加入错题本",17,color,true),4);
    if(motion()){mark.setScaleX(.55f);mark.setScaleY(.55f);mark.animate().scaleX(1).scaleY(1).setDuration(410).setInterpolator(Motion.SPRING).start();}
   }
   if(!given.isEmpty()){
    LinearLayout c=card(response,10);txt(c,"我的作答",14,soft,true,0);para(c,given,17,ink,7);
    if(t.mode!=1){List<String> dif=differences(t.a,given);if(!dif.isEmpty())para(c,String.join("\n",dif.subList(0,Math.min(30,dif.size())))+(dif.size()>30?"\n共 "+dif.size()+" 处，显示前 30 处":""),15,rust,10);}
   }
   LinearLayout a=card(response,10);txt(a,t.mode==1?"参考译文":t.number>0?"参考答案  ·  PPT "+(t.page+1)+" 页":"原文核对",14,accent,true,0);para(a,t.a,size,ink,8);
   if(t.mode==1){
    String[] keys=t.k.split("；");if(points==null)points=new boolean[keys.length];
    txt(a,"勾选你正确译出的得分点",15,ink,true,14);
    TextView counter=text("",14,accent,true);
    Runnable update=()->{int n=0;for(boolean b:points)if(b)n++;counter.setText("已译出 "+n+" / "+keys.length+" 个得分点");};
    for(int i=0;i<keys.length;i++){int j=i;CheckBox cb=new CheckBox(Practice.this);cb.setText(keys[i]);cb.setTextColor(ink);cb.setTextSize(16);cb.setChecked(points[i]);cb.setButtonTintList(android.content.res.ColorStateList.valueOf(accent));cb.setMinHeight(dp(44));cb.setOnCheckedChangeListener((v,on)->{points[j]=on;update.run();pulse(counter);});add(a,cb,4);}
    update.run();add(a,counter,8);
   }
   if(!marked)pair(response,"仍需巩固",()->save(t,false),t.mode==1?"意思准确，已掌握":"已掌握",()->save(t,true));
  }
 }
}
