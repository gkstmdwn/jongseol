package com.example.privacygalleryscanner.data.detector

import kotlin.math.max

class PiiPatternScorer {
    private val residentIdRegex = Regex("""\b\d{6}[-\s]?[1-8]\d{6}\b""")
    private val emailRegex = Regex("""[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}""")
    private val phoneRegex = Regex(
        pattern = """(?:\+82[-\s]?)?(?:0?1[016789]|0[2-6][1-5]?|070)[-\s]?\d{3,4}[-\s]?\d{4}""",
    )
    private val cardRegex = Regex("""(?:\d[ -]?){13,19}""")
    private val accountRegex = Regex("""\b\d{2,6}[-\s]?\d{2,6}[-\s]?\d{2,8}(?:[-\s]?\d{1,6})?\b""")
    private val addressRegex = Regex(
        pattern = """(서울|부산|대구|인천|광주|대전|울산|세종|경기|강원|충북|충남|전북|전남|경북|경남|제주|도로명|번길|아파트|빌라|오피스텔|우편번호|주소|[가-힣]{2,}(?:로|길)\s?\d+)""",
    )
    private val otpRegex = Regex(
        pattern = """(OTP|인증\s?번호|확인\s?번호|보안\s?코드|verification\s?code|인증\s?코드)(?:\D{0,12}\d{4,8})?""",
        options = setOf(RegexOption.IGNORE_CASE),
    )
    private val documentKeywordRegex = Regex(
        pattern = """(주민등록증|운전면허증|여권|학생증|계좌|통장|카드번호|주소|이름|성명|전화번호|연락처|생년월일|택배|송장|영수증|병원|처방)""",
    )

    fun score(text: String): PrivacyDetectionResult {
        val reasons = buildList {
            addMatches(text, residentIdRegex, PrivacyType.RESIDENT_ID, 1.0f, ::maskResidentId)
            addMatches(text, cardRegex, PrivacyType.CARD_NUMBER, 0.95f) { value ->
                val digits = value.onlyDigits()
                if (digits.length in 13..19 && digits.isLikelyCardNumber()) {
                    maskNumeric(value)
                } else {
                    null
                }
            }
            addMatches(text, phoneRegex, PrivacyType.PHONE, 0.85f, ::maskPhone)
            addMatches(text, otpRegex, PrivacyType.OTP, 0.80f, ::maskOtp)
            addMatches(text, emailRegex, PrivacyType.EMAIL, 0.75f, ::maskEmail)
            addMatches(text, addressRegex, PrivacyType.ADDRESS, 0.65f) { "주소 관련 표현" }
            addMatches(text, accountRegex, PrivacyType.ACCOUNT_NUMBER, 0.55f) { value ->
                val digits = value.onlyDigits()
                if (digits.length in 10..16) maskNumeric(value) else null
            }
            addMatches(text, documentKeywordRegex, PrivacyType.DOCUMENT_KEYWORD, 0.45f) { it }
        }.distinctBy { "${it.type}:${it.matched}" }

        val maxWeight = reasons.maxOfOrNull { it.weight } ?: 0f
        val distinctTypeCount = reasons.map { it.type }.distinct().size
        val multipleReasonBonus = max(0, distinctTypeCount - 1).coerceAtMost(4) * 0.05f
        val score = (maxWeight + multipleReasonBonus).coerceIn(0f, 1f)

        return PrivacyDetectionResult(
            score = score,
            detectedText = text,
            reasons = reasons,
        )
    }

    private fun MutableList<PrivacyReason>.addMatches(
        text: String,
        regex: Regex,
        type: PrivacyType,
        weight: Float,
        mask: (String) -> String?,
    ) {
        regex.findAll(text).forEach { match ->
            val masked = mask(match.value.trim())
            if (!masked.isNullOrBlank()) {
                add(
                    PrivacyReason(
                        type = type,
                        matched = masked,
                        weight = weight,
                    ),
                )
            }
        }
    }

    private fun maskResidentId(value: String): String {
        return if (value.contains("-")) "******-*******" else "*************"
    }

    private fun maskPhone(value: String): String {
        val digits = value.onlyDigits()
        if (digits.length < 9) return "*".repeat(value.length.coerceAtLeast(4))
        return "${digits.take(3)}-****-****"
    }

    private fun maskEmail(value: String): String {
        val atIndex = value.indexOf("@")
        if (atIndex <= 0) return "***"
        return "${value.first()}***@***"
    }

    private fun maskOtp(value: String): String {
        return value.replace(Regex("""\d"""), "*")
    }

    private fun maskNumeric(value: String): String {
        val digits = value.onlyDigits()
        return if (digits.length <= 4) {
            "*".repeat(digits.length)
        } else {
            "${"*".repeat((digits.length - 4).coerceAtLeast(4))}${digits.takeLast(4)}"
        }
    }

    private fun String.onlyDigits(): String = filter { it.isDigit() }

    private fun String.isLikelyCardNumber(): Boolean {
        if (length !in 13..19 || all { it == first() }) return false
        var sum = 0
        var doubleDigit = false
        for (index in lastIndex downTo 0) {
            var digit = this[index].digitToInt()
            if (doubleDigit) {
                digit *= 2
                if (digit > 9) digit -= 9
            }
            sum += digit
            doubleDigit = !doubleDigit
        }
        return sum % 10 == 0
    }
}
