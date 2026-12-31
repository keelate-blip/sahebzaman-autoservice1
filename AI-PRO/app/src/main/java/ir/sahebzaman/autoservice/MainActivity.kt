package ir.sahebzaman.autoservice

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { MaterialTheme { HomeScreen() } } }
    }
}

@Composable
private fun HomeScreen() {
    var name by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var plate by remember { mutableStateOf("") }
    var vehicle by remember { mutableStateOf("") }
    var km by remember { mutableStateOf("") }
    var service by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var assistantQuestion by remember { mutableStateOf("") }
    var assistantAnswer by remember { mutableStateOf("دستیار پایه آفلاین: می‌توانم در نسخه بعد به سوابق محلی و راهنمای سرویس متصل شوم.") }
    val entries = remember { mutableStateListOf<String>() }
    Scaffold(topBar = { CenterAlignedTopAppBar(title = { Text("صاحب‌الزمان عج | AI PRO") }) }) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Text("داشبورد و ثبت سریع", style = MaterialTheme.typography.headlineSmall) }
            item { Text("تعداد ثبت‌های این نشست: ${entries.size}") }
            item { OutlinedTextField(name, { name = it }, label = { Text("نام مشتری") }, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(mobile, { mobile = it }, label = { Text("شماره موبایل") }, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(plate, { plate = it }, label = { Text("پلاک ایرانی") }, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(vehicle, { vehicle = it }, label = { Text("مدل خودرو") }, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(km, { km = it }, label = { Text("کیلومتر فعلی") }, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(service, { service = it }, label = { Text("شرح سرویس") }, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(price, { price = it }, label = { Text("مبلغ به تومان") }, modifier = Modifier.fillMaxWidth()) }
            item { Button(onClick = { entries.add("$name | $mobile | $plate | $vehicle | کیلومتر $km | $service | $price تومان"); name=""; mobile=""; plate=""; vehicle=""; km=""; service=""; price="" }, modifier = Modifier.fillMaxWidth()) { Text("ثبت نمونه") } }
            item { Text("دستیار آفلاین", style = MaterialTheme.typography.titleLarge) }
            item { OutlinedTextField(assistantQuestion, { assistantQuestion = it }, label = { Text("سؤال خود را بنویسید") }, modifier = Modifier.fillMaxWidth()) }
            item { Button(onClick = { assistantAnswer = "در نسخه پایه، پاسخ هوشمند محلی محدود است. برای تحلیل پیشرفته باید موتور AI آفلاین یا API آنلاین امن اضافه شود. سؤال: $assistantQuestion" }) { Text("پاسخ دستیار") } }
            item { Text(assistantAnswer) }
            item { Text("سوابق نمونه", style = MaterialTheme.typography.titleLarge) }
            items(entries) { Text(it) }
            item { Text("هشدار: این نسخه نمایشی است؛ اطلاعات فعلاً با بستن برنامه پایدار نمی‌ماند و تاریخ شمسی، PDF، SMS، حسابداری کامل و اتصال مدل AI هنوز تکمیل نشده‌اند.") }
        }
    }
}
