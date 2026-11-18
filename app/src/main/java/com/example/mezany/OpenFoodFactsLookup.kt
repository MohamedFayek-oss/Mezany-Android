package com.example.mezany

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Opt-in branded product lookup. No queries are sent as the user types.
 * Sources are crowdsourced from Open Food Facts (ODbL); not manufacturer
 * verification. Request HTTPS only, keep modest page size and explicit UA.
 */
internal data class OnlineFoodProduct(
    val barcode: String,
    val name: String,
    val brand: String,
    val kcal100: Double,
    val protein100: Double,
    val quantity: String
) {
    val displayName: String get() =
        if(brand.isBlank() || name.contains(brand,ignoreCase=true)) name
        else "$name — $brand"
    val source: String get() =
        "Open Food Facts (OFF:$barcode) — بيانات مجتمعية، راجع العبوة"
}

internal object OpenFoodFactsLookup {
    private const val ENDPOINT="https://world.openfoodfacts.org"
    // Open Food Facts search is rate-limited. Only explicit taps make requests.
    private var lastQueryMs: Long = 0L
    private val fields="code,product_name,product_name_ar,brands,quantity,nutriments"

    @Synchronized private fun permitRequest(search: Boolean) {
        val now=System.currentTimeMillis()
        if(search && now-lastQueryMs<7_000L) {
            throw IllegalStateException("لتجنب تجاوز حد الخدمة، انتظر ثواني قبل البحث مرة أخرى.")
        }
        if(search) lastQueryMs=now
    }

    fun search(term: String): List<OnlineFoodProduct> {
        val query=term.trim()
        require(query.length>=2) { "اكتب حرفين على الأقل أو رقم باركود كامل." }
        val isBarcode=query.length in 8..14 && query.all { it in '0'..'9' }
        if(!isBarcode) permitRequest(search=true)
        val uri=if(isBarcode) {
            "$ENDPOINT/api/v2/product/$query.json?fields=$fields"
        } else {
            val encoded=URLEncoder.encode(query,"UTF-8")
            "$ENDPOINT/cgi/search.pl?search_terms=$encoded&search_simple=1&action=process&json=1&page_size=12&fields=$fields"
        }
        val parsed=requestJson(uri)
        if(isBarcode) {
            if(parsed.optInt("status",0)!=1) return emptyList()
            return listOfNotNull(parsed.optJSONObject("product")?.let(::parseProduct))
        }
        val results=parsed.optJSONArray("products") ?: return emptyList()
        return (0 until results.length()).mapNotNull {
            results.optJSONObject(it)?.let(::parseProduct)
        }.distinctBy { it.barcode }
    }

    private fun requestJson(uri:String):JSONObject {
        val url=URL(uri)
        require(url.protocol=="https" && url.host=="world.openfoodfacts.org")
        val c=(url.openConnection() as HttpURLConnection)
        c.connectTimeout=10_000
        c.readTimeout=12_000
        c.setRequestProperty("Accept","application/json")
        c.setRequestProperty("User-Agent",
            "MezanyAndroid/0.5.0 (https://github.com/MohamedFayek-oss/Mezany-Android)")
        try {
            val code=c.responseCode
            if(code==429) throw IllegalStateException("الخدمة مشغولة الآن؛ جرّب بعد دقيقة.")
            if(code !in 200..299) throw IllegalStateException("تعذّر الاتصال بخدمة المنتجات (HTTP $code)")
            val json=c.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            return JSONObject(json)
        } finally { c.disconnect() }
    }

    private fun parseProduct(raw:JSONObject):OnlineFoodProduct? {
        val code=raw.optString("code","").trim()
        if(code.length !in 8..14 || !code.all(Char::isDigit)) return null
        val arabic=raw.optString("product_name_ar","").trim()
        val name=arabic.ifBlank { raw.optString("product_name","").trim() }
        if(name.isBlank()) return null
        val nutrient=raw.optJSONObject("nutriments") ?: return null
        val kcal=nutrient.optDouble("energy-kcal_100g",Double.NaN)
        val protein=nutrient.optDouble("proteins_100g",Double.NaN)
        // Missing/incomplete community data MUST NOT silently count as zero.
        if(!kcal.isFinite() || !protein.isFinite() ||
            kcal !in 0.0..1000.0 || protein !in 0.0..100.0) return null
        return OnlineFoodProduct(code,name,raw.optString("brands","").trim(),
            kcal,protein,raw.optString("quantity","").trim())
    }
}

@Composable
internal fun OnlineFoodSearch(
    db:AppDatabase,
    onUse:(OnlineFoodProduct)->Unit,
    bump:()->Unit,
    notify:(String)->Unit
) {
    var query by rememberSaveable {mutableStateOf("")}
    var results by remember {mutableStateOf<List<OnlineFoodProduct>>(emptyList())}
    var loading by remember {mutableStateOf(false)}
    var searched by remember {mutableStateOf(false)}
    var error by remember {mutableStateOf<String?>(null)}
    val scope=rememberCoroutineScope()
    val ctx=androidx.compose.ui.platform.LocalContext.current

    InfoCard("البحث في المنتجات المعبأة — Open Food Facts") {
        Text("ابحث باسم المنتج أو اكتب الباركود يدويًا. البحث عبر الإنترنت عند الضغط على الزر فقط.",
            style=MaterialTheme.typography.bodySmall)
        OutlinedTextField(value=query,onValueChange={query=it;error=null},
            label={Text("اسم المنتج أو رقم الباركود")},
            modifier=Modifier.fillMaxWidth(),singleLine=true)
        BarcodePhotoScan(onDetected={ barcode ->
            query=barcode;error=null;searched=false;results=emptyList()
        })
        Button(enabled=!loading && query.trim().length>=2,
            modifier=Modifier.fillMaxWidth(),onClick={
                val term=query.trim()
                scope.launch {
                    loading=true;searched=false;error=null;results=emptyList()
                    try {
                        results=withContext(Dispatchers.IO){OpenFoodFactsLookup.search(term)}
                    } catch(t:Exception) {
                        error=t.message ?: "تعذّر البحث؛ راجع الإنترنت."
                    } finally { loading=false;searched=true }
                }
            }) {Text(if(loading)"جاري البحث..." else "ابحث أونلاين")}
        if(loading) LinearProgressIndicator(modifier=Modifier.fillMaxWidth())
        error?.let{Text(it,color=MaterialTheme.colorScheme.error)}
        if(searched && results.isEmpty() && error==null)
            Hint("لا توجد منتجات ببيانات سعرات وبروتين كاملة لهذا البحث. جرّب باركودًا آخر أو أضف القيم يدويًا.")
        results.forEach { food ->
            HorizontalDivider()
            Text(food.displayName,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary)
            Text("السعرات: "+number(food.kcal100,0)+" | البروتين: "+
                number(food.protein100,1)+" لكل 100 جرام حسب بيانات Open Food Facts")
            if(food.quantity.isNotBlank())Hint("العبوة: "+food.quantity)
            Hint("الباركود: "+food.barcode+" — المصدر: Open Food Facts")
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                Button(onClick={onUse(food)},modifier=Modifier.weight(1f),
                    contentPadding=PaddingValues(horizontal=4.dp)) {
                    Text("استخدم كوجبة",style=MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(onClick={
                    try {
                        if(db.importOpenFoodFactsProduct(food)) {
                            bump();notify("تمت إضافة المنتج إلى قاعدتك المحلية")
                        } else notify("المنتج محفوظ بالفعل في قاعدتك")
                    }catch(e:Exception){notify(e.message?:"تعذّر حفظ المنتج")}
                },modifier=Modifier.weight(1f),contentPadding=PaddingValues(horizontal=4.dp)) {
                    Text("حفظ محليًا",style=MaterialTheme.typography.labelSmall)
                }
            }
            TextButton(onClick={
                ctx.startActivity(Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://world.openfoodfacts.org/product/"+food.barcode)))
            }) {Text("راجع بيانات المصدر")}
        }
        HorizontalDivider()
        Hint("مصدر خارجي مجتمعي: Open Food Facts — ترخيص ODbL، بياناته قد تكون ناقصة أو غير محدثة. قارن بالملصق الغذائي قبل التسجيل، خاصة الزيوت والسوائل.")
        Hint("التطبيق لا يرسل وجباتك أو وزنك أو صور جسمك إلى Open Food Facts؛ يرسل فقط كلمات بحث المنتجات أو الباركود عندما تضغط «ابحث أونلاين».")
    }
}
