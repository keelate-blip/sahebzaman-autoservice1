package ir.sahebzaman.autoservice;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.net.Uri;
import android.graphics.pdf.PdfDocument;
import android.view.View;
import android.webkit.WebViewClient;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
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
import android.graphics.Color;
import android.view.Window;
import android.view.WindowManager;
import java.util.ArrayList;

public class MainActivity extends Activity {
  private WebView web;
  private static final int SMS_PERMISSION_REQUEST = 71;

  @Override public void onCreate(Bundle b) {
    super.onCreate(b);
    getWindow().setStatusBarColor(Color.rgb(11,53,46));
    getWindow().setNavigationBarColor(Color.rgb(11,53,46));
    web = new WebView(this);
    web.setBackgroundColor(Color.rgb(244,247,246));
    web.getSettings().setJavaScriptEnabled(true);
    web.getSettings().setDomStorageEnabled(true);
    web.getSettings().setAllowFileAccess(true);
    web.getSettings().setAllowContentAccess(true);
    if (Build.VERSION.SDK_INT >= 26) web.getSettings().setSafeBrowsingEnabled(true);
    web.setWebViewClient(new WebViewClient());
    web.setWebChromeClient(new WebChromeClient());
    web.addJavascriptInterface(new Bridge(this), "AndroidBridge");
    setContentView(web);
    web.loadUrl("file:///android_asset/index.html");
  }


  private void createAndShareInvoicePdf(String html, String fileName) {
    final WebView pdfWeb = new WebView(this);
    pdfWeb.getSettings().setJavaScriptEnabled(false);
    pdfWeb.getSettings().setDomStorageEnabled(false);
    pdfWeb.getSettings().setDefaultTextEncodingName("UTF-8");
    pdfWeb.setBackgroundColor(Color.WHITE);
    pdfWeb.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
    pdfWeb.setVisibility(View.VISIBLE);
    pdfWeb.setWebViewClient(new WebViewClient() {
      @Override public void onPageFinished(WebView view, String url) {
        pdfWeb.postDelayed(() -> {
          PdfDocument document = null;
          try {
            float density = getResources().getDisplayMetrics().density;
            final int pageWidthPt = 595, pageHeightPt = 842;
            int widthPx = Math.round(pageWidthPt * density);
            int pageHeightPx = Math.round(pageHeightPt * density);

            pdfWeb.measure(
              View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY),
              View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            );
            int contentHeight = Math.max(
              Math.round(pdfWeb.getContentHeight() * density),
              pdfWeb.getMeasuredHeight()
            );
            if (contentHeight <= 0) throw new java.io.IOException("محتوای فاکتور بارگذاری نشد؛ دوباره تلاش کنید");
            contentHeight = Math.max(contentHeight, Math.round(300 * density));
            pdfWeb.layout(0, 0, widthPx, contentHeight);
            pdfWeb.invalidate();
            pdfWeb.requestLayout();

            java.io.File dir = new java.io.File(getCacheDir(), "invoices");
            if (!dir.exists() && !dir.mkdirs()) throw new java.io.IOException("ساخت پوشه فاکتور ممکن نشد");
            java.io.File pdf = new java.io.File(dir, "invoice.pdf");
            document = new PdfDocument();
            int pageCount = Math.max(1, (int)Math.ceil((double)contentHeight / pageHeightPx));

            for (int pageNo = 0; pageNo < pageCount; pageNo++) {
              PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(pageWidthPt, pageHeightPt, pageNo + 1).create();
              PdfDocument.Page page = document.startPage(info);
              android.graphics.Canvas canvas = page.getCanvas();
              canvas.save();
              canvas.scale(1f / density, 1f / density);
              canvas.translate(0, -pageNo * pageHeightPx);
              canvas.clipRect(0, pageNo * pageHeightPx, widthPx, (pageNo + 1) * pageHeightPx);
              pdfWeb.draw(canvas);
              canvas.restore();
              document.finishPage(page);
            }

            try (java.io.FileOutputStream output = new java.io.FileOutputStream(pdf)) {
              document.writeTo(output);
              output.flush();
            }
            document.close();
            document = null;
            pdfWeb.destroy();
            sharePdfFile();
          } catch (Exception e) {
            if (document != null) document.close();
            pdfWeb.destroy();
            toast("ساخت PDF ناموفق بود: " + e.getMessage());
          }
        }, 900);
      }
    });
    String safeHtml = (html == null ? "" : html);
    if (!safeHtml.contains("<html")) throw new IllegalArgumentException("ساختار فاکتور HTML معتبر نیست");
    pdfWeb.loadDataWithBaseURL("file:///android_asset/", safeHtml, "text/html", "UTF-8", null);
  }

  private void sharePdfFile() {
    try {
      Uri uri = Uri.parse("content://" + getPackageName() + ".invoicefiles/invoice.pdf");
      Intent send = new Intent(Intent.ACTION_SEND);
      send.setType("application/pdf");
      send.putExtra(Intent.EXTRA_STREAM, uri);
      send.setClipData(android.content.ClipData.newUri(getContentResolver(), "فاکتور PDF", uri));
      send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
      startActivity(Intent.createChooser(send, "ارسال فاکتور PDF مهرشده"));
    } catch (Exception e) { toast("اشتراک‌گذاری PDF ناموفق بود: " + e.getMessage()); }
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


    @JavascriptInterface public void shareText(String text) {
      activity.runOnUiThread(() -> {
        try {
          Intent send = new Intent(Intent.ACTION_SEND);
          send.setType("text/plain");
          send.putExtra(Intent.EXTRA_SUBJECT, "فاکتور اتوسرویس صاحب الزمان");
          send.putExtra(Intent.EXTRA_TEXT, text == null ? "" : text);
          activity.startActivity(Intent.createChooser(send, "ارسال فاکتور با پیام‌رسان"));
        } catch (Exception e) { activity.toast("باز کردن منوی اشتراک‌گذاری ناموفق بود."); }
      });
    }

    @JavascriptInterface public void shareInvoicePdf(String html, String fileName) {
      activity.runOnUiThread(() -> activity.createAndShareInvoicePdf(html == null ? "" : html, fileName));
    }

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
      try {
        if (phone == null || phone.trim().isEmpty() || message == null || message.trim().isEmpty() || date == null) {
          activity.toast("اطلاعات یادآوری کامل نیست."); return;
        }
        Date due = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(date);
        if (due == null) { activity.toast("تاریخ یادآوری معتبر نیست."); return; }
        Calendar cal = Calendar.getInstance();
        cal.setTime(due); cal.set(Calendar.HOUR_OF_DAY, 9); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0);
        if (cal.getTimeInMillis() <= System.currentTimeMillis()) { activity.toast("تاریخ یادآوری گذشته است؛ تاریخ آینده انتخاب کنید."); return; }
        Intent intent = new Intent(activity, ReminderReceiver.class);
        intent.putExtra("phone", phone.trim()); intent.putExtra("message", message);
        int requestId = (int)(id == null ? System.currentTimeMillis() : id.hashCode());
        PendingIntent pi = PendingIntent.getBroadcast(activity, requestId, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        AlarmManager alarms = (AlarmManager) activity.getSystemService(Context.ALARM_SERVICE);
        if (alarms != null) { alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), pi); activity.toast("یادآوری پیامکی برای ساعت ۹ صبح تاریخ انتخاب‌شده تنظیم شد."); }
      } catch (Exception e) { activity.toast("تنظیم یادآوری انجام نشد: " + e.getMessage()); }
    }
  }
}