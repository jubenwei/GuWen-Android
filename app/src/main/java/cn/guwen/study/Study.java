// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0
// Copyright (c) 2026 jubenwei
package cn.guwen.study;
import android.content.*;
import org.json.*;
import java.io.*;
import java.util.*;
import java.util.regex.*;
import java.nio.charset.StandardCharsets;

final class Study {
 static String read(Context ctx,String name){
  try(InputStream in=ctx.getAssets().open(name);ByteArrayOutputStream out=new ByteArrayOutputStream()){
   byte[] b=new byte[8192];int n;while((n=in.read(b))>0)out.write(b,0,n);
   return out.toString("UTF-8");
  }catch(Exception e){throw new IllegalStateException(name,e);}
 }
 static String clean(String s){return s.replaceAll("[\\p{P}\\p{Z}\\s]","");}
 static String shortText(String s,int n){return s.length()>n?s.substring(0,n)+"…":s;}
 static final String[] BOOKS={"七年级上册","七年级下册","八年级上册","八年级下册","九年级上册","九年级下册"};
 static final String[] TYPES={"理解默写","翻译自测","全文默写","背诵练习"};
 static class Line {
  final int p;final String raw,trans,keys;final String[] py;
  Line(JSONObject o)throws JSONException{
   p=o.getInt("p");raw=o.getString("a");trans=o.getString("t");keys=o.getString("k");
   JSONArray a=o.getJSONArray("py");py=new String[a.length()];for(int i=0;i<py.length;i++)py[i]=a.getString(i);
   if(py.length!=raw.length()||trans.isEmpty()||keys.isEmpty())throw new JSONException("译注或拼音不完整");
  }
 }
 static class Task {
  final Work w;final int mode,p,ix;final String id,q,a,k;
  int number,page;
  String blank="";
  String serial(){return String.format(Locale.ROOT,"%03d",number);}
  Task(Work w,int mode,int p,int ix,String q,String a,String k){
   this.w=w;this.mode=mode;this.ix=ix;this.p=p;this.q=q;this.a=a;this.k=k;
   id=w.no+"_"+mode+"_"+ix;
  }
 }
 static class Work {
  final String name,by,info,notes,tag;final int term,no;
  boolean extra;
  final List<Task> paper=new ArrayList<>();
  boolean full(){return !lines.isEmpty();}
  String author(){return by.substring(by.lastIndexOf(' ')+1);}
  String range(){return paper.get(0).serial()+"–"+paper.get(paper.size()-1).serial();}
  final List<Line> lines=new ArrayList<>();
  final List<Task> tasks=new ArrayList<>();
  final Map<Integer,String> paras=new LinkedHashMap<>();
  final String unit;final boolean extraQuiz;
  String label(int p){
   if(p==0)return "全文";
   if(unit.equals("片")||unit.equals("序片")){
    if(unit.equals("序片")&&p==1)return "小序";
    return p==(unit.equals("片")?1:2)?"上片":"下片";
   }
   return "第 "+p+" "+unit;
  }
  Work(int n,JSONObject o)throws JSONException{
   unit=o.getString("unit");no=n;name=o.getString("name");term=o.getInt("term");by=o.getString("time")+" · "+o.getString("by");
   info=o.getString("intro");notes=o.getString("notes");tag=BOOKS[term-1]+"   "+by;
   JSONArray arr=o.getJSONArray("lines");StringBuilder text=new StringBuilder();
   for(int i=0;i<arr.length();i++){
    Line l=new Line(arr.getJSONObject(i));lines.add(l);
    if(!paras.containsKey(l.p)&&i!=0)text.append('\n');
    text.append(l.raw);paras.merge(l.p,l.raw,String::concat);
    tasks.add(new Task(this,1,l.p,i,l.raw,l.trans,l.keys));
   }
   arr=o.getJSONArray("quiz");extraQuiz=arr.length()>0;
   for(int i=0;i<arr.length();i++){
    JSONArray a=arr.getJSONArray(i);
    tasks.add(new Task(this,0,a.getInt(0),i,a.getString(1),a.getString(2),""));
   }
   for(int m=2;m<4;m++){
    String verb=m==2?"默写":"背诵";
    if(paras.size()>1)for(int p:paras.keySet())tasks.add(new Task(this,m,p,p,"请"+verb+label(p),paras.get(p),""));
    tasks.add(new Task(this,m,0,0,"请"+verb+"全文",text.toString(),""));
   }
  }
  List<Task> forMode(int m){List<Task> a=new ArrayList<>();for(Task t:tasks)if(t.mode==m)a.add(t);return a;}
  void attach(JSONObject o)throws JSONException{
   extra=o.getBoolean("extra");JSONArray items=o.getJSONArray("items");
   for(int i=0;i<items.length();i++){
    JSONObject row=items.getJSONObject(i);int n=row.getInt("no");
    String prompt=row.getString("q"),answer=row.getString("a");
    // Share an existing task only when both the question and the answer match exactly.
    Task t=null;
    for(Task old:tasks)if(old.mode==0&&old.number==0&&old.q.equals(prompt)&&old.a.equals(answer)){t=old;break;}
    if(t==null){
     t=new Task(this,0,0,-n,prompt,answer,"");
     if(!extraQuiz)tasks.add(t);
    }
    t.number=n;t.page=row.getInt("page");t.blank=row.getString("blank");paper.add(t);
   }
  }
 }
 final List<Task> deck=new ArrayList<>();
 final List<Work> library=new ArrayList<>();
 List<Task> term(int n){
  List<Task> r=new ArrayList<>();for(Task t:deck)if(t.w.term==n)r.add(t);return r;
 }
 int titles(int term){int k=0;for(Work w:library)if(w.term==term)k++;return k;}
 final ArrayList<Work> works=new ArrayList<>();final Map<String,Task> all=new LinkedHashMap<>();
 final SharedPreferences db;
 Study(Context c){
  db=c.getSharedPreferences("study",Context.MODE_PRIVATE);
  try{JSONArray ar=new JSONArray(read(c,"library.json"));
   for(int i=0;i<ar.length();i++){Work w=new Work(i,ar.getJSONObject(i));works.add(w);for(Task t:w.tasks)all.put(t.id,t);}
   JSONArray volumes=new JSONObject(read(c,"deck.json")).getJSONArray("works");
   for(int i=0;i<volumes.length();i++){
    JSONObject row=volumes.getJSONObject(i);Work w=null;
    for(Work known:works)if(known.term==row.getInt("term")&&known.name.equals(row.getString("name"))){w=known;break;}
    if(w==null||!w.full()||w.info.isEmpty()||w.notes.isEmpty())throw new JSONException("缺少研读："+row.getString("name"));
    w.attach(row);library.add(w);
    for(Task t:w.paper){deck.add(t);all.put(t.id,t);}
   }
   if(deck.size()!=500||library.size()!=123||works.size()!=123)throw new JSONException("题库数据不完整");
  }catch(JSONException e){throw new IllegalStateException(e);}
 }
 int status(Task t){return db.getInt("s"+t.id,0);}
 int count(Collection<Task> ts,int status){int n=0;for(Task t:ts)if(status(t)==status)n++;return n;}
 void mark(Task t,boolean ok){
  db.edit().putInt("s"+t.id,ok?1:-1).putInt("attempt",db.getInt("attempt",0)+1)
  .putInt("ok",db.getInt("ok",0)+(ok?1:0)).remove("d"+t.id).apply();
 }
 static String hint(String text){return text.replaceAll("([\\p{IsHan}])[\\p{IsHan}]*","$1…");}
 static String mask(String s,int level){
  if(level==3)return s;
  int i=0;StringBuilder b=new StringBuilder();
  for(char ch:s.toCharArray())if(Character.isLetter(ch)){i++;b.append((level==0?i%3==0:level==1?i%3!=1:true)?'＿':ch);}else b.append(ch);
  return b.toString();
 }
 // Minimum edits, aligned from the end so an omission doesn't shift all later characters.
 static List<String> differences(String truth,String given){
  String a=clean(truth),b=clean(given);int n=a.length(),m=b.length();
  if(m>n+600)return Collections.singletonList("请检查作答范围，输入内容过长。");
  int[][] d=new int[n+1][m+1];for(int i=0;i<=n;i++)d[i][0]=i;for(int j=0;j<=m;j++)d[0][j]=j;
  for(int i=1;i<=n;i++)for(int j=1;j<=m;j++)d[i][j]=a.charAt(i-1)==b.charAt(j-1)?d[i-1][j-1]:1+Math.min(d[i-1][j-1],Math.min(d[i][j-1],d[i-1][j]));
  ArrayList<String> r=new ArrayList<>();
  while(n>0||m>0){
   if(n>0&&m>0&&a.charAt(n-1)==b.charAt(m-1)){n--;m--;}
   else if(n>0&&m>0&&d[n][m]==1+d[n-1][m-1]){r.add("第 "+n+" 字　“"+b.charAt(--m)+"” 应为 “"+a.charAt(--n)+"”");}
   else if(n>0&&d[n][m]==1+d[n-1][m]){r.add("第 "+n+" 字　漏写 “"+a.charAt(--n)+"”");}
   else r.add((n==0?"开头":"第 "+n+" 字后")+"　多写 “"+b.charAt(--m)+"”");
  }
  Collections.reverse(r);return r;
 }
}
