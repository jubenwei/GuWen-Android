// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0
// Copyright (c) 2026 jubenwei
package cn.guwen.study;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.net.Uri;
import android.os.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import static cn.guwen.study.Study.*;

public final class Main extends Catalog {
 private static final String STUDY_NOTE="仅供学习交流，请勿商用";
 private static final String BILI_UID="2021837339";
 private static final String GITHUB_USER="jubenwei";
 int reviewBook=-1,reviewMode=-1;boolean stars;
 @Override protected void onCreate(Bundle b){
  super.onCreate(b);init();initDevices();tab(0);
 }
 @Override void tab(int i){
  back.clear();resetShelf();
  change(i==0?this::home:i==1?()->catalog(true):i==2?this::review:this::profile);
 }
 String progress(Work w){
  int total=w.tasks.size(),n=s.count(w.tasks,1);
  return n==0?"共 "+total+" 项练习":"已掌握 "+n+" / "+total+" 项";
 }
 void home(){
  begin("古文拾光",0);
  String[][] days={{"温故而知新，\n可以为师矣。","0"},{"烽火连三月，\n家书抵万金。","1"},{"浮光跃金，\n静影沉璧。","2"},{"但愿人长久，\n千里共婵娟。","3"},{"余幼时即嗜学。","4"},{"不以物喜，\n不以己悲。","2"},{"逝者如斯夫，\n不舍昼夜。","0"}};
  String[] today=days[Calendar.getInstance().get(Calendar.DAY_OF_YEAR)%days.length];Work day=s.works.get(Integer.parseInt(today[1]));
  FrameLayout hero=new FrameLayout(this);add(col,hero,6);hero.addView(new Lake(this),F,F);
  LinearLayout words=box(false);padding(words,20,18);hero.addView(words,F,W);
  txt(words,"每日一句    /    "+new java.text.SimpleDateFormat("MM月dd日",Locale.CHINA).format(new Date()),12,accent,true,0);
  TextView quote=txt(words,today[0],23,ink,true,12);quote.setTypeface(Typeface.SERIF,Typeface.BOLD);quote.setLineSpacing(dp(4),1f);
  txt(words,day.name.split("（")[0]+"   "+day.author(),13,ink,false,13);click(hero,()->readWork(day));
  Task last=s.all.get(db.getString("last",""));Work prev=s.works.get(db.getInt("read",4));
  LinearLayout next=row(col,13);next.setBackground(shape(accent,17));padding(next,16,15);
  LinearLayout label=box(false);flex(next,label,0);
  txt(label,last==null?(db.contains("read")?"继续阅读":"理解默写    ·    123 篇"):("继续"+TYPES[last.mode]+"    "+(last.number>0?"第 "+last.serial()+" 题":last.w.label(last.p))),12,onAccent,false,0);
  txt(label,last!=null?last.w.name:db.contains("read")?prev.name:"七至九年级 500 题",18,onAccent,true,5);
  next.addView(withIcon(text("",1,onAccent,false),R.drawable.ic_arrowright,onAccent,23,false));
  click(next,()->{if(last!=null)resume(last);else if(db.contains("read"))readWork(prev);else openShelf(0);});
  LinearLayout notice=row(col,5);
  notice.setMinimumHeight(dp(48));padding(notice,4,3);
  LinearLayout pledge=box(false);flex(notice,pledge,0);
  add(pledge,withIcon(text("永久免费  ·  公益学习",14,accent,true),R.drawable.ic_feather,accent,16,false),0);
  txt(pledge,STUDY_NOTE,13,soft,false,4);
  TextView more=text("作者主页",13,accent,true);
  more.setCompoundDrawables(null,null,icon(R.drawable.ic_chevronright,accent,15),null);
  more.setCompoundDrawablePadding(dp(2));notice.addView(more);
  click(notice,()->push(this::about));
  txt(col,"专项练习",18,ink,true,7);
  LinearLayout quick=row(col,10);
  int[] ico={R.drawable.ic_notebookpen,R.drawable.ic_languages,R.drawable.ic_brush,R.drawable.ic_bookopen};
  for(int i=0;i<4;i++){int j=i;TextView v=withIcon(text(TYPES[i],13,ink,true),ico[i],i==1?rust:accent,23,true);v.setGravity(Gravity.CENTER);padding(v,1,14);
   v.setBackground(shape(surf,14));click(v,()->pick(j));flex(quick,v,i==0?0:6);}
  int wrong=s.count(s.all.values(),-1);
  item(col,R.drawable.ic_bookmarked,"错题本",wrong>0?wrong+" 题待巩固":"答错自动收录，答对自动移出",()->{stars=false;reviewMode=-1;reviewBook=-1;tab(2);});
  LinearLayout title=row(col,14);flex(title,text("教材书架",18,ink,true),0);title.addView(link("查找题目  →",()->tab(1)));
  volumes(col);
 }
 void pick(int m){
  if(m==0){openShelf(0);return;}
  choose("选择册次",BOOKS,term->push(()->{
   begin(TYPES[m],-1);
   txt(col,BOOKS[term]+"  ·  选择一篇课文开始练习",15,soft,false,9);
   for(Work w:s.library)if(w.term==term+1){
    item(col,R.drawable.ic_bookopen,w.name,w.tag+"   ·   "+w.forMode(m).size()+" "+(m<2?"题":"项"),()->start(w,m,null));
   }
  }));
 }
 void readWork(Work w){if(!w.full()){bookPractice(w);return;}db.edit().putInt("read",w.no).remove("last").apply();int[] section={0};push(()->reader(w,section));}
 void reader(Work w,int[] sec){
  begin("课文研读",-1);
  txt(col,w.name,24,ink,true,13);txt(col,w.tag,14,soft,false,6);
  segments(col,new String[]{"原文","译注","知识","练习"},sec[0],idx->{
   if(sec[0]==idx)return;
   int direction=Integer.compare(idx,sec[0]);sec[0]=idx;now.run();
   for(int k=3;k<col.getChildCount();k++)arrive(col.getChildAt(k),direction);
  });
  if(sec[0]==3){item(col,R.drawable.ic_penline,"PPT 理解默写","第 "+w.range()+" 题",()->bookPractice(w));for(int i=w.extraQuiz?0:1;i<4;i++){int j=i;List<Task> l=w.forMode(i);
    item(col,new int[]{R.drawable.ic_penline,R.drawable.ic_languages,R.drawable.ic_brush,R.drawable.ic_bookopen}[j],i==0?"补充理解默写":TYPES[i],"掌握 "+s.count(l,1)+" / "+l.size(),()->start(w,j,null));}return;}
  if(sec[0]==2){
   heading("重点知识");for(String a:w.notes.split("\n")){
    LinearLayout c=card(col,9);String[] seg=a.split("　",2);txt(c,seg[0],15,accent,true,0);
    para(c,seg.length>1?seg[1]:a,17,ink,7);}
   heading("作品赏析");para(card(col,10),w.info,17,ink,0);
   heading("重点字词");for(Line l:w.lines){LinearLayout c=card(col,10);txt(c,shortText(l.raw,20),14,soft,false,0);para(c,l.keys.replace("；","\n"),16,ink,8);}
   return;
  }
  boolean py=db.getBoolean("pinyin",false);
  LinearLayout toolbar=row(col,9);
  flex(toolbar,link(py?"隐藏拼音":"显示拼音",()->{db.edit().putBoolean("pinyin",!py).apply();refresh();}),0);
  flex(toolbar,link("翻译自测",()->start(w,1,null)),0);
  int p=-1;LinearLayout c=null;
  for(Line l:w.lines){
   if(p!=l.p){p=l.p;c=card(col,10);txt(c,w.label(p),13,accent,true,0);}
   LinearLayout r=row(c,5);
   if(py)flex(r,new Ruby(this,l),0);
   else {TextView raw=text(l.raw,size,ink,false);raw.setLineSpacing(dp(6),1.2f);raw.setTextIsSelectable(true);flex(r,raw,0);}
   if(sec[0]==1){para(c,l.trans,16,ink,8);para(c,l.keys,14,soft,8);}
  }
  pair(col,"翻译自测",()->start(w,1,null),"理解默写",()->start(w,0,null));
 }
 void review(){
  begin("复习",2);
  segments(col,new String[]{"错题本","我的收藏"},stars?1:0,i->{if(stars==(i==1))return;stars=i==1;review();for(int j=1;j<col.getChildCount();j++)arrive(col.getChildAt(j),stars?1:-1);});
  LinearLayout filters=row(col,10);
  String[] books={"全部册次",BOOKS[0],BOOKS[1],BOOKS[2],BOOKS[3],BOOKS[4],BOOKS[5]};
  String[] modes={"全部题型",TYPES[0],TYPES[1],TYPES[2],TYPES[3]};
  flex(filters,link(books[reviewBook+1]+" ▾",()->choose("选择册次",books,i->{reviewBook=i-1;review();})),0);
  flex(filters,link(modes[reviewMode+1]+" ▾",()->choose("选择题型",modes,i->{reviewMode=i-1;review();})),0);
  ArrayList<Task> list=new ArrayList<>();
  for(Task t:s.all.values())if((stars?db.getBoolean("f"+t.id,false):s.status(t)<0)&&(reviewBook<0||reviewBook+1==t.w.term)&&(reviewMode<0||reviewMode==t.mode))list.add(t);
  if(list.isEmpty()){LinearLayout c=card(col,20);txt(c,stars?"暂无收藏":"没有待巩固的题",19,ink,true,0);
   para(c,stars?"练习时点“收藏”，即可在这里再次练习。":"答错或选择“仍需巩固”的题会出现在这里。答对后自动移出。",16,soft,9);button(c,"去书架选课文",true,()->tab(1));return;}
  button(col,"开始复习   ·   "+list.size()+" 题",true,()->runList(list,0));
  int n=0;for(Task t:list){int k=n++;LinearLayout c=card(col,10);
   txt(c,(t.number>0?t.serial()+"   ":"")+t.w.name+"   "+TYPES[t.mode],13,accent,true,0);txt(c,shortText(t.q,48),16,ink,false,9);
   LinearLayout f=row(c,4);flex(f,link(stars?"取消收藏":"移出错题本",()->{db.edit().remove((stars?"f":"s")+t.id).apply();review();}),0);
   flex(f,link("重练此题",()->runList(list,k)),4);}
 }
 void profile(){
  begin("我的学习",3);
  LinearLayout stats=card(col,8);txt(stats,"累计作答",14,soft,false,0);
  int n=db.getInt("attempt",0),ok=db.getInt("ok",0);
  txt(stats,n+" 次",30,accent,true,6);
  para(stats,"正确率 "+(n==0?"—":Math.round(100f*ok/n)+"%")+"    已掌握 "+s.count(s.all.values(),1)+" 项    待巩固 "+s.count(s.all.values(),-1)+" 项",14,ink,8);
  item(col,R.drawable.ic_settings,"偏好设置",themes[db.getInt("theme",0)]+"  ·  字号 "+(int)size,()->push(this::settings));
  item(col,R.drawable.ic_download,"离线资源","手写与拍照识别",()->push(this::resources));
  item(col,R.drawable.ic_star,"我的收藏","查看已收藏的题目",()->{stars=true;reviewMode=reviewBook=-1;tab(2);});
  heading("理解默写  ·  500 题");
  LinearLayout c=card(col,10);
  txt(c,"已掌握 "+s.count(s.deck,1)+" / 500 题",17,accent,true,0);meter(c,s.deck,12);
  for(int term=1;term<=6;term++){
   int v=term;List<Task> items=s.term(v);
   item(col,R.drawable.ic_library,BOOKS[v-1],s.titles(v)+" 篇   ·   已掌握 "+s.count(items,1)+" / "+items.size()+" 题",()->openShelf(v));
  }
  heading("课文研读进度");
  for(int term=1;term<=6;term++){
   int selected=term;int learned=0,total=0;
   for(Work w:s.library)if(w.term==term){total+=w.tasks.size();learned+=s.count(w.tasks,1);}
   item(col,R.drawable.ic_bookopen,BOOKS[term-1]+"研读",s.titles(term)+" 篇   ·   已掌握 "+learned+" / "+total+" 项",()->push(()->{
    begin(BOOKS[selected-1]+"研读",-1);
    for(Work w:s.library)if(w.term==selected)item(col,R.drawable.ic_bookopen,w.name,progress(w),()->readWork(w));
   }));
  }
  para(col,"同一题只按最近一次结果计算掌握情况，正确率按全部提交次数计算。记录仅保存在本机。",13,soft,15);
 }
 void license(String f){
  begin(f,-1);
  String t=Study.read(this,f+".txt");
  for(int a=0;a<t.length();a+=6000)para(col,t.substring(a,Math.min(a+6000,t.length())),13,ink,3);
 }
 private void copyProfile(String name,String url){
  ClipboardManager clipboard=getSystemService(ClipboardManager.class);
  clipboard.setPrimaryClip(ClipData.newPlainText(name,url));
  if(Build.VERSION.SDK_INT<33)notifyUser("已复制"+name+"链接");
 }
 private void authorLink(int glyph,String name,String account,String url){
  LinearLayout bar=row(col,10);bar.setBackground(shape(surf,16));padding(bar,14,13);
  TextView badge=withIcon(text("",1,accent,false),glyph,accent,22,false);
  badge.setCompoundDrawablePadding(0);badge.setBackground(shape(tint,12));padding(badge,10,10);
  bar.addView(badge);
  LinearLayout words=box(false);flex(bar,words,12);
  txt(words,name,16,ink,true,0);
  txt(words,account,14,soft,false,4);
  bar.addView(withIcon(text("",1,accent,false),R.drawable.ic_openprofile,accent,19,false));
  bar.setContentDescription(name+"，"+account+"，点按打开，长按复制链接");
  click(bar,()->openProfile(name,url));
  bar.setOnLongClickListener(v->{copyProfile(name,url);return true;});
 }
 private void openProfile(String name,String url){
   try{
    startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE));
   }catch(ActivityNotFoundException|SecurityException e){
    dialog().setTitle("无法打开"+name).setMessage("请复制下方链接，在浏览器中打开。\n\n"+url)
      .setNegativeButton("取消",null).setPositiveButton("复制链接",(d,i)->copyProfile(name,url)).show();
   }
 }
 private void about(){
  begin("关于古文拾光",-1);
  LinearLayout intro=row(col,8);intro.setBackground(shape(tint,18));padding(intro,16,17);
  ImageView seal=new ImageView(this);seal.setImageResource(R.drawable.seal);
  seal.setClipToOutline(true);seal.setBackground(shape(tint,13));intro.addView(seal,lp(dp(51),dp(51)));
  LinearLayout identity=box(false);flex(intro,identity,14);
  txt(identity,"古文拾光  ·  "+BuildConfig.VERSION_NAME,18,ink,true,0);
  txt(identity,STUDY_NOTE,14,accent,true,6);
  heading("公益学习软件");
  txt(col,"永久免费、源码公开、禁止商用、欢迎非商业共创",15,ink,true,8);
  if(hasSource())pair(col,"公益约定与许可",()->push(this::terms),"保存本版源码",this::saveSource);
  else button(col,"公益约定与许可",false,()->push(this::terms));
  heading("作者主页");
  authorLink(R.drawable.ic_videospace,"B 站主页","a4zc   ·   UID "+BILI_UID,"https://space.bilibili.com/"+BILI_UID);
  authorLink(R.drawable.ic_codeprofile,"GitHub 主页","@"+GITHUB_USER,"https://github.com/"+GITHUB_USER);
  txt(col,"点按可在外部应用中打开，长按可复制链接。",13,soft,false,10);
  heading("题库说明");
  para(col,"六册 123 篇均可研读原文、拼音、逐句译注与作品赏析，也可分段练习翻译、默写和背诵。配套 PPT 的 500 道理解性默写保留原题号。古诗文有不同版本，注音与译注供学习参考，请结合手头教材核对。",15,ink,9);
  heading("数据与隐私");
  para(col,"学习记录只保存在本机。手写笔迹和照片用于本次文字识别，不存入学习记录。下载识别模型时会连接资源站。只有主动选择联网识别并再次确认，才会将本次图片发送给你配置的服务商。作者主页链接不含学习记录。",15,soft,9);
  heading("第三方许可");
  para(col,Study.read(this,"licenses.txt"),13,soft,9);
  for(String f:new String[]{"apache","ort","ort-notices","lucide","pypinyin"})button(col,f+"  ·  许可全文",false,()->push(()->license(f)));
 }
 private void terms(){
  begin("公益约定与许可",-1);
  LinearLayout box=tile(tint,16);add(col,box,8);
  txt(box,"永久免费、源码公开、禁止商用、欢迎非商业共创",17,accent,true,0);
  para(box,"古文拾光不设付费会员，不投放广告。学习和练习不需要配置 AI。自行选用第三方联网服务时，服务商可能收费。",14,ink,8);
  heading("一起改进古文拾光");
  para(col,"发现错字或译注问题，请注明册次、篇名和题号。也欢迎提交界面和代码改进。请勿提交姓名、学校、答题照片或密钥。",15,ink,8);
  button(col,"查看共创指南",false,()->push(()->{
   begin("共创指南",-1);
   for(String text:Study.read(this,"contributing.txt").split("\\n")){
    if(text.startsWith("## "))heading(text.substring(3));
    else if(!text.startsWith("#")&&!text.trim().isEmpty())para(col,text.replaceAll("\\[([^\\]]+)\\]\\([^)]+\\)","$1"),15,ink,8);
   }
  }));
  heading("软件许可");
  LinearLayout license=card(col,10);
  txt(license,"PolyForm Noncommercial 1.0.0",16,accent,true,0);
  para(license,"本软件仅允许非商业使用，商业使用需另行授权。具体许可范围以英文原文为准，包括其中对教育机构等组织的规定。",15,ink,8);
  para(license,Study.read(this,"guwen-notice.txt").trim(),14,soft,10);
  heading("项目许可全文");
  para(col,Study.read(this,"guwen-license.txt"),14,ink,9);
 }
 void settings(){
  begin("设置",-1);heading("界面主题");
  for(int i=0;i<6;i+=2){LinearLayout r=row(col,8);for(int k=i;k<i+2;k++){int j=k;
    boolean active=k==db.getInt("theme",0);TextView t=btn((active?"✓  ":"")+themes[k],active,()->{db.edit().putInt("theme",j).apply();palette();refresh();});
    if(!active){String[] c=colors[k].split(" ");t.setTextColor(hex(c[4]));t.setBackground(shape(hex(c[5]),12));}flex(r,t,k==i?0:9);}}
  heading("交互与阅读");
  LinearLayout motion=row(col,10);motion.setBackground(shape(surf,16));padding(motion,14,12);
  LinearLayout label=box(false);flex(motion,label,0);
  txt(label,"减少动态效果",16,ink,true,0);
  txt(label,"关闭页面滑动、回弹和展开动画",13,soft,false,4);
  Switch reduce=new Switch(this);reduce.setChecked(db.getBoolean("reduceMotion",false));reduce.setContentDescription("减少动态效果");
  reduce.setThumbTintList(android.content.res.ColorStateList.valueOf(surf));
  reduce.setTrackTintList(new android.content.res.ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},new int[]{accent,soft}));
  motion.addView(reduce);reduce.setOnCheckedChangeListener((v,on)->{db.edit().putBoolean("reduceMotion",on).apply();refresh();});
  click(motion,reduce::toggle);
  item(col,R.drawable.ic_bookopen,"原文字号  ·  "+(int)size,"先天下之忧而忧，后天下之乐而乐。",()->choose("原文字号",new String[]{"17  紧凑","19  标准","21  大字","24  特大"},i->{db.edit().putInt("size",new int[]{17,19,21,24}[i]).apply();palette();refresh();}));
  heading("文字识别");
  item(col,R.drawable.ic_download,"离线资源","按需下载，也可从本地导入",()->push(this::resources));
  item(col,R.drawable.ic_codeprofile,"联网增强",db.getString("endpoint","").isEmpty()?"未配置 · 默认本地识别":"仅在手动选择且确认后发送",()->push(this::config));
  item(col,R.drawable.ic_bookopen,"关于古文拾光",BuildConfig.VERSION_NAME+"   ·   作者主页与许可",()->push(this::about));
 }
}
