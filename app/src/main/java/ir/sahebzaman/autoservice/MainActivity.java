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
  private static final int SMS_PERMISSION_REQUEST = 71;

  @Override public void onCreate(Bundle b) {
    super.onCreate(b);
    web = new WebView(this);
    web.getSettings().setJavaScriptEnabled(true);
    web.getSettings().setDomStorageEnabled(true);
    web.setWebViewClient(new WebViewClient());
    web.setWebChromeClient(new WebChromeClient());
    web.addJavascriptInterface(new Bridge(this), "AndroidBridge");
    setContentView(web);
    web.loadUrl("file:///android_asset/index.html");
  }

  private boolean smsPermissionGranted() {
    return Build.VERSION.SDK_INT < 23 ||
      checkSelfPermission(Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED;
  }

  private void askSmsPermission() {
    if (Build.VERSION.SDK_INT >= 23 && !smsPermissionGranted()) {
      requestPermissions(new String[]{Manifest.permission.SEND_SMS}, SMS_PERMISSION_REQUEST);
    } else {
      toast("مجوز ارسال پیامک فعال است.");
    }
  }

  @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
    super.onRequestPermissionsResult(requestCode, permissions, results);
    if (requestCode == SMS_PERMISSION_REQUEST) {
      if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) {
        toast("مجوز پیامک فعال شد. دوباره دکمه ارسال را بزنید.");
        if (web != null) web.evaluateJavascript("window.onSmsPermissionResult && window.onSmsPermissionResult(true)", null);
      } else {
        toast("مجوز پیامک داده نشد. از تنظیمات برنامه، دسترسی پیامک را فعال کنید.");
        if (web != null) web.evaluateJavascript("window.onSmsPermissionResult && window.onSmsPermissionResult(false)", null);
      }
    }
  }

  private void toast(String message) {
    Toast.makeText(this, message, Toast.LENGTH_LONG).show();
  }

  @Override public void onBackPressed() {
    if (web != null && web.canGoBack()) web.goBack(); else super.onBackPressed();
  }

  public class Bridge {
    private final MainActivity activity;
    Bridge(MainActivity x) { activity = x; }

    @JavascriptInterface public boolean hasSmsPermission() {
      return activity.smsPermissionGranted();
    }

    @JavascriptInterface public void requestSmsPermission() {
      activity.runOnUiThread(() -> activity.askSmsPermission());
    }

    @JavascriptInterface public void sendSms(String phone, String message) {
      activity.runOnUiThread(() -> {
        try {
          if (phone == null || phone.trim().isEmpty() || message == null || message.trim().isEmpty()) {
            activity.toast("شماره موبایل و متن پیامک را وارد کنید.");
            return;
          }
          if (!activity.smsPermissionGranted()) {
            activity.toast("ابتدا مجوز پیامک را تأیید کنید؛ سپس دوباره ارسال را بزنید.");
            activity.askSmsPermission();
            return;
          }
          SmsManager manager;
          if (Build.VERSION.SDK_INT >= 31) {
            manager = activity.getSystemService(SmsManager.class);
            if (manager == null) manager = SmsManager.getDefault();
          } else {
            manager = SmsManager.getDefault();
          }
          ArrayList<String> parts = manager.divideMessage(message);
          manager.sendMultipartTextMessage(phone.trim(), null, parts, null, null);
          activity.toast("درخواست ارسال پیامک با سیم‌کارت پیش‌فرض ثبت شد.");
        } catch (Exception e) {
          activity.toast("ارسال پیامک ناموفق بود: " + e.getMessage());
        }
      });
    }

    @JavascriptInterface public void scheduleReminder(String id, String phone, String date, String message) {
      activity.toast("یادآوری زمان‌بندی‌شده هنوز فعال نیست؛ در تاریخ یادآوری از بخش پیامک ارسال کنید.");
    }
  }
}