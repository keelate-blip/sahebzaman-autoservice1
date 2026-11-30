package ir.sahebzaman.autoservice;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.print.PrintAttributes;
import android.print.PrintManager;
import android.provider.OpenableColumns;
import android.telephony.SmsManager;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.webkit.WebView;
import android.widget.*;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
    private DB db; private LinearLayout list; private int blue=0xFF1769AA, ink=0xFF172B4D;
    private static final int REQ_SMS=71, CREATE_BACKUP=72;
    @Override public void onCreate(Bundle b){super.onCreate(b);db=new DB(this);render();}
    private int dp(int v){return (int)(v*getResources().getDisplayMetrics().density);}
    private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.RIGHT);t.setTypeface(null,bold?Typeface.BOLD:Typeface.NORMAL);return t;}
    private Button btn(String label){Button b=new Button(this);b.setText(label);return b;}
    private void render(){
        ScrollView sc=new ScrollView(this);sc.setBackgroundColor(0xFFF3F6FA);LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(16),dp(18),dp(16),dp(18));root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);sc.addView(root);
        root.addView(text("اتو سرویس صاحب‌الزمان",24,ink,true));root.addView(text("مدیریت مشتری، سرویس، فاکتور و یادآوری",13,0xFF60738A,false));TextView info=text("مدیریت: محمد باقرزاده  |  کاشان، فین بزرگ، جنب هادی ۱۷\n۰۹۱۳۰۷۵۹۹۷۰",12,0xFF60738A,false);info.setPadding(0,dp(8),0,dp(12));root.addView(info);
        Button add=btn("＋ ثبت مشتری و سرویس جدید");add.setOnClickListener(v->addCustomer());root.addView(add);
        LinearLayout actions=new LinearLayout(this);actions.setOrientation(0);Button report=btn("گزارش فروش"),backup=btn("پشتیبان‌گیری");actions.addView(report,new LinearLayout.LayoutParams(0,-2,1));actions.addView(backup,new LinearLayout.LayoutParams(0,-2,1));root.addView(actions);
        report.setOnClickListener(v->showReport());backup.setOnClickListener(v->createBackup());root.addView(text("فهرست مشتریان",18,ink,true));list=new LinearLayout(this);list.setOrientation(1);root.addView(list);setContentView(sc);loadCustomers();
    }
    private EditText field(String hint,int type){EditText e=new EditText(this);e.setSingleLine(true);e.setHint(hint);e.setInputType(type);e.setTextSize(15);e.setGravity(Gravity.RIGHT);return e;}
    private void addCustomer(){
        LinearLayout box=new LinearLayout(this);box.setOrientation(1);EditText name=field("نام مشتری *",InputType.TYPE_CLASS_TEXT),phone=field("شماره موبایل *",InputType.TYPE_CLASS_PHONE),vehicle=field("خودرو / پلاک",InputType.TYPE_CLASS_TEXT),service=field("شرح خدمات (مثلاً تعویض روغن)",InputType.TYPE_CLASS_TEXT),amount=field("مبلغ کل به تومان",InputType.TYPE_CLASS_NUMBER);
        box.addView(name);box.addView(phone);box.addView(vehicle);box.addView(service);box.addView(amount);
        new AlertDialog.Builder(this).setTitle("ثبت مشتری و سرویس").setView(box).setNegativeButton("انصراف",null).setPositiveButton("ذخیره",(d,w)->{
            String n=name.getText().toString().trim(),p=phone.getText().toString().trim();if(n.isEmpty()||p.isEmpty()){toast("نام و شماره موبایل الزامی است");return;}
            long now=System.currentTimeMillis(),amt=parseAmount(amount.getText().toString());ContentValues cv=new ContentValues();cv.put("name",n);cv.put("phone",p);cv.put("vehicle",vehicle.getText().toString().trim());cv.put("service",service.getText().toString().trim());cv.put("amount",amt);cv.put("created",now);long id=db.getWritableDatabase().insert("customers",null,cv);
            loadCustomers();toast("مشتری ذخیره شد");sendOrRequestSms(p,"مشتری عزیز، از مراجعه شما به اتو سرویس صاحب الزمان سپاسگزاریم.");scheduleReminder((int)id,p);
        }).show();
    }
    private long parseAmount(String s){try{return Long.parseLong(s.trim().replace(",","").replace("٬",""));}catch(Exception e){return 0;}}
    private void loadCustomers(){if(list==null)return;list.removeAllViews();Cursor sum=db.getReadableDatabase().rawQuery("SELECT COALESCE(SUM(amount),0),COUNT(*) FROM customers",null);if(sum.moveToFirst())list.addView(text("تعداد: "+sum.getInt(1)+"  |  جمع مبالغ: "+money(sum.getLong(0))+" تومان",14,blue,true));sum.close();
        Cursor c=db.getReadableDatabase().rawQuery("SELECT id,name,phone,vehicle,service,created,amount FROM customers ORDER BY id DESC",null);if(c.getCount()==0)list.addView(text("هنوز مشتری ثبت نشده است.",14,0xFF718096,false));
        while(c.moveToNext()){final int id=c.getInt(0);final String n=c.getString(1),p=c.getString(2),v=c.getString(3),s=c.getString(4);final long a=c.getLong(6),created=c.getLong(5);
            LinearLayout card=new LinearLayout(this);card.setOrientation(1);card.setPadding(dp(12),dp(10),dp(12),dp(10));card.setBackgroundColor(-1);card.addView(text(n,17,ink,true));card.addView(text("موبایل: "+p,13,0xFF53657A,false));card.addView(text("خودرو: "+v,13,0xFF53657A,false));card.addView(text("خدمات: "+s,13,0xFF53657A,false));card.addView(text("مبلغ: "+money(a)+" تومان",13,blue,true));card.addView(text("ثبت: "+new SimpleDateFormat("yyyy/MM/dd",Locale.getDefault()).format(new Date(created)),11,0xFF8795A5,false));
            LinearLayout row=new LinearLayout(this);Button invoice=btn("فاکتور / چاپ"),sms=btn("ارسال یادآوری");row.addView(invoice,new LinearLayout.LayoutParams(0,-2,1));row.addView(sms,new LinearLayout.LayoutParams(0,-2,1));card.addView(row);invoice.setOnClickListener(x->printInvoice(n,p,v,s,a,created,id));sms.setOnClickListener(x->sendOrRequestSms(p,reminderText()));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(8),0,dp(8));list.addView(card,lp);
        }c.close();
    }
    private String money(long a){return String.format(Locale.US,"%,d",a);}
    private String reminderText(){return "مشتری عزیز، سرویس شما نزدیک است. برای انجام سرویس دوره‌ای تشریف بیاورید به اتو سرویس صاحب الزمان.";}
    private void sendOrRequestSms(String phone,String body){if(checkSelfPermission(Manifest.permission.SEND_SMS)!=PackageManager.PERMISSION_GRANTED){pendingPhone=phone;pendingBody=body;requestPermissions(new String[]{Manifest.permission.SEND_SMS},REQ_SMS);return;}try{SmsManager.getDefault().sendTextMessage(phone,null,body,null,null);toast("درخواست ارسال پیامک به سیم‌کارت ثبت شد.");}catch(Exception e){toast("ارسال پیامک انجام نشد: "+e.getMessage());}}
    private String pendingPhone,pendingBody;
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){super.onRequestPermissionsResult(request,permissions,results);if(request==REQ_SMS&&results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED&&pendingPhone!=null){String p=pendingPhone,b=pendingBody;pendingPhone=null;pendingBody=null;sendOrRequestSms(p,b);}else if(request==REQ_SMS)toast("مجوز پیامک داده نشد؛ ارسال و یادآوری پیامکی فعال نیست.");}
    private void scheduleReminder(int id,String phone){long when=System.currentTimeMillis()+60L*24*60*60*1000;Intent i=new Intent(this,ReminderReceiver.class);i.putExtra("phone",phone);i.putExtra("customerId",id);PendingIntent pi=PendingIntent.getBroadcast(this,id,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);AlarmManager am=(AlarmManager)getSystemService(ALARM_SERVICE);if(am!=null){if(Build.VERSION.SDK_INT>=23)am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,pi);else am.set(AlarmManager.RTC_WAKEUP,when,pi);}}
    private void showReport(){Cursor c=db.getReadableDatabase().rawQuery("SELECT COUNT(*),COALESCE(SUM(amount),0),COALESCE(AVG(amount),0) FROM customers",null);String all="";if(c.moveToFirst())all="تعداد سرویس‌های ثبت‌شده: "+c.getInt(0)+"\nمجموع فروش ثبت‌شده: "+money(c.getLong(1))+" تومان\nمیانگین هر فاکتور: "+money(c.getLong(2))+" تومان";c.close();new AlertDialog.Builder(this).setTitle("گزارش کلی فروش").setMessage(all+"\n\nمبالغ بر اساس سرویس‌های ثبت‌شده در برنامه است.").setPositiveButton("باشه",null).show();}
    private void createBackup(){Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("text/csv");i.putExtra(Intent.EXTRA_TITLE,"backup-autoservice.csv");startActivityForResult(i,CREATE_BACKUP);}
    @Override protected void onActivityResult(int req,int res,Intent data){super.onActivityResult(req,res,data);if(req==CREATE_BACKUP&&res==RESULT_OK&&data!=null){try(OutputStream os=getContentResolver().openOutputStream(data.getData());OutputStreamWriter w=new OutputStreamWriter(os,"UTF-8")){w.write("نام,موبایل,خودرو,خدمات,مبلغ تومان,تاریخ ثبت\n");Cursor c=db.getReadableDatabase().rawQuery("SELECT name,phone,vehicle,service,amount,created FROM customers ORDER BY id",null);while(c.moveToNext()){w.write(csv(c.getString(0))+","+csv(c.getString(1))+","+csv(c.getString(2))+","+csv(c.getString(3))+","+c.getLong(4)+","+csv(new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(new Date(c.getLong(5))))+"\n");}c.close();w.flush();toast("فایل پشتیبان ذخیره شد.");}catch(Exception e){toast("ساخت پشتیبان ناموفق بود.");}}}
    private String csv(String s){if(s==null)return "\"\"";return "\""+s.replace("\"","\"\"")+"\"";}
    private void printInvoice(String n,String p,String v,String s,long amount,long date,int id){
        String dt=new SimpleDateFormat("yyyy/MM/dd",Locale.getDefault()).format(new Date(date));String html="<html><meta charset='utf-8'><body style='font-family:sans-serif;direction:rtl;padding:24px'><h2 style='text-align:center'>اتو سرویس صاحب‌الزمان</h2><p style='text-align:center'>کاشان، فین بزرگ، جنب هادی ۱۷<br>۰۹۱۳۰۷۵۹۹۷۰</p><hr><h3>فاکتور خدمات شماره "+id+"</h3><p>تاریخ: "+dt+"</p><p>نام مشتری: "+esc(n)+"</p><p>موبایل: "+esc(p)+"</p><p>خودرو / پلاک: "+esc(v)+"</p><table style='width:100%;border-collapse:collapse' border='1' cellpadding='8'><tr><th>شرح خدمات</th><th>مبلغ (تومان)</th></tr><tr><td>"+esc(s)+"</td><td>"+money(amount)+"</td></tr><tr><th>جمع کل</th><th>"+money(amount)+"</th></tr></table><div style='margin-top:55px;text-align:left'><span style='border:3px double #1769aa;border-radius:50%;padding:18px;color:#1769aa;font-weight:bold'>مهر اتو سرویس<br>صاحب‌الزمان</span></div><p style='margin-top:50px'>با تشکر از اعتماد شما</p></body></html>";
        WebView web=new WebView(this);web.loadDataWithBaseURL(null,html,"text/html","UTF-8",null);web.setWebViewClient(new android.webkit.WebViewClient(){@Override public void onPageFinished(WebView view,String url){PrintManager pm=(PrintManager)getSystemService(PRINT_SERVICE);if(pm!=null)pm.print("فاکتور-"+id,view.createPrintDocumentAdapter("فاکتور"),new PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build());}});
    }
    private String esc(String s){if(s==null)return "";return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;");}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    public static class ReminderReceiver extends BroadcastReceiver { @Override public void onReceive(Context context,Intent intent){String phone=intent.getStringExtra("phone");if(phone==null)return;if(context.checkSelfPermission(Manifest.permission.SEND_SMS)!=PackageManager.PERMISSION_GRANTED)return;try{SmsManager.getDefault().sendTextMessage(phone,null,"مشتری عزیز، سرویس شما نزدیک است. برای انجام سرویس دوره‌ای تشریف بیاورید به اتو سرویس صاحب الزمان.",null,null);}catch(Exception ignored){}} }
    static class DB extends SQLiteOpenHelper {DB(Context c){super(c,"sahebzaman.db",null,2);}public void onCreate(SQLiteDatabase d){d.execSQL("CREATE TABLE customers(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL,phone TEXT NOT NULL,vehicle TEXT,service TEXT,created INTEGER,amount INTEGER DEFAULT 0)");}public void onUpgrade(SQLiteDatabase d,int oldV,int newV){if(oldV<2)d.execSQL("ALTER TABLE customers ADD COLUMN amount INTEGER NOT NULL DEFAULT 0");}}
}
