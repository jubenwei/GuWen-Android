// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0
// Copyright (c) 2026 jubenwei
package cn.guwen.study;
import android.content.*;
import android.database.*;
import android.os.*;
import android.net.Uri;
import java.io.*;

public final class Photo extends ContentProvider {
 static final Uri URI=Uri.parse("content://cn.guwen.study.photo/capture.jpg");
 static File file(Context c){return new File(c.getCacheDir(),"capture.jpg");}
 public boolean onCreate(){return true;}
 public String getType(Uri uri){return URI.equals(uri)?"image/jpeg":null;}
 public ParcelFileDescriptor openFile(Uri u,String mode)throws FileNotFoundException{
  if(!URI.equals(u))throw new FileNotFoundException();
  return ParcelFileDescriptor.open(file(getContext()),ParcelFileDescriptor.parseMode(mode));
 }
 public Cursor query(Uri u,String[] a,String b,String[] c,String d){
  if(!URI.equals(u))return null;
  MatrixCursor cursor=new MatrixCursor(new String[]{"_display_name","_size"});
  cursor.addRow(new Object[]{"capture.jpg",file(getContext()).length()});return cursor;
 }
 public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
 public int update(Uri u,ContentValues v,String a,String[] b){throw new UnsupportedOperationException();}
 public int delete(Uri u,String a,String[] b){throw new UnsupportedOperationException();}
}
