package ir.sahebzaman.autoservice;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.telephony.SmsManager;
import android.widget.Toast;
import android.os.Build;
import java.util.ArrayList;

public class ReminderReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        String phone = intent.getStringExtra("phone");
        String message = intent.getStringExtra("message");
        if (phone == null || message == null) return;
        if (Build.VERSION.SDK_INT >= 23 && context.checkSelfPermission(Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) return;
        try {
            SmsManager sms = context.getSystemService(SmsManager.class);
            ArrayList<String> parts = sms.divideMessage(message);
            sms.sendMultipartTextMessage(phone, null, parts, null, null);
        } catch (Exception e) { Toast.makeText(context, "ارسال پیامک یادآوری انجام نشد", Toast.LENGTH_LONG).show(); }
    }
}
