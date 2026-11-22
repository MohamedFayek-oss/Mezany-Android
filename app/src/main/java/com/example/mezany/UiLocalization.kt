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
private val additionalUiTranslations=mapOf(
    "1. احفظ قالب وصفة البيت" to arrayOf("1. Save home recipe", "1. Salva ricetta di casa", "1. Enregistrer la recette", "1. Guardar receta casera"),
    "اسم الوصفة: ملوخية / كشري / محشي..." to arrayOf("Recipe name: molokhia / koshari / stuffed veg...", "Ricetta: molokhia / koshari / verdure ripiene...", "Recette : molokhia / koshari / légumes farcis...", "Receta: molokhia / koshari / verduras rellenas..."),
    "بحث باسم المكوّن (اختياري)" to arrayOf("Search ingredient (optional)", "Cerca ingrediente (opzionale)", "Chercher ingrédient (facultatif)", "Buscar ingrediente (opcional)"),
    "اختر مكوّنًا من قاعدة الطعام" to arrayOf("Choose ingredient from database", "Scegli ingrediente dal database", "Choisir un ingrédient de la base", "Elige ingrediente de la base"),
    "لا توجد نتائج للبحث الحالي" to arrayOf("No matching ingredients", "Nessun ingrediente trovato", "Aucun ingrédient trouvé", "Sin ingredientes coincidentes"),
    "عرض كل المكوّنات" to arrayOf("Show all ingredients", "Mostra tutti gli ingredienti", "Voir tous les ingrédients", "Mostrar ingredientes"),
    "وزن هذا المكوّن قبل الطبخ (جرام)" to arrayOf("Raw ingredient weight (g)", "Peso crudo (g)", "Poids avant cuisson (g)", "Peso antes de cocinar (g)"),
    "+ أضف مكوّنًا" to arrayOf("+ Add ingredient", "+ Aggiungi ingrediente", "+ Ajouter ingrédient", "+ Añadir ingrediente"),
    "حفظ قالب الوصفة" to arrayOf("Save recipe template", "Salva ricetta", "Enregistrer recette", "Guardar receta"),
    "2. أنشئ حلة مطبوخة من وصفة محفوظة" to arrayOf("2. Cook a batch from saved recipe", "2. Crea una preparazione", "2. Préparer une marmite", "2. Preparar una olla"),
    "وزن الأكل النهائي بعد الطبخ (جرام)" to arrayOf("Final cooked weight (g)", "Peso dopo cottura (g)", "Poids cuit final (g)", "Peso final cocinado (g)"),
    "الوزن النهائي تقديري وليس مقاسًا" to arrayOf("Final weight is estimated", "Peso finale stimato", "Poids final estimé", "Peso final estimado"),
    "إنشاء الحلة" to arrayOf("Create cooked batch", "Crea preparazione", "Créer la préparation", "Crear preparación"),
    "3. سجل حصتك أنت من الحلة" to arrayOf("3. Log your portion", "3. Registra la porzione", "3. Enregistrer votre portion", "3. Registrar tu porción"),
    "وزن حصتك المأكولة بالجرام" to arrayOf("Portion eaten (g)", "Porzione consumata (g)", "Portion consommée (g)", "Porción consumida (g)"),
    "تأكيد وتسجيل الحصة" to arrayOf("Confirm and log portion", "Conferma e registra", "Confirmer la portion", "Confirmar y registrar"),
    "طريقة حساب الحرق" to arrayOf("How burn is calculated", "Come si calcola il consumo", "Comment la dépense est calculée", "Cómo se calculan las calorías"),
    "أرشيف أنشطة سبق تسجيلها" to arrayOf("Previously logged activity", "Attività registrate", "Activités enregistrées", "Actividad registrada"),
    "سجل قياسين في يومين مختلفين، أو انتظر وصول الوزن من Health Connect." to arrayOf("Record measurements on two different days or wait for Health Connect.", "Registra misure in due giorni diversi o attendi Health Connect.", "Mesurez à deux dates ou attendez Health Connect.", "Registra dos días o espera a Health Connect."),
    "حفظ القياسات" to arrayOf("Save measurements", "Salva misure", "Enregistrer les mesures", "Guardar medidas"),
    "جلسات القياس ومقارنة تاريخين" to arrayOf("Measurement sessions and date comparison", "Misure e confronto date", "Mesures et comparaison des dates", "Medidas y comparación de fechas"),
    "لم تسجل قياسات بعد." to arrayOf("No measurements yet.", "Nessuna misura.", "Aucune mesure.", "Sin medidas."),
    "قارن" to arrayOf("Compare", "Confronta", "Comparer", "Comparar"),
    "تغير الوزن" to arrayOf("Weight change", "Variazione di peso", "Variation du poids", "Cambio de peso"),
    "تقاريري" to arrayOf("Reports", "Report", "Rapports", "Informes"),
    "تقرير محلي — بدون إشعارات أو AI سحابي" to arrayOf("Local report — no cloud AI", "Report locale — senza IA cloud", "Rapport local — sans IA cloud", "Informe local — sin IA en la nube"),
    "شهر سابق" to arrayOf("Previous month", "Mese precedente", "Mois précédent", "Mes anterior"),
    "تقرير الشهر المنتهي" to arrayOf("Last month report", "Report mese scorso", "Rapport du mois passé", "Informe del mes anterior"),
    "لوحة الشهر الجاري" to arrayOf("Current month", "Mese corrente", "Mois en cours", "Mes actual"),
    "أيام الطعام المكتملة" to arrayOf("Complete food-logging days", "Giorni alimentari completi", "Jours alimentaires complets", "Días completos de comida"),
    "مراجعة الخطة — عند فتح التقرير أو طلبك" to arrayOf("Plan review — on demand", "Revisione piano — su richiesta", "Revue du plan — à la demande", "Revisión del plan — a petición"),
    "موافقة للمراجعة" to arrayOf("Approve for review", "Approva per revisione", "Approuver pour examen", "Aprobar revisión"),
    "تأجيل" to arrayOf("Postpone", "Rimanda", "Reporter", "Posponer"),
    "رفض" to arrayOf("Decline", "Rifiuta", "Refuser", "Rechazar"),
    "الأهداف والتفسير" to arrayOf("Goals & interpretation", "Obiettivi e interpretazione", "Objectifs et interprétation", "Objetivos e interpretación"),
    "نشاط الساعة خلال الشهر — Health Connect" to arrayOf("Monthly watch activity — Health Connect", "Attività mensile orologio", "Activité mensuelle montre", "Actividad mensual del reloj"),
    "جاري قراءة نشاط الشهر تلقائيًا..." to arrayOf("Loading monthly activity...", "Caricamento attività mensile...", "Chargement de l’activité mensuelle...", "Cargando actividad mensual..."),
    "إجمالي الخطوات" to arrayOf("Total steps", "Passi totali", "Total des pas", "Pasos totales"),
    "لم تصل" to arrayOf("Not received", "Non ricevuto", "Non reçu", "No recibido"),
    "لم يصل" to arrayOf("Not received", "Non ricevuto", "Non reçu", "No recibido"),
    "غير محدد" to arrayOf("Unspecified", "Non specificato", "Non précisé", "Sin especificar"),
    "غير متاح" to arrayOf("Unavailable", "Non disponibile", "Indisponible", "No disponible"),
    "ربط الساعة التلقائي — Health Connect" to arrayOf("Automatic watch sync — Health Connect", "Sincronizzazione orologio — Health Connect", "Synchronisation montre — Health Connect", "Sincronización del reloj — Health Connect"),
    "جاري قراءة بيانات النشاط تلقائيًا..." to arrayOf("Loading activity from Health Connect...", "Caricamento attività...", "Chargement de l’activité...", "Cargando actividad..."),
    "Health Connect غير مدعوم على الجهاز الحالي." to arrayOf("Health Connect is not supported on this device.", "Health Connect non supportato.", "Health Connect non pris en charge.", "Health Connect no es compatible."),
    "Health Connect يحتاج تثبيتًا أو تحديثًا على هذا الجهاز." to arrayOf("Install or update Health Connect.", "Installa o aggiorna Health Connect.", "Installer ou mettre à jour Health Connect.", "Instala o actualiza Health Connect."),
    "السماح بقراءة نشاط الساعة" to arrayOf("Allow watch activity access", "Consenti accesso all’attività", "Autoriser l’accès à l’activité", "Permitir acceso a actividad"),
    "الاتصال متاح، لكن لم تصل بيانات نشاط لهذا التاريخ بعد." to arrayOf("Connected, but no activity data for this date yet.", "Connesso, ma nessun dato per questa data.", "Connecté, mais aucune donnée à cette date.", "Conectado, pero sin datos para esta fecha."),
    "استكمال أذونات النشاط" to arrayOf("Complete activity permissions", "Completa permessi attività", "Compléter les autorisations", "Completar permisos"),
    "قياسات الميزان — Health Connect" to arrayOf("Scale measurements — Health Connect", "Misure bilancia — Health Connect", "Mesures de balance — Health Connect", "Medidas de báscula — Health Connect"),
    "جاري فحص قياسات الجسم..." to arrayOf("Checking body measurements...", "Controllo misure corpo...", "Vérification des mesures...", "Comprobando medidas..."),
    "Health Connect غير متاح على هذا الجهاز." to arrayOf("Health Connect is unavailable on this device.", "Health Connect non disponibile.", "Health Connect indisponible.", "Health Connect no disponible."),
    "السماح بقراءة قياسات الجسم" to arrayOf("Allow body measurements", "Consenti misure del corpo", "Autoriser les mesures corporelles", "Permitir medidas corporales"),
    "الوزن التلقائي" to arrayOf("Synced weight", "Peso sincronizzato", "Poids synchronisé", "Peso sincronizado"),
    "الوزن: لم يصل" to arrayOf("Weight: not received", "Peso: non ricevuto", "Poids : non reçu", "Peso: no recibido"),
    "نسبة الدهون: لم تصل" to arrayOf("Body fat: not received", "Grasso: non ricevuto", "Graisse : non reçue", "Grasa: no recibida"),
    "BMR: لم يصل" to arrayOf("BMR: not received", "BMR: non ricevuto", "Métabolisme de base : non reçu", "TMB: no recibido"),
    "استكمال أذونات قياسات الجسم" to arrayOf("Complete measurement permissions", "Completa permessi misure", "Compléter les autorisations", "Completar permisos de medidas"),
    "المصدر غير محدد" to arrayOf("Unknown source", "Fonte sconosciuta", "Source inconnue", "Fuente desconocida"),
    "دوّره بإصبعك أو شريط الدوران" to arrayOf("Drag to rotate or use the slider", "Ruota trascinando o con il cursore", "Glissez pour tourner ou utilisez le curseur", "Arrastra para girar o usa el control"),
    "المس على منطقة أو اختر من القائمة:" to arrayOf("Tap a region or choose below:", "Tocca una zona o scegli:", "Touchez une zone ou choisissez :", "Toca una zona o elige:"),
    "لا يوجد قياس محيط لهذه المنطقة" to arrayOf("No circumference recorded for this region", "Nessuna circonferenza registrata", "Aucune mesure de tour pour cette zone", "Sin medida de contorno para esta zona"),
    "تم تطبيق تناسب مفاصل الكتف من الصورة على الرسم (تقريب بصري فقط)" to arrayOf("Shoulder joint ratio applied (visual only)", "Rapporto spalle applicato (solo visivo)", "Rapport épaules appliqué (visuel uniquement)", "Proporción de hombros aplicada (solo visual)"),
    "اللون الذهبي يوضح المناطق فقط، ولا يعني وجود دهون زائدة فيها." to arrayOf("Gold shows regions, not measured fat.", "L’oro indica zone, non grasso misurato.", "La couleur or montre les zones, pas la graisse.", "El dorado muestra zonas, no grasa medida."),
    "العضلات مرسومة للتوضيح، وليست قياسًا لحجمها أو قوتها." to arrayOf("Muscles are illustrative, not measured.", "I muscoli sono illustrativi, non misurati.", "Muscles illustratifs, non mesurés.", "Los músculos son ilustrativos, no medidos."),
    "المجسم نموذج عام؛ تعديل عرض الكتفين من الصورة لا يعيد بناء جسمك الحقيقي." to arrayOf("Generic model; changing shoulder width does not reconstruct your body.", "Modello generico, non ricostruisce il corpo reale.", "Modèle générique, ne reconstitue pas votre corps.", "Modelo genérico, no reconstruye tu cuerpo."),
    "تحليل وضعية الجسم بالذكاء الاصطناعي — محلي" to arrayOf("Body pose AI — on-device", "Analisi postura IA — locale", "Analyse de posture IA — locale", "Análisis de postura IA — local"),
    "جاري استخراج نقاط الجسم من الصورة على الموبايل..." to arrayOf("Detecting pose points on-device...", "Rilevamento punti del corpo...", "Détection des points corporels...", "Detectando puntos corporales..."),
    "مسح الصورة الحالية" to arrayOf("Remove current photo", "Rimuovi foto corrente", "Effacer cette photo", "Eliminar foto actual"),
    "القياس بين الصورتين الأمامية والخلفية مختلف بوضوح. " to arrayOf("Front and back images disagree. ", "Le foto davanti/dietro non concordano. ", "Les vues face et dos diffèrent. ", "Las vistas frontal y trasera difieren. "),
    "لن نطبّق أي تعديل حتى تكون الصورتان متوافقتين." to arrayOf("No adjustment will be applied until both agree.", "Nessuna modifica finché non concordano.", "Aucun ajustement sans accord.", "Sin ajuste hasta que coincidan."),
    "نسب المفاصل متقاربة في الصورتين الأمامية والخلفية." to arrayOf("Joint ratios approximately agree across views.", "Proporzioni simili tra le due viste.", "Rapports articulaires similaires.", "Proporciones similares en ambas vistas."),
    "القياس مبني على زاوية واحدة فقط، والثقة أقل." to arrayOf("Based on a single view; lower confidence.", "Basato su una sola vista, meno affidabile.", "Une seule vue : fiabilité réduite.", "Una sola vista: menor confianza."),
    "تحديث تناسب المجسم" to arrayOf("Update 3D proportions", "Aggiorna proporzioni 3D", "Mettre à jour proportions", "Actualizar proporciones 3D"),
    "تطبيق النسبة الهندسية على المجسم" to arrayOf("Apply ratio to 3D model", "Applica rapporto al modello 3D", "Appliquer au modèle 3D", "Aplicar al modelo 3D"),
    "مسح جلسة الصور بالكامل" to arrayOf("Clear photo session", "Cancella sessione foto", "Effacer la session photo", "Borrar sesión de fotos"),
    "اختَر القياس لعرض الأيام المسجلة والفرق بين أول وآخر قراءة." to arrayOf("Choose a measurement to compare first and last readings.", "Scegli una misura per confrontare le letture.", "Choisissez une mesure pour comparer les relevés.", "Elige una medida para comparar lecturas."),
    "الفترة تنتهي عند تاريخ آخر قياس مسجل؛ الأيام بدون قياسات لا تُحسب كصفر." to arrayOf("Period ends at the latest recorded date; missing days are not zero.", "Il periodo termina all’ultima misura. Giorni mancanti ≠ zero.", "La période finit à la dernière mesure. Jours manquants ≠ zéro.", "El periodo termina en la última medida. Días faltantes ≠ cero."),
    "لسه مفيش قياس متاح. تسجيل الوزن أو المحيط في تاريخين مختلفين هيظهر التغير هنا." to arrayOf("No measurements yet. Record readings on two dates to see progress.", "Nessuna misura. Registra due date per vedere i progressi.", "Aucune mesure. Enregistrez deux dates pour la progression.", "Sin medidas. Registra dos fechas para ver el progreso."),
    "الفترة المختارة فيها قراءة واحدة فقط؛ وسّع المدة للمقارنة بين يومين مختلفين." to arrayOf("Only one reading; choose a longer period.", "Una sola lettura; scegli un periodo maggiore.", "Une seule mesure ; élargissez la période.", "Solo una lectura; amplía el período."),
    "المحور الأفقي يعرض المسافة الفعلية بين تواريخ القياسات، بدون اختراع قراءات للأيام الناقصة." to arrayOf("Chart spacing reflects real dates; missing days are not invented.", "Le date sono distanziate realmente; niente dati inventati.", "Espacement réel des dates, sans inventer de mesures.", "Espaciado real entre fechas; sin inventar valores."),
    "خصوصية ربط نشاط الساعة" to arrayOf("Watch activity privacy", "Privacy attività orologio", "Confidentialité activité montre", "Privacidad de actividad reloj"),
    "إغلاق" to arrayOf("Close", "Chiudi", "Fermer", "Cerrar"),
    "المساعد المحلي" to arrayOf("Local assistant", "Assistente locale", "Assistant local", "Asistente local"),
    "ماذا أستطيع أن أفعل الآن؟" to arrayOf("What can I do now?", "Cosa posso fare?", "Que puis-je faire ?", "¿Qué puedo hacer?"),
    "انتقل إلى أكلي" to arrayOf("Go to Food", "Vai al cibo", "Aller aux repas", "Ir a comida"),
    "انتقل إلى نشاطي" to arrayOf("Go to Activity", "Vai all'attività", "Aller à l'activité", "Ir a actividad"),
    "انتقل إلى جسمي" to arrayOf("Go to Body", "Vai al corpo", "Aller au corps", "Ir al cuerpo"),
    "منطقة: " to arrayOf("Region: ", "Zona: ", "Région : ", "Zona: "),
    "اللون الذهبي" to arrayOf("Gold", "Oro", "Or", "Dorado"),
    "سجل الطعام المكتمل قليل؛ الأفضل تحسين اكتمال البيانات قبل تعديل السعرات." to arrayOf("Too few complete food days; improve logging before changing calorie goals.", "Troppi pochi giorni completi, migliora le registrazioni.", "Peu de jours complets ; améliorez le suivi.", "Pocos días completos; mejora el registro.")
)
private val finalUiTranslations=mapOf(
    "التطبيق محلي — لا حساب ولا رفع سحابي" to arrayOf("Local app — no account or automatic cloud uploads", "App locale — senza account o upload automatici", "Application locale — sans compte ni transfert automatique", "App local — sin cuenta ni subida automática"),
    "BMR يدوي احتياطي عند غياب قراءة Health Connect — سعرة/يوم" to arrayOf("Manual BMR fallback without Health Connect — kcal/day", "BMR manuale se Health Connect manca — kcal/giorno", "Métabolisme de base manuel si Health Connect manque — kcal/jour", "TMB manual sin Health Connect — kcal/día"),
    "تم تحديث الإعدادات بموافقتك" to arrayOf("Settings saved", "Impostazioni salvate", "Paramètres enregistrés", "Ajustes guardados"),
    "تم إنشاء نسخة احتياطية مشفرة" to arrayOf("Encrypted backup created", "Backup cifrato creato", "Sauvegarde chiffrée créée", "Copia cifrada creada"),
    "تشمل الأطعمة والوجبات والحلل والنشاط والقياسات والتقارير وقرارات الخطط، ولا تشمل صور الجسم. النسخة لا تذهب للسحابة تلقائيًا." to arrayOf("Includes food, meals, recipes, activity, measurements and plans, but not body photos. No automatic cloud upload.", "Include cibo, pasti, ricette, attività e misure, non foto. Nessun upload automatico.", "Contient aliments, repas, recettes, activités et mesures, sans photos. Aucun envoi automatique.", "Incluye comidas, recetas, actividad y medidas, no fotos corporales. Sin subida automática."),
    "كلمة مرور النسخة الجديدة (10 أحرف على الأقل)" to arrayOf("Backup password (at least 10 characters)", "Password backup (almeno 10 caratteri)", "Mot de passe (10 caractères minimum)", "Contraseña (mínimo 10 caracteres)"),
    "مهم: احتفظ بكلمة المرور والملف في مكان آمن خارج الموبايل. لو نسيت كلمة المرور قد تفقد إمكانية الاسترجاع." to arrayOf("Keep the backup and password in a safe place away from the phone. Lost passwords cannot be recovered.", "Conserva file e password al sicuro. Non è possibile recuperare la password.", "Gardez le fichier et le mot de passe en lieu sûr. Mot de passe perdu irrécupérable.", "Guarda el archivo y la contraseña en lugar seguro. No se puede recuperar una contraseña perdida."),
    "⚠️ الاسترجاع سيستبدل كل البيانات الحالية فقط بعد ما تراجع الملف وتضغط تأكيد الاستبدال." to arrayOf("Warning: restoring replaces current data only after your explicit confirmation.", "Attenzione: il ripristino sostituisce i dati solo dopo conferma.", "Attention : la restauration remplace les données après votre confirmation.", "Atención: restaurar reemplaza los datos solo tras confirmar."),
    "كلمة مرور النسخة المحفوظة" to arrayOf("Saved backup password", "Password del backup", "Mot de passe de la sauvegarde", "Contraseña de la copia"),
    "راجع جيدًا: العملية ستستبدل بيانات التطبيق الحالية ولا تدمجها." to arrayOf("Review carefully: current app data will be replaced, not merged.", "Attenzione: i dati saranno sostituiti, non uniti.", "Attention : les données seront remplacées, pas fusionnées.", "Revisa: se reemplazarán los datos, no se combinarán."),
    "أؤكد استبدال البيانات الحالية" to arrayOf("Confirm data replacement", "Confermo la sostituzione dati", "Confirmer le remplacement", "Confirmar reemplazo de datos"),
    "تم استرجاع النسخة بنجاح" to arrayOf("Backup restored successfully", "Backup ripristinato", "Sauvegarde restaurée", "Copia restaurada"),
    "تعذر فتح ملف الحفظ" to arrayOf("Cannot open backup file", "Impossibile aprire il file", "Impossible d’ouvrir le fichier", "No se pudo abrir el archivo"),
    "ملف أكبر من الحد المسموح" to arrayOf("File exceeds size limit", "File troppo grande", "Fichier trop volumineux", "Archivo demasiado grande"),
    "النسخة أكبر من الحد المسموح" to arrayOf("Backup exceeds size limit", "Backup troppo grande", "Sauvegarde trop volumineuse", "Copia demasiado grande"),
    "الوجبات والوصفات والحلة الذكية — " to arrayOf("Meals, recipes and smart pot — ", "Pasti, ricette e pentola smart — ", "Repas, recettes et marmite — ", "Comidas, recetas y olla — "),
    "السعرات المسجلة" to arrayOf("Logged calories", "Calorie registrate", "Calories enregistrées", "Calorías registradas"),
    "لا توجد وجبات مسجلة لهذا اليوم." to arrayOf("No meals logged for this day.", "Nessun pasto registrato oggi.", "Aucun repas enregistré ce jour.", "No hay comidas registradas este día."),
    "تراجع عن آخر حذف أو تعديل" to arrayOf("Undo last deletion or edit", "Annulla l’ultima modifica", "Annuler la dernière modification", "Deshacer el último cambio"),
    "اختر أكلة من القاعدة أو أدخل بياناتها. لن تُضاف للسجل قبل التأكيد." to arrayOf("Choose food or enter details. Nothing is logged before confirmation.", "Scegli un alimento o inserisci i dati. Nessuna registrazione prima della conferma.", "Choisissez un aliment ou saisissez ses valeurs. Rien n’est enregistré sans confirmation.", "Elige comida o escribe los datos. Nada se registra antes de confirmar."),
    "لم نجد نتيجة. جرّب جزءًا آخر من الاسم، أو أدخل أكلة جديدة يدويًا." to arrayOf("No results. Try a different part of the name or add food manually.", "Nessun risultato. Prova un altro nome o aggiungi l’alimento.", "Aucun résultat. Essayez un autre nom ou ajoutez l’aliment.", "Sin resultados. Prueba otro nombre o añade el alimento."),
    "لو المكونات أو الزيوت غير معروفة، القيمة تقديرية وليست حقيقة مقاسة." to arrayOf("If ingredients or oils are unknown, calories are estimates.", "Ingredienti o olio sconosciuti: calorie stimate.", "Ingrédients ou huile inconnus : calories estimées.", "Ingredientes o aceite desconocidos: calorías estimadas."),
    "⚠️ وجبة بنفس الاسم اتسجلت خلال آخر 15 دقيقة. هل دي وجبة تانية فعلًا؟" to arrayOf("Warning: same meal logged in the last 15 minutes. Log it again?", "Attenzione: pasto simile registrato negli ultimi 15 minuti. Ripetere?", "Attention : repas identique enregistré il y a moins de 15 minutes. Recommencer ?", "Aviso: misma comida registrada hace menos de 15 minutos. ¿Repetir?"),
    "نعم، أريد تسجيلها مرة أخرى" to arrayOf("Yes, log again", "Sì, registra di nuovo", "Oui, enregistrer de nouveau", "Sí, registrar de nuevo"),
    "احفظ وجبة من اليوميات لتظهر هنا." to arrayOf("Save a meal from the diary to see it here.", "Salva un pasto dal diario per vederlo qui.", "Enregistrez un repas du journal pour le retrouver ici.", "Guarda una comida del diario para verla aquí."),
    "قاعدة الطعام المصرية — بحث فوري بدون إنترنت" to arrayOf("Egyptian food database — instant offline search", "Alimenti egiziani — ricerca offline", "Aliments égyptiens — recherche hors ligne", "Alimentos egipcios — búsqueda sin conexión"),
    "ابحث: رز، فرا، محشي، بانيه..." to arrayOf("Search: rice, chicken, koshari...", "Cerca: riso, pollo, koshari...", "Chercher : riz, poulet, koshari...", "Buscar: arroz, pollo, koshari..."),
    "لا يوجد صنف مطابق لهذا البحث والتصنيف؛ غيّر الفلتر أو أضف صنفًا." to arrayOf("No matching food. Change filter or add an item.", "Nessun alimento. Cambia filtro o aggiungi.", "Aucun aliment. Changez le filtre ou ajoutez-en un.", "Sin coincidencias. Cambia filtro o añade alimento."),
    "تم حفظ بيانات الطعام" to arrayOf("Food details saved", "Alimento salvato", "Aliment enregistré", "Alimento guardado"),
    "تفاصيل: " to arrayOf("Details: ", "Dettagli: ", "Détails : ", "Detalles: "),
    "خطأ" to arrayOf("Error", "Errore", "Erreur", "Error"),
    "مصدر القيمة: " to arrayOf("Value source: ", "Fonte: ", "Source : ", "Fuente: "),
    "اسم المنتج أو رقم الباركود" to arrayOf("Product name or barcode", "Nome prodotto o codice a barre", "Nom ou code-barres", "Nombre o código de barras"),
    "البحث في المنتجات المعبأة — Open Food Facts" to arrayOf("Packaged products — Open Food Facts", "Prodotti confezionati — Open Food Facts", "Produits emballés — Open Food Facts", "Productos envasados — Open Food Facts"),
    "ابحث باسم المنتج أو اكتب الباركود يدويًا. البحث عبر الإنترنت عند الضغط على الزر فقط." to arrayOf("Search by product name or type a barcode. Online search happens only when you tap the button.", "Cerca per nome o codice a barre. La ricerca parte solo quando premi.", "Cherchez un produit ou saisissez un code-barres. Recherche uniquement sur demande.", "Busca por nombre o código de barras. Solo busca en línea al tocar el botón."),
    "جاري البحث..." to arrayOf("Searching...", "Ricerca...", "Recherche...", "Buscando..."),
    "ابحث أونلاين" to arrayOf("Search online", "Cerca online", "Chercher en ligne", "Buscar en línea"),
    "لا توجد منتجات ببيانات سعرات وبروتين كاملة لهذا البحث. جرّب باركودًا آخر أو أضف القيم يدويًا." to arrayOf("No product with complete calories and protein. Try another barcode or enter values manually.", "Nessun prodotto con dati completi. Prova un altro codice o inserisci i valori.", "Aucun produit avec calories et protéines complètes. Essayez un autre code ou saisissez les valeurs.", "Sin productos con calorías y proteínas completas. Usa otro código o añade valores."),
    "استخدم كوجبة" to arrayOf("Use as meal", "Usa come pasto", "Utiliser comme repas", "Usar como comida"),
    "حفظ محليًا" to arrayOf("Save offline", "Salva offline", "Enregistrer localement", "Guardar sin conexión"),
    "راجع بيانات المصدر" to arrayOf("View source data", "Vedi dati originali", "Voir les données source", "Ver datos de origen"),
    "المنتج محفوظ بالفعل في قاعدتك" to arrayOf("Product already saved", "Prodotto già salvato", "Produit déjà enregistré", "Producto ya guardado"),
    "تمت إضافة المنتج إلى قاعدتك المحلية" to arrayOf("Product saved locally", "Prodotto salvato in locale", "Produit enregistré localement", "Producto guardado localmente"),
    "التطبيق لا يرسل وجباتك أو وزنك أو صور جسمك إلى Open Food Facts؛ يرسل فقط كلمات بحث المنتجات أو الباركود عندما تضغط «ابحث أونلاين»." to arrayOf("Mezany sends only the product search or barcode when you tap Search online. Your meals, weight and body photos are not sent.", "Mezany invia solo il termine di ricerca o codice a barre quando premi Cerca. Non invia pasti, peso o foto.", "Seule votre recherche ou le code-barres est envoyé sur demande, jamais repas, poids ou photos.", "Solo se envía la búsqueda o código al pulsar Buscar; no se envían comidas, peso ni fotos."),
    "قراءة الملصق الغذائي من صورة — على الجهاز" to arrayOf("Nutrition label scan — on-device", "Lettura etichetta — locale", "Lecture étiquette — locale", "Lectura de etiqueta — local"),
    "صوّر أو اختار صورة لجدول القيم الغذائية بالإنجليزي، وراجع الأرقام قبل حفظها." to arrayOf("Choose a photo of an English/Latin nutrition label; check values before saving.", "Scegli un’etichetta nutrizionale in caratteri latini e verifica i dati.", "Choisissez une étiquette en caractères latins et vérifiez les chiffres.", "Elige una etiqueta en caracteres latinos y revisa los valores."),
    "اختيار صورة الملصق من المعرض" to arrayOf("Choose nutrition label photo", "Scegli foto etichetta", "Choisir photo étiquette", "Elegir foto de etiqueta"),
    "جاري استخراج النص من الصورة محليًا..." to arrayOf("Reading label on device...", "Lettura etichetta locale...", "Lecture de l’étiquette...", "Leyendo etiqueta localmente..."),
    "النص المقروء (راجع الأصل):" to arrayOf("Detected text (check label):", "Testo rilevato (verifica):", "Texte détecté (vérifiez) :", "Texto detectado (revisa):"),
    "لم نجد تأكيدًا واضحًا أن القيم لكل 100 جرام. اكتب قيم 100 جرام من العبوة بنفسك؛ لا نعتبر قيمة الحصة مساوية لها." to arrayOf("Cannot verify values are per 100g. Enter them manually; serving values are not treated as per-100g.", "Non è chiaro se i valori siano per 100 g. Inseriscili manualmente.", "Valeurs par 100 g non confirmées. Saisissez-les manuellement.", "No se confirma que sean por 100 g. Introduce valores manualmente."),
    "الملصق فيه أكثر من عمود أو وحدة؛ لم نعتمد أرقامًا تلقائيًا. راجع عمود 100 جم بنفسك." to arrayOf("Several columns/units found; no automatic values used. Check per-100g column.", "Rilevate più colonne/unità; controlla 100 g manualmente.", "Plusieurs colonnes/unités ; vérifiez les valeurs pour 100 g.", "Varias columnas/unidades; revisa los valores de 100 g."),
    "اسم المنتج — مطلوب" to arrayOf("Product name — required", "Nome prodotto — obbligatorio", "Nom du produit — requis", "Nombre del producto — obligatorio"),
    "سعرة / 100 جم" to arrayOf("kcal / 100g", "kcal / 100g", "kcal / 100g", "kcal / 100g"),
    "بروتين / 100 جم" to arrayOf("Protein / 100g", "Proteine / 100g", "Protéines / 100g", "Proteína / 100g"),
    "راجعت العبوة وتأكدت أن الرقمين لكل 100 جرام وليسا لكل حصة أو 100 مل." to arrayOf("I checked that both values are per 100g, not per serving or 100ml.", "Ho controllato che i valori siano per 100 g, non per porzione o 100 ml.", "J’ai vérifié que les valeurs sont pour 100 g et non par portion ou 100 ml.", "Comprobé que ambos valores son por 100 g, no por porción ni 100 ml."),
    "حفظ في قاعدة أكلي واستخدامه كوجبة" to arrayOf("Save food and use as meal", "Salva alimento e usa come pasto", "Enregistrer et utiliser comme repas", "Guardar alimento y usar como comida"),
    "التطبيق لا يسجل أي وجبة تلقائيًا؛ راجع الوزن والحصة ثم أكد الإضافة في شاشة الوجبة." to arrayOf("No meal is logged automatically. Review weight and confirm in the meal screen.", "Nessun pasto registrato automaticamente. Controlla peso e conferma.", "Aucun repas enregistré automatiquement. Vérifiez le poids puis confirmez.", "No se registra ninguna comida automáticamente. Revisa peso y confirma."),
    "جاري تحليل الصورة على الموبايل..." to arrayOf("Analyzing photo on-device...", "Analisi foto sul dispositivo...", "Analyse de la photo sur l’appareil...", "Analizando foto en el dispositivo..."),
    "صورة الوجبة المختارة" to arrayOf("Selected meal photo", "Foto del pasto", "Photo du repas", "Foto de comida"),
    "النموذج لم يتعرف على تفاصيل كافية؛ استخدم البحث اليدوي في قاعدة الأكل." to arrayOf("The model could not identify enough detail. Search foods manually.", "Il modello non ha riconosciuto dettagli sufficienti. Cerca manualmente.", "Le modèle ne reconnaît pas assez de détails. Recherchez manuellement.", "El modelo no reconoció detalles suficientes. Busca manualmente."),
    "ما لاحظه النموذج العام (ليس اسمًا مؤكدًا للطبق):" to arrayOf("General image labels (not confirmed food names):", "Etichette generiche (alimento non confermato):", "Étiquettes génériques (aliment non confirmé) :", "Etiquetas generales (alimento sin confirmar):"),
    "لا توجد مطابقة محددة من الصورة مع قاعدة الأكل. استخدم البحث اليدوي." to arrayOf("No specific food match. Use manual search.", "Nessuna corrispondenza. Cerca manualmente.", "Aucune correspondance. Cherchez manuellement.", "Sin coincidencias. Busca manualmente."),
    "أصناف محتملة من القاعدة — اختر بنفسك:" to arrayOf("Possible foods — choose yourself:", "Alimenti possibili — scegli tu:", "Aliments possibles — choisissez :", "Posibles alimentos — elige:"),
    "الصورة لا تقيس وزن الحصة. لازم تكتب وزن الأكل اللي أكلته أنت؛ " to arrayOf("Photo cannot measure portion weight. Enter what you ate; ", "La foto non misura il peso. Inserisci la porzione; ", "La photo ne mesure pas le poids. Saisissez la portion ; ", "La foto no mide el peso. Escribe la porción; "),
    "الاقتراحات قد لا تطابق الطبق الفعلي." to arrayOf("Suggestions may not match the actual meal.", "Le proposte possono essere errate.", "Les suggestions peuvent être incorrectes.", "Las sugerencias pueden ser incorrectas."),
    "مش لاقي الصنف المناسب؟" to arrayOf("Can't find the food?", "Non trovi l'alimento?", "Aliment introuvable ?", "¿No encuentras el alimento?"),
    "مسح صورة الوجبة من الشاشة" to arrayOf("Clear meal photo", "Rimuovi foto del pasto", "Effacer la photo du repas", "Borrar foto de comida"),
    "السعرات لا تُضاف للسجل إلا بعد اختيار الصنف وكتابة وزن الحصة ومراجعة القيمة. الصورة لا تُخزَّن ولا تُرفع للخادم." to arrayOf("Calories are logged only after choosing food, entering grams and confirming. The photo is not saved or uploaded.", "Le calorie si registrano solo dopo la conferma. Foto non salvata o caricata.", "Calories enregistrées uniquement après confirmation. Photo non sauvegardée ou envoyée.", "Calorías solo tras elegir alimento, peso y confirmar. Foto no guardada ni subida."),
    "التصنيف العام قد يخطئ في الأكلات المصرية والمخلوطة. ما زلنا لا نستنتج المقادير أو الزيوت من الصورة." to arrayOf("Generic AI may misidentify Egyptian mixed dishes. It cannot infer ingredients or oil amounts.", "L'IA generica può sbagliare piatti egiziani. Non rileva quantità o olio.", "L’IA générique peut se tromper sur les plats égyptiens ; elle ne mesure pas les ingrédients.", "La IA general puede fallar con platos egipcios y no mide ingredientes ni aceites."),
    "هدف الوزن" to arrayOf("Weight goal", "Obiettivo peso", "Objectif poids", "Meta de peso"),
    "المتبقي" to arrayOf("Remaining", "Rimanente", "Restant", "Restante"),
    "وزنك الحالي / كجم" to arrayOf("Current weight / kg", "Peso attuale / kg", "Poids actuel / kg", "Peso actual / kg"),
    "عرض تفاصيل قياسات الجسم" to arrayOf("View body measurements", "Vedi misure corpo", "Voir les mesures", "Ver medidas corporales"),
    "موجز اليوم" to arrayOf("Daily summary", "Riepilogo giornaliero", "Résumé quotidien", "Resumen diario"),
    "عرض التفاصيل" to arrayOf("View details", "Vedi dettagli", "Voir les détails", "Ver detalles"),
    "المتناول" to arrayOf("Consumed", "Consumate", "Consommées", "Consumidas"),
    "خطوة" to arrayOf("steps", "passi", "pas", "pasos"),
    "حرق النشاط" to arrayOf("Active burn", "Calorie attive", "Dépense active", "Gasto activo"),
    "شرب الماء" to arrayOf("Water intake", "Acqua bevuta", "Eau consommée", "Agua bebida"),
    "صحتك متصلة" to arrayOf("Health connected", "Salute connessa", "Santé connectée", "Salud conectada"),
    "ربط بيانات صحتك" to arrayOf("Connect health data", "Collega dati salute", "Connecter données santé", "Conectar datos de salud"),
    "عرض نشاطك الآن" to arrayOf("View activity", "Vedi attività", "Voir l’activité", "Ver actividad"),
    "ربط Health Connect" to arrayOf("Connect Health Connect", "Collega Health Connect", "Connecter Health Connect", "Conectar Health Connect"),
    "مصدر البيانات الحالي" to arrayOf("Current data source", "Fonte dati attuale", "Source des données", "Fuente de datos"),
    "المزامنة في الخلفية" to arrayOf("Background sync", "Sincronizzazione in background", "Synchronisation en arrière-plan", "Sincronización en segundo plano"),
    "جاري فحص إمكانية التحديث في الخلفية..." to arrayOf("Checking background sync availability...", "Controllo sync in background...", "Vérification de la synchronisation...", "Comprobando sincronización..."),
    "السماح بالمزامنة في الخلفية" to arrayOf("Allow background sync", "Consenti sync in background", "Autoriser synchronisation", "Permitir sincronización"),
    "✓ تحديث الخلفية مفعّل" to arrayOf("✓ Background sync enabled", "✓ Sync in background attiva", "✓ Synchronisation activée", "✓ Sincronización activa"),
    "موجز نشاطك" to arrayOf("Activity summary", "Riepilogo attività", "Résumé d’activité", "Resumen de actividad"),
    "السعرات" to arrayOf("Calories", "Calorie", "Calories", "Calorías"),
    "بيانات النشاط لم تصل بعد." to arrayOf("Activity data not received yet.", "Dati attività non ricevuti.", "Données d’activité non reçues.", "Aún no hay datos de actividad."),
    "العودة إلى الاتصال الصحي" to arrayOf("Back to health connection", "Torna a connessione salute", "Retour à la connexion santé", "Volver a conexión de salud")
)
private val privacyUiTranslations=mapOf(
    "• لا يوجد حساب أو رفع تلقائي لبياناتك الشخصية." to arrayOf("• No account or automatic upload of personal data.", "• Nessun account o upload automatico di dati personali.", "• Aucun compte ni transfert automatique de données personnelles.", "• Sin cuenta ni subida automática de datos personales."),
    "• عند الضغط على «ابحث أونلاين» فقط، يُرسل اسم المنتج أو الباركود إلى Open Food Facts؛ أما سجل الأكل والوزن فلا يُرسلان." to arrayOf("• Only a product name or barcode is sent to Open Food Facts when you tap Search online. Meals and weight stay private.", "• Solo nome prodotto o codice a barre viene inviato quando cerchi online. Pasti e peso rimangono privati.", "• Seul le nom ou code-barres est envoyé lors d’une recherche. Repas et poids restent privés.", "• Solo se envía nombre o código al buscar en línea. Comidas y peso siguen privados."),
    "• صور الجسم والملصقات تُحلّل على الموبايل ولا تُحفَظ في قاعدة بيانات ميزاني." to arrayOf("• Body photos and nutrition labels are processed on-device and not saved in the Mezany database.", "• Foto corporee ed etichette vengono elaborate sul dispositivo e non salvate nel database.", "• Photos du corps et étiquettes analysées sur l’appareil, non conservées dans la base.", "• Fotos corporales y etiquetas se procesan en el móvil sin guardarse en la base."),
    "• النسخ الاحتياطية المشفرة يدوية وAndroid Auto Backup مُعطّل." to arrayOf("• Encrypted backups are manual; Android Auto Backup is disabled.", "• I backup cifrati sono manuali; Android Auto Backup è disattivato.", "• Sauvegardes chiffrées manuelles ; sauvegarde Android désactivée.", "• Copias cifradas manuales; copia automática Android desactivada."),
    "• نشاط الساعة يُقرأ من Health Connect بعد إذنك ولا يُرسَل إلى خادم ميزاني." to arrayOf("• Watch activity is read from Health Connect with your permission and is not sent to a Mezany server.", "• L’attività dall’orologio è letta con il tuo consenso e non inviata a server.", "• Activité de la montre lue avec votre accord, non envoyée au serveur.", "• Actividad del reloj leída con permiso y no enviada a servidores."),
    "يمكنك سحب أي إذن في أي وقت من إعدادات Health Connect. تبقى سجلاتك القديمة محفوظة محليًا ولا تُضاف إلى سعرات نشاط الساعة." to arrayOf("You can revoke permissions anytime in Health Connect. Existing local records remain and aren't added to watch calories.", "Puoi revocare i permessi in Health Connect. I dati locali rimangono separati.", "Vous pouvez retirer les autorisations dans Health Connect. Les données restent locales.", "Puedes revocar permisos en Health Connect. Los datos locales permanecen separados."),
    "ميزاني لا يكتب أي بيانات في Health Connect، ولا يرسل بيانات نشاطك إلى الإنترنت. قراءة البيانات تتم على الجهاز عندما يكون ميزاني مفتوحًا." to arrayOf("Mezany does not write to Health Connect or upload your activity. Data is read on-device when the app is open.", "Mezany non scrive su Health Connect né carica l’attività. Lettura sul dispositivo.", "Mezany n’écrit rien dans Health Connect et n’envoie pas votre activité. Lecture locale.", "Mezany no escribe en Health Connect ni sube tu actividad. Lectura local."),
    "يطلب ميزاني إذن قراءة الخطوات، والمسافة، وسعرات النشاط، ومدة جلسات التمرين من Health Connect، لعرض نشاطك وحساباتك داخل التطبيق تلقائيًا." to arrayOf("Mezany asks to read steps, distance, active calories and exercise duration from Health Connect to show your activity.", "Mezany chiede di leggere passi, distanza, calorie e durata allenamenti da Health Connect.", "Mezany demande l’accès aux pas, à la distance, aux calories actives et aux séances.", "Mezany solicita pasos, distancia, calorías activas y duración de ejercicio de Health Connect."),
    "Windows 10 على جهاز التطوير يحتاج مراجعة تحديثات الأمان قبل استخدام مفاتيح إنتاج أو نشر عام." to arrayOf("Review development machine security before using production signing keys or public releases.", "Verifica la sicurezza del PC di sviluppo prima delle chiavi di produzione.", "Vérifiez la sécurité du PC de développement avant une publication.", "Revisa la seguridad del equipo antes de usar claves de producción.")
)
private val cameraUiTranslations=mapOf(
    "تصوير الوجبة بالكاميرا" to arrayOf(
        "Take a meal photo", "Fotografa il pasto", "Photographier le repas", "Fotografiar la comida"),
    "تصوير الملصق الغذائي بالكاميرا" to arrayOf(
        "Photograph nutrition label", "Fotografa l'etichetta nutrizionale", "Photographier l'étiquette nutritionnelle", "Fotografiar la etiqueta nutricional"),
    "تصوير الباركود بالكاميرا" to arrayOf(
        "Photograph barcode", "Fotografa il codice a barre", "Photographier le code-barres", "Fotografiar el código de barras"),
    "تصوير الجسم أمامي بالكاميرا" to arrayOf(
        "Take front-view body photo", "Fotografa il corpo davanti", "Photographier le corps de face", "Fotografiar el cuerpo de frente"),
    "تصوير الجسم جانبي بالكاميرا" to arrayOf(
        "Take side-view body photo", "Fotografa il corpo di lato", "Photographier le corps de profil", "Fotografiar el cuerpo de perfil"),
    "تصوير الجسم خلفي بالكاميرا" to arrayOf(
        "Take back-view body photo", "Fotografa il corpo da dietro", "Photographier le corps de dos", "Fotografiar el cuerpo por detrás")
)
private val nationalityUiTranslations=mapOf(
    "الملف الشخصي — الجنسية (اختياري)" to arrayOf(
        "Profile — nationality (optional)", "Profilo — nazionalità (facoltativa)", "Profil — nationalité (facultative)", "Perfil — nacionalidad (opcional)"),
    "جنسية المستخدم (اختياري)" to arrayOf(
        "Your nationality (optional)", "La tua nazionalità (facoltativa)", "Votre nationalité (facultative)", "Tu nacionalidad (opcional)"),
    "مثال: مصري أو مصري، إيطالي" to arrayOf(
        "Example: Egyptian or Egyptian, Italian", "Esempio: egiziana o egiziana, italiana", "Exemple : égyptienne ou égyptienne, italienne", "Ejemplo: egipcia o egipcia, italiana"),
    "الجنسية هنا تخصك أنت، مش بلد المطبخ ولا نوع الأكل اللي بتفضله. مش هنستنتج منها أكلك." to arrayOf(
        "Nationality describes you, not a cuisine or your food preference. We do not infer what you eat from it.",
        "La nazionalità riguarda te, non la cucina o i tuoi gusti. Non deduciamo cosa mangi.",
        "La nationalité vous décrit, pas votre cuisine ou vos goûts. Nous n’en déduisons pas vos repas.",
        "Tu nacionalidad no define tu cocina ni tus gustos. No inferimos lo que comes."),
    "اكتب جنسية مختصرة، بحد أقصى 80 حرفًا، ومن غير سطور جديدة." to arrayOf(
        "Enter nationality in one line, maximum 80 characters.",
        "Inserisci la nazionalità in una riga, massimo 80 caratteri.",
        "Saisissez la nationalité sur une ligne, 80 caractères maximum.",
        "Escribe la nacionalidad en una línea, máximo 80 caracteres."),
    "حفظ الجنسية" to arrayOf("Save nationality", "Salva nazionalità", "Enregistrer la nationalité", "Guardar nacionalidad"),
    "مسح الجنسية" to arrayOf("Clear nationality", "Cancella nazionalità", "Effacer la nationalité", "Borrar nacionalidad"),
    "اختياري تمامًا. يُحفظ على جهازك وضمن النسخة الاحتياطية المشفرة فقط؛ لن يُرسل إلى AI أو يُستخدم لترشيح وجبات بدون موافقة منفصلة مستقبلًا." to arrayOf(
        "Entirely optional. Stored locally and in your encrypted backup. Never sent to AI or used for food suggestions without separate future consent.",
        "Facoltativo. Salvato sul dispositivo e nel backup cifrato. Mai inviato all’IA o usato per suggerire piatti senza consenso specifico.",
        "Facultatif. Conservé sur l’appareil et dans la sauvegarde chiffrée. Jamais transmis à l’IA ou utilisé pour suggérer des plats sans accord.",
        "Opcional. Guardado en el dispositivo y copia cifrada. Nunca enviado a IA ni usado para recomendar comidas sin otro consentimiento."),
    "• الجنسية اختيارية، ليست بلد المطبخ، ولا تُرسل للذكاء الاصطناعي تلقائيًا؛ تُضم فقط للنسخة المشفرة التي تنشئها بنفسك." to arrayOf(
        "• Nationality is optional, not a cuisine setting, and is never sent to AI automatically; it is included only in backups you encrypt yourself.",
        "• La nazionalità è facoltativa, non è una cucina e non è inviata all’IA; appare solo nei backup cifrati creati da te.",
        "• La nationalité est facultative, ne définit pas la cuisine et n’est pas envoyée à l’IA ; elle figure seulement dans vos sauvegardes chiffrées.",
        "• La nacionalidad es opcional, no define la cocina ni se envía a IA; solo aparece en copias cifradas que creas.")
)
private val photoQaUiTranslations=mapOf(
    "راجعت الصورة وأؤكد أن تصنيفها المرجعي صحيح ومستقل عن اقتراح النموذج." to arrayOf(
        "I reviewed the photo and confirm the reference label is correct, independent of model suggestions.",
        "Ho verificato la foto e confermo l'etichetta di riferimento indipendente dal modello.",
        "J'ai vérifié la photo et confirme l'étiquette de référence indépendamment des suggestions du modèle.",
        "Revisé la foto y confirmo la etiqueta de referencia sin depender de las sugerencias del modelo."),
    "الصورة دي اتسجلت قبل كده خلال فتح المختبر الحالي؛ اختار صورة مختلفة." to arrayOf(
        "This image was already saved during the current lab session. Choose another photo.",
        "Questa immagine è già stata salvata nella sessione. Scegli un'altra foto.",
        "Cette image a déjà été enregistrée pendant la session. Choisissez-en une autre.",
        "Esta imagen ya se guardó durante la sesión. Elige otra foto."),
    "فحص التكرار يعمل في الجلسة المفتوحة فقط باستخدام بصمة مؤقتة في الذاكرة؛ لا يكتشف التكرارات القديمة أو كل الصور المعدلة، ولا يحفظ البصمة." to arrayOf(
        "Duplicate checking works only in this open session using an in-memory fingerprint. It cannot find older or all edited duplicates, and does not save the fingerprint.",
        "Il controllo dei duplicati vale solo per la sessione, con impronta temporanea in memoria; non trova tutti i duplicati modificati e non salva impronte.",
        "La détection des doublons se limite à la session, avec empreinte temporaire en mémoire. Les anciennes images et certaines variantes échappent au contrôle.",
        "La detección de duplicados solo funciona en esta sesión con huellas temporales en memoria. No detecta variantes antiguas ni guarda huellas."),
    "تغطية عينة الصور — شروط المراجعة" to arrayOf(
        "Photo sample coverage — review prerequisites",
        "Copertura del campione fotografico — requisiti di revisione",
        "Couverture des échantillons photo — conditions de révision",
        "Cobertura de fotos — requisitos de revisión"),
    "العدد والتوزيع الأولي مكتملان — يلزم تحقق بشري مستقل." to arrayOf(
        "Minimum counts and class balance met — independent human review is still required.",
        "Numero e distribuzione minimi raggiunti — serve una revisione umana indipendente.",
        "Effectifs et répartition suffisants — une vérification humaine indépendante reste nécessaire.",
        "Cantidad y distribución mínimas completas — aún se necesita revisión humana independiente."),
    "العينة لم تستوفِ الحد الأدنى من التنوع بعد." to arrayOf(
        "The sample does not yet meet minimum diversity requirements.",
        "Il campione non soddisfa ancora la diversità minima.",
        "L'échantillon ne satisfait pas encore aux exigences de diversité.",
        "La muestra aún no cumple los requisitos mínimos de diversidad."),
    "اكتمال الأعداد لا يثبت دقة التعرف. لازم مراجعة الصور بواسطة بشر، ومنع تكرارها، وتنوع الإضاءة والأجهزة. لا تخزن أداة القياس الصور ولا بصماتها." to arrayOf(
        "Enough samples do not prove recognition accuracy. Human reviewers must check labels, duplicates, lighting and devices. The lab stores neither images nor fingerprints.",
        "Numeri sufficienti non provano la precisione. Servono revisione umana, verifica duplicati e varietà di luci e dispositivi. Nessuna foto o impronta viene salvata.",
        "Les effectifs ne prouvent pas la précision. Il faut vérifier les étiquettes, doublons et conditions de prise de vue. Ni photos ni empreintes ne sont conservées.",
        "Cumplir los mínimos no demuestra precisión. Se necesita revisar etiquetas, duplicados e iluminación y dispositivos. No se guardan fotos ni huellas."),
    "مختبر دقة صور الأكل — اختبار اختياري" to arrayOf(
        "Food photo accuracy lab — optional", "Test di precisione delle foto dei cibi", "Laboratoire photo alimentaire — facultatif", "Prueba de fotos de comida — opcional"),
    "اختار اسم الأكل الصحيح قبل فتح الصورة. ميزاني هيحللها محليًا باستخدام نفس نموذج الوجبات، من غير حفظ الصورة أو إضافة وجبة." to arrayOf(
        "Choose the correct food before opening its photo. On-device classification; no image or meal saved.",
        "Scegli il cibo corretto prima della foto. Analisi locale; nessuna foto o pasto salvato.",
        "Choisissez le plat exact avant sa photo. Analyse locale, sans enregistrer la photo ou le repas.",
        "Elige el alimento correcto antes de la foto. Análisis local, sin guardar fotos ni comidas."),
    "لا تستخدم صورة شخص أو بيانات خاصة. اختر صورًا تملك حق اختبارها، ولا تكرر نفس الصورة في التقييم." to arrayOf(
        "Do not use personal photos. Test only images you have rights to use; avoid duplicates.",
        "Non usare foto personali. Usa immagini autorizzate, senza duplicati.",
        "Évitez les photos personnelles. Utilisez des images autorisées et sans doublons.",
        "No uses fotos personales. Usa imágenes autorizadas sin duplicados."),
    "حدد التصنيف الصحيح قبل الصورة" to arrayOf(
        "Select the reference label first", "Scegli prima l'etichetta corretta", "Sélectionnez d'abord la catégorie correcte", "Selecciona primero la categoría correcta"),
    "اختيار صورة اختبار من المعرض" to arrayOf(
        "Choose test photo from gallery", "Scegli una foto dalla galleria", "Choisir une photo de la galerie", "Elegir foto de la galería"),
    "تصوير عينة اختبار بالكاميرا" to arrayOf(
        "Take a test photo", "Scatta una foto di prova", "Prendre une photo de test", "Tomar foto de prueba"),
    "جاري اختبار الصورة على الجهاز..." to arrayOf(
        "Evaluating photo on device...", "Analisi locale in corso...", "Analyse locale de la photo...", "Analizando foto en el dispositivo..."),
    "نتيجة العينة — قبل الحفظ" to arrayOf(
        "Sample result — not saved", "Risultato — non salvato", "Résultat — non enregistré", "Resultado — sin guardar"),
    "حفظ نتيجة الاختبار فقط" to arrayOf(
        "Save QA result only", "Salva solo il risultato", "Enregistrer seulement le résultat", "Guardar solo el resultado"),
    "إلغاء نتيجة العينة" to arrayOf(
        "Discard sample result", "Scarta il risultato", "Ignorer ce résultat", "Descartar resultado"),
    "تقرير الاختبارات المحلية" to arrayOf(
        "Local evaluation report", "Rapporto delle prove locali", "Rapport des tests locaux", "Informe de pruebas locales"),
    "مسح نتائج المختبر" to arrayOf(
        "Clear QA results", "Cancella risultati del test", "Effacer les résultats", "Borrar resultados"),
    "تأكيد مسح نتائج المختبر" to arrayOf(
        "Confirm clearing QA results", "Conferma cancellazione", "Confirmer la suppression", "Confirmar eliminación"),
    "إلغاء المسح" to arrayOf(
        "Cancel clearing", "Annulla cancellazione", "Annuler la suppression", "Cancelar eliminación"),
    "الصورة ليست لطعام" to arrayOf(
        "Not food", "Non è cibo", "Pas de nourriture", "No es comida"),
    "الصورة ملتبسة / لا يمكن تحديد الأكل" to arrayOf(
        "Ambiguous / unknown food", "Cibo ambiguo / sconosciuto", "Plat ambigu / inconnu", "Comida ambigua / desconocida"),
    "لا توجد اقتراحات" to arrayOf(
        "No suggestions", "Nessun suggerimento", "Aucune suggestion", "Sin sugerencias"),
    "تصدير تقرير الاختبارات CSV" to arrayOf(
        "Export QA results as CSV", "Esporta risultati CSV", "Exporter les résultats CSV", "Exportar resultados CSV"),
    "التقرير للتقييم فقط؛ يحتوي على التصنيف والاقتراحات والزمن دون صور أو بيانات المستخدم." to arrayOf(
        "QA only: labels, suggestions and timing; no photos or personal data.",
        "Solo QA: categorie, suggerimenti e tempi; nessuna foto o dato personale.",
        "Évaluation seule : catégories, suggestions et durées, sans photos ni données personnelles.",
        "Solo evaluación: etiquetas, sugerencias y tiempos; sin fotos ni datos personales.")
)
private val finishQaUiTranslations=mapOf(
    "يُستخدم BMR القادم من Health Connect تلقائيًا عند وصوله. الرقم اليدوي احتياطي فقط إذا لم تصل قراءة BMR من الميزان. التقدير القديم 1551 غير معتمد تلقائيًا." to arrayOf(
        "Health Connect BMR is used automatically when available. Manual BMR is only a fallback when the scale provides no reading. The old 1551 estimate is never applied automatically.",
        "Il BMR di Health Connect viene usato se disponibile. Il valore manuale è solo di riserva quando manca la misura della bilancia. La vecchia stima 1551 non è applicata automaticamente.",
        "Le BMR de Health Connect est utilisé quand il est disponible. La valeur manuelle ne sert qu'en l'absence de mesure de la balance. L'ancienne estimation 1551 n'est pas appliquée automatiquement.",
        "Se usa el BMR de Health Connect si está disponible. El valor manual solo se utiliza cuando no hay medición de la báscula. La estimación antigua de 1551 no se aplica automáticamente."),
    "محتويات النسخة:" to arrayOf(
        "Backup contents:", "Contenuto del backup:", "Contenu de la sauvegarde :", "Contenido de la copia:")
)
private val versionUiTranslations=mapOf(
    "إصدار التطبيق" to arrayOf("App version", "Versione app", "Version de l'application", "Versión de la aplicación"),
    "تأكد من رقم الإصدار بعد التحديث. لا تحذف التطبيق أو بياناته لتثبيت نسخة جديدة." to arrayOf(
        "Check the version after updating. Do not uninstall the app or erase its data to update.",
        "Controlla la versione dopo l'aggiornamento. Non disinstallare l'app né cancellarne i dati.",
        "Vérifiez la version après la mise à jour. Ne désinstallez pas l'application et n'effacez pas ses données.",
        "Comprueba la versión tras actualizar. No desinstales la aplicación ni borres sus datos.")
)
private val foodDiaryPolishTranslations=mapOf(
    "الوجبات والوصفات والحلة الذكية" to arrayOf("Meals, recipes and smart pot", "Pasti, ricette e pentola smart", "Repas, recettes et marmite intelligente", "Comidas, recetas y olla inteligente"),
    "تاريخ الوجبات" to arrayOf("Meal date", "Data dei pasti", "Date des repas", "Fecha de comidas"),
    "اليوم" to arrayOf("Today", "Oggi", "Aujourd’hui", "Hoy"),
    "يوم سابق" to arrayOf("Past day", "Giorno precedente", "Jour précédent", "Día anterior"),
    "العودة لليوم" to arrayOf("Back to today", "Torna a oggi", "Revenir à aujourd’hui", "Volver a hoy"),
    "آخر يوم مسجل" to arrayOf("Latest logged day", "Ultimo giorno registrato", "Dernier jour enregistré", "Último día registrado"),
    "لسه مفيش وجبات مسجلة. ابدأ بإضافة أول وجبة." to arrayOf(
        "No meals logged yet. Start by adding your first meal.",
        "Non hai ancora registrato pasti. Inizia aggiungendo il primo pasto.",
        "Aucun repas enregistré pour le moment. Ajoutez votre premier repas.",
        "Aún no has registrado comidas. Empieza por añadir la primera."),
    "لا توجد وجبات للتاريخ المختار" to arrayOf(
        "No meals on the selected date",
        "Nessun pasto nella data selezionata",
        "Aucun repas à la date choisie",
        "No hay comidas en la fecha elegida"),
    "الوجبات القديمة بتظهر لما تختار تاريخ تسجيلها. تقدر ترجع لآخر يوم مسجل من الزر اللي فوق." to arrayOf(
        "Older meals appear when you choose their recorded date. Use the button above to jump to your latest logged day.",
        "I pasti precedenti compaiono selezionando la data giusta. Usa il pulsante sopra per passare all'ultimo giorno registrato.",
        "Les anciens repas apparaissent à leur date d'enregistrement. Utilisez le bouton ci-dessus pour retrouver le dernier jour enregistré.",
        "Las comidas anteriores aparecen al elegir su fecha. Usa el botón de arriba para ir al último día registrado.")
)
private val photoAndTypingTranslations=mapOf(
    "التصوير يعمل بتحليل محلي محدود. لا يمكن استخراج مكونات الطبق المصري أو وزنه وسعراته تلقائيًا؛ Gemini غير متصل." to arrayOf(
        "Photo analysis is limited and on-device. It cannot automatically identify an Egyptian dish's ingredients, weight or calories; Gemini is not connected.",
        "L'analisi foto è limitata e locale. Non può identificare automaticamente ingredienti, peso o calorie del piatto; Gemini non è collegato.",
        "L'analyse photo locale est limitée. Elle ne peut pas identifier automatiquement les ingrédients, le poids ou les calories ; Gemini n'est pas connecté.",
        "El análisis local de fotos es limitado. No puede identificar automáticamente ingredientes, peso ni calorías; Gemini no está conectado."),
    "تم تحليل الصورة على الموبايل. التصنيفات التالية عامة وقد لا تصف الطبق الحقيقي." to arrayOf(
        "Photo analyzed on your device. The following labels are general and may not describe the actual dish.",
        "Foto analizzata sul dispositivo. Le categorie sono generiche e potrebbero non descrivere il piatto.",
        "Photo analysée sur cet appareil. Les catégories sont générales et peuvent ne pas décrire le plat.",
        "Foto analizada en el dispositivo. Las categorías son generales y pueden no describir el plato."),
    "جاري البحث في قاعدة الأكل..." to arrayOf(
        "Searching the food catalog...", "Ricerca nel catalogo alimentare...",
        "Recherche dans le catalogue d'aliments...", "Buscando en el catálogo de alimentos...")
)
private val referencePortraitTranslations=mapOf(
    "نموذج الجسم" to arrayOf("Body reference", "Modello del corpo", "Modèle corporel", "Modelo corporal"),
    "اختار النوع لعرض النموذج المرجعي" to arrayOf(
        "Choose the reference you want to view",
        "Scegli il modello di riferimento da visualizzare",
        "Choisissez le modèle de référence à afficher",
        "Elige el modelo de referencia que quieres ver"),
    "ذكر" to arrayOf("Male", "Maschile", "Masculin", "Masculino"),
    "أنثى" to arrayOf("Female", "Femminile", "Féminin", "Femenino"),
    "مفيش نموذج محدد. اختار ذكر أو أنثى علشان يظهر النموذج." to arrayOf(
        "No model selected. Choose male or female to show a reference image.",
        "Nessun modello selezionato. Scegli maschile o femminile.",
        "Aucun modèle sélectionné. Choisissez masculin ou féminin.",
        "No hay modelo seleccionado. Elige masculino o femenino."),
    "عدم تحديد نموذج" to arrayOf(
        "Clear model selection","Cancella selezione","Effacer la sélection","Borrar selección"),
    "الصورة مرجع شكلي فقط، مش صورة جسمك الحقيقي ولا قياس لمكان الدهون أو حجم العضلات. اختيارك اختياري ومحفوظ على جهازك." to arrayOf(
        "This is a visual reference, not a scan of your body or a measurement of where fat or muscle is located. Your optional choice stays on your device.",
        "Immagine illustrativa, non una scansione del tuo corpo né una misura del grasso o dei muscoli. La scelta resta sul dispositivo.",
        "Image de référence, pas un scan de votre corps ni une mesure des graisses ou des muscles. Votre choix reste sur l'appareil.",
        "Imagen de referencia, no un escaneo de tu cuerpo ni una medición de grasa o músculo. Tu elección queda en el dispositivo."),
    "نموذج رجل مرجعي من الأمام" to arrayOf(
        "Front-facing male body reference",
        "Modello maschile visto di fronte",
        "Modèle masculin vu de face",
        "Modelo masculino de frente"),
    "نموذج امرأة مرجعي من الأمام" to arrayOf(
        "Front-facing female body reference",
        "Modello femminile visto di fronte",
        "Modèle féminin vu de face",
        "Modelo femenino de frente"),
    "نموذج مرجعي اختياري وقياساتك الحقيقية" to arrayOf(
        "Optional visual reference and your real measurements",
        "Immagine di riferimento e misure reali",
        "Référence visuelle facultative et vos mesures",
        "Referencia visual opcional y tus medidas"),
    "الصورة المرجعية ليست جسمك الفعلي؛ قياس توزيع الدهون بالصور ليس منفذًا بعد." to arrayOf(
        "The reference is not your actual body; photo-based regional fat measurements are not available.",
        "La figura non è il tuo corpo; la misura del grasso localizzato da foto non è disponibile.",
        "La référence ne représente pas votre corps; la mesure des graisses par photo n'est pas disponible.",
        "La imagen no es tu cuerpo; no hay medición de grasa por zonas a partir de fotos.")
)
private val visualMorphTranslations=mapOf(
    "عرض التغير التقريبي حسب القياسات" to arrayOf(
        "Illustrate change using saved measurements",
        "Illustra il cambiamento dalle misure salvate",
        "Illustrer le changement selon les mesures enregistrées",
        "Ilustrar cambios con medidas guardadas"),
    "الفرق البصري تقديري ومحدود، مقارنة بأول قياس محفوظ، وليس شكل جسمك الحقيقي أو خريطة الدهون." to arrayOf(
        "This limited visual effect compares measurements over time; it is not your actual body shape or a body-fat map.",
        "Questa variazione visiva limitata confronta misure nel tempo; non riproduce il tuo corpo né mappa il grasso.",
        "Cet effet visuel limité compare les mesures au fil du temps; ce n'est ni votre corps réel ni une carte des graisses.",
        "Este efecto visual limitado compara medidas a lo largo del tiempo; no es tu cuerpo real ni un mapa de grasa."),
    "التغيير البصري يحتاج قياسين بتاريخين مختلفين. قراءة واحدة أو نسبة الدهون الكلية لا تحدد شكل مناطق الجسم." to arrayOf(
        "Visual change needs two readings on different dates. A single reading or overall body-fat percentage cannot determine regional body shape.",
        "La variazione visiva richiede due letture in date diverse. Una misura sola o il grasso totale non indica la forma delle singole zone.",
        "La variation visuelle nécessite deux mesures à des dates différentes. Une seule mesure ou le pourcentage global de graisse ne suffit pas à définir la forme locale.",
        "El cambio visual necesita dos mediciones en fechas distintas. Una lectura o el porcentaje total de grasa no indican la forma de cada zona.")
)
private val indices=mapOf("en" to 0,"it" to 1,"fr" to 2,"es" to 3)

private val dynamicUiPrefixes=listOf(
    "مصدر القيمة: " to arrayOf("Source: ","Fonte: ","Source : ","Fuente: "),
    "المنطقة: " to arrayOf("Region: ","Zona: ","Région : ","Zona: "),
    "آخر وزن: " to arrayOf("Latest weight: ","Ultimo peso: ","Dernier poids : ","Último peso: "),
    "نتائج البحث: " to arrayOf("Search results: ","Risultati: ","Résultats : ","Resultados: "),
    "فترة الوزن: " to arrayOf("Weight comparison: ","Confronto peso: ","Comparaison du poids : ","Comparación de peso: "),
    "فترة المحيطات: " to arrayOf("Circumference comparison: ","Confronto circonferenze: ","Comparaison des mensurations : ","Comparación de perímetros: "),
    "فرق الوزن بين القراءتين: " to arrayOf("Weight change: ","Variazione peso: ","Changement de poids : ","Cambio de peso: "),
    "آخر قراءة: " to arrayOf("Latest reading: ","Ultima lettura: ","Dernière mesure : ","Última lectura: ")
)

internal fun translateUi(text:String,language:String):String {
    if(language=="ar")return text
    val idx=indices[language]?:return text
    (uiTranslations[text] ?: additionalUiTranslations[text] ?: finalUiTranslations[text] ?: privacyUiTranslations[text] ?: cameraUiTranslations[text] ?: nationalityUiTranslations[text] ?: photoQaUiTranslations[text] ?: finishQaUiTranslations[text] ?: versionUiTranslations[text] ?: foodDiaryPolishTranslations[text] ?: photoAndTypingTranslations[text] ?: referencePortraitTranslations[text] ?: visualMorphTranslations[text])?.let{return it[idx]}
    // Simple dynamic labels only. Values/data are preserved verbatim.
    for((prefix,translated) in dynamicUiPrefixes)if(text.startsWith(prefix))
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
