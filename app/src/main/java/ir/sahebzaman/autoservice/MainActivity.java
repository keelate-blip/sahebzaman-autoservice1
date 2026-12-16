package ir.sahebzaman.autoservice;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.telephony.SmsManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import java.util.ArrayList;

public class MainActivity extends Activity {
  private WebView web;
  public void onCreate(Bundle b) {
    super.onCreate(b);
    web = new WebView(this);
    web.getSettings().setJavaScriptEnabled(true);
    web.getSettings().setDomStorageEnabled(true);
    web.setWebViewClient(new WebViewClient());
    web.setWebChromeClient(new WebChromeClient());
    web.addJavascriptInterface(new Bridge(this), "AndroidBridge");
    setContentView(web);
    web.loadUrl("file:///android_asset/index.html");
    if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED)
      requestPermissions(new String[]{Manifest.permission.SEND_SMS}, 71);
  }
  @Override public void onBackPressed() { if (web != null && web.canGoBack()) web.goBack(); else super.onBackPressed(); }
  public static class Bridge {
    private final Context c;
    Bridge(Context x) { c=x.getApplicationContext(); }
    @JavascriptInterface public boolean hasSmsPermission() { return c.checkSelfPermission(Manifest.permission.SEND_SMS)==PackageManager.PERMISSION_GRANTED; }
    @JavascriptInterface public void sendSms(String phone, String message) {
      try {
        if (phone==null || phone.trim().isEmpty() || message==null) { toast("شماره یا متن پیامک خالی است"); return; }
        if (c.checkSelfPermission(Manifest.permission.SEND_SMS)!=PackageManager.PERMISSION_GRANTED) { toast("مجوز پیامک را از تنظیمات برنامه فعال کنید"); return; }
        SmsManager sms = SmsManager.getDefault();
        ArrayList<String> parts=sms.divideMessage(message);
        sms.sendMultipartTextMessage(phone.trim(), null, parts, null, null);
        toast("درخواست ارسال پیامک به سیم‌کارت پیش‌فرض ثبت شد");
      } catch (Exception e) { toast("ارسال پیامک انجام نشد: "+e.getMessage()); }
    }
    private void toast(String s) { android.os.Handler h=new android.os.Handler(c.getMainLooper()); h.post(()->Toast.makeText(c,s,Toast.LENGTH_LONG).show()); }
    @JavascriptInterface public void scheduleReminder(String id, String phone, String date, String message) { toast("یادآوری در نسخه بعدی فعال می‌شود؛ فعلاً از بخش یادآوری پیامک را ارسال کنید"); }
  }
}
