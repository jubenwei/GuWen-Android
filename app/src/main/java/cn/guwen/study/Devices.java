// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0
// Copyright (c) 2026 jubenwei
package cn.guwen.study;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.provider.MediaStore;
import android.widget.*;
import android.text.InputType;
import android.view.*;
import java.io.*;
import java.util.concurrent.*;
import java.util.function.*;

abstract class Devices extends Page {
 Packs packs;Cloud cloud;
 final ExecutorService worker=Executors.newSingleThreadExecutor();
 Consumer<String> pending;int pendingPage;
 void initDevices(){packs=new Packs(this);cloud=new Cloud(db);Photo.file(this).delete();}
 @Override protected void onDestroy(){epoch++;worker.shutdownNow();super.onDestroy();}
 interface Job<T>{T run(Consumer<String> progress)throws Exception;}
 <T> void busy(String label,Job<T> job,Consumer<T> next,String problem){
  int page=epoch;
  AlertDialog d=dialog().setMessage(label).setCancelable(false).show();
  worker.execute(()->{
   try{
    T v=job.run(msg->runOnUiThread(()->{if(page==epoch)d.setMessage(msg);}));
    runOnUiThread(()->{if(isDestroyed())return;d.dismiss();if(page==epoch)next.accept(v);});
   }catch(Exception|LinkageError|OutOfMemoryError e){
    android.util.Log.w("GuWen",label+" "+e.getClass().getSimpleName());
    runOnUiThread(()->{if(isDestroyed())return;d.dismiss();if(page==epoch)dialog().setMessage(problem).setPositiveButton("知道了",null).show();});
   }
  });
 }
 static final int SAVE_SOURCE=14;
 static final String SOURCE_FILE="GuWen-Android.zip";
 boolean hasSource(){
  try(InputStream in=getAssets().open(SOURCE_FILE)){return true;}catch(IOException e){return false;}
 }
 void saveSource(){
  open(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/zip")
   .putExtra(Intent.EXTRA_TITLE,"GuWen-Android-"+BuildConfig.VERSION_NAME+".zip"),SAVE_SOURCE);
 }
 void resources(){
  begin("离线资源",-1);
  para(col,"所有课文和题库都已内置。只有识别手写或照片时需要额外的文字识别资源，下载或导入一次即可离线使用。",15,soft,11);
  boolean ok=packs.ready();
  LinearLayout c=card(col,10);txt(c,Packs.title+(ok?"    ✓ 已安装":""),17,ink,true,0);
  txt(c,Packs.note,14,soft,false,6);
  if(ok)button(c,"移除此资源",false,()->ask("移除资源","之后可以重新安装，学习记录会保留。","移除",()->{packs.remove();refresh();}));
  else button(c,"下载文字识别资源",true,()->download(this::refresh));
  button(col,"从手机导入资源包",false,()->open(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),10));
  para(col,"模型来自 Hugging Face 的 PaddlePaddle 仓库。导入时选择配套 ZIP，无需解压。安装前会核对大小和 SHA-256。",14,soft,15);
  if(packs.hasRetired()){
   heading("旧版资源");
   para(col,"检测到旧版本下载的声音模型，本版已不再使用。可以清理这些文件，腾出手机空间。",15,soft,8);
   button(col,"清理旧版资源",false,()->ask("清理旧版资源？","仅移除应用内已停用的声音模型。文字识别资源、学习记录和手机上的原始 ZIP 都会保留。","清理",()->
    busy("正在清理…",p->{packs.removeRetired();return true;},v->{refresh();notifyUser("旧版资源已清理");},"部分旧文件未能清理，请稍后重试。")));
  }
 }
 void download(Runnable next){
  busy("正在连接资源站…",p->{packs.fetch(p);return true;},v->{notifyUser("安装完成");next.run();},"资源下载或校验未完成。请检查网络或可用空间，也可从“离线资源”导入配套 ZIP。");
 }
 void need(Runnable action){
  if(packs.ready()){action.run();return;}
  dialog().setTitle("需要文字识别资源").setMessage(Packs.note+"\n只需安装一次，之后可离线使用。")
   .setNegativeButton("取消",null).setNeutralButton("资源管理",(d,i)->push(this::resources)).setPositiveButton("下载",(d,i)->download(action)).show();
 }
 void config(){
  begin("联网增强",-1);heading("自定义 AI 接口");
  para(col,"可选。使用兼容 Chat Completions 的 HTTPS 完整地址。模型需支持图片输入，服务商可能收费。密钥在本机加密保存。",15,soft,9);
  LinearLayout c=card(col,12);txt(c,"接口地址",14,ink,true,0);
  EditText url=edit(c,"https://…/v1/chat/completions",db.getString("endpoint",""),1);url.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);
  txt(c,"模型名称",14,ink,true,14);EditText model=edit(c,"填写服务商提供的模型名称",db.getString("model",""),1);
  txt(c,"API 密钥",14,ink,true,14);EditText token=edit(c,db.contains("cipher")?"已保存，留空沿用原密钥":"输入密钥","",1);token.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
  Consumer<Boolean> save=test->{
   try{
    cloud.save(url.getText().toString().trim(),model.getText().toString().trim(),token.getText().toString().trim());token.setText("");token.setHint("已保存");dismissKeyboard();
    if(test)busy("发送测试文本…",p->cloud.request(null),v->notifyUser(v.isEmpty()?"返回为空":"连接成功"),"测试失败，请检查地址、模型名称、网络及密钥。");
    else notifyUser("已保存，默认仍使用本地识别");
   }catch(Exception e){notifyUser("请核对 HTTPS 地址、模型名称和密钥。更改地址需重新输入密钥。");}
  };
  pair(c,"保存",()->save.accept(false),"保存并测试",()->save.accept(true));
  para(col,"测试只发送一条要求回复 OK 的文字。联网识别前会单独询问，不发送题库、参考答案或学习记录。翻译始终由你自评。",14,soft,13);
  button(col,"清除接口配置",false,()->ask("清除配置","移除本机保存的地址、模型和密钥。","清除",()->{db.edit().remove("endpoint").remove("model").remove("cipher").remove("iv").apply();now.run();}));
 }
 void open(Intent intent,int code){
  try{startActivityForResult(intent,code);}catch(Exception e){notifyUser("设备上没有可用的相机或文件选择器");}
 }
 void photo(Consumer<String> fill){
  dismissKeyboard();
  choose("横排文字，尽量拍正并只保留答案",new String[]{"调用相机","从相册或文件中选择"},i->{
   pending=fill;pendingPage=epoch;
   if(i==0){
    Photo.file(this).delete();
    Intent camera=new Intent(MediaStore.ACTION_IMAGE_CAPTURE).putExtra(MediaStore.EXTRA_OUTPUT,Photo.URI).addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_READ_URI_PERMISSION);
    camera.setClipData(ClipData.newRawUri("capture",Photo.URI));open(camera,11);
   }else open(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"),12);
  });
 }
 @Override protected void onActivityResult(int code,int status,Intent data){
  super.onActivityResult(code,status,data);
  if(code==11)revokeUriPermission(Photo.URI,Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
  if(status!=RESULT_OK){if(code==11)Photo.file(this).delete();return;}
  Uri u=data==null?null:data.getData();
  if(code==SAVE_SOURCE&&u!=null){
   busy("正在保存源码…",p->{
    // Truncate an existing destination so a shorter ZIP leaves no stale directory at the end.
    try(InputStream in=getAssets().open(SOURCE_FILE);OutputStream out=getContentResolver().openOutputStream(u,"wt")){
     if(out==null)throw new IOException();byte[] buf=new byte[32768];int len;
     while((len=in.read(buf))!=-1)out.write(buf,0,len);
    }return true;
   },v->notifyUser("已保存本版本源码"),"保存失败，请选择可写入的文件夹并检查剩余空间。");return;
  }
  if(code==10&&u!=null){
   busy("检查资源包…",p->{packs.importAll(u,p);return true;},v->{refresh();notifyUser("全部资源已就绪");},"请确认选中配套的完整资源 ZIP，并留出足够空间。");return;
  }
  if(pending==null||pendingPage!=epoch||code!=11&&code!=12)return;
  Consumer<String> fill=pending;pending=null;
  busy("读取图片…",p->{
   try{
    ImageDecoder.Source src=code==11?ImageDecoder.createSource(Photo.file(this)):ImageDecoder.createSource(getContentResolver(),u);
    return ImageDecoder.decodeBitmap(src,(d,info,source)->{
     d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);int w=info.getSize().getWidth(),h=info.getSize().getHeight();
     float scale=Math.min(1,1600f/Math.max(w,h));d.setTargetSize(Math.max(1,(int)(w*scale)),Math.max(1,(int)(h*scale)));
    });
   }finally{if(code==11)Photo.file(this).delete();}
  },pic->recognize(pic,false,fill),"未能打开图片，请重新选择。");
 }
 void hand(Consumer<String> fill){
  dismissKeyboard();LinearLayout pad=tile(bg,12);
  txt(pad,"分行横写，较长答案可分次追加",14,soft,false,0);
  Ink v=new Ink(this);pad.addView(v,lp(F,Math.min(dp(290),getResources().getDisplayMetrics().heightPixels/2)));
  LinearLayout r=row(pad,0);
  flex(r,link("撤销一笔",()->{if(!v.strokes.isEmpty())v.strokes.remove(v.strokes.size()-1);v.invalidate();}),0);
  flex(r,link("清空",()->{v.strokes.clear();v.invalidate();}),0);
  AlertDialog d=dialog().setView(pad).setNegativeButton("取消",null).setPositiveButton("识别",null).show();
  d.getButton(-1).setOnClickListener(x->{if(v.strokes.isEmpty()){notifyUser("请先书写");return;}recognize(v.snapshot(),true,result->{d.dismiss();fill.accept(result);});});
 }
 void recognize(Bitmap pic,boolean writing,Consumer<String> fill){
  Consumer<String> check=result->{
   LinearLayout pad=tile(bg,16);txt(pad,"核对识别文字",19,ink,true,0);
   para(pad,result.isEmpty()?"未识别出文字，可以手动补上或取消重试。":"请核对识别结果并修正错字。确认后追加到作答区，提交时才批改。",14,soft,8);
   EditText input=edit(pad,"填写识别内容",result,3);
   dialog().setView(pad).setNegativeButton("取消",null).setPositiveButton("确认填入",(d,i)->fill.accept(input.getText().toString().trim())).show();
  };
  Runnable local=()->need(()->busy("本地识别中…",p->Engine.ocr(packs,pic,writing),check,"识别未完成。请缩短输入，或检查离线资源。"));
  if(!db.contains("endpoint")){local.run();return;}
  choose("本次识别方式",new String[]{"本地识别","联网识别"},i->{
   if(i==0)local.run();
   else ask("发送本次图片？","将发送至 "+db.getString("endpoint","")+"。请确保其中没有个人隐私。服务商可能保存内容或收费。","确认发送",()->busy("正在联网识别…",p->cloud.request(pic),check,"请求失败，请检查模型是否支持相应的输入、地址和网络。"));
  });
 }
}
