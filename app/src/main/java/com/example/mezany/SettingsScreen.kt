package com.example.mezany

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity
import com.example.mezany.core.BackupCrypto
import org.json.JSONObject
import java.time.LocalDate

/** Keep both nationality settings actions readable on compact phones. */
@Composable
internal fun NationalityActionButtons(
    canSave:Boolean,canClear:Boolean,onSave:()->Unit,onClear:()->Unit
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val stacked=mobileLayout(maxWidth.value,LocalDensity.current.fontScale).stackedFoodInputs
        if(stacked) {
            Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Button(enabled=canSave,onClick=onSave,modifier=Modifier.fillMaxWidth()) {
                    Text("حفظ الجنسية")
                }
                OutlinedButton(enabled=canClear,onClick=onClear,modifier=Modifier.fillMaxWidth()) {
                    Text("مسح الجنسية")
                }
            }
        } else {
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                Button(enabled=canSave,onClick=onSave,modifier=Modifier.weight(1f)) {
                    Text("حفظ الجنسية")
                }
                OutlinedButton(enabled=canClear,onClick=onClear,modifier=Modifier.weight(1f)) {
                    Text("مسح الجنسية")
                }
            }
        }
    }
}

@Composable
internal fun SettingsScreen(
    db:AppDatabase,refresh:Int,bump:()->Unit,notify:(String)->Unit,
    language:String,onLanguageChange:(String)->Unit
) {
    val context=androidx.compose.ui.platform.LocalContext.current
    var goal by rememberSaveable{mutableStateOf(db.setting("goal_weight")?:"70")}
    var bmr by rememberSaveable{mutableStateOf(db.setting("bmr")?:"")}
    var nationality by rememberSaveable { mutableStateOf(db.setting(NationalityProfile.KEY).orEmpty()) }
    var password by remember{mutableStateOf("")}
    var restorePassword by remember{mutableStateOf("")}
    var pendingExport by remember{mutableStateOf<ByteArray?>(null)}
    var pendingRestore by remember{mutableStateOf<JSONObject?>(null)}
    var pendingDescription by remember{mutableStateOf("")}
    val createFile=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")){uri->
        val bytes=pendingExport
        if(uri!=null&&bytes!=null){
            try{context.contentResolver.openOutputStream(uri)?.use{it.write(bytes)} ?: error("تعذر فتح ملف الحفظ");notify("تم إنشاء نسخة احتياطية مشفرة")}
            catch(e:Exception){notify("فشل التصدير: ${e.message}")}
        }
        pendingExport=null
    }
    val openFile=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        pendingRestore=null;pendingDescription=""
        if(uri!=null){
            try {
                context.contentResolver.openFileDescriptor(uri,"r")?.use{descriptor->
                    require(descriptor.statSize<=50_000_000 || descriptor.statSize==-1L){"ملف أكبر من الحد المسموح"}
                }
                val encrypted=context.contentResolver.openInputStream(uri)?.use { stream ->
                    BackupImportGuard.readBounded(stream)
                } ?: error("تعذر فتح الملف")
                val pw=restorePassword.toCharArray()
                restorePassword="" // Do not retain attempted backup passwords after submission.
                val plaintext=try{BackupCrypto.decrypt(encrypted,pw)}finally{pw.fill('\u0000')}
                val json=JSONObject(String(plaintext,Charsets.UTF_8))
                pendingDescription=db.backupPreview(json)
                pendingRestore=json
                restorePassword=""
                notify("تم التحقق من كلمة المرور وسلامة النسخة. راجع المحتويات قبل الاستبدال.")
            } catch(e:Exception){notify("فشل قراءة النسخة أو كلمة المرور غير صحيحة: ${e.message}")}
        }
    }
    SectionTitle("الإعدادات والخصوصية","التطبيق محلي — لا حساب ولا رفع سحابي")
    InfoCard("لغة التطبيق") {
        Hint("تغيير لغة الواجهة")
        Column(verticalArrangement=Arrangement.spacedBy(2.dp)) {
            availableLanguages.forEach { option ->
                // The whole row is one accessible radio choice (no duplicate tap targets).
                Row(
                    Modifier.fillMaxWidth().selectable(
                        selected=language==option.code,
                        onClick={onLanguageChange(option.code)},
                        role=Role.RadioButton
                    ),
                    verticalAlignment=androidx.compose.ui.Alignment.CenterVertically
                ) {
                    RadioButton(selected=language==option.code,onClick=null)
                    Text(option.label,modifier=Modifier.padding(start=8.dp))
                }
            }
        }
        Hint("تُحفظ اللغة تلقائيًا على هذا الجهاز.")
        Hint("بعض النصوص المتقدمة قد تظهر بالعربية حتى استكمال الترجمة.")
    }
    InfoCard("الملف الشخصي — الجنسية (اختياري)") {
        val normalized=runCatching { NationalityProfile.normalize(nationality) }.getOrNull()
        val saved=remember(refresh) { db.setting(NationalityProfile.KEY) }
        Hint("الجنسية هنا تخصك أنت، مش بلد المطبخ ولا نوع الأكل اللي بتفضله. مش هنستنتج منها أكلك.")
        OutlinedTextField(
            value=nationality,
            onValueChange={ nationality=it },
            label={Text("جنسية المستخدم (اختياري)")},
            placeholder={Text("مثال: مصري أو مصري، إيطالي")},
            modifier=Modifier.fillMaxWidth().testTag("nationality_input"),
            singleLine=true,
            isError=nationality.isNotBlank() && normalized==null
        )
        if(nationality.isNotBlank() && normalized==null)
            Hint("اكتب جنسية مختصرة، بحد أقصى 80 حرفًا، ومن غير سطور جديدة.")
        NationalityActionButtons(
            canSave=normalized!=null && normalized!=saved,
            canClear=saved!=null || nationality.isNotBlank(),
            onSave={
                db.setSetting(NationalityProfile.KEY,normalized!!)
                nationality=normalized
                bump();notify("تم حفظ الجنسية محليًا")
            },
            onClear={
                db.deleteSetting(NationalityProfile.KEY)
                nationality=""
                bump();notify("تم مسح الجنسية من الملف الشخصي")
            }
        )
        Hint("اختياري تمامًا. يُحفظ على جهازك وضمن النسخة الاحتياطية المشفرة فقط؛ لن يُرسل إلى AI أو يُستخدم لترشيح وجبات بدون موافقة منفصلة مستقبلًا.")
    }
    InfoCard("أهداف الجسم والتقديرات"){
        OutlinedTextField(value=goal,onValueChange={goal=it},label={Text("الوزن المستهدف / كجم")},modifier=Modifier.fillMaxWidth(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
        OutlinedTextField(value=bmr,onValueChange={bmr=it},label={Text("BMR يدوي احتياطي عند غياب قراءة Health Connect — سعرة/يوم")},modifier=Modifier.fillMaxWidth(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
        Hint("يُستخدم BMR القادم من Health Connect تلقائيًا عند وصوله. الرقم اليدوي احتياطي فقط إذا لم تصل قراءة BMR من الميزان. التقدير القديم 1551 غير معتمد تلقائيًا.")
        Button(enabled=(parseNumber(goal)?:0.0)>0 && (bmr.isBlank() || (parseNumber(bmr)?:0.0)>0),onClick={
            db.setSetting("goal_weight",goal.trim())
            db.setSetting("bmr",bmr.trim())
            bump();notify("تم تحديث الإعدادات بموافقتك")
        }){Text("حفظ الأهداف والتقديرات")}
    }
    PhotoQaLab()
    InfoCard("نسخة احتياطية يدوية مشفرة"){
        Hint("تشمل الأطعمة والوجبات والحلل والنشاط والقياسات والتقارير وقرارات الخطط، ولا تشمل صور الجسم. النسخة لا تذهب للسحابة تلقائيًا.")
        OutlinedTextField(value=password,onValueChange={password=it},label={Text("كلمة مرور النسخة الجديدة (10 أحرف على الأقل)")},visualTransformation=PasswordVisualTransformation(),modifier=Modifier.fillMaxWidth())
        Button(enabled=password.length>=10,onClick={
            try {
                val pw=password.toCharArray()
                pendingExport=try{BackupCrypto.encrypt(db.exportJson().toString().toByteArray(Charsets.UTF_8),pw)}finally{pw.fill('\u0000')}
                password=""
                createFile.launch("mezany-backup-${LocalDate.now()}.mez")
            } catch(e:Exception){notify(e.message?:"تعذر تصدير النسخة")}
        }){Text("إنشاء نسخة مشفرة وحفظها")}
        Hint("مهم: احتفظ بكلمة المرور والملف في مكان آمن خارج الموبايل. لو نسيت كلمة المرور قد تفقد إمكانية الاسترجاع.")
    }
    InfoCard("الاسترجاع إلى هذا الجهاز"){
        Text("⚠️ الاسترجاع سيستبدل كل البيانات الحالية فقط بعد ما تراجع الملف وتضغط تأكيد الاستبدال.")
        OutlinedTextField(value=restorePassword,onValueChange={restorePassword=it},label={Text("كلمة مرور النسخة المحفوظة")},visualTransformation=PasswordVisualTransformation(),modifier=Modifier.fillMaxWidth())
        OutlinedButton(enabled=restorePassword.isNotBlank(),onClick={openFile.launch(arrayOf("application/octet-stream","application/json","*/*"))}){Text("اختر ملف النسخة للتحقق منه")}
        if(pendingRestore!=null){
            Text("محتويات النسخة:")
            Text(pendingDescription)
            Text("راجع جيدًا: العملية ستستبدل بيانات التطبيق الحالية ولا تدمجها.",color=MaterialTheme.colorScheme.error)
            Button(onClick={
                try {
                    db.restoreJson(pendingRestore!!)
                    pendingRestore=null
                    restorePassword=""
                    goal=db.setting("goal_weight")?:"70"
                    bmr=db.setting("bmr")?:""
                    nationality=db.setting(NationalityProfile.KEY).orEmpty()
                    onLanguageChange(languageCode(db.setting("ui_language")))
                    bump()
                    notify("تم استرجاع النسخة بنجاح")
                }
                catch(e:Exception){notify("فشل الاسترجاع وتُركت قاعدة البيانات دون تغيير: ${e.message}")}
            },colors=ButtonDefaults.buttonColors(containerColor=MaterialTheme.colorScheme.error)){Text("أؤكد استبدال البيانات الحالية")}
            OutlinedButton(onClick={pendingRestore=null}){Text("إلغاء الاسترجاع")}
        }
    }
    InfoCard("إصدار التطبيق") {
        // Read the version from this installed APK, not a handwritten label.
        val installedVersion=remember(context) {
            runCatching {
                context.packageManager.getPackageInfo(context.packageName,0).versionName
            }.getOrNull().orEmpty()
        }
        Text(installedVersion.ifBlank { "—" })
        Hint("تأكد من رقم الإصدار بعد التحديث. لا تحذف التطبيق أو بياناته لتثبيت نسخة جديدة.")
    }
    InfoCard("سياسة الخصوصية المحلية"){
        Text("• لا يوجد حساب أو رفع تلقائي لبياناتك الشخصية.")
        Text("• عند الضغط على «ابحث أونلاين» فقط، يُرسل اسم المنتج أو الباركود إلى Open Food Facts؛ أما سجل الأكل والوزن فلا يُرسلان.")
        Text("• صور الجسم والملصقات تُحلّل على الموبايل ولا تُحفَظ في قاعدة بيانات ميزاني.")
        Text("• النسخ الاحتياطية المشفرة يدوية وAndroid Auto Backup مُعطّل.")
        Text("• نشاط الساعة يُقرأ من Health Connect بعد إذنك ولا يُرسَل إلى خادم ميزاني.")
        Text("• الجنسية اختيارية، ليست بلد المطبخ، ولا تُرسل للذكاء الاصطناعي تلقائيًا؛ تُضم فقط للنسخة المشفرة التي تنشئها بنفسك.")
        Hint("Windows 10 على جهاز التطوير يحتاج مراجعة تحديثات الأمان قبل استخدام مفاتيح إنتاج أو نشر عام.")
    }
}
