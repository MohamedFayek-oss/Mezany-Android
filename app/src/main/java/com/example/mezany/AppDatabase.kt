package com.example.mezany

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.mezany.core.FoodMath
import com.example.mezany.core.Ingredient
import com.example.mezany.core.Nutrients
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth

private fun Cursor.text(name: String) = getString(getColumnIndexOrThrow(name))
private fun Cursor.double(name: String) = getDouble(getColumnIndexOrThrow(name))
private fun Cursor.int(name: String) = getInt(getColumnIndexOrThrow(name))
private fun Cursor.long(name: String) = getLong(getColumnIndexOrThrow(name))
private fun Cursor.maybeDouble(name: String): Double? = if (isNull(getColumnIndexOrThrow(name))) null else double(name)

internal data class Food(val id: Long, val name: String, val kcal100: Double, val protein100: Double, val source: String)
internal data class Meal(val id: Long, val date: String, val group: String, val foodName: String, val grams: Double, val kcal100: Double, val protein100: Double, val kcal: Double, val protein: Double, val source: String, val batchId: Long?, val createdMs: Long)
internal data class Preset(val id: Long, val title: String, val grams: Double, val kcal100: Double, val protein100: Double, val source: String)
internal data class Recipe(val id: Long, val title: String)
internal data class RecipeItem(val id: Long, val recipeId: Long, val name: String, val grams: Double, val kcal100: Double, val protein100: Double)
internal data class Batch(val id: Long, val recipeId: Long, val title: String, val date: String, val cookedGrams: Double, val totalKcal: Double, val totalProtein: Double, val estimatedYield: Boolean)
internal data class ActivityLog(val id: Long, val date: String, val kind: String, val minutes: Int, val met: Double, val weight: Double, val extraKcal: Double, val createdMs: Long)
internal data class Measurement(val id: Long, val date: String, val weight: Double, val bodyFat: Double?, val waist: Double?, val navel: Double?, val chest: Double?, val hips: Double?, val arm: Double?, val thigh: Double?)
internal data class PlanDecision(val id: Long, val month: String, val proposal: String, val status: String)

internal class AppDatabase(
    ctx: Context,
    databaseName: String = "mezany_local.db"
) : SQLiteOpenHelper(ctx.applicationContext, databaseName, null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE foods (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, kcal100 REAL NOT NULL, protein100 REAL NOT NULL, source TEXT NOT NULL)")
        db.execSQL("CREATE TABLE meals (id INTEGER PRIMARY KEY AUTOINCREMENT, date TEXT NOT NULL, meal_group TEXT NOT NULL, food_name TEXT NOT NULL, grams REAL NOT NULL, kcal100 REAL NOT NULL, protein100 REAL NOT NULL, kcal REAL NOT NULL, protein REAL NOT NULL, source TEXT NOT NULL, batch_id INTEGER, created_ms INTEGER NOT NULL)")
        db.execSQL("CREATE INDEX meals_date_idx ON meals(date)")
        db.execSQL("CREATE TABLE presets (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, grams REAL NOT NULL, kcal100 REAL NOT NULL, protein100 REAL NOT NULL, source TEXT NOT NULL)")
        db.execSQL("CREATE TABLE recipes (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL)")
        db.execSQL("CREATE TABLE recipe_items (id INTEGER PRIMARY KEY AUTOINCREMENT, recipe_id INTEGER NOT NULL, name TEXT NOT NULL, grams REAL NOT NULL, kcal100 REAL NOT NULL, protein100 REAL NOT NULL)")
        db.execSQL("CREATE TABLE batches (id INTEGER PRIMARY KEY AUTOINCREMENT, recipe_id INTEGER NOT NULL, title TEXT NOT NULL, date TEXT NOT NULL, cooked_grams REAL NOT NULL, total_kcal REAL NOT NULL, total_protein REAL NOT NULL, estimated_yield INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE activity (id INTEGER PRIMARY KEY AUTOINCREMENT, date TEXT NOT NULL, kind TEXT NOT NULL, minutes INTEGER NOT NULL, met REAL NOT NULL, weight REAL NOT NULL, extra_kcal REAL NOT NULL, created_ms INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE measurements (id INTEGER PRIMARY KEY AUTOINCREMENT, date TEXT NOT NULL, weight REAL NOT NULL, body_fat REAL, waist REAL, navel REAL, chest REAL, hips REAL, arm REAL, thigh REAL)")
        db.execSQL("CREATE TABLE day_status (date TEXT PRIMARY KEY, complete INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE settings (key TEXT PRIMARY KEY, value TEXT NOT NULL)")
        db.execSQL("CREATE TABLE plan_decisions (id INTEGER PRIMARY KEY AUTOINCREMENT, month TEXT NOT NULL, proposal TEXT NOT NULL, status TEXT NOT NULL)")
        // All starter values are APPROXIMATE examples and editable. Not certified nutrition claims.
        val samples = listOf(
            Triple("بيض مسلوق",155.0,12.6), Triple("عيش بلدي",270.0,9.0),
            Triple("عيش سن",250.0,10.0), Triple("فول مدمس سادة",110.0,7.5),
            Triple("جبنة قريش",98.0,11.0), Triple("جبنة رومي",380.0,25.0),
            Triple("موز",89.0,1.1), Triple("تفاح",52.0,0.3),
            Triple("رز أبيض مطبوخ",130.0,2.7), Triple("عدس مطبوخ",116.0,9.0),
            Triple("صدور فراخ مطبوخة",165.0,31.0), Triple("تونة مصفاة من الزيت (تقدير)",198.0,29.0),
            Triple("عسل نحل",304.0,0.3), Triple("زيت",884.0,0.0),
            Triple("خيار",15.0,0.7), Triple("طماطم",18.0,0.9)
        )
        for ((name, kcal, protein) in samples) {
            db.insert("foods", null, ContentValues().apply {
                put("name", name); put("kcal100",kcal); put("protein100", protein)
                put("source", "تقدير أولي للمراجعة — تختلف المنتجات وطريقة الطبخ")
            })
        }
        db.insert("settings", null, ContentValues().apply {put("key","goal_weight");put("value","70")})
        db.insert("settings", null, ContentValues().apply {put("key","meal_view");put("value","groups")})
    }

    override fun onOpen(db: SQLiteDatabase) {
        super.onOpen(db)
        EgyptianFoodCatalog.ensureSeeded(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Do not wipe user data on upgrade. New migrations must be added before schema v2.
        throw UnsupportedOperationException("No migration defined for database version $oldVersion -> $newVersion")
    }

    private fun values(vararg items: Pair<String, Any?>): ContentValues = ContentValues().apply {
        for ((k,v) in items) when(v) {
            null -> putNull(k)
            is String -> put(k,v)
            is Int -> put(k,v)
            is Long -> put(k,v)
            is Double -> put(k,v)
            is Float -> put(k,v)
            is Boolean -> put(k,if(v) 1 else 0)
            else -> error("Unsupported column type: $k")
        }
    }
    private fun <T> select(sql: String, args: Array<String> = emptyArray(), parse: (Cursor)->T): List<T> =
        readableDatabase.rawQuery(sql,args).use { c -> buildList {while(c.moveToNext())add(parse(c))} }

    fun foods(query: String = ""): List<Food> {
        val all = select("SELECT * FROM foods ORDER BY name") {
            Food(it.long("id"),it.text("name"),it.double("kcal100"),it.double("protein100"),it.text("source"))
        }
        if(query.isBlank())return all
        return all.map { food ->
            food to foodSearchScore(food.name,query,EgyptianFoodCatalog.aliasesFor(food.name))
        }.filter{it.second<Int.MAX_VALUE}
            .sortedWith(
                compareBy<Pair<Food,Int>> { it.second }
                    .thenBy { foodEvidence(it.first.source).priority }
                    .thenBy { it.first.name }
            ).map{it.first}
    }

    fun foodCount(): Int = select("SELECT COUNT(*) AS total FROM foods") { it.int("total") }.first()
    fun addFood(name:String, kcal:Double, protein:Double,source:String="أدخله المستخدم"):Long {
        require(name.isNotBlank() && kcal >= 0 && protein >= 0 && kcal.isFinite() && protein.isFinite())
        return writableDatabase.insertOrThrow("foods",null,values("name" to name.trim(),"kcal100" to kcal,"protein100" to protein,"source" to source))
    }
    fun importOpenFoodFactsProduct(product:OnlineFoodProduct):Boolean {
        val marker="OFF:"+product.barcode
        val existing=select("SELECT id FROM foods WHERE source LIKE ? LIMIT 1",
            arrayOf("%"+marker+"%")){it.long("id")}
        if(existing.isNotEmpty())return false
        addFood(product.displayName,product.kcal100,product.protein100,product.source)
        return true
    }
    fun updateFood(id:Long, name:String,kcal:Double,protein:Double) {
        require(name.isNotBlank() && kcal>=0 && protein>=0 && kcal.isFinite() && protein.isFinite())
        // Preserve the source barcode to avoid duplicated community products after editing.
        val oldSource=select("SELECT source FROM foods WHERE id=?",arrayOf(id.toString())){it.text("source")}.firstOrNull()
        val offCode=oldSource?.let{ Regex("OFF:(\\d{8,14})").find(it)?.value }
        val provenance=if(offCode==null)"عدّله المستخدم" else "عدّله المستخدم ($offCode)"
        writableDatabase.update("foods",values("name" to name.trim(),"kcal100" to kcal,
            "protein100" to protein,"source" to provenance),"id=?",arrayOf(id.toString()))
    }
    fun meals(date:String):List<Meal> = select("SELECT * FROM meals WHERE date=? ORDER BY created_ms DESC, id DESC",arrayOf(date),::parseMeal)
    /** Latest day containing an actual saved meal, independently of today's filter. */
    fun latestMealDate():String? = select("SELECT date FROM meals ORDER BY date DESC LIMIT 1") { it.text("date") }.firstOrNull()
    private fun parseMeal(c:Cursor)=Meal(c.long("id"),c.text("date"),c.text("meal_group"),c.text("food_name"),c.double("grams"),c.double("kcal100"),c.double("protein100"),c.double("kcal"),c.double("protein"),c.text("source"),if(c.isNull(c.getColumnIndexOrThrow("batch_id")))null else c.long("batch_id"),c.long("created_ms"))
    fun saveMeal(date:String, group:String, name:String, grams:Double, kcal100:Double, protein100:Double, source:String, batchId:Long?=null, id:Long?=null): Long {
        LocalDate.parse(date); require(name.isNotBlank() && group.isNotBlank())
        val nutrition = FoodMath.portion(grams,kcal100,protein100)
        if(batchId!=null) {
            val batch=batches().firstOrNull{it.id==batchId} ?: error("الحلة غير موجودة")
            val existing=if(id!=null) select("SELECT grams FROM meals WHERE id=? AND batch_id=?",arrayOf(id.toString(),batchId.toString())){it.double("grams")}.firstOrNull()?:0.0 else 0.0
            require(grams<=remainingBatchGrams(batch)+existing+1e-6) {"الحصة أكبر من الكمية المتبقية من الحلة"}
            require(kcal100==batch.totalKcal*100.0/batch.cookedGrams && protein100==batch.totalProtein*100.0/batch.cookedGrams){"بيانات الحلة لا يمكن تعديلها إلا من الحلة نفسها"}
        }
        val v=values("date" to date,"meal_group" to group,"food_name" to name.trim(),"grams" to grams,"kcal100" to kcal100,"protein100" to protein100,"kcal" to nutrition.kcal,"protein" to nutrition.protein,"source" to source,"batch_id" to batchId,"created_ms" to System.currentTimeMillis())
        if(id!=null){writableDatabase.update("meals",v,"id=?",arrayOf(id.toString()));return id}
        return writableDatabase.insertOrThrow("meals",null,v)
    }
    fun restoreMeal(old:Meal) {
        val v=values("id" to old.id,"date" to old.date,"meal_group" to old.group,"food_name" to old.foodName,"grams" to old.grams,"kcal100" to old.kcal100,"protein100" to old.protein100,"kcal" to old.kcal,"protein" to old.protein,"source" to old.source,"batch_id" to old.batchId,"created_ms" to old.createdMs)
        writableDatabase.insertWithOnConflict("meals",null,v,SQLiteDatabase.CONFLICT_REPLACE)
    }
    fun deleteMeal(id:Long) {writableDatabase.delete("meals","id=?",arrayOf(id.toString()))}
    fun possibleRecentDuplicate(date:String,name:String,withinMs:Long=15*60*1000):Boolean = select("SELECT id FROM meals WHERE date=? AND food_name=? AND created_ms >= ? LIMIT 1",arrayOf(date,name,(System.currentTimeMillis()-withinMs).toString())) {it.long("id")}.isNotEmpty()
    fun allMealsBetween(start:String,endExclusive:String):List<Meal> = select("SELECT * FROM meals WHERE date>=? AND date<? ORDER BY date",arrayOf(start,endExclusive),::parseMeal)
    fun allMealsForMonth(ym:YearMonth):List<Meal> = allMealsBetween(ym.atDay(1).toString(),ym.plusMonths(1).atDay(1).toString())
    fun savePreset(meal:Meal):Long = writableDatabase.insertOrThrow("presets",null,values("title" to meal.foodName,"grams" to meal.grams,"kcal100" to meal.kcal100,"protein100" to meal.protein100,"source" to meal.source))
    fun presets():List<Preset> = select("SELECT * FROM presets ORDER BY id DESC") {Preset(it.long("id"),it.text("title"),it.double("grams"),it.double("kcal100"),it.double("protein100"),it.text("source"))}
    fun deletePreset(id:Long) {writableDatabase.delete("presets","id=?",arrayOf(id.toString()))}
    fun isComplete(date:String): Boolean = select("SELECT complete FROM day_status WHERE date=?",arrayOf(date)){it.int("complete")}.firstOrNull()==1
    fun setComplete(date:String, complete:Boolean) {
        LocalDate.parse(date)
        writableDatabase.insertWithOnConflict("day_status",null,values("date" to date,"complete" to complete),SQLiteDatabase.CONFLICT_REPLACE)
    }
    fun completeDates(ym:YearMonth):Set<String> = select("SELECT date FROM day_status WHERE date>=? AND date<? AND complete=1",arrayOf(ym.atDay(1).toString(),ym.plusMonths(1).atDay(1).toString())){it.text("date")}.toSet()

    fun recipes():List<Recipe> = select("SELECT * FROM recipes ORDER BY id DESC") {Recipe(it.long("id"),it.text("title"))}
    fun recipeItems(recipeId:Long):List<RecipeItem> = select("SELECT * FROM recipe_items WHERE recipe_id=? ORDER BY id",arrayOf(recipeId.toString())) {RecipeItem(it.long("id"),it.long("recipe_id"),it.text("name"),it.double("grams"),it.double("kcal100"),it.double("protein100"))}
    fun addRecipe(title:String, ingredients:List<RecipeItem>):Long {
        require(title.isNotBlank() && ingredients.isNotEmpty())
        val db=writableDatabase; db.beginTransaction()
        try {
            val id=db.insertOrThrow("recipes",null,values("title" to title.trim()))
            for (p in ingredients) {
                FoodMath.portion(p.grams,p.kcal100,p.protein100)
                db.insertOrThrow("recipe_items",null,values("recipe_id" to id,"name" to p.name,"grams" to p.grams,"kcal100" to p.kcal100,"protein100" to p.protein100))
            }
            db.setTransactionSuccessful(); return id
        } finally {db.endTransaction()}
    }
    fun addBatch(recipe:Recipe, cookedGrams:Double, estimated:Boolean):Long {
        require(cookedGrams>0 && cookedGrams.isFinite())
        val items=recipeItems(recipe.id)
        val total=FoodMath.recipe(items.map{Ingredient(it.grams,it.kcal100,it.protein100)})
        return writableDatabase.insertOrThrow("batches",null,values("recipe_id" to recipe.id,"title" to recipe.title,"date" to LocalDate.now().toString(),"cooked_grams" to cookedGrams,"total_kcal" to total.kcal,"total_protein" to total.protein,"estimated_yield" to estimated))
    }
    fun batches():List<Batch> = select("SELECT * FROM batches ORDER BY id DESC") {Batch(it.long("id"),it.long("recipe_id"),it.text("title"),it.text("date"),it.double("cooked_grams"),it.double("total_kcal"),it.double("total_protein"),it.int("estimated_yield")==1)}
    fun remainingBatchGrams(batch:Batch):Double {
        val already=select("SELECT COALESCE(SUM(grams),0) AS used FROM meals WHERE batch_id=?",arrayOf(batch.id.toString())) {it.double("used")}.firstOrNull() ?: 0.0
        return (batch.cookedGrams-already).coerceAtLeast(0.0)
    }
    fun serveBatch(batch:Batch, grams:Double, date:String,group:String):Long {
        FoodMath.batchServing(Nutrients(batch.totalKcal,batch.totalProtein),batch.cookedGrams,grams)
        val db=writableDatabase; db.beginTransaction()
        try {
            require(grams<=remainingBatchGrams(batch)+1e-6) {"الحصة أكبر من المتبقي من الحلة"}
            val id=saveMeal(date,group,batch.title,grams,batch.totalKcal*100/batch.cookedGrams,batch.totalProtein*100/batch.cookedGrams,if(batch.estimatedYield)"حلة منزلية — وزن نهائي تقديري" else "حلة منزلية — وزن نهائي مقاس",batch.id)
            db.setTransactionSuccessful();return id
        } finally {db.endTransaction()}
    }
    fun activities(date:String):List<ActivityLog> = select("SELECT * FROM activity WHERE date=? ORDER BY created_ms DESC",arrayOf(date)) {parseActivity(it)}
    private fun parseActivity(it:Cursor) = ActivityLog(it.long("id"),it.text("date"),it.text("kind"),it.int("minutes"),it.double("met"),it.double("weight"),it.double("extra_kcal"),it.long("created_ms"))
    fun monthActivities(ym:YearMonth):List<ActivityLog> = select("SELECT * FROM activity WHERE date>=? AND date<?",arrayOf(ym.atDay(1).toString(),ym.plusMonths(1).atDay(1).toString())){parseActivity(it)}
    fun addActivity(date:String, kind:String, minutes:Int, met:Double,weight:Double, extra:Double) {
        LocalDate.parse(date);require(minutes in 1..1440 && extra>=0 && extra.isFinite())
        writableDatabase.insertOrThrow("activity",null,values("date" to date,"kind" to kind,"minutes" to minutes,"met" to met,"weight" to weight,"extra_kcal" to extra,"created_ms" to System.currentTimeMillis()))
    }
    fun possibleActivityDuplicate(date:String, kind:String, minutes:Int) = select("SELECT id FROM activity WHERE date=? AND kind=? AND minutes=? AND created_ms>=? LIMIT 1",arrayOf(date,kind,minutes.toString(),(System.currentTimeMillis()-15*60*1000).toString())){it.long("id")}.isNotEmpty()
    fun deleteActivity(id:Long) {writableDatabase.delete("activity","id=?",arrayOf(id.toString()))}

    fun measurements():List<Measurement> = select("SELECT * FROM measurements ORDER BY date DESC, id DESC LIMIT 300",parse=::parseMeasurement)
    private fun parseMeasurement(it:Cursor)=Measurement(it.long("id"),it.text("date"),it.double("weight"),it.maybeDouble("body_fat"),it.maybeDouble("waist"),it.maybeDouble("navel"),it.maybeDouble("chest"),it.maybeDouble("hips"),it.maybeDouble("arm"),it.maybeDouble("thigh"))
    fun measurementsForMonth(ym:YearMonth) = select("SELECT * FROM measurements WHERE date>=? AND date<? ORDER BY date, id",arrayOf(ym.atDay(1).toString(),ym.plusMonths(1).atDay(1).toString()),::parseMeasurement)
    fun addMeasurement(m:Measurement) {
        LocalDate.parse(m.date);require(m.weight>0 && m.weight.isFinite())
        val measurements=listOf(m.bodyFat,m.waist,m.navel,m.chest,m.hips,m.arm,m.thigh)
        require(measurements.all{it==null || (it>0 && it.isFinite())})
        require(m.bodyFat==null || m.bodyFat<=100.0){"نسبة الدهون يجب ألا تتجاوز 100%"}
        writableDatabase.insertOrThrow("measurements",null,values("date" to m.date,"weight" to m.weight,"body_fat" to m.bodyFat,"waist" to m.waist,"navel" to m.navel,"chest" to m.chest,"hips" to m.hips,"arm" to m.arm,"thigh" to m.thigh))
    }
    fun deleteMeasurement(id:Long) { writableDatabase.delete("measurements","id=?",arrayOf(id.toString())) }
    fun setting(key:String):String?=select("SELECT value FROM settings WHERE key=?",arrayOf(key)){it.text("value")}.firstOrNull()
    fun setSetting(key:String,value:String) {writableDatabase.insertWithOnConflict("settings",null,values("key" to key,"value" to value),SQLiteDatabase.CONFLICT_REPLACE)}
    fun deleteSetting(key:String) { writableDatabase.delete("settings","key=?",arrayOf(key)) }
    fun decisions(ym:YearMonth):List<PlanDecision> = select("SELECT * FROM plan_decisions WHERE month=? ORDER BY id DESC",arrayOf(ym.toString())) {PlanDecision(it.long("id"),it.text("month"),it.text("proposal"),it.text("status"))}
    fun saveDecision(month:String,proposal:String,status:String) {YearMonth.parse(month);require(status in listOf("موافقة للمراجعة","تأجيل","رفض")); writableDatabase.insertOrThrow("plan_decisions",null,values("month" to month,"proposal" to proposal,"status" to status))}

    private val exportTables = listOf("foods","meals","presets","recipes","recipe_items","batches","activity","measurements","day_status","settings","plan_decisions")
    private val columns = mapOf(
        "foods" to listOf("id","name","kcal100","protein100","source"),
        "meals" to listOf("id","date","meal_group","food_name","grams","kcal100","protein100","kcal","protein","source","batch_id","created_ms"),
        "presets" to listOf("id","title","grams","kcal100","protein100","source"),
        "recipes" to listOf("id","title"),
        "recipe_items" to listOf("id","recipe_id","name","grams","kcal100","protein100"),
        "batches" to listOf("id","recipe_id","title","date","cooked_grams","total_kcal","total_protein","estimated_yield"),
        "activity" to listOf("id","date","kind","minutes","met","weight","extra_kcal","created_ms"),
        "measurements" to listOf("id","date","weight","body_fat","waist","navel","chest","hips","arm","thigh"),
        "day_status" to listOf("date","complete"),"settings" to listOf("key","value"),
        "plan_decisions" to listOf("id","month","proposal","status")
    )
    fun exportJson():JSONObject {
        val root=JSONObject().put("schema",1).put("exported_at",System.currentTimeMillis()).put("body_photos_included",false)
        for(table in exportTables) {
            val rows=JSONArray()
            readableDatabase.rawQuery("SELECT * FROM $table",null).use{cursor ->
                while(cursor.moveToNext()) {
                    val row=JSONObject()
                    for(column in columns.getValue(table)) {
                        val index=cursor.getColumnIndexOrThrow(column)
                        when(cursor.getType(index)) {
                            Cursor.FIELD_TYPE_NULL -> row.put(column, JSONObject.NULL)
                            Cursor.FIELD_TYPE_INTEGER -> row.put(column,cursor.getLong(index))
                            Cursor.FIELD_TYPE_FLOAT -> row.put(column,cursor.getDouble(index))
                            else -> row.put(column,cursor.getString(index))
                        }
                    }
                    rows.put(row)
                }
            }
            root.put(table,rows)
        }
        return root
    }
    fun backupPreview(root:JSONObject):String {
        validateBackup(root)
        return "وجبات ${root.getJSONArray("meals").length()} | أطعمة ${root.getJSONArray("foods").length()} | قياسات ${root.getJSONArray("measurements").length()} | حلل ${root.getJSONArray("batches").length()} | بدون صور جسم"
    }
    private fun validateBackup(root:JSONObject) {
        require(root.getInt("schema")==1) {"نسخة غير مدعومة"}
        require(root.optBoolean("body_photos_included",false)==false) {"الصور غير مدعومة في هذه النسخة"}
        for(table in exportTables) {
            val rows=root.getJSONArray(table)
            require(rows.length()<=100_000) {"نسخة كبيرة على نحو غير متوقع"}
            for(i in 0 until rows.length()) {
                val obj=rows.getJSONObject(i)
                for(col in columns.getValue(table))
                    require(obj.has(col)){"حقل ناقص: $table.$col"}
                // SQLite accepts arbitrary text in REAL columns. Validate BEFORE
                // deleting any current records, even when the JSON is well-formed.
                val numericCols=when(table) {
                    "foods" -> listOf("kcal100","protein100")
                    "meals" -> listOf("grams","kcal100","protein100","kcal","protein")
                    "presets" -> listOf("grams","kcal100","protein100")
                    "recipe_items" -> listOf("grams","kcal100","protein100")
                    "batches" -> listOf("cooked_grams","total_kcal","total_protein")
                    "measurements" -> listOf("weight","body_fat","waist","navel","chest","hips","arm","thigh")
                    else -> emptyList()
                }
                if(table=="settings" && obj.getString("key")==BodyReferenceChoice.KEY) {
                    require(obj.get("value") is String) {"نوع النموذج غير صالح في النسخة"}
                    require(BodyReferenceChoice.normalize(obj.getString("value"))!=null) {
                        "نوع النموذج في النسخة يجب أن يكون ذكرًا أو أنثى"
                    }
                }
                if(table=="settings" && obj.getString("key")==BodyReferenceChoice.CHANGE_KEY) {
                    require(obj.get("value") is String && obj.getString("value") in setOf("on","off")) {
                        "اختيار عرض تغير الجسم غير صالح في النسخة"
                    }
                }
                if(table=="settings" && obj.getString("key")==NationalityProfile.KEY) {
                    require(obj.get("value") is String) {"جنسية غير صالحة في النسخة"}
                    require(NationalityProfile.normalize(obj.getString("value"))!=null) {
                        "الجنسية في النسخة لا يمكن أن تكون فارغة"
                    }
                }
                for(col in numericCols) {
                    if(obj.isNull(col))continue
                    val number=obj.get(col) as? Number
                    require(number!=null){"قيمة رقمية غير صالحة: $table.$col"}
                    val value=number.toDouble()
                    require(value.isFinite() && value>=0){"قيمة غير آمنة: $table.$col"}
                    if(col=="protein100" || col=="body_fat")
                        require(value<=100.0){"قيمة أعلى من 100: $table.$col"}
                    if(col=="kcal100")
                        require(value<=1000.0){"سعرات غير منطقية لكل 100 جم: $table.$col"}
                    if(col in listOf("grams","cooked_grams","weight"))
                        require(value>0){"وزن يجب أن يكون موجبًا: $table.$col"}
                }
                if(table in listOf("meals","measurements","batches","activity","day_status"))
                    LocalDate.parse(obj.getString("date"))
            }
        }
    }
    /** Destructive restore is called ONLY following explicit user confirmation; transaction rolls back on failure. */
    fun restoreJson(root:JSONObject) {
        validateBackup(root)
        val db=writableDatabase
        db.beginTransaction()
        try {
            // Delete in dependent-to-parent order, preserving IDs and audit snapshots.
            for(table in exportTables.asReversed()) db.delete(table,null,null)
            for(table in exportTables) {
                val rows=root.getJSONArray(table)
                for(i in 0 until rows.length()) {
                    val row=rows.getJSONObject(i)
                    val v=ContentValues()
                    for(col in columns.getValue(table)) {
                        if(row.isNull(col)) {v.putNull(col);continue}
                        when(val item=row.get(col)) {
                            is String -> v.put(col,item)
                            is Int -> v.put(col,item)
                            is Long -> v.put(col,item)
                            is Double -> v.put(col,item)
                            else -> error("نوع غير معروف في النسخة: $table.$col")
                        }
                    }
                    db.insertOrThrow(table,null,v)
                }
            }
            db.setTransactionSuccessful()
        } finally {db.endTransaction()}
    }
}
