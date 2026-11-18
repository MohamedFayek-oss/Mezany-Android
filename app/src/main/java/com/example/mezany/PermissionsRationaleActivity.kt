package com.example.mezany

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/** Shown from Android Health Connect's permission privacy/rationale link. */
class PermissionsRationaleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store=AppDatabase(applicationContext)
        val uiLanguage=try {
            languageCode(store.setting("ui_language"))
        } finally {store.close()}
        setContent {
            CompositionLocalProvider(
                LocalMezanyLanguage provides uiLanguage,
                LocalLayoutDirection provides if(uiLanguage=="ar")
                    LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                MaterialTheme {
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text("خصوصية ربط نشاط الساعة", style = MaterialTheme.typography.headlineSmall)
                        Text("يطلب ميزاني إذن قراءة الخطوات، والمسافة، وسعرات النشاط، ومدة جلسات التمرين من Health Connect، لعرض نشاطك وحساباتك داخل التطبيق تلقائيًا.")
                        Text("ميزاني لا يكتب أي بيانات في Health Connect، ولا يرسل بيانات نشاطك إلى الإنترنت. قراءة البيانات تتم على الجهاز عندما يكون ميزاني مفتوحًا.")
                        Text("يمكنك سحب أي إذن في أي وقت من إعدادات Health Connect. تبقى سجلاتك القديمة محفوظة محليًا ولا تُضاف إلى سعرات نشاط الساعة.")
                        Button(onClick = { finish() }) { Text("إغلاق") }
                    }
                }
            }
        }
    }
}
