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
    private val passportNumberRegex = Regex(
        pattern = """(?:여권\s?번호|passport\s?(?:no\.?|number)?|passport\s?number)\D{0,20}([A-Z]{1,2}\d{7,8}|\d{8,9})""",
        options = setOf(RegexOption.IGNORE_CASE),
    )
    private val passportMrzFirstLineRegex = Regex(
        pattern = """(?m)\bP[<\s]?[A-Z]{3}[A-Z<\s]{10,}""",
        options = setOf(RegexOption.IGNORE_CASE),
    )
    private val passportMrzSecondLineRegex = Regex(
        pattern = """(?m)\b[A-Z0-9<]{8,10}[<\s]?[A-Z]{3}\d{6}[MF<]\d{6}""",
        options = setOf(RegexOption.IGNORE_CASE),
    )
    private val businessRegistrationRegex = Regex(
        pattern = """(?:사업자\s?등록\s?번호|사업자\s?번호|business\s?registration\s?(?:no\.?|number)?|biz\s?no\.?)\D{0,20}(\d{3}[-\s]?\d{2}[-\s]?\d{5})""",
        options = setOf(RegexOption.IGNORE_CASE),
    )
    private val documentKeywordRegex = Regex(
        pattern = """(주민등록증|운전면허증|여권|여권번호|학생증|계좌|통장|카드번호|주소|이름|성명|전화번호|연락처|생년월일|택배|송장|영수증|병원|처방|계약서|계약자|사업자등록번호)""",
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
            addMatches(text, passportNumberRegex, PrivacyType.PASSPORT_NUMBER, 0.90f, ::maskPassportNumber)
            addMatches(text, passportMrzFirstLineRegex, PrivacyType.PASSPORT_DOCUMENT, 0.90f) { "여권 MRZ" }
            addMatches(text, passportMrzSecondLineRegex, PrivacyType.PASSPORT_DOCUMENT, 0.90f) { "여권 MRZ" }
            addMatches(
                text = text,
                regex = businessRegistrationRegex,
                type = PrivacyType.BUSINESS_REGISTRATION_NUMBER,
                weight = 0.90f,
                mask = ::maskBusinessRegistrationNumber,
            )
            addMatches(text, addressRegex, PrivacyType.ADDRESS, 0.65f) { "주소 관련 표현" }
            addMatches(text, accountRegex, PrivacyType.ACCOUNT_NUMBER, 0.55f) { value ->
                val digits = value.onlyDigits()
                if (digits.length in 10..16) maskNumeric(value) else null
            }
            addPassportDocumentReason(text)
            addContractDocumentReason(text)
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

    private fun maskPassportNumber(value: String): String? {
        val passportNumber = Regex(
            pattern = """[A-Z]{1,2}\d{7,8}|\d{8,9}""",
            options = setOf(RegexOption.IGNORE_CASE),
        ).find(value)?.value ?: return null
        return "여권번호 ${passportNumber.take(1)}${"*".repeat((passportNumber.length - 3).coerceAtLeast(4))}${passportNumber.takeLast(2)}"
    }

    private fun maskBusinessRegistrationNumber(value: String): String? {
        val digits = value.onlyDigits()
        if (digits.length != 10) return null
        return "사업자등록번호 ${digits.take(3)}-**-*****"
    }

    private fun MutableList<PrivacyReason>.addPassportDocumentReason(text: String) {
        val coreSignals = countMatchedSignals(
            text,
            listOf(
                Signal("여권", Regex("""여권""")),
                Signal("passport", Regex("""passport""", RegexOption.IGNORE_CASE)),
            ),
        )
        if (coreSignals == 0) return

        val supportingSignals = countMatchedSignals(
            text,
            listOf(
                Signal("여권번호", Regex("""여권\s?번호|passport\s?(?:no\.?|number)?""", RegexOption.IGNORE_CASE)),
                Signal("대한민국", Regex("""대한민국|republic\s+of\s+korea|korea""", RegexOption.IGNORE_CASE)),
                Signal("성명", Regex("""성명|surname|given\s?names?""", RegexOption.IGNORE_CASE)),
                Signal("국적", Regex("""국적|nationality""", RegexOption.IGNORE_CASE)),
                Signal("생년월일", Regex("""생년월일|date\s?of\s?birth""", RegexOption.IGNORE_CASE)),
                Signal("성별", Regex("""성별|sex""", RegexOption.IGNORE_CASE)),
                Signal("발급일", Regex("""발급일|date\s?of\s?issue""", RegexOption.IGNORE_CASE)),
                Signal("만료일", Regex("""만료일|date\s?of\s?expiry|expiry\s?date""", RegexOption.IGNORE_CASE)),
            ),
        )

        if (supportingSignals >= 2) {
            add(
                PrivacyReason(
                    type = PrivacyType.PASSPORT_DOCUMENT,
                    matched = "여권 문서 키워드 ${supportingSignals + coreSignals}개",
                    weight = 0.72f,
                ),
            )
        }
    }

    private fun MutableList<PrivacyReason>.addContractDocumentReason(text: String) {
        val contractSignals = countMatchedSignals(
            text,
            listOf(
                Signal("계약서", Regex("""계약서|contract|agreement""", RegexOption.IGNORE_CASE)),
                Signal("계약", Regex("""계약|임대차|매매계약|근로계약|용역계약|비밀유지|NDA""", RegexOption.IGNORE_CASE)),
            ),
        )
        if (contractSignals == 0) return

        val partySignals = countMatchedSignals(
            text,
            listOf(
                Signal("계약자", Regex("""계약자|임대인|임차인|매도인|매수인|고용주|근로자|대표자|당사자""")),
                Signal("갑을", Regex("""\b갑\b|\b을\b|갑\s?:|을\s?:""")),
            ),
        )
        val fieldSignals = countMatchedSignals(
            text,
            listOf(
                Signal("성명", Regex("""성명|이름|name""", RegexOption.IGNORE_CASE)),
                Signal("주소", Regex("""주소|address""", RegexOption.IGNORE_CASE)),
                Signal("연락처", Regex("""연락처|전화번호|phone|tel""", RegexOption.IGNORE_CASE)),
                Signal("주민등록번호", Regex("""주민\s?등록\s?번호""")),
                Signal("사업자등록번호", Regex("""사업자\s?등록\s?번호|business\s?registration""", RegexOption.IGNORE_CASE)),
                Signal("계좌", Regex("""계좌|은행|account""", RegexOption.IGNORE_CASE)),
                Signal("서명", Regex("""서명|날인|인감|signature|seal""", RegexOption.IGNORE_CASE)),
                Signal("기간금액", Regex("""계약\s?기간|보증금|월세|대금|금액|amount""", RegexOption.IGNORE_CASE)),
            ),
        )

        if (partySignals + fieldSignals >= 3 || contractSignals >= 2 && fieldSignals >= 1) {
            add(
                PrivacyReason(
                    type = PrivacyType.CONTRACT_DOCUMENT,
                    matched = "계약서 문서 키워드 ${contractSignals + partySignals + fieldSignals}개",
                    weight = 0.72f,
                ),
            )
        }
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

    private fun countMatchedSignals(text: String, signals: List<Signal>): Int {
        return signals.count { signal -> signal.regex.containsMatchIn(text) }
    }

    private data class Signal(
        val name: String,
        val regex: Regex,
    )
}
