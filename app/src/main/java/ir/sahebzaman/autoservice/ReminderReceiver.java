package ir.sahebzaman.autoservice;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.Manifest;
import android.telephony.SmsManager;
import android.widget.Toast;
public class ReminderReceiver extends BroadcastReceiver {
 @Override public void onReceive(Context c, Intent i) {
  String phone=i.getStringExtra("phone"), msg=i.getStringExtra("message");
  try { if(c.checkSelfPermission(Manifest.permission.SEND_SMS)!=PackageManager.PERMISSION_GRANTED) return; SmsManager.getDefault().sendTextMessage(phone,null,msg,null,null); }
  catch(Exception e) { Toast.makeText(c,"ارسال پیامک یادآوری ناموفق بود",Toast.LENGTH_LONG).show(); }
 }
}
