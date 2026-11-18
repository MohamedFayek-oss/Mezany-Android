package com.example.mezany

import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit

internal data class AppLanguage(val code:String,val label:String)
internal val availableLanguages=listOf(
    AppLanguage("ar","العربية"),
    AppLanguage("en","English"),
    AppLanguage("it","Italiano"),
    AppLanguage("fr","Français"),
    AppLanguage("es","Español")
)
internal fun languageCode(value:String?):String =
    value?.takeIf{code->availableLanguages.any{it.code==code}}?:"ar"
internal val LocalMezanyLanguage=compositionLocalOf { "ar" }

// Explicit local translations, never a remote translator: user diary / medical
// descriptions and food labels are not sent to any translation service.
// Untranslated text intentionally remains in its original language.
private val uiTranslations=mapOf(
    "يومي" to arrayOf("Today", "Oggi", "Aujourd’hui", "Hoy"),
    "أكلي" to arrayOf("Food", "Cibo", "Repas", "Comida"),
    "نشاطي" to arrayOf("Activity", "Attività", "Activité", "Actividad"),
    "جسمي" to arrayOf("Body", "Corpo", "Corps", "Cuerpo"),
    "تقاريري" to arrayOf("Reports", "Report", "Rapports", "Informes"),
    "الإعدادات" to arrayOf("Settings", "Impostazioni", "Paramètres", "Ajustes"),
    "إعدادات" to arrayOf("Settings", "Impostazioni", "Paramètres", "Ajustes"),
    "مساعدة" to arrayOf("Help", "Aiuto", "Aide", "Ayuda"),
    "ميزاني" to arrayOf("Mezany", "Mezany", "Mezany", "Mezany"),
    "مرحبًا بك في ميزاني" to arrayOf("Welcome to Mezany", "Benvenuto su Mezany", "Bienvenue sur Mezany", "Bienvenido a Mezany"),
    "توازن أفضل لصحة أفضل" to arrayOf("Better balance, better health", "Più equilibrio, più salute", "Plus d'équilibre, meilleure santé", "Más equilibrio, mejor salud"),
    "صحتك وهدفك في مكان واحد" to arrayOf("Your health and goals in one place", "Salute e obiettivi in un solo posto", "Santé et objectifs au même endroit", "Salud y objetivos en un lugar"),
    "متابعة يومك" to arrayOf("Your daily overview", "Riepilogo di oggi", "Résumé du jour", "Resumen del día"),
    "‹ السابق" to arrayOf("‹ Previous", "‹ Precedente", "‹ Précédent", "‹ Anterior"),
    "التالي ›" to arrayOf("Next ›", "Successivo ›", "Suivant ›", "Siguiente ›"),
    "السابق" to arrayOf("Previous", "Precedente", "Précédent", "Anterior"),
    "التالي" to arrayOf("Next", "Successivo", "Suivant", "Siguiente"),
    "الكيلو المتبقي" to arrayOf("Kg remaining", "Kg rimanenti", "Kg restants", "Kg restantes"),
    "الوزن الحالي" to arrayOf("Current weight", "Peso attuale", "Poids actuel", "Peso actual"),
    "الهدف" to arrayOf("Goal", "Obiettivo", "Objectif", "Objetivo"),
    "آخر وزن" to arrayOf("Latest weight", "Ultimo peso", "Dernier poids", "Último peso"),
    "غير مسجل" to arrayOf("Not recorded", "Non registrato", "Non enregistré", "Sin registrar"),
    "القياسات والتقدم" to arrayOf("Measurements & progress", "Misure e progressi", "Mesures et progrès", "Medidas y progreso"),
    "سعرات اليوم" to arrayOf("Today's calories", "Calorie di oggi", "Calories du jour", "Calorías de hoy"),
    "سعرات الأكل" to arrayOf("Food calories", "Calorie alimentari", "Calories consommées", "Calorías comidas"),
    "سعرات النشاط" to arrayOf("Activity calories", "Calorie attività", "Calories actives", "Calorías activas"),
    "الخطوات" to arrayOf("Steps", "Passi", "Pas", "Pasos"),
    "المسافة" to arrayOf("Distance", "Distanza", "Distance", "Distancia"),
    "البروتين" to arrayOf("Protein", "Proteine", "Protéines", "Proteína"),
    "الماء" to arrayOf("Water", "Acqua", "Eau", "Agua"),
    "اشرب ماء" to arrayOf("Drink water", "Bevi acqua", "Buvez de l'eau", "Bebe agua"),
    "نشاط الساعة" to arrayOf("Watch activity", "Attività orologio", "Activité montre", "Actividad del reloj"),
    "استمر!" to arrayOf("Keep going!", "Continua!", "Continuez !", "¡Sigue así!"),
    "كجم" to arrayOf("kg", "kg", "kg", "kg"),
    "جم" to arrayOf("g", "g", "g", "g"),
    "سعرة" to arrayOf("kcal", "kcal", "kcal", "kcal"),
    "أكلي اليوم" to arrayOf("Today's food", "Cibo di oggi", "Repas du jour", "Comida de hoy"),
    "اليوميات" to arrayOf("Diary", "Diario", "Journal", "Diario"),
    "+ وجبة" to arrayOf("+ Meal", "+ Pasto", "+ Repas", "+ Comida"),
    "محفوظة" to arrayOf("Saved", "Salvati", "Enregistrés", "Guardados"),
    "الحلة الذكية" to arrayOf("Smart pot", "Pentola smart", "Marmite intelligente", "Olla inteligente"),
    "قاعدة الأكل" to arrayOf("Food database", "Database alimenti", "Base alimentaire", "Base de alimentos"),
    "منتجات أونلاين" to arrayOf("Online products", "Prodotti online", "Produits en ligne", "Productos en línea"),
    "صورة الملصق" to arrayOf("Label photo", "Foto etichetta", "Photo étiquette", "Foto de etiqueta"),
    "صورة وجبة" to arrayOf("Meal photo", "Foto del pasto", "Photo du repas", "Foto de comida"),
    "سجل الطعام" to arrayOf("Food diary", "Diario alimentare", "Journal alimentaire", "Diario de alimentos"),
    "اكتمال تسجيل اليوم" to arrayOf("Day logging complete", "Giornata completata", "Journée complète", "Día completo"),
    "حسب الوجبة" to arrayOf("By meal", "Per pasto", "Par repas", "Por comida"),
    "بالوقت" to arrayOf("By time", "Per orario", "Par heure", "Por hora"),
    "فطار" to arrayOf("Breakfast", "Colazione", "Petit déjeuner", "Desayuno"),
    "غداء" to arrayOf("Lunch", "Pranzo", "Déjeuner", "Almuerzo"),
    "عشاء" to arrayOf("Dinner", "Cena", "Dîner", "Cena"),
    "تخاطيف" to arrayOf("Snacks", "Spuntini", "Collations", "Aperitivos"),
    "السجل الزمني" to arrayOf("Timeline", "Cronologia", "Chronologie", "Cronología"),
    "تعديل" to arrayOf("Edit", "Modifica", "Modifier", "Editar"),
    "حذف" to arrayOf("Delete", "Elimina", "Supprimer", "Eliminar"),
    "حفظ كوجبة" to arrayOf("Save meal", "Salva pasto", "Enregistrer repas", "Guardar comida"),
    "مراجعة قبل التسجيل" to arrayOf("Review before logging", "Verifica prima di registrare", "Vérifier avant d’enregistrer", "Revisar antes de registrar"),
    "تأكيد وإضافة لليوم" to arrayOf("Confirm and add", "Conferma e aggiungi", "Confirmer et ajouter", "Confirmar y añadir"),
    "حفظ التعديل" to arrayOf("Save changes", "Salva modifiche", "Enregistrer modifications", "Guardar cambios"),
    "إلغاء المسودة" to arrayOf("Cancel draft", "Annulla bozza", "Annuler brouillon", "Cancelar borrador"),
    "إضافة وجبة — مسودة" to arrayOf("Add meal — draft", "Aggiungi pasto — bozza", "Ajouter repas — brouillon", "Añadir comida — borrador"),
    "تعديل الوجبة" to arrayOf("Edit meal", "Modifica pasto", "Modifier repas", "Editar comida"),
    "بحث في الأطعمة" to arrayOf("Search foods", "Cerca alimenti", "Rechercher des aliments", "Buscar alimentos"),
    "اسم الأكلة" to arrayOf("Food name", "Nome alimento", "Nom de l’aliment", "Nombre del alimento"),
    "الحصة بالجرام" to arrayOf("Portion in grams", "Porzione in grammi", "Portion en grammes", "Porción en gramos"),
    "سعرة / 100جم" to arrayOf("kcal / 100g", "kcal / 100g", "kcal / 100g", "kcal / 100g"),
    "بروتين / 100جم" to arrayOf("Protein / 100g", "Proteine / 100g", "Protéines / 100g", "Proteína / 100g"),
    "وجباتي المحفوظة" to arrayOf("Saved meals", "Pasti salvati", "Repas enregistrés", "Comidas guardadas"),
    "استخدم وعدّل ثم أكد" to arrayOf("Use, edit & confirm", "Usa, modifica e conferma", "Utiliser, modifier, confirmer", "Usar, editar y confirmar"),
    "احذف من المحفوظات" to arrayOf("Remove saved item", "Rimuovi dai salvati", "Retirer des favoris", "Quitar de guardados"),
    "إضافة منتج / أكلة" to arrayOf("Add food / product", "Aggiungi prodotto / alimento", "Ajouter produit / aliment", "Añadir producto / alimento"),
    "تعديل بيانات الطعام" to arrayOf("Edit food details", "Modifica alimento", "Modifier l’aliment", "Editar alimento"),
    "الاسم" to arrayOf("Name", "Nome", "Nom", "Nombre"),
    "السعرات لكل 100 جرام" to arrayOf("Calories per 100g", "Calorie per 100g", "Calories par 100g", "Calorías por 100g"),
    "البروتين لكل 100 جرام" to arrayOf("Protein per 100g", "Proteine per 100g", "Protéines par 100g", "Proteína por 100g"),
    "حفظ" to arrayOf("Save", "Salva", "Enregistrer", "Guardar"),
    "تصحيح البيانات" to arrayOf("Correct values", "Correggi dati", "Corriger les valeurs", "Corregir valores"),
    "الكل" to arrayOf("All", "Tutti", "Tous", "Todos"),
    "ملصق راجعته" to arrayOf("Reviewed label", "Etichetta verificata", "Étiquette vérifiée", "Etiqueta revisada"),
    "إدخال شخصي" to arrayOf("Personal entry", "Inserimento personale", "Saisie personnelle", "Entrada personal"),
    "بيانات مجتمعية" to arrayOf("Community data", "Dati comunitari", "Données collaboratives", "Datos comunitarios"),
    "تقديرات" to arrayOf("Estimates", "Stime", "Estimations", "Estimaciones"),
    "مجسم الجسم التفاعلي 3D" to arrayOf("Interactive 3D body", "Corpo 3D interattivo", "Corps 3D interactif", "Cuerpo 3D interactivo"),
    "الجسم" to arrayOf("Body", "Corpo", "Corps", "Cuerpo"),
    "الدهون" to arrayOf("Fat areas", "Zone adipose", "Zones adipeuses", "Zonas de grasa"),
    "العضلات" to arrayOf("Muscles", "Muscoli", "Muscles", "Músculos"),
    "أمامي" to arrayOf("Front", "Davanti", "Face", "Frente"),
    "جانبي" to arrayOf("Side", "Lato", "Profil", "Lado"),
    "خلفي" to arrayOf("Back", "Dietro", "Dos", "Espalda"),
    "الصدر" to arrayOf("Chest", "Torace", "Poitrine", "Pecho"),
    "البطن" to arrayOf("Abdomen", "Addome", "Abdomen", "Abdomen"),
    "الوسط" to arrayOf("Waist", "Vita", "Taille", "Cintura"),
    "الأرداف" to arrayOf("Hips", "Fianchi", "Hanches", "Caderas"),
    "الذراع" to arrayOf("Arm", "Braccio", "Bras", "Brazo"),
    "الفخذ" to arrayOf("Thigh", "Coscia", "Cuisse", "Muslo"),
    "الساق" to arrayOf("Calf", "Polpaccio", "Mollet", "Pantorrilla"),
    "النشاط" to arrayOf("Activity", "Attività", "Activité", "Actividad"),
    "الاتصال الصحي" to arrayOf("Health connection", "Connessione salute", "Connexion santé", "Conexión de salud"),
    "الوزن" to arrayOf("Weight", "Peso", "Poids", "Peso"),
    "دهون كلية" to arrayOf("Total body fat", "Grasso totale", "Graisse totale", "Grasa total"),
    "البطن عند السرة" to arrayOf("Belly at navel", "Addome all’ombelico", "Ventre au nombril", "Abdomen en ombligo"),
    "تطور قياسات جسمي عبر الزمن" to arrayOf("Body measurements over time", "Misure del corpo nel tempo", "Mesures corporelles dans le temps", "Medidas corporales a lo largo del tiempo"),
    "7 أيام" to arrayOf("7 days", "7 giorni", "7 jours", "7 días"),
    "30 يوم" to arrayOf("30 days", "30 giorni", "30 jours", "30 días"),
    "آخر 90 قراءة" to arrayOf("Last 90 readings", "Ultime 90 letture", "90 dernières mesures", "Últimas 90 lecturas"),
    "سجل قياسات جديدة" to arrayOf("Record measurements", "Registra misure", "Enregistrer les mesures", "Registrar medidas"),
    "تاريخ YYYY-MM-DD" to arrayOf("Date YYYY-MM-DD", "Data AAAA-MM-GG", "Date AAAA-MM-JJ", "Fecha AAAA-MM-DD"),
    "الوزن / كجم — مطلوب" to arrayOf("Weight / kg — required", "Peso / kg — richiesto", "Poids / kg — requis", "Peso / kg — obligatorio"),
    "الإعدادات والخصوصية" to arrayOf("Settings & privacy", "Impostazioni e privacy", "Paramètres et confidentialité", "Ajustes y privacidad"),
    "أهداف الجسم والتقديرات" to arrayOf("Body goals & estimates", "Obiettivi e stime", "Objectifs et estimations", "Objetivos y estimaciones"),
    "الوزن المستهدف / كجم" to arrayOf("Target weight / kg", "Peso obiettivo / kg", "Poids cible / kg", "Peso objetivo / kg"),
    "حفظ الأهداف والتقديرات" to arrayOf("Save goals", "Salva obiettivi", "Enregistrer objectifs", "Guardar objetivos"),
    "نسخة احتياطية يدوية مشفرة" to arrayOf("Encrypted manual backup", "Backup manuale cifrato", "Sauvegarde manuelle chiffrée", "Copia manual cifrada"),
    "إنشاء نسخة مشفرة وحفظها" to arrayOf("Create encrypted backup", "Crea backup cifrato", "Créer sauvegarde chiffrée", "Crear copia cifrada"),
    "الاسترجاع إلى هذا الجهاز" to arrayOf("Restore to this device", "Ripristina sul dispositivo", "Restaurer sur cet appareil", "Restaurar en este dispositivo"),
    "اختر ملف النسخة للتحقق منه" to arrayOf("Choose backup file", "Scegli il backup", "Choisir sauvegarde", "Elegir copia"),
    "إلغاء الاسترجاع" to arrayOf("Cancel restore", "Annulla ripristino", "Annuler la restauration", "Cancelar restauración"),
    "سياسة الخصوصية المحلية" to arrayOf("Local privacy policy", "Privacy locale", "Confidentialité locale", "Privacidad local"),
    "اللغة" to arrayOf("Language", "Lingua", "Langue", "Idioma"),
    "لغة التطبيق" to arrayOf("App language", "Lingua app", "Langue de l’application", "Idioma de la app"),
    "تغيير لغة الواجهة" to arrayOf("Change interface language", "Cambia lingua interfaccia", "Changer la langue", "Cambiar idioma"),
    "اللغة المحفوظة" to arrayOf("Selected language", "Lingua selezionata", "Langue choisie", "Idioma seleccionado"),
    "تُحفظ اللغة تلقائيًا على هذا الجهاز." to arrayOf("Language is saved automatically on this device.", "La lingua viene salvata sul dispositivo.", "La langue est enregistrée sur cet appareil.", "El idioma se guarda en este dispositivo."),
    "بعض النصوص المتقدمة قد تظهر بالعربية حتى استكمال الترجمة." to arrayOf("Some advanced text is not translated yet.", "Alcuni testi avanzati non sono ancora tradotti.", "Certains textes avancés ne sont pas encore traduits.", "Algunos textos avanzados aún no están traducidos."),
    "اختار صورة للوجبة. النموذج ممكن يقترح أنواع أكل عامة؛ مش بيقدر وزنها أو سعراتها من الصورة." to arrayOf("Choose a meal photo. The model may suggest general foods, but cannot measure portion weight or calories.", "Scegli una foto del pasto. Il modello non misura peso o calorie.", "Choisissez une photo. Le modèle ne mesure ni le poids ni les calories.", "Elige una foto de comida. El modelo no mide peso ni calorías."),
    "اختيار صورة وجبة من المعرض" to arrayOf("Choose meal photo", "Scegli foto del pasto", "Choisir photo du repas", "Elegir foto de comida"),
    "اختر بنفسك" to arrayOf("Choose yourself", "Scegli tu", "Choisissez vous-même", "Elige tú"),
    "أو اكتب اسم الأكل بنفسك" to arrayOf("Or enter food name", "Oppure scrivi il nome", "Ou saisir le nom", "O escribe el nombre"),
    "البحث عن الوجبة ثم تحديد الوزن" to arrayOf("Search food, then enter weight", "Cerca cibo e indica peso", "Chercher puis indiquer poids", "Buscar y poner peso"),
    "وزن الحصة الفعلي بالجرام — مطلوب" to arrayOf("Actual portion weight in grams — required", "Peso reale in grammi — obbligatorio", "Poids réel en grammes — requis", "Peso real en gramos — obligatorio"),
    "تم حفظ جلسة القياس" to arrayOf("Measurements saved", "Misure salvate", "Mesures enregistrées", "Medidas guardadas"),
    "تم حفظ الوجبة" to arrayOf("Meal saved", "Pasto salvato", "Repas enregistré", "Comida guardada"),
    "تسجيل اليوم مكتمل" to arrayOf("Day complete", "Giornata completa", "Journée complète", "Día completo"),
    "التسجيل جزئي" to arrayOf("Logging incomplete", "Registrazione incompleta", "Enregistrement incomplet", "Registro incompleto"),
    "مساعد الوجبة من صورة — ذكاء اصطناعي محلي" to arrayOf("Photo meal assistant — on-device AI", "Assistente foto pasto — IA locale", "Assistant repas photo — IA locale", "Asistente foto comida — IA local"),
    "قيمة صححها المستخدم" to arrayOf("User-corrected value", "Valore corretto dall'utente", "Valeur corrigée par utilisateur", "Valor corregido por usuario"),
    "تقدير عام" to arrayOf("General estimate", "Stima generale", "Estimation générale", "Estimación general"),
    "راجع العبوة" to arrayOf("Check the label", "Controlla l'etichetta", "Vérifiez l'étiquette", "Revisa la etiqueta")
)
private val indices=mapOf("en" to 0,"it" to 1,"fr" to 2,"es" to 3)

internal fun translateUi(text:String,language:String):String {
    if(language=="ar")return text
    val idx=indices[language]?:return text
    uiTranslations[text]?.let{return it[idx]}
    // Simple dynamic labels only. Values/data are preserved verbatim.
    val prefixes=listOf(
        "مصدر القيمة: " to arrayOf("Source: ","Fonte: ","Source : ","Fuente: "),
        "المنطقة: " to arrayOf("Region: ","Zona: ","Région : ","Zona: "),
        "آخر وزن: " to arrayOf("Latest weight: ","Ultimo peso: ","Dernier poids : ","Último peso: "),
        "نتائج البحث: " to arrayOf("Search results: ","Risultati: ","Résultats : ","Resultados: "),
        "آخر قراءة: " to arrayOf("Latest reading: ","Ultima lettura: ","Dernière mesure : ","Última lectura: ")
    )
    for((prefix,translated) in prefixes)if(text.startsWith(prefix))
        return translated[idx]+translateUi(text.substring(prefix.length),language)
    return text
}

/**
 * Shared string-Text rendering wrapper. It localizes text on existing screens
 * without rewriting patient measurements or database values. Other Text
 * overloads remain available from Material3.
 */
@Composable
internal fun Text(
    text:String,
    modifier:Modifier=Modifier,
    color:Color=Color.Unspecified,
    fontSize:TextUnit=TextUnit.Unspecified,
    fontStyle:FontStyle?=null,
    fontWeight:FontWeight?=null,
    fontFamily:FontFamily?=null,
    letterSpacing:TextUnit=TextUnit.Unspecified,
    textDecoration:TextDecoration?=null,
    textAlign:TextAlign?=null,
    lineHeight:TextUnit=TextUnit.Unspecified,
    overflow:TextOverflow=TextOverflow.Clip,
    softWrap:Boolean=true,
    maxLines:Int=Int.MAX_VALUE,
    minLines:Int=1,
    onTextLayout:(TextLayoutResult)->Unit={},
    style:TextStyle=LocalTextStyle.current
) {
    androidx.compose.material3.Text(
        text=translateUi(text,LocalMezanyLanguage.current),
        modifier=modifier,color=color,fontSize=fontSize,fontStyle=fontStyle,
        fontWeight=fontWeight,fontFamily=fontFamily,letterSpacing=letterSpacing,
        textDecoration=textDecoration,textAlign=textAlign,lineHeight=lineHeight,
        overflow=overflow,softWrap=softWrap,maxLines=maxLines,minLines=minLines,
        onTextLayout=onTextLayout,style=style
    )
}
