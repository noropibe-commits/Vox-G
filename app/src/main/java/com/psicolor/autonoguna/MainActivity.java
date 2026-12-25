package com.psicolor.autonoguna;
import android.Manifest;
import android.app.Activity;
import android.os.Bundle;
import android.content.pm.PackageManager;
import android.webkit.*;
import androidx.webkit.WebViewAssetLoader;
import android.net.Uri;
import android.content.Intent;
public class MainActivity extends Activity {
 WebView web; PermissionRequest pending; ValueCallback<Uri[]> picker;
 @Override public void onCreate(Bundle b){super.onCreate(b);
 web=new WebView(this); setContentView(web); web.getSettings().setJavaScriptEnabled(true);web.getSettings().setDomStorageEnabled(true);web.getSettings().setAllowFileAccess(false);
 WebViewAssetLoader loader=new WebViewAssetLoader.Builder().addPathHandler("/assets/",new WebViewAssetLoader.AssetsPathHandler(this)).build();
 web.setWebViewClient(new WebViewClient(){@Override public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){return loader.shouldInterceptRequest(r.getUrl());} @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return ! "appassets.androidplatform.net".equals(r.getUrl().getHost());}});
 web.setWebChromeClient(new WebChromeClient(){
 @Override public void onPermissionRequest(PermissionRequest r){runOnUiThread(()->{if(!("https".equals(r.getOrigin().getScheme()) && "appassets.androidplatform.net".equals(r.getOrigin().getHost()) && (r.getOrigin().getPort()==-1 || r.getOrigin().getPort()==443))||!java.util.Arrays.asList(r.getResources()).contains(PermissionRequest.RESOURCE_AUDIO_CAPTURE)){r.deny();return;} if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED)r.grant(new String[]{PermissionRequest.RESOURCE_AUDIO_CAPTURE});else{if(pending!=null)pending.deny();pending=r;requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},7);}});}
 @Override public void onPermissionRequestCanceled(PermissionRequest r){if(pending==r)pending=null;}
 @Override public boolean onShowFileChooser(WebView w,ValueCallback<Uri[]> c,FileChooserParams p){if(picker!=null)picker.onReceiveValue(null);picker=c;try{startActivityForResult(p.createIntent(),8);return true;}catch(Exception e){picker=null;c.onReceiveValue(null);return true;}}
 });web.loadUrl("https://appassets.androidplatform.net/assets/index.html");}
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==7&&pending!=null){if(g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)pending.grant(new String[]{PermissionRequest.RESOURCE_AUDIO_CAPTURE});else pending.deny();pending=null;}}
 @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r==8&&picker!=null){picker.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(c,d));picker=null;}}
 @Override protected void onPause(){if(web!=null)web.evaluateJavascript("if(typeof stop==='function')stop()",null);super.onPause();}
 @Override protected void onDestroy(){if(pending!=null){pending.deny();pending=null;}if(web!=null)web.destroy();super.onDestroy();}
}