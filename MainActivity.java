package ir.sahebzaman.autoservice;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.Locale;

public class MainActivity extends Activity {
    private WebView web;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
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
    @Override public void onBackPressed() { if (web.canGoBack()) web.goBack(); else super.onBackPressed(); }

    public static class Bridge {
        private final Context c;
        Bridge(Context context) { c = context.getApplicationContext(); }
        @JavascriptInterface public void scheduleReminder(String id, String phone, String date, String message) {
            try {
                java.util.Date when = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(date);
                if (when == null) return;
                java.util.Calendar cal = java.util.Calendar.getInstance();
                cal.setTime(when); cal.set(java.util.Calendar.HOUR_OF_DAY, 10); cal.set(java.util.Calendar.MINUTE, 0); cal.set(java.util.Calendar.SECOND, 0);
                if (cal.getTimeInMillis() <= System.currentTimeMillis()) return;
                Intent i = new Intent(c, ReminderReceiver.class).putExtra("phone", phone).putExtra("message", message);
                int request = id.hashCode() & 0x7fffffff;
                PendingIntent pi = PendingIntent.getBroadcast(c, request, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                AlarmManager am = (AlarmManager)c.getSystemService(ALARM_SERVICE);
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), pi);
                Toast.makeText(c, "یادآوری پیامک برای ساعت ۱۰ صبح ثبت شد", Toast.LENGTH_LONG).show();
            } catch (Exception e) { Toast.makeText(c, "ثبت یادآوری ناموفق بود", Toast.LENGTH_LONG).show(); }
        }
    }
}
