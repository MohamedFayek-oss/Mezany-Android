package com.example.mezany

import org.junit.Assert.*
import org.junit.Test

class NationalityProfileTest {
    @Test fun optionalFieldHasNoDefaultNationality() {
        assertNull(NationalityProfile.normalize(""))
        assertNull(NationalityProfile.normalize("   "))
        assertEquals("profile_nationality", NationalityProfile.KEY)
    }

    @Test fun keepsExplicitNationalityAndSupportsMoreThanOne() {
        assertEquals("مصري",NationalityProfile.normalize("  مصري  "))
        assertEquals("مصري، إيطالي",NationalityProfile.normalize("  مصري،   إيطالي "))
        assertEquals("Canadian / Egyptian",NationalityProfile.normalize(" Canadian / Egyptian "))
        assertEquals("م".repeat(80),NationalityProfile.normalize("م".repeat(80)))
    }

    private inline fun mustReject(block:()->Unit) {
        try {block();fail("Expected invalid nationality to be rejected")}
        catch (_:IllegalArgumentException) {}
    }

    @Test fun rejectsInvalidOrExcessivelyLongProfile() {
        mustReject { NationalityProfile.normalize("م".repeat(81)) }
        mustReject { NationalityProfile.normalize("مصري\nإيطالي") }
        mustReject { NationalityProfile.normalize("12345") }
        mustReject { NationalityProfile.normalize("\u0000Egyptian") }
    }

    @Test fun allSupportedLanguagesExplainOptionalNationality() {
        for (lang in listOf("en","it","fr","es")) {
            for(text in listOf(
                "الملف الشخصي — الجنسية (اختياري)",
                "جنسية المستخدم (اختياري)",
                "حفظ الجنسية",
                "مسح الجنسية"
            )) {
                assertNotEquals("Missing $lang translation: $text",text,translateUi(text,lang))
            }
        }
        assertEquals("مصري",translateUi("مصري","en"))
    }
}
