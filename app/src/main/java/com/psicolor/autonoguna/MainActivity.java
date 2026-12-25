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
 web.addJavascriptInterface(new NativeMic(),"NativeMic");
 web.setWebViewClient(new WebViewClient(){@Override public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){return loader.shouldInterceptRequest(r.getUrl());} @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return ! "appassets.androidplatform.net".equals(r.getUrl().getHost());}});
 web.setWebChromeClient(new WebChromeClient(){
 @Override public void onPermissionRequest(PermissionRequest r){runOnUiThread(()->{if(!("https".equals(r.getOrigin().getScheme()) && "appassets.androidplatform.net".equals(r.getOrigin().getHost()) && (r.getOrigin().getPort()==-1 || r.getOrigin().getPort()==443))||!java.util.Arrays.asList(r.getResources()).contains(PermissionRequest.RESOURCE_AUDIO_CAPTURE)){r.deny();return;} if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED)r.grant(new String[]{PermissionRequest.RESOURCE_AUDIO_CAPTURE});else{if(pending!=null)pending.deny();pending=r;requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},7);}});}
 @Override public void onPermissionRequestCanceled(PermissionRequest r){if(pending==r)pending=null;}
 @Override public boolean onShowFileChooser(WebView w,ValueCallback<Uri[]> c,FileChooserParams p){if(picker!=null)picker.onReceiveValue(null);picker=c;try{startActivityForResult(p.createIntent(),8);return true;}catch(Exception e){picker=null;c.onReceiveValue(null);return true;}}
 });web.loadUrl("https://appassets.androidplatform.net/assets/index.html");}
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==9){if(g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)startNative();else emit("Permiso de Android denegado",0,false);return;}if(r==7&&pending!=null){if(g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)pending.grant(new String[]{PermissionRequest.RESOURCE_AUDIO_CAPTURE});else pending.deny();pending=null;}}
 @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r==8&&picker!=null){picker.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(c,d));picker=null;}}
 @Override protected void onPause(){stopNative();if(web!=null)web.evaluateJavascript("if(typeof stop==='function')stop()",null);super.onPause();}
 @Override protected void onDestroy(){stopNative();if(pending!=null){pending.deny();pending=null;}if(web!=null)web.destroy();super.onDestroy();}

 private volatile boolean recording=false;
 private Thread worker;
 private class NativeMic {
 @JavascriptInterface public void start(){runOnUiThread(()->{if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},9);else startNative();});}
 @JavascriptInterface public void stop(){runOnUiThread(()->stopNative());}
 }
 private void emit(String status,double level,boolean active){runOnUiThread(()->{if(web!=null&&!isDestroyed())web.evaluateJavascript("if(window.nativeAudio)window.nativeAudio("+org.json.JSONObject.quote(status)+","+level+","+active+")",null);});}
 private void stopNative(){recording=false;}
 private void startNative(){if(worker!=null&&worker.isAlive()){emit("Espera a que termine la captura anterior.",0,false);return;}recording=true;worker=new Thread(()->{
 android.media.AudioRecord rec=null;
 try{int rate=16000;int min=android.media.AudioRecord.getMinBufferSize(rate,16,2);if(min<=0)throw new IllegalStateException("Formato de audio no disponible");
 rec=new android.media.AudioRecord(android.media.MediaRecorder.AudioSource.MIC,rate,16,2,Math.max(min,6400));
 if(rec.getState()!=android.media.AudioRecord.STATE_INITIALIZED)throw new IllegalStateException("No se pudo inicializar el micrófono");
 rec.startRecording();short[] buf=new short[1600];while(recording){int n=rec.read(buf,0,buf.length);if(n<0)throw new IllegalStateException("Error de lectura "+n);if(n>0&&recording){double sum=0;for(int i=0;i<n;i++)sum+=(double)buf[i]*buf[i];emit("Micrófono nativo activo. Traducción de voz pendiente.",Math.min(1,Math.sqrt(sum/n)/8192),true);}}
 }catch(Exception e){emit("Error de audio: "+e.getMessage(),0,false);}finally{recording=false;if(rec!=null){try{rec.stop();}catch(Exception ignored){}rec.release();}emit("Captura finalizada.",0,false);}
 });worker.start();}
}
