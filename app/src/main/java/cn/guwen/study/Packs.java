// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0
// Copyright (c) 2026 jubenwei
package cn.guwen.study;
import android.content.*;
import android.net.Uri;
import java.io.*;
import java.net.*;
import java.security.*;
import java.util.zip.*;
import java.util.function.*;
import org.json.*;

final class Packs {
 final Context ctx;final File dir;final String[] name=new String[2],url=new String[2],sum=new String[2];final long[] size=new long[2];
 static final String title="手写与拍照识别";
 static final String note="约 21 MB  ·  PP-OCRv5";
 Packs(Context c){
  ctx=c;dir=new File(c.getFilesDir(),"models");dir.mkdirs();
  try{JSONArray arr=new JSONArray(Study.read(c,"models.json"));
   for(int i=0;i<2;i++){JSONArray a=arr.getJSONArray(i);name[i]=a.getString(0);url[i]=a.getString(1);size[i]=a.getLong(2);sum[i]=a.getString(3);}
  }catch(Exception e){throw new IllegalStateException(e);}
 }
 File file(int i){return new File(dir,name[i]);}
 boolean installed(int i){return file(i).length()==size[i];}
 boolean ready(){return installed(0)&&installed(1);}
 void install(int i,InputStream in,Consumer<String> progress)throws Exception{
  File tmp=new File(dir,name[i]+".part");
  try{
   MessageDigest md=MessageDigest.getInstance("SHA-256");byte[] b=new byte[65536];long n=0;
   try(FileOutputStream out=new FileOutputStream(tmp)){
    int len,prev=-1;while((len=in.read(b))!=-1){
     n+=len;if(n>size[i]||Thread.interrupted())throw new IOException();
     out.write(b,0,len);md.update(b,0,len);
     int pc=(int)(n*100/size[i]);if(pc!=prev){prev=pc;progress.accept(name[i]+"   "+pc+"%");}
    }
   }
   if(n!=size[i]||!new java.math.BigInteger(sum[i],16).equals(new java.math.BigInteger(1,md.digest())))throw new IOException("校验失败");
   if(!tmp.renameTo(file(i)))throw new IOException();
  }finally{tmp.delete();}
 }
 void fetch(Consumer<String> p)throws Exception{
  for(int i=0;i<2;i++)if(!installed(i)){
   HttpURLConnection c=(HttpURLConnection)new URL(url[i]).openConnection();c.setReadTimeout(45000);c.setConnectTimeout(20000);
   try(InputStream in=new BufferedInputStream(c.getInputStream())){install(i,in,p);}finally{c.disconnect();}
  }
 }
 void importAll(Uri uri,Consumer<String> p)throws Exception{
  try(ZipInputStream z=new ZipInputStream(new BufferedInputStream(ctx.getContentResolver().openInputStream(uri)))){
   ZipEntry entry;boolean[] seen=new boolean[2];
   long extra=0;byte[] skip=new byte[65536];
   while((entry=z.getNextEntry())!=null){
    if(entry.getName().equals("LICENSES.txt")){for(int n=0;z.read()!=-1;n++)if(n>100000)throw new IOException();continue;}
    int ix=java.util.Arrays.asList(name).indexOf(entry.getName());
    if(ix<0){
     // Accept older bundles, but never install their other models.
     int n;while((n=z.read(skip))!=-1){extra+=n;if(extra>100L*1024*1024)throw new IOException();}
     continue;
    }
    if(seen[ix])throw new IOException();seen[ix]=true;install(ix,z,p);
   }
   for(boolean v:seen)if(!v)throw new IOException();
  }
 }
 void remove(){file(0).delete();file(1).delete();}
 // Only used to offer cleanup of old, app-private downloads after an upgrade.
 private static final String[] RETIRED={"voice.zip","voice.onnx","voice.zip.part","voice.onnx.part","vosk-model-small-cn-0.22"};
 boolean hasRetired(){
  for(String path:RETIRED)if(new File(dir,path).exists())return true;
  return false;
 }
 void removeRetired()throws IOException{
  for(String path:RETIRED){
   java.nio.file.Path target=dir.toPath().resolve(path);
   if(!java.nio.file.Files.exists(target))continue;
   // Files.walk does not follow symbolic links.
   try(var paths=java.nio.file.Files.walk(target)){
    var entries=paths.sorted(java.util.Comparator.reverseOrder()).iterator();
    while(entries.hasNext())java.nio.file.Files.deleteIfExists(entries.next());
   }
  }
 }
}
