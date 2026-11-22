package com.example.mezany

import org.junit.Assert.*
import org.junit.Test

class UiLocalizationTest {
    @Test fun languagesAreSelectableAndInvalidIsSafe() {
        assertEquals(listOf("ar","en","it","fr","es"),availableLanguages.map{it.code})
        assertEquals("ar",languageCode(null))
        assertEquals("ar",languageCode("invalid"))
        assertEquals("es",languageCode("es"))
    }
    @Test fun navigationAndSettingsTranslateIntoAllLanguages() {
        val expected=mapOf(
            "en" to "Settings",
            "it" to "Impostazioni",
            "fr" to "Paramètres",
            "es" to "Ajustes"
        )
        for((code,value) in expected) {
            assertEquals(value,translateUi("الإعدادات",code))
            assertNotEquals("يومي",translateUi("يومي",code))
        }
    }
    @Test fun cameraActionsTranslateAcrossAllSupportedLanguages() {
        val actions=listOf(
            "تصوير الوجبة بالكاميرا",
            "تصوير الملصق الغذائي بالكاميرا",
            "تصوير الباركود بالكاميرا",
            "تصوير الجسم أمامي بالكاميرا",
            "تصوير الجسم جانبي بالكاميرا",
            "تصوير الجسم خلفي بالكاميرا"
        )
        for (code in listOf("en","it","fr","es")) {
            for (action in actions) {
                val translated=translateUi(action,code)
                assertNotEquals("Missing camera translation for $code: $action",action,translated)
                assertTrue(translated.isNotBlank())
            }
        }
    }
    @Test fun photoQaLabControlsTranslateAcrossAllSupportedLanguages() {
        val keys=listOf(
            "مختبر دقة صور الأكل — اختبار اختياري",
            "حدد التصنيف الصحيح قبل الصورة",
            "اختيار صورة اختبار من المعرض",
            "تصوير عينة اختبار بالكاميرا",
            "تقرير الاختبارات المحلية",
            "راجعت الصورة وأؤكد أن تصنيفها المرجعي صحيح ومستقل عن اقتراح النموذج.",
            "الصورة دي اتسجلت قبل كده خلال فتح المختبر الحالي؛ اختار صورة مختلفة.",
            "فحص التكرار يعمل في الجلسة المفتوحة فقط باستخدام بصمة مؤقتة في الذاكرة؛ لا يكتشف التكرارات القديمة أو كل الصور المعدلة، ولا يحفظ البصمة.",
            "تغطية عينة الصور — شروط المراجعة",
            "العدد والتوزيع الأولي مكتملان — يلزم تحقق بشري مستقل.",
            "العينة لم تستوفِ الحد الأدنى من التنوع بعد.",
            "حفظ نتيجة الاختبار فقط",
            "مسح نتائج المختبر",
            "تأكيد مسح نتائج المختبر",
            "الصورة ليست لطعام",
            "الصورة ملتبسة / لا يمكن تحديد الأكل"
        )
        for(lang in listOf("en","it","fr","es"))
            for(key in keys)
                assertNotEquals("Missing $lang translation for $key",key,translateUi(key,lang))
    }

    @Test fun finishQualitySafetyMessagesTranslateWithoutChangingData() {
        val safetyText="يُستخدم BMR القادم من Health Connect تلقائيًا عند وصوله. الرقم اليدوي احتياطي فقط إذا لم تصل قراءة BMR من الميزان. التقدير القديم 1551 غير معتمد تلقائيًا."
        for(lang in listOf("en","it","fr","es")) {
            assertNotEquals("BMR guidance untranslated: $lang",safetyText,translateUi(safetyText,lang))
            assertNotEquals("Backup preview untranslated: $lang","محتويات النسخة:",translateUi("محتويات النسخة:",lang))
        }
        // Backup contents are user records and must not be machine-translated.
        val saved="2026-11-19: فول بالزيت — 130 سعرة"
        assertEquals(saved,translateUi(saved,"en"))
    }

    @Test fun installedVersionScreenIsTranslatedWithoutChangingVersionNumber() {
        val title="إصدار التطبيق"
        val safety="تأكد من رقم الإصدار بعد التحديث. لا تحذف التطبيق أو بياناته لتثبيت نسخة جديدة."
        for(lang in listOf("en","it","fr","es")) {
            assertNotEquals(title,translateUi(title,lang))
            assertNotEquals(safety,translateUi(safety,lang))
            assertEquals("0.13.3-beta",translateUi("0.13.3-beta",lang))
        }
    }

    @Test fun selectedMealDayControlsAndEmptyStatesTranslateAcrossLanguages() {
        val keys=listOf(
            "الوجبات والوصفات والحلة الذكية","تاريخ الوجبات","اليوم","يوم سابق",
            "العودة لليوم","آخر يوم مسجل",
            "لا توجد وجبات للتاريخ المختار",
            "الوجبات القديمة بتظهر لما تختار تاريخ تسجيلها. تقدر ترجع لآخر يوم مسجل من الزر اللي فوق.",
            "لسه مفيش وجبات مسجلة. ابدأ بإضافة أول وجبة."
        )
        for(language in listOf("en","it","fr","es")) {
            for(key in keys) {
                assertNotEquals("Missing $language diary translation: $key",
                    key,translateUi(key,language))
            }
            assertEquals("2026-11-19",translateUi("2026-11-19",language))
        }
    }

    @Test fun photoLimitationsAndDebouncedSearchStatusTranslateWithoutChangingUserData() {
        val labels=listOf(
            "التصوير يعمل بتحليل محلي محدود. لا يمكن استخراج مكونات الطبق المصري أو وزنه وسعراته تلقائيًا؛ Gemini غير متصل.",
            "تم تحليل الصورة على الموبايل. التصنيفات التالية عامة وقد لا تصف الطبق الحقيقي.",
            "جاري البحث في قاعدة الأكل..."
        )
        for(lang in listOf("en","it","fr","es")) {
            for(label in labels) {
                assertNotEquals("Missing $lang photo/performance label: $label",
                    label,translateUi(label,lang))
            }
            val userFood="كشري بصلصة حارة"
            assertEquals(userFood,translateUi(userFood,lang))
        }
    }

    @Test fun referencePortraitSelectionAndSafetyCopyAreTranslated() {
        val fields=listOf(
            "نموذج الجسم","اختار النوع لعرض النموذج المرجعي","ذكر","أنثى",
            "مفيش نموذج محدد. اختار ذكر أو أنثى علشان يظهر النموذج.",
            "عدم تحديد نموذج",
            "الصورة مرجع شكلي فقط، مش صورة جسمك الحقيقي ولا قياس لمكان الدهون أو حجم العضلات. اختيارك اختياري ومحفوظ على جهازك.",
            "نموذج رجل مرجعي من الأمام","نموذج امرأة مرجعي من الأمام",
            "نموذج مرجعي اختياري وقياساتك الحقيقية",
            "الصورة المرجعية ليست جسمك الفعلي؛ قياس توزيع الدهون بالصور ليس منفذًا بعد."
        )
        for(language in listOf("en","it","fr","es"))
            for(field in fields)
                assertNotEquals("Missing translation: $language / $field",
                    field,translateUi(field,language))
        assertEquals("غير معرّف",translateUi("غير معرّف","ar"))
    }

    @Test fun bodyVisualComparisonSafetyAndSwitchCopyTranslate() {
        val lines=listOf(
            "عرض التغير التقريبي حسب القياسات",
            "الفرق البصري تقديري ومحدود، مقارنة بأول قياس محفوظ، وليس شكل جسمك الحقيقي أو خريطة الدهون.",
            "التغيير البصري يحتاج قياسين بتاريخين مختلفين. قراءة واحدة أو نسبة الدهون الكلية لا تحدد شكل مناطق الجسم."
        )
        for(lang in listOf("en","it","fr","es")) {
            for(line in lines) {
                assertNotEquals("Missing visual-model translation: $lang - $line",
                    line,translateUi(line,lang))
            }
            assertTrue(translateUi("فترة الوزن: 2026-11-01 — 2026-11-20",lang)
                .contains("2026-11-20"))
            assertTrue(translateUi("فرق الوزن بين القراءتين: -4.5 كجم",lang)
                .contains("-4.5"))
        }
    }

    @Test fun fallbackKeepsUntranslatedOrUserTextExactly() {
        val personValue="الطعام الذي سجلته اليوم: 250"
        assertEquals(personValue,translateUi(personValue,"fr"))
        assertEquals("الإعدادات",translateUi("الإعدادات","ar"))
        assertEquals(personValue,translateUi(personValue,"invalid"))
    }
    @Test fun textInterpolationLabelsKeepRecordedValues() {
        assertEquals("Region: Abdomen",translateUi("المنطقة: Abdomen","en"))
        assertEquals("Latest weight: 82.5",translateUi("آخر وزن: 82.5","en"))
    }
}
