package com.example.data

/**
 * PHASE O1 — National Algerian Territorial Database Verification State.
 * Explicitly distinguishes verified official names from unverified or missing APC entries.
 * Never fabricates a commune name to reach 1,541 entries artificially.
 */
enum class CommuneVerificationState {
    VERIFIED_OFFICIAL,
    UNVERIFIED,
    MISSING_NAME
}

data class CommuneInfo(
    val code: String,
    val wilayaCode: Int,
    val nameFr: String,
    val nameAr: String,
    val nameEn: String = nameFr,
    val postalCode: String,
    val isVerifiedOfficial: Boolean = true,
    val verificationState: CommuneVerificationState = if (isVerifiedOfficial) {
        CommuneVerificationState.VERIFIED_OFFICIAL
    } else {
        CommuneVerificationState.MISSING_NAME
    },
    val sourceLabel: String = if (isVerifiedOfficial) {
        "J.O.R.A.DP Loi 84-09 & Loi 19-12 / ONS Algérie"
    } else {
        "Code ONS en attente de transcription officielle"
    },
    val verifiedDate: String = if (isVerifiedOfficial) "2026-11-29" else "NON VÉRIFIÉ"
)

data class WilayaInfo(
    val code: Int,
    val codeStr: String,
    val nameFr: String,
    val nameAr: String,
    val nameEn: String = nameFr,
    val totalOfficialCommunes: Int,
    val isLaunchPriority: Boolean = false,
    val featuredCommunes: List<CommuneInfo>,
    val sourceLabel: String = "J.O.R.A.DP Loi 19-12 du 11 décembre 2019 (58 Wilayas)",
    val verifiedDate: String = "2026-11-29"
) {
    val verifiedCommunesCount: Int get() = featuredCommunes.count { it.isVerifiedOfficial }
    val missingCommunesCount: Int get() = (totalOfficialCommunes - verifiedCommunesCount).coerceAtLeast(0)
}

data class IncompleteWilayaSummary(
    val wilayaCode: Int,
    val wilayaCodeStr: String,
    val nameFr: String,
    val nameAr: String,
    val totalOfficialCommunes: Int,
    val verifiedCount: Int,
    val missingCount: Int,
    val missingApcCodes: List<String>
)

data class TerritorialAuditReport(
    val totalWilayas: Int,
    val verifiedWilayas: Int,
    val completeWilayasCount: Int,
    val incompleteWilayasCount: Int,
    val totalOfficialApcSlots: Int,
    val verifiedOfficialCommunesCount: Int,
    val missingOfficialNamesCount: Int,
    val oranTotalCommunes: Int,
    val oranVerifiedCommunes: Int,
    val duplicateCodesDetected: Int,
    val invalidAttachmentsDetected: Int,
    val legalSource: String,
    val verificationDate: String
)

object AlgerianValidation {
    /**
     * Validates an Algerian mobile or landline number in national (05/06/07, 02/03/04)
     * or international (+213 / 00213) format.
     */
    fun isValidAlgerianPhone(raw: String): Boolean {
        val cleaned = raw.replace(Regex("[\\s\\-.()]"), "")
        val normalized = when {
            cleaned.startsWith("00213") -> "+213" + cleaned.removePrefix("00213")
            cleaned.startsWith("0") -> "+213" + cleaned.removePrefix("0")
            else -> cleaned
        }
        val mobileRegex = Regex("^\\+213[567]\\d{8}$")
        val landlineRegex = Regex("^\\+213[234]\\d{7}$")
        return mobileRegex.matches(normalized) || landlineRegex.matches(normalized)
    }

    fun formatAlgerianPhone(raw: String): String {
        val cleaned = raw.replace(Regex("[\\s\\-.()]"), "")
        if (cleaned.startsWith("0") && cleaned.length == 10) {
            val rest = cleaned.substring(1)
            return "+213 ${rest.substring(0, 3)} ${rest.substring(3, 5)} ${rest.substring(5, 7)} ${rest.substring(7, 9)}"
        }
        if (cleaned.startsWith("0") && cleaned.length == 9) {
            val rest = cleaned.substring(1)
            return "+213 ${rest.substring(0, 2)} ${rest.substring(2, 4)} ${rest.substring(4, 6)} ${rest.substring(6, 8)}"
        }
        return raw.trim()
    }

    fun isValidEmail(raw: String): Boolean {
        val trimmed = raw.trim()
        return trimmed.contains("@") && trimmed.contains(".") && trimmed.length >= 5
    }
}

object AlgeriaGeoData {
    const val OFFICIAL_SOURCE_REF = "ONS, Code géographique national (juin 2021) — décret exécutif n° 21-128 du 29 mars 2021"
    const val ONS_SOURCE = "ONS Code géographique national (juin 2021)"
    const val VERIFICATION_DATE = "2026-12-12"

    // Official 58 Algerian Wilayas totaling 1,541 APC communes. Every commune (code, French and Arabic
    // name) comes from the ONS Code géographique national (juin 2021). Codes keep the ONS numbering,
    // including its historical gaps. Postal codes are not in the ONS list: they are kept only where
    // the app already had one, otherwise left blank.
    val allWilayas: List<WilayaInfo> = listOf(
        // 01 - ADRAR (16/16 verified)
        WilayaInfo(1, "01", "Adrar", "أدرار", "Adrar", 16, false, communesW01()),
        WilayaInfo(2, "02", "Chlef", "الشلف", "Chlef", 35, false, communesW02()),
        WilayaInfo(3, "03", "Laghouat", "الأغواط", "Laghouat", 24, false, communesW03()),
        WilayaInfo(4, "04", "Oum El Bouaghi", "أم البواقي", "Oum El Bouaghi", 29, false, communesW04()),
        WilayaInfo(5, "05", "Batna", "باتنة", "Batna", 61, false, communesW05()),
        WilayaInfo(6, "06", "Béjaïa", "بجاية", "Bejaia", 52, false, communesW06()),
        WilayaInfo(7, "07", "Biskra", "بسكرة", "Biskra", 27, false, communesW07()),
        // 08 - BÉCHAR (11/11 verified)
        WilayaInfo(8, "08", "Béchar", "بشار", "Bechar", 11, false, communesW08()),
        // 09 - BLIDA (25/25 verified)
        WilayaInfo(9, "09", "Blida", "البليدة", "Blida", 25, false, communesW09()),
        WilayaInfo(10, "10", "Bouira", "البويرة", "Bouira", 45, false, communesW10()),
        // 11 - TAMANRASSET (5/5 verified)
        WilayaInfo(11, "11", "Tamanrasset", "تمنراست", "Tamanrasset", 5, false, communesW11()),
        WilayaInfo(12, "12", "Tébessa", "تبسة", "Tebessa", 28, false, communesW12()),
        WilayaInfo(13, "13", "Tlemcen", "تلمسان", "Tlemcen", 53, false, communesW13()),
        WilayaInfo(14, "14", "Tiaret", "تيارت", "Tiaret", 42, false, communesW14()),
        WilayaInfo(15, "15", "Tizi Ouzou", "تيزي وزو", "Tizi Ouzou", 67, false, communesW15()),
        // 16 - ALGER (57/57 verified)
        WilayaInfo(16, "16", "Alger", "الجزائر", "Algiers", 57, false, communesW16()),
        WilayaInfo(17, "17", "Djelfa", "الجلفة", "Djelfa", 36, false, communesW17()),
        WilayaInfo(18, "18", "Jijel", "جيجل", "Jijel", 28, false, communesW18()),
        WilayaInfo(19, "19", "Sétif", "سطيف", "Setif", 60, false, communesW19()),
        // 20 - SAÏDA (16/16 verified)
        WilayaInfo(20, "20", "Saïda", "سعيدة", "Saida", 16, false, communesW20()),
        WilayaInfo(21, "21", "Skikda", "سكيكدة", "Skikda", 38, false, communesW21()),
        WilayaInfo(22, "22", "Sidi Bel Abbès", "سيدي بلعباس", "Sidi Bel Abbes", 52, false, communesW22()),
        // 23 - ANNABA (12/12 verified)
        WilayaInfo(23, "23", "Annaba", "عنابة", "Annaba", 12, false, communesW23()),
        WilayaInfo(24, "24", "Guelma", "قالمة", "Guelma", 34, false, communesW24()),
        // 25 - CONSTANTINE (12/12 verified)
        WilayaInfo(25, "25", "Constantine", "قسنطينة", "Constantine", 12, false, communesW25()),
        WilayaInfo(26, "26", "Médéa", "المدية", "Medea", 64, false, communesW26()),
        // 27 - MOSTAGANEM (32/32 verified)
        WilayaInfo(27, "27", "Mostaganem", "مستغانم", "Mostaganem", 32, false, communesW27()),
        WilayaInfo(28, "28", "M'Sila", "المسيلة", "M'Sila", 47, false, communesW28()),
        WilayaInfo(29, "29", "Mascara", "معسكر", "Mascara", 47, false, communesW29()),
        // 30 - OUARGLA (8/8 verified, ONS 2021)
        WilayaInfo(30, "30", "Ouargla", "ورقلة", "Ouargla", 8, false, communesW30()),
        // 31 - ORAN — Complete 26/26 verified official APC communes (Primary Launch Market)
        WilayaInfo(31, "31", "Oran", "وهران", "Oran", 26, true, communesW31()),
        WilayaInfo(32, "32", "El Bayadh", "البيض", "El Bayadh", 22, false, communesW32()),
        // 33 - ILLIZI (4/4 verified)
        WilayaInfo(33, "33", "Illizi", "إليزي", "Illizi", 4, false, communesW33()),
        WilayaInfo(34, "34", "Bordj Bou Arreridj", "برج بوعريريج", "Bordj Bou Arreridj", 34, false, communesW34()),
        // 35 - BOUMERDÈS (32/32 verified)
        WilayaInfo(35, "35", "Boumerdès", "بومرداس", "Boumerdes", 32, false, communesW35()),
        WilayaInfo(36, "36", "El Tarf", "الطارف", "El Tarf", 24, false, communesW36()),
        // 37 - TINDOUF (2/2 verified)
        WilayaInfo(37, "37", "Tindouf", "تندوف", "Tindouf", 2, false, communesW37()),
        WilayaInfo(38, "38", "Tissemsilt", "تيسمسيلت", "Tissemsilt", 22, false, communesW38()),
        // 39 - EL OUED (22/22 verified)
        WilayaInfo(39, "39", "El Oued", "الوادي", "El Oued", 22, false, communesW39()),
        WilayaInfo(40, "40", "Khenchela", "خنشلة", "Khenchela", 21, false, communesW40()),
        WilayaInfo(41, "41", "Souk Ahras", "سوق أهراس", "Souk Ahras", 26, false, communesW41()),
        // 42 - TIPAZA (28/28 verified)
        WilayaInfo(42, "42", "Tipaza", "تيبازة", "Tipaza", 28, false, communesW42()),
        WilayaInfo(43, "43", "Mila", "ميلة", "Mila", 32, false, communesW43()),
        WilayaInfo(44, "44", "Aïn Defla", "عين الدفلى", "Ain Defla", 36, false, communesW44()),
        // 45 - NAÂMA (12/12 verified)
        WilayaInfo(45, "45", "Naâma", "النعامة", "Naama", 12, false, communesW45()),
        // 46 - AÏN TÉMOUCHENT (28/28 verified)
        WilayaInfo(46, "46", "Aïn Témouchent", "عين تموشنت", "Ain Temouchent", 28, false, communesW46()),
        // 47 - GHARDAÏA (10/10 verified)
        WilayaInfo(47, "47", "Ghardaïa", "غرداية", "Ghardaia", 10, false, communesW47()),
        WilayaInfo(48, "48", "Relizane", "غليزان", "Relizane", 38, false, communesW48()),
        // 49 - TIMIMOUN (10/10 verified)
        WilayaInfo(49, "49", "Timimoun", "تيميمون", "Timimoun", 10, false, communesW49()),
        // 50 - BORDJ BADJI MOKHTAR (2/2 verified)
        WilayaInfo(50, "50", "Bordj Badji Mokhtar", "برج باجي مختار", "Bordj Badji Mokhtar", 2, false, communesW50()),
        // 51 - OULED DJELLAL (6/6 verified)
        WilayaInfo(51, "51", "Ouled Djellal", "أولاد جلال", "Ouled Djellal", 6, false, communesW51()),
        // 52 - BÉNI ABBÈS (10/10 verified)
        WilayaInfo(52, "52", "Béni Abbès", "بني عباس", "Beni Abbes", 10, false, communesW52()),
        // 53 - IN SALAH (3/3 verified)
        WilayaInfo(53, "53", "In Salah", "عين صالح", "In Salah", 3, false, communesW53()),
        // 54 - IN GUEZZAM (2/2 verified)
        WilayaInfo(54, "54", "In Guezzam", "عين قزام", "In Guezzam", 2, false, communesW54()),
        // 55 - TOUGGOURT (13/13 verified, ONS 2021)
        WilayaInfo(55, "55", "Touggourt", "تقرت", "Touggourt", 13, false, communesW55()),
        // 56 - DJANET (2/2 verified)
        WilayaInfo(56, "56", "Djanet", "جانت", "Djanet", 2, false, communesW56()),
        // 57 - EL M'GHAIR (8/8 verified)
        WilayaInfo(57, "57", "El M'Ghair", "المغير", "El M'Ghair", 8, false, communesW57()),
        // 58 - EL MENIAA (3/3 verified)
        WilayaInfo(58, "58", "El Meniaa", "المنيعة", "El Meniaa", 3, false, communesW58())
    )

    private val importedCommunesByCode: MutableMap<String, CommuneInfo> = mutableMapOf()

    val totalOfficialCommunesCount: Int = allWilayas.sumOf { it.totalOfficialCommunes } // 1541

    val totalVerifiedEmbeddedCommunes: Int
        get() = allWilayas.sumOf { w ->
            getVerifiedCommunesForWilayaInternal(w).count { c -> c.isVerifiedOfficial }
        }

    private fun getVerifiedCommunesForWilayaInternal(wilaya: WilayaInfo): List<CommuneInfo> {
        val baseMap = wilaya.featuredCommunes.associateBy { it.code }.toMutableMap()
        importedCommunesByCode.values
            .filter { it.wilayaCode == wilaya.code }
            .forEach { imported ->
                // Preserve existing verified records; only add or fill missing slots
                if (!baseMap.containsKey(imported.code)) {
                    baseMap[imported.code] = imported
                }
            }
        return baseMap.values.sortedBy { it.code }
    }

    /**
     * Registers communes validated by [TerritorialRegistryImporter] into the active territorial overlay
     * without overwriting any pre-existing verified official communes.
     */
    fun applyControlledImportedCommunes(communes: List<CommuneInfo>): Int {
        val existingEmbeddedCodes = allWilayas.flatMap { it.featuredCommunes }.map { it.code }.toSet()
        var added = 0
        for (c in communes) {
            if (!existingEmbeddedCodes.contains(c.code) && !importedCommunesByCode.containsKey(c.code)) {
                importedCommunesByCode[c.code] = c
                added++
            }
        }
        return added
    }

    fun clearImportedOverlay() {
        importedCommunesByCode.clear()
    }

    fun getWilayaByCode(code: Int): WilayaInfo {
        val base = allWilayas.find { it.code == code } ?: allWilayas.first { it.code == 31 }
        val mergedCommunes = getVerifiedCommunesForWilayaInternal(base)
        return if (mergedCommunes.size == base.featuredCommunes.size) {
            base
        } else {
            base.copy(featuredCommunes = mergedCommunes)
        }
    }

    /**
     * Commune codes used by the app before the ONS 2021 list was embedded, mapped to their ONS code.
     * Only codes whose commune moved are listed; every other code is unchanged. Applied once to the
     * saved selection by [CommuneCodeOnsMigration]. Some old codes now belong to another commune,
     * so this map must only be applied to data saved before the ONS list.
     */
    val legacyCommuneCodeToOns: Map<String, String> by lazy { buildLegacyCommuneCodeMap() }

    fun onsCommuneCodeForLegacy(code: String): String = legacyCommuneCodeToOns[code] ?: code

    private fun buildLegacyCommuneCodeMap(): Map<String, String> = mapOf(
        "0103" to "0104", "0104" to "0105", "0105" to "0106", "0106" to "0108", "0107" to "0111", "0108" to "0112",
        "0109" to "0113", "0110" to "0114", "0111" to "0115", "0112" to "0118", "0113" to "0119", "0114" to "0121",
        "0115" to "0122", "0116" to "0126", "0211" to "0212", "0219" to "0210", "0233" to "0224", "0307" to "0319",
        "0310" to "0306", "0319" to "0307", "0407" to "0425", "0411" to "0424", "0506" to "0542", "0515" to "0516",
        "0543" to "0545", "0551" to "0508", "0553" to "0550", "0620" to "0611", "0707" to "0711", "0715" to "0721",
        "0723" to "0717", "0727" to "0715", "0803" to "0804", "0804" to "0806", "0805" to "0810", "0806" to "0821",
        "0807" to "0817", "0808" to "5206", "0809" to "0813", "0810" to "0815", "0811" to "0816", "0905" to "0907",
        "0906" to "0908", "0907" to "0910", "0908" to "0911", "0909" to "0912", "0910" to "0913", "0911" to "0914",
        "0912" to "0916", "0913" to "0917", "0914" to "0918", "0915" to "0919", "0916" to "0920", "0917" to "0921",
        "0918" to "0922", "0919" to "0923", "0920" to "0924", "0921" to "0925", "0922" to "0926", "0923" to "0927",
        "0924" to "0928", "0925" to "0929", "1016" to "1038", "1041" to "1037", "1103" to "1105", "1104" to "1106",
        "1105" to "1109", "1211" to "1219", "1313" to "1327", "1320" to "1326", "1326" to "1340", "1350" to "1351",
        "1351" to "1350", "1406" to "1413", "1414" to "1427", "1416" to "1429", "1427" to "1416", "1432" to "1415",
        "1509" to "1518", "1511" to "1538", "1517" to "1521", "1521" to "1510", "1532" to "1547", "1537" to "1540",
        "1615" to "1617", "1616" to "1618", "1617" to "1619", "1618" to "1620", "1619" to "1621", "1620" to "1622",
        "1621" to "1623", "1622" to "1628", "1623" to "1629", "1624" to "1630", "1625" to "1633", "1626" to "1634",
        "1627" to "1635", "1628" to "1636", "1629" to "1637", "1630" to "1638", "1631" to "1650", "1632" to "1639",
        "1633" to "1640", "1634" to "1641", "1635" to "1643", "1636" to "1642", "1637" to "1647", "1638" to "1646",
        "1639" to "1648", "1640" to "1649", "1641" to "1624", "1642" to "1653", "1643" to "1654", "1645" to "1652",
        "1646" to "1655", "1647" to "1656", "1648" to "1657", "1649" to "1651", "1650" to "1645", "1651" to "1631",
        "1652" to "1632", "1653" to "1626", "1654" to "1627", "1655" to "1616", "1656" to "1615", "1657" to "1625",
        "1714" to "1717", "1719" to "1731", "1728" to "1708", "1814" to "1809", "1818" to "1804", "1916" to "1943",
        "1932" to "1928", "1955" to "1940", "2113" to "2110", "2118" to "2116", "2135" to "2126", "2205" to "2203",
        "2214" to "2229", "2222" to "2205", "2415" to "2425", "2418" to "2419", "2419" to "2426", "2503" to "2505",
        "2505" to "2508", "2508" to "2503", "2510" to "2512", "2512" to "2510", "2614" to "2647", "2626" to "2635",
        "2632" to "2652", "2643" to "2646", "2809" to "2820", "2815" to "2816", "2816" to "2817", "2821" to "2811",
        "2910" to "2912", "2923" to "2931", "2930" to "2926", "3006" to "3012", "3007" to "3011", "3008" to "3021",
        "3009" to "5508", "3010" to "5510", "3206" to "3210", "3302" to "3303", "3303" to "3304", "3304" to "3306",
        "3406" to "3403", "3411" to "3407", "3415" to "3404", "3503" to "3504", "3504" to "3505", "3505" to "3506",
        "3506" to "3507", "3507" to "3508", "3508" to "3509", "3509" to "3510", "3510" to "3511", "3511" to "3512",
        "3512" to "3513", "3513" to "3514", "3514" to "3515", "3515" to "3518", "3516" to "3519", "3517" to "3520",
        "3518" to "3521", "3519" to "3522", "3520" to "3525", "3521" to "3526", "3522" to "3527", "3523" to "3528",
        "3524" to "3529", "3525" to "3530", "3526" to "3531", "3527" to "3532", "3528" to "3533", "3529" to "3535",
        "3530" to "3536", "3531" to "3537", "3532" to "3538", "3609" to "3616", "3810" to "3811", "3921" to "3926",
        "3922" to "3925", "4007" to "4011", "4106" to "4115", "4109" to "4108", "4112" to "4104", "4207" to "4210",
        "4208" to "4212", "4209" to "4213", "4210" to "4214", "4211" to "4215", "4212" to "4216", "4213" to "4217",
        "4214" to "4222", "4215" to "4223", "4216" to "4224", "4217" to "4225", "4218" to "4226", "4219" to "4227",
        "4220" to "4230", "4221" to "4232", "4222" to "4233", "4223" to "4234", "4224" to "4235", "4225" to "4236",
        "4226" to "4240", "4227" to "4241", "4228" to "4242", "4313" to "4317", "4622" to "4623", "4623" to "4624",
        "4624" to "4625", "4625" to "4626", "4626" to "4627", "4627" to "4628", "4628" to "4622", "4702" to "4703",
        "4703" to "4704", "4704" to "4705", "4705" to "4707", "4706" to "4708", "4707" to "4709", "4708" to "4710",
        "4709" to "4713", "4710" to "4706", "4814" to "4822", "4822" to "4812", "4827" to "4828", "4902" to "4904",
        "4903" to "4908", "4904" to "4906", "4905" to "4907", "4906" to "4902", "4907" to "4903", "4908" to "4909",
        "4909" to "4905", "5102" to "5104", "5103" to "5102", "5104" to "5103", "5105" to "5106", "5106" to "5105",
        "5202" to "5210", "5203" to "5205", "5204" to "5207", "5205" to "5202", "5206" to "5208", "5207" to "5203",
        "5208" to "5209", "5209" to "5204", "5210" to "5206", "5502" to "5504", "5504" to "5505", "5505" to "5513",
        "5506" to "5509", "5507" to "5502", "5508" to "5512", "5509" to "5506", "5510" to "5511", "5511" to "5507",
        "5702" to "5707", "5703" to "5704", "5704" to "5706", "5705" to "5708", "5706" to "5705", "5707" to "5702",
        "5708" to "5703", "5802" to "5803", "5803" to "5802"
    )

    fun isValidOfficialApcSlot(code: String, wilayaCode: Int): Boolean {
        if (code.length != 4 || !code.all { it.isDigit() }) return false
        val prefix = code.take(2).toIntOrNull() ?: return false
        val seq = code.takeLast(2).toIntOrNull() ?: return false
        if (prefix != wilayaCode || wilayaCode !in 1..58) return false
        val wilaya = allWilayas.find { it.code == wilayaCode } ?: return false
        // ONS codes keep historical gaps (e.g. Ouargla 3011, 3012, 3021), so a slot is valid
        // only when that exact code exists in the official list.
        if (seq !in 1..99) return false
        return wilaya.featuredCommunes.any { it.code == code }
    }

    /**
     * Returns communes for a wilaya.
     * When [verifiedOnly] is true, returns strictly verified official APC names.
     * When false, includes remaining official APC registry code slots clearly marked
     * with isVerifiedOfficial = false and verificationState = MISSING_NAME so they are never mistaken for verified names.
     */
    fun getCommunesForWilaya(wilayaCode: Int, verifiedOnly: Boolean = false): List<CommuneInfo> {
        val wilaya = getWilayaByCode(wilayaCode)
        val existing = wilaya.featuredCommunes
        if (verifiedOnly) {
            return existing.filter { it.isVerifiedOfficial }
        }
        if (existing.size >= wilaya.totalOfficialCommunes) {
            return existing
        }
        val existingCodes = existing.map { it.code }.toSet()
        val fullList = existing.toMutableList()
        var seq = 1
        while (fullList.size < wilaya.totalOfficialCommunes && seq <= 99) {
            val code = String.format("%02d%02d", wilayaCode, seq)
            if (!existingCodes.contains(code)) {
                fullList.add(
                    CommuneInfo(
                        code = code,
                        wilayaCode = wilayaCode,
                        nameFr = "Code APC $code — Nom officiel manquant (${wilaya.nameFr})",
                        nameAr = "رمز بلدي $code — الاسم الرسمي غير مستكمل (${wilaya.nameAr})",
                        nameEn = "APC Code $code — Official Name Missing (${wilaya.nameEn})",
                        postalCode = "${wilaya.codeStr}0${String.format("%02d", seq)}",
                        isVerifiedOfficial = false,
                        verificationState = CommuneVerificationState.MISSING_NAME,
                        sourceLabel = "Emplacement réservé Référentiel 1 541 APC (Nom non inventé)",
                        verifiedDate = "NON VÉRIFIÉ"
                    )
                )
            }
            seq++
        }
        return fullList.sortedBy { it.code }
    }

    fun getCompleteWilayas(): List<WilayaInfo> {
        return allWilayas.map { getWilayaByCode(it.code) }
            .filter { it.verifiedCommunesCount >= it.totalOfficialCommunes }
    }

    fun getIncompleteWilayasSummary(): List<IncompleteWilayaSummary> {
        return allWilayas.map { getWilayaByCode(it.code) }
            .filter { it.verifiedCommunesCount < it.totalOfficialCommunes }
            .map { w ->
                val allSlots = getCommunesForWilaya(w.code, verifiedOnly = false)
                val missingCodes = allSlots
                    .filter { it.verificationState == CommuneVerificationState.MISSING_NAME }
                    .map { it.code }
                IncompleteWilayaSummary(
                    wilayaCode = w.code,
                    wilayaCodeStr = w.codeStr,
                    nameFr = w.nameFr,
                    nameAr = w.nameAr,
                    totalOfficialCommunes = w.totalOfficialCommunes,
                    verifiedCount = w.verifiedCommunesCount,
                    missingCount = w.missingCommunesCount,
                    missingApcCodes = missingCodes
                )
            }
    }

    /**
     * National territorial search across all 58 wilayas and communes by Wilaya code,
     * Commune code, French name, Arabic name, or English name, with optional verification filter.
     */
    fun searchNationalCommunes(
        query: String,
        wilayaFilter: Int? = null,
        stateFilter: CommuneVerificationState? = null
    ): List<CommuneInfo> {
        val q = query.trim().lowercase()
        val targetWilayas = if (wilayaFilter != null) {
            listOf(getWilayaByCode(wilayaFilter))
        } else {
            allWilayas.map { getWilayaByCode(it.code) }
        }
        val includeMissing = stateFilter == null || stateFilter != CommuneVerificationState.VERIFIED_OFFICIAL
        return targetWilayas.flatMap { w ->
            getCommunesForWilaya(w.code, verifiedOnly = !includeMissing).filter { c ->
                val matchesState = stateFilter == null || c.verificationState == stateFilter
                val matchesQuery = q.isEmpty() ||
                    c.code.lowercase().contains(q) ||
                    c.nameFr.lowercase().contains(q) ||
                    c.nameAr.contains(q) ||
                    c.nameEn.lowercase().contains(q) ||
                    w.nameFr.lowercase().contains(q) ||
                    w.nameAr.contains(q) ||
                    w.codeStr.contains(q)
                matchesState && matchesQuery
            }
        }
    }

    /**
     * Runs an automated audit of the 58 Wilayas & 1,541 APC registry to verify zero duplicate codes,
     * zero invalid wilaya attachments, and exact Oran (31) 26/26 completeness.
     */
    fun auditTerritorialIntegrity(): TerritorialAuditReport {
        val effectiveWilayas = allWilayas.map { getWilayaByCode(it.code) }
        val allEmbedded = effectiveWilayas.flatMap { it.featuredCommunes }
        val uniqueCodes = allEmbedded.map { it.code }.toSet()
        val duplicateCodes = allEmbedded.size - uniqueCodes.size
        val invalidAttachments = allEmbedded.count { commune ->
            val prefix = commune.code.take(2).toIntOrNull()
            prefix != commune.wilayaCode
        }
        val verifiedCount = allEmbedded.count { it.isVerifiedOfficial && it.verificationState == CommuneVerificationState.VERIFIED_OFFICIAL }
        val completeCount = effectiveWilayas.count { it.verifiedCommunesCount >= it.totalOfficialCommunes }
        val oran = getWilayaByCode(31)
        return TerritorialAuditReport(
            totalWilayas = effectiveWilayas.size,
            verifiedWilayas = effectiveWilayas.count { it.nameFr.isNotBlank() && it.nameAr.isNotBlank() },
            completeWilayasCount = completeCount,
            incompleteWilayasCount = effectiveWilayas.size - completeCount,
            totalOfficialApcSlots = totalOfficialCommunesCount,
            verifiedOfficialCommunesCount = verifiedCount,
            missingOfficialNamesCount = totalOfficialCommunesCount - verifiedCount,
            oranTotalCommunes = oran.totalOfficialCommunes,
            oranVerifiedCommunes = oran.verifiedCommunesCount,
            duplicateCodesDetected = duplicateCodes,
            invalidAttachmentsDetected = invalidAttachments,
            legalSource = OFFICIAL_SOURCE_REF,
            verificationDate = VERIFICATION_DATE
        )
    }

    // Commune lists per wilaya, transcribed from the ONS Code géographique national (juin 2021).
    // Kept in one function per wilaya so no single JVM method exceeds the 64 KB bytecode limit.
    private fun communesW01(): List<CommuneInfo> = listOf(
        CommuneInfo("0101", 1, "Adrar", "أدرار", "Adrar", "01000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0102", 1, "Tamest", "تاماست", "Tamest", "01002", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0104", 1, "Reggane", "رقان", "Reggane", "01200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0105", 1, "In Zeghmir", "إن زغمير", "In Zeghmir", "01220", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0106", 1, "Tit", "تيت", "Tit", "01310", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0108", 1, "Tsabit", "تسابيت", "Tsabit", "01003", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0111", 1, "Zaouiet Kounta", "زاوية كنتة", "Zaouiet Kounta", "01130", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0112", 1, "Aoulef", "أولف", "Aoulef", "01300", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0113", 1, "Timokten", "تيمقتن", "Timokten", "01301", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0114", 1, "Tamantit", "تامنطيت", "Tamantit", "01110", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0115", 1, "Fenoughil", "فنوغيل", "Fenoughil", "01100", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0118", 1, "Sali", "سالي", "Sali", "01210", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0119", 1, "Akabli", "أقبلي", "Akabli", "01302", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0121", 1, "Ouled Ahmed Timmi", "أولاد أحمد تيمي", "Ouled Ahmed Timmi", "01001", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0122", 1, "Bouda", "بودة", "Bouda", "01004", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0126", 1, "Sebaa", "السبع", "Sebaa", "01005", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW02(): List<CommuneInfo> = listOf(
        CommuneInfo("0201", 2, "Chlef", "الشلف", "Chlef", "02000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0202", 2, "Ténès", "تنس", "Tenes", "02200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0203", 2, "Benairia", "بنايرية", "Benairia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0204", 2, "El Karimia", "الكريمية", "El Karimia", "02100", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0205", 2, "Tadjena", "تاجنة", "Tadjena", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0206", 2, "Taougrite", "تاوقريت", "Taougrite", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0207", 2, "Beni Haoua", "بني حواء", "Beni Haoua", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0208", 2, "Sobha", "صبحة", "Sobha", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0209", 2, "Harchoun", "حرشون", "Harchoun", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0210", 2, "Ouled Fares", "أولاد فارس", "Ouled Fares", "02110", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0211", 2, "Sidi Akkacha", "سيدى عكاشة", "Sidi Akkacha", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0212", 2, "Boukadir", "بوقادير", "Boukadir", "02300", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0213", 2, "Beni Rached", "بنى راشد", "Beni Rached", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0214", 2, "Talassa", "تلعصة", "Talassa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0215", 2, "Harenfa", "الهرانفة", "Harenfa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0216", 2, "Oued Goussine", "وادى قوسين", "Oued Goussine", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0217", 2, "Dahra", "الظهرة", "Dahra", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0218", 2, "Ouled Abbes", "أولاد عباس", "Ouled Abbes", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0219", 2, "Sendjas", "سنجاس", "Sendjas", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0220", 2, "Zeboudja", "الزبوجة", "Zeboudja", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0221", 2, "Oued Sly", "وادى سلى", "Oued Sly", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0222", 2, "Abou El Hassen", "أبو الحسن", "Abou El Hassen", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0223", 2, "El Marsa", "المرسى", "El Marsa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0224", 2, "Chettia", "الشطية", "Chettia", "02005", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0225", 2, "Sidi Abderrahmane", "سيدي عبد الرحمان", "Sidi Abderrahmane", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0226", 2, "Moussadek", "مصدق", "Moussadek", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0227", 2, "El Hadjadj", "الحجاج", "El Hadjadj", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0228", 2, "Labiod Medjadja", "الابيض مجاجة", "Labiod Medjadja", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0229", 2, "Oued Fodda", "وادي الفضة", "Oued Fodda", "02120", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0230", 2, "Ouled Ben.aek", "أولاد بن عبد القادر", "Ouled Ben.aek", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0231", 2, "Bouzghaia", "بوزغاية", "Bouzghaia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0232", 2, "Ain Merane", "عين مران", "Ain Merane", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0233", 2, "Oum El Drou", "أم الذروع", "Oum El Drou", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0234", 2, "Breira", "بريرة", "Breira", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0235", 2, "Beni Bouattab", "بنى بوعتاب", "Beni Bouattab", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW03(): List<CommuneInfo> = listOf(
        CommuneInfo("0301", 3, "Laghouat", "الأغواط", "Laghouat", "03000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0302", 3, "Ksar El Hirane", "قصر الحيران", "Ksar El Hirane", "03100", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0303", 3, "Benacer Ben Chohra", "بن ناصر بن شهرة", "Benacer Ben Chohra", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0304", 3, "Sidi Makhlouf", "سيدي مخلوف", "Sidi Makhlouf", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0305", 3, "Hassi Dalaa", "حاسي الدلاعة", "Hassi Dalaa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0306", 3, "Hassi R'Mel", "حاسي الرمل", "Hassi R'Mel", "03300", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0307", 3, "Ain Mahdi", "عين ماضي", "Ain Mahdi", "03200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0308", 3, "Tadjemout", "تاجموت", "Tadjemout", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0309", 3, "Kheneg", "الخنق", "Kheneg", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0310", 3, "Gueltat Sidi Saad", "قلتة سيدي سعد", "Gueltat Sidi Saad", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0311", 3, "Ain Sidi Ali", "عين سيدي علي", "Ain Sidi Ali", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0312", 3, "Beidha", "البيضاء", "Beidha", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0313", 3, "Brida", "بريدة", "Brida", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0314", 3, "El Ghicha", "الغيشة", "El Ghicha", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0315", 3, "Hadj Mecheri", "حاج مشري", "Hadj Mecheri", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0316", 3, "Sebgag", "سبقاق", "Sebgag", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0317", 3, "Taouiala", "تاويالة", "Taouiala", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0318", 3, "Tajrouna", "تاجرونة", "Tajrouna", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0319", 3, "Aflou", "أفلو", "Aflou", "03400", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0320", 3, "El Assafia", "العسافية", "El Assafia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0321", 3, "Oued Morra", "واد مرة", "Oued Morra", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0322", 3, "Oued M'Zi", "واد مزي", "Oued M'Zi", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0323", 3, "El Houita", "الحويطة", "El Houita", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0324", 3, "Sidi Bouzid", "سيدي بوزيد", "Sidi Bouzid", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW04(): List<CommuneInfo> = listOf(
        CommuneInfo("0401", 4, "Oum Bouaghi", "أم البواقي", "Oum Bouaghi", "04000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0402", 4, "Aïn Beïda", "عين البيضاء", "Ain Beida", "04200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0403", 4, "Aïn M'lila", "عين مليلة", "Ain M'lila", "04300", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0404", 4, "Behir Chergui", "بحير الشرقي", "Behir Chergui", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0405", 4, "El Amiria", "العامرية", "El Amiria", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0406", 4, "Sigus", "سيقوس", "Sigus", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0407", 4, "El Belala", "البلالة", "El Belala", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0408", 4, "Ain Babouche", "عين ببوش", "Ain Babouche", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0409", 4, "Berriche", "بريش", "Berriche", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0410", 4, "Ouled Hamla", "أولاد حملة", "Ouled Hamla", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0411", 4, "Dhalaa", "الضلعة", "Dhalaa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0412", 4, "Ain Kercha", "عين كرشة", "Ain Kercha", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0413", 4, "Henchir Toumghani", "هنشير تومغاني", "Henchir Toumghani", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0414", 4, "El Djazia", "الجازية", "El Djazia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0415", 4, "Ain Diss", "عين الديس", "Ain Diss", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0416", 4, "F'Kirina", "فكيرينة", "F'Kirina", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0417", 4, "Souk Naamane", "سوق نعمان", "Souk Naamane", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0418", 4, "Zorg", "الزرق", "Zorg", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0419", 4, "El Fedjoudj Boughara Saoudi", "الفجوج بوغرارة سعودي", "El Fedjoudj Boughara Saoudi", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0420", 4, "Ouled Zouai", "أولاد زواي", "Ouled Zouai", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0421", 4, "Bir Chouhada", "بئر الشهداء", "Bir Chouhada", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0422", 4, "Ksar Sbahi", "قصر الصباحي", "Ksar Sbahi", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0423", 4, "Oued Nini", "وادي نيني", "Oued Nini", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0424", 4, "Meskiana", "مسكيانة", "Meskiana", "04250", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0425", 4, "Aïn Fakroun", "عين فكرون", "Ain Fakroun", "04400", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0426", 4, "Rahia", "الرحية", "Rahia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0427", 4, "Ain Zitoun", "عين الزيتون", "Ain Zitoun", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0428", 4, "Ouled Gacem", "أولاد قاسم", "Ouled Gacem", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0429", 4, "El Harmilia", "الحرملية", "El Harmilia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW05(): List<CommuneInfo> = listOf(
        CommuneInfo("0501", 5, "Batna", "باتنة", "Batna", "05000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0502", 5, "Ghassira", "غسيرة", "Ghassira", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0503", 5, "Maafa", "معافة", "Maafa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0504", 5, "Merouana", "مروانة", "Merouana", "05300", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0505", 5, "Seriana", "سريانة", "Seriana", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0506", 5, "Menaa", "منعة", "Menaa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0507", 5, "El Madher", "المعذر", "El Madher", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0508", 5, "Tazoult", "تازولت", "Tazoult", "05100", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0509", 5, "N'Gaous", "نقاوس", "N'Gaous", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0510", 5, "Guigba", "القيقبة", "Guigba", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0511", 5, "Inoughissene", "اينوغيسن", "Inoughissene", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0512", 5, "Ouyoun El Assafir", "عيون العصافير", "Ouyoun El Assafir", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0513", 5, "Djerma", "جرمة", "Djerma", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0514", 5, "Bitam", "بيطام", "Bitam", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0515", 5, "Azil Abdelkader", "عزيل عبد القادر", "Azil Abdelkader", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0516", 5, "Arris", "أريس", "Arris", "05200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0517", 5, "Kimmel", "كيمل", "Kimmel", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0518", 5, "Tilatou", "تيلاطو", "Tilatou", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0519", 5, "Ain Djasser", "عين جاسر", "Ain Djasser", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0520", 5, "Ouled Sellam", "أولاد سلام", "Ouled Sellam", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0521", 5, "Tigherghar", "تغرغار", "Tigherghar", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0522", 5, "Ain Yagout", "عين ياقوت", "Ain Yagout", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0523", 5, "Fesdis", "فسديس", "Fesdis", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0524", 5, "Sefiane", "سفيان", "Sefiane", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0525", 5, "Rahbat", "الرحبات", "Rahbat", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0526", 5, "Tighanimine", "تغانمين", "Tighanimine", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0527", 5, "Lemsane", "لمسان", "Lemsane", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0528", 5, "Ksar Belezma", "قصر بلازمة", "Ksar Belezma", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0529", 5, "Seggana", "سقانة", "Seggana", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0530", 5, "Ichemoul", "إشمول", "Ichemoul", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0531", 5, "Foum Toub", "فم الطوب", "Foum Toub", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0532", 5, "Beni Foudhala El Hakania", "بنى فضالة الحقانية", "Beni Foudhala El Hakania", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0533", 5, "Oued El Ma", "وادى الماء", "Oued El Ma", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0534", 5, "Talkhamt", "تالخمت", "Talkhamt", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0535", 5, "Bouzina", "بوزينة", "Bouzina", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0536", 5, "Chemora", "شمرة", "Chemora", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0537", 5, "Oued Chaaba", "وادى الشعبة", "Oued Chaaba", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0538", 5, "Taxlent", "تاكسلانت", "Taxlent", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0539", 5, "Gosbat", "القصبات", "Gosbat", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0540", 5, "Ouled Aouf", "أولاد عوف", "Ouled Aouf", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0541", 5, "Boumagueur", "بومقر", "Boumagueur", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0542", 5, "Barika", "بريكة", "Barika", "05400", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0543", 5, "Djezzar", "الجزار", "Djezzar", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0544", 5, "T'Kout", "تكوت", "T'Kout", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0545", 5, "Aïn Touta", "عين التوتة", "Ain Touta", "05500", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0546", 5, "Hidoussa", "حيدوسة", "Hidoussa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0547", 5, "Teniet El Abed", "ثنية العابد", "Teniet El Abed", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0548", 5, "Oued Taga", "وادى الطاقة", "Oued Taga", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0549", 5, "Ouled Fadhel", "أولاد فاضل", "Ouled Fadhel", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0550", 5, "Timgad", "تيمقاد", "Timgad", "05130", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0551", 5, "Ras El Aioun", "رأس العيون", "Ras El Aioun", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0552", 5, "Chir", "شير", "Chir", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0553", 5, "Ouled Si Slimane", "أولاد سى سليمان", "Ouled Si Slimane", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0554", 5, "Zanat El Beida", "زانة البيضاء", "Zanat El Beida", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0555", 5, "Amdoukel", "إمدوكل", "Amdoukel", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0556", 5, "Ouled Ammar", "أولاد عمار", "Ouled Ammar", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0557", 5, "El Hassi", "الحاسي", "El Hassi", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0558", 5, "Lazrou", "لازرو", "Lazrou", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0559", 5, "Boumia", "بومية", "Boumia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0560", 5, "Boulhilet", "بولهيلات", "Boulhilet", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0561", 5, "Larbaa", "لاربعاء", "Larbaa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW06(): List<CommuneInfo> = listOf(
        CommuneInfo("0601", 6, "Béjaïa", "بجاية", "Bejaia", "06000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0602", 6, "Amizour", "أميزور", "Amizour", "06300", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0603", 6, "Feraoun", "فرعون", "Feraoun", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0604", 6, "Taourirt Ighil", "تاوريرت إغيل", "Taourirt Ighil", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0605", 6, "Chellata", "شلاطة", "Chellata", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0606", 6, "Tamokra", "تامقرة", "Tamokra", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0607", 6, "Timezrit", "تيمزريت", "Timezrit", "06750", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0608", 6, "Souk El Ténine", "سوق الإثنين", "Souk El Tenine", "06660", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0609", 6, "M'Cisna", "مسيسنة", "M'Cisna", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0610", 6, "Tinebdar", "تينبدار", "Tinebdar", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0611", 6, "Tichy", "تيشي", "Tichy", "06600", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0612", 6, "Semaoun", "سمعون", "Semaoun", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0613", 6, "Kendira", "كنديرة", "Kendira", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0614", 6, "Tifra", "تيفرة", "Tifra", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0615", 6, "Ighram", "إغرم", "Ighram", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0616", 6, "Amalou", "أمالو", "Amalou", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0617", 6, "Ighil Ali", "إغيل علي", "Ighil Ali", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0618", 6, "Ifelain Ilmathen", "إفلاين إلماثن", "Ifelain Ilmathen", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0619", 6, "Toudja", "توجة", "Toudja", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0620", 6, "Darguina", "درقينة", "Darguina", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0621", 6, "Sidi Ayad", "سيدي عياد", "Sidi Ayad", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0622", 6, "Aokas", "أوقاس", "Aokas", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0623", 6, "Beni Djellil", "بني جليل", "Beni Djellil", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0624", 6, "Adekar", "أدكار", "Adekar", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0625", 6, "Akbou", "أقبو", "Akbou", "06200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0626", 6, "Seddouk", "صدوق", "Seddouk", "06500", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0627", 6, "Tazmalt", "تازمالت", "Tazmalt", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0628", 6, "Ait R'Zine", "أيت رزين", "Ait R'Zine", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0629", 6, "Chemini", "شميني", "Chemini", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0630", 6, "Souk Oufella", "السوق أوفلا", "Souk Oufella", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0631", 6, "Taskriout", "تاسكريوت", "Taskriout", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0632", 6, "Tibane", "طيبان", "Tibane", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0633", 6, "Tala Hamza", "ثالة حمزة", "Tala Hamza", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0634", 6, "Barbacha", "برباشة", "Barbacha", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0635", 6, "Beni Ksila", "بنى كسيلة", "Beni Ksila", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0636", 6, "Ouzellaguen", "أوزلاقن", "Ouzellaguen", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0637", 6, "Bouhamza", "بوحمزة", "Bouhamza", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0638", 6, "Beni Melikeche", "بنى مليكش", "Beni Melikeche", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0639", 6, "Sidi Aich", "سيدي عيش", "Sidi Aich", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0640", 6, "El Kseur", "القصر", "El Kseur", "06100", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0641", 6, "Melbou", "مالبو", "Melbou", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0642", 6, "Akfadou", "أكفادو", "Akfadou", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0643", 6, "Leflay", "لفلاى", "Leflay", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0644", 6, "Kherrata", "خراطة", "Kherrata", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0645", 6, "Draa El Kaid", "ذراع القايد", "Draa El Kaid", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0646", 6, "Tamridjet", "تامريجت", "Tamridjet", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0647", 6, "Ait Smail", "أيت اسماعيل", "Ait Smail", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0648", 6, "Boukhlifa", "بوخليفة", "Boukhlifa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0649", 6, "Tizi N'Berber", "تيزى نبربر", "Tizi N'Berber", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0650", 6, "Beni Maouche", "بنى معوش", "Beni Maouche", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0651", 6, "Oued Ghir", "وادى غير", "Oued Ghir", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0652", 6, "Boudjellil", "بوجليل", "Boudjellil", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW07(): List<CommuneInfo> = listOf(
        CommuneInfo("0701", 7, "Biskra", "بسكرة", "Biskra", "07000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0702", 7, "Oumach", "أوماش", "Oumach", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0703", 7, "Branis", "البرانيس", "Branis", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0704", 7, "Chetma", "شتمة", "Chetma", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0711", 7, "Sidi Okba", "سيدي عقبة", "Sidi Okba", "07200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0712", 7, "M'Chouneche", "مشونش", "M'Chouneche", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0713", 7, "El Haouch", "الحوش", "El Haouch", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0714", 7, "Ain Naga", "عين الناقة", "Ain Naga", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0715", 7, "Zeribet El Oued", "زريبة الوادي", "Zeribet El Oued", "07230", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0716", 7, "El Feidh", "الفيض", "El Feidh", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0717", 7, "El Kantara", "القنطرة", "El Kantara", "07120", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0718", 7, "Ain Zaatout", "عين زعطوط", "Ain Zaatout", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0719", 7, "El Outaya", "الوطاية", "El Outaya", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0720", 7, "Djemorah", "جمورة", "Djemorah", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0721", 7, "Tolga", "طولقة", "Tolga", "07300", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0722", 7, "Lioua", "لواء", "Lioua", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0723", 7, "Lichana", "ليشانة", "Lichana", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0724", 7, "Ourlal", "أورلال", "Ourlal", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0725", 7, "M'Lili", "مليلى", "M'Lili", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0726", 7, "Foughala", "فوغالة", "Foughala", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0727", 7, "Bordj Ben Azzouz", "برج بن عزوز", "Bordj Ben Azzouz", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0728", 7, "M'Ziraa", "المزيرعة", "M'Ziraa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0729", 7, "Bouchagroun", "بوشقرون", "Bouchagroun", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0730", 7, "Mekhadma", "مخادمة", "Mekhadma", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0731", 7, "El Ghrous", "الغروس", "El Ghrous", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0732", 7, "El Hadjeb", "الحاجب", "El Hadjeb", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0733", 7, "Khenghet Sidi Nadji", "خنقة سيدي ناجى", "Khenghet Sidi Nadji", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW08(): List<CommuneInfo> = listOf(
        CommuneInfo("0801", 8, "Béchar", "بشار", "Bechar", "08000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0802", 8, "Erg Ferradj", "عرق فراج", "Erg Ferradj", "08210", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0804", 8, "Meridja", "مريجة", "Meridja", "08150", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0806", 8, "Lahmar", "الأحمر", "Lahmar", "08110", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0809", 8, "Mechraa H. Boumediene", "مشرع هوارى بومدين", "Mechraa H. Boumediene", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0810", 8, "Kenadsa", "قنادسة", "Kenadsa", "08140", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0813", 8, "Taghit", "تاغيت", "Taghit", "08230", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0815", 8, "Boukais", "بوقايس", "Boukais", "08120", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0816", 8, "Mogheul", "موغل", "Mogheul", "08130", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0817", 8, "Abadla", "العبادلة", "Abadla", "08200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0821", 8, "Beni Ounif", "بني ونيف", "Beni Ounif", "08100", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW09(): List<CommuneInfo> = listOf(
        CommuneInfo("0901", 9, "Blida", "البليدة", "Blida", "09000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0902", 9, "Chebli", "الشبلي", "Chebli", "09320", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0903", 9, "Bouinan", "بوعينان", "Bouinan", "09420", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0904", 9, "Oued El Alleug", "وادي العلايق", "Oued El Alleug", "09230", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0907", 9, "Ouled Yaïch", "أولاد يعيش", "Ouled Yaich", "09100", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0908", 9, "Chréa", "الشريعة", "Chrea", "09110", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0910", 9, "El Affroun", "العفرون", "El Affroun", "09210", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0911", 9, "Chiffa", "الشفة", "Chiffa", "09240", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0912", 9, "Hammam Melouane", "حمام ملوان", "Hammam Melouane", "09330", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0913", 9, "Benkhelil", "بن خليل", "Benkhelil", "09410", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0914", 9, "Soumaa", "الصومعة", "Soumaa", "09430", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0916", 9, "Mouzaïa", "موزاية", "Mouzaia", "09200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0917", 9, "Souhane", "صوحان", "Souhane", "09315", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0918", 9, "Meftah", "مفتاح", "Meftah", "09340", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0919", 9, "Ouled Slama", "أولاد سلامة", "Ouled Slama", "09310", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0920", 9, "Boufarik", "بوفاريك", "Boufarik", "09400", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0921", 9, "Larbaa", "الأربعاء", "Larbaa", "09300", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0922", 9, "Oued Djer", "وادي جر", "Oued Djer", "09220", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0923", 9, "Beni Tamou", "بني تامو", "Beni Tamou", "09235", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0924", 9, "Bouarfa", "بوعرفة", "Bouarfa", "09003", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0925", 9, "Beni Merad", "بني مراد", "Beni Merad", "09120", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0926", 9, "Bougara", "بوقرة", "Bougara", "09350", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0927", 9, "Guerouaou", "قرواو", "Guerouaou", "09440", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0928", 9, "Aïn Romana", "عين الرمانة", "Ain Romana", "09205", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("0929", 9, "Djebabra", "جبابرة", "Djebabra", "09345", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW10(): List<CommuneInfo> = listOf(
        CommuneInfo("1001", 10, "Bouira", "البويرة", "Bouira", "10000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1002", 10, "El Asnam", "الأصنام", "El Asnam", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1003", 10, "Guerrouma", "قرومة", "Guerrouma", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1004", 10, "Souk El Khemis", "سوق الخميس", "Souk El Khemis", "10440", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1005", 10, "Kadiria", "القادرية", "Kadiria", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1006", 10, "Ahnif", "أحنيف", "Ahnif", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1007", 10, "Dirah", "ديرة", "Dirah", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1008", 10, "Ait Laaziz", "أيت لعزيز", "Ait Laaziz", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1009", 10, "Taghzout", "تاغزوت", "Taghzout", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1010", 10, "Raouraoua", "روراوة", "Raouraoua", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1011", 10, "Mezdour", "مزدور", "Mezdour", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1012", 10, "Haizer", "الحيزر", "Haizer", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1013", 10, "Lakhdaria", "الأخضرية", "Lakhdaria", "10200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1014", 10, "Maala", "المعلة", "Maala", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1015", 10, "El Hachimia", "الهاشمية", "El Hachimia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1016", 10, "Aomar", "عومار", "Aomar", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1017", 10, "Chorfa", "الشرفاء", "Chorfa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1018", 10, "Bordj Okhriss", "برج أوخريص", "Bordj Okhriss", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1019", 10, "El Adjiba", "العجيبة", "El Adjiba", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1020", 10, "El Hakimia", "الحاكمية", "El Hakimia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1021", 10, "El Khabouzia", "الخبوزية", "El Khabouzia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1022", 10, "Ahl El Ksar", "أهل القصر", "Ahl El Ksar", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1023", 10, "Bouderbala", "بودربالة", "Bouderbala", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1024", 10, "Zbarbar", "زبربر", "Zbarbar", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1025", 10, "Ain El Hadjar", "عين الحجر", "Ain El Hadjar", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1026", 10, "Djebahia", "جباحية", "Djebahia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1027", 10, "Aghbalou", "أغبالو", "Aghbalou", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1028", 10, "Taguedite", "تاقديت", "Taguedite", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1029", 10, "Ain Turk", "عين الترك", "Ain Turk", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1030", 10, "Saharidj", "الصهاريج", "Saharidj", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1031", 10, "Dechmia", "الدشمية", "Dechmia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1032", 10, "Ridane", "ريدان", "Ridane", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1033", 10, "Bechloul", "بشلول", "Bechloul", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1034", 10, "Boukram", "بوكرام", "Boukram", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1035", 10, "Ain Bessam", "عين بسام", "Ain Bessam", "10400", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1036", 10, "Bir Ghbalou", "بئر غبالو", "Bir Ghbalou", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1037", 10, "M'Chedallah", "مشدالة", "M'Chedallah", "10100", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1038", 10, "Sour El Ghozlane", "سور الغزلان", "Sour El Ghozlane", "10300", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1039", 10, "Maamora", "المعمورة", "Maamora", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1040", 10, "Ouled Rached", "أولاد راشد", "Ouled Rached", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1041", 10, "Ain Laloui", "عين العلوي", "Ain Laloui", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1042", 10, "Hadjera Zerga", "الحجرة الزرقاء", "Hadjera Zerga", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1043", 10, "Ath Mansour", "آث منصور", "Ath Mansour", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1044", 10, "El Mokrani", "المقراني", "El Mokrani", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1045", 10, "Oued El Berdi", "وادى البردي", "Oued El Berdi", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW11(): List<CommuneInfo> = listOf(
        CommuneInfo("1101", 11, "Tamenghasset", "تامنغست", "Tamenghasset", "11000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1102", 11, "Abalessa", "أباليسا", "Abalessa", "11120", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1105", 11, "Ideles", "إدلس", "Ideles", "11110", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1106", 11, "Tazrouk", "تاظروك", "Tazrouk", "11100", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1109", 11, "In Amguel", "إن أمقل", "In Amguel", "11002", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW12(): List<CommuneInfo> = listOf(
        CommuneInfo("1201", 12, "Tébessa", "تبسة", "Tebessa", "12000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1202", 12, "Bir el-Ater", "بئر العاتر", "Bir el-Ater", "12200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1203", 12, "Cheria", "الشريعة", "Cheria", "12400", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1204", 12, "Stah Guentis", "سطح قنطيس", "Stah Guentis", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1205", 12, "El Aouinet", "العوينات", "El Aouinet", "12320", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1206", 12, "El Houidjbet", "الحويجبات", "El Houidjbet", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1207", 12, "Safsaf El Ouesra", "صفصاف الوسرى", "Safsaf El Ouesra", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1208", 12, "Hammamet", "الحمامات", "Hammamet", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1209", 12, "Negrine", "نقرين", "Negrine", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1210", 12, "Bir Mokadem", "بئر مقدم", "Bir Mokadem", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1211", 12, "El Kouif", "الكويف", "El Kouif", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1212", 12, "Morsott", "مرسط", "Morsott", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1213", 12, "El Ogla", "العقلة", "El Ogla", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1214", 12, "Bir Dheheb", "بئر الذهب", "Bir Dheheb", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1215", 12, "El Ogla El Malha", "العقلة المالحة", "El Ogla El Malha", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1216", 12, "Gorriguer", "قريقر", "Gorriguer", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1217", 12, "Bekkaria", "بكارية", "Bekkaria", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1218", 12, "Boukhadra", "بوخضرة", "Boukhadra", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1219", 12, "Ouenza", "الونزة", "Ouenza", "12300", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1220", 12, "El Ma El Biodh", "الماء الابيض", "El Ma El Biodh", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1221", 12, "Oum Ali", "أم علي", "Oum Ali", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1222", 12, "Thlidjen", "ثليجان", "Thlidjen", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1223", 12, "Ain Zerga", "عين الزرقاء", "Ain Zerga", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1224", 12, "El Meridj", "المريج", "El Meridj", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1225", 12, "Boulhef Dyr", "بولحاف الدير", "Boulhef Dyr", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1226", 12, "Bedjen", "بجن", "Bedjen", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1227", 12, "El Mezeraa", "المزرعة", "El Mezeraa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1228", 12, "Ferkane", "فركان", "Ferkane", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW13(): List<CommuneInfo> = listOf(
        CommuneInfo("1301", 13, "Tlemcen", "تلمسان", "Tlemcen", "13000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1302", 13, "Beni Mester", "بني مستر", "Beni Mester", "13011", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1303", 13, "Ain Tellout", "عين تالوت", "Ain Tellout", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1304", 13, "Remchi", "الرمشي", "Remchi", "13500", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1305", 13, "El Fehoul", "الفحول", "El Fehoul", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1306", 13, "Sabra", "صبرة", "Sabra", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1307", 13, "Ghazaouet", "الغزوات", "Ghazaouet", "13400", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1308", 13, "Souani", "السواني", "Souani", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1309", 13, "Djebala", "جبالة", "Djebala", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1310", 13, "El Gor", "القور", "El Gor", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1311", 13, "Oued Lakhdar", "واد لخضر", "Oued Lakhdar", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1312", 13, "Ain Fezza", "عين فزة", "Ain Fezza", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1313", 13, "Ouled Mimoun", "أولاد ميمون", "Ouled Mimoun", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1314", 13, "Amieur", "عمير", "Amieur", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1315", 13, "Ain Youcef", "عين يوسف", "Ain Youcef", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1316", 13, "Zenata", "زناتة", "Zenata", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1317", 13, "Beni Snous", "بنى سنوس", "Beni Snous", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1318", 13, "Bab El Assa", "باب العسة", "Bab El Assa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1319", 13, "Dar Yaghmouracene", "دار يغمراسن", "Dar Yaghmouracene", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1320", 13, "Filaoucene", "فلاوسن", "Filaoucene", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1321", 13, "Azailes", "العزايل", "Azailes", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1322", 13, "Sebaa Chioukh", "السبعة شيوخ", "Sebaa Chioukh", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1323", 13, "Terni Beni Hediel", "تيرني بنى هديل", "Terni Beni Hediel", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1324", 13, "Bensekrane", "بن سكران", "Bensekrane", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1325", 13, "Ain Nehala", "عين النحالة", "Ain Nehala", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1326", 13, "Hennaya", "الحناية", "Hennaya", "13550", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1327", 13, "Maghnia", "مغنية", "Maghnia", "13300", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1328", 13, "Hammam Boughrara", "حمام بوغرارة", "Hammam Boughrara", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1329", 13, "Souahlia", "السواحلية", "Souahlia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1330", 13, "Msirda Fouaga", "مسيردة الفواقة", "Msirda Fouaga", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1331", 13, "Ain Fatah", "عين فتاح", "Ain Fatah", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1332", 13, "El Aricha", "العريشة", "El Aricha", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1333", 13, "Souk Tleta", "سوق الثلاثاء", "Souk Tleta", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1334", 13, "Sidi Abdelli", "سيدي عبد اللي", "Sidi Abdelli", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1335", 13, "Sebdou", "سبدو", "Sebdou", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1336", 13, "Beni Ouarsous", "بني وارسوس", "Beni Ouarsous", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1337", 13, "Sidi Medjahed", "سيدي مجاهد", "Sidi Medjahed", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1338", 13, "Beni Boussaid", "بنى بوسعيد", "Beni Boussaid", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1339", 13, "Marsa Ben Mhidi", "مرسى بن مهيدي", "Marsa Ben Mhidi", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1340", 13, "Nedroma", "ندرومة", "Nedroma", "13600", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1341", 13, "Sidi Djillali", "سيدي الجيلالي", "Sidi Djillali", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1342", 13, "Beni Bahdel", "بنى بهدل", "Beni Bahdel", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1343", 13, "El Bouihi", "البويهي", "El Bouihi", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1344", 13, "Honaine", "هنين", "Honaine", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1345", 13, "Tianet", "تيانت", "Tianet", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1346", 13, "Ouled Riyah", "أولاد رياح", "Ouled Riyah", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1347", 13, "Bouhlou", "بوحلو", "Bouhlou", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1348", 13, "Beni Khellad", "بني خلاد", "Beni Khellad", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1349", 13, "Ain Ghoraba", "عين غرابة", "Ain Ghoraba", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1350", 13, "Chetouane", "شتوان", "Chetouane", "13005", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1351", 13, "Mansourah", "منصورة", "Mansourah", "13008", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1352", 13, "Beni Semiel", "بني صميل", "Beni Semiel", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1353", 13, "Ain Kebira", "عين الكبيرة", "Ain Kebira", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW14(): List<CommuneInfo> = listOf(
        CommuneInfo("1401", 14, "Tiaret", "تيارت", "Tiaret", "14000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1402", 14, "Medroussa", "مدروسة", "Medroussa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1403", 14, "Ain Bouchekif", "عين بوشقيف", "Ain Bouchekif", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1404", 14, "Sidi Ali Mellal", "سيدي علي ملال", "Sidi Ali Mellal", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1405", 14, "Ain Zarit", "عين دزاريت", "Ain Zarit", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1406", 14, "Ain Deheb", "عين الذهب", "Ain Deheb", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1407", 14, "Sidi Bakhti", "سيدي بختي", "Sidi Bakhti", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1408", 14, "Medrissa", "مدريسة", "Medrissa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1409", 14, "Zmalet El Emir Aek", "زمالة الأمير عبد القادر", "Zmalet El Emir Aek", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1410", 14, "Madna", "مادنة", "Madna", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1411", 14, "Sebt", "السبت", "Sebt", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1412", 14, "Mellakou", "ملاكو", "Mellakou", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1413", 14, "Dahmouni", "دحموني", "Dahmouni", "14100", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1414", 14, "Rahouia", "رحوية", "Rahouia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1415", 14, "Mahdia", "مهدية", "Mahdia", "14150", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1416", 14, "Sougueur", "السوقر", "Sougueur", "14200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1417", 14, "Si Abdelghani", "سي عبد الغني", "Si Abdelghani", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1418", 14, "Ain El Hadid", "عين الحديد", "Ain El Hadid", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1419", 14, "Djebilet Rosfa", "جبيلة الرصفاء", "Djebilet Rosfa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1420", 14, "Naima", "النعيمة", "Naima", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1421", 14, "Meghila", "مغيلة", "Meghila", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1422", 14, "Guertoufa", "قرطوفة", "Guertoufa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1423", 14, "Sidi Hosni", "سيدي الحسني", "Sidi Hosni", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1424", 14, "Djilali Ben Amar", "جيلالي بن عمار", "Djilali Ben Amar", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1425", 14, "Sebaine", "سبعين", "Sebaine", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1426", 14, "Tousnina", "توسنينة", "Tousnina", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1427", 14, "Frenda", "فرندة", "Frenda", "14400", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1428", 14, "Ain Kermes", "عين كرمس", "Ain Kermes", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1429", 14, "Ksar Chellala", "قصر الشلالة", "Ksar Chellala", "14300", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1430", 14, "Rechaiga", "الرشايقة", "Rechaiga", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1431", 14, "Nadorah", "الناظورة", "Nadorah", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1432", 14, "Tagdemt", "تاقدمت", "Tagdemt", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1433", 14, "Oued Lili", "وادى ليلى", "Oued Lili", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1434", 14, "Mechraa Sfa", "مشرع الصفا", "Mechraa Sfa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1435", 14, "Hamadia", "حمادية", "Hamadia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1436", 14, "Chehaima", "شحيمة", "Chehaima", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1437", 14, "Takhemaret", "تاخمرت", "Takhemaret", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1438", 14, "Sidi Abderahmane", "سيدي عبد الرحمان", "Sidi Abderahmane", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1439", 14, "Serghine", "سرغين", "Serghine", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1440", 14, "Bougara", "بوقرة", "Bougara", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1441", 14, "Faidja", "الفايجة", "Faidja", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1442", 14, "Tidda", "تيدة", "Tidda", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW15(): List<CommuneInfo> = listOf(
        CommuneInfo("1501", 15, "Tizi Ouzou", "تيزي وزو", "Tizi Ouzou", "15000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1502", 15, "Aïn El Hammam", "عين الحمام", "Ain El Hammam", "15200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1503", 15, "Akbil", "اقبيل", "Akbil", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1504", 15, "Freha", "فريحة", "Freha", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1505", 15, "Souamaa", "سوامع", "Souamaa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1506", 15, "Mechtrass", "مشطراس", "Mechtrass", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1507", 15, "Irdjen", "ايرجن", "Irdjen", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1508", 15, "Timizart", "تيميزارت", "Timizart", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1509", 15, "Makouda", "ماكودة", "Makouda", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1510", 15, "Draâ El Mizan", "ذراع الميزان", "Draa El Mizan", "15400", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1511", 15, "Tizi Ghennif", "تيزي غنيف", "Tizi Ghennif", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1512", 15, "Bounouh", "بونوح", "Bounouh", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1513", 15, "Ait Chaffaa", "أيت شافع", "Ait Chaffaa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1514", 15, "Frikat", "فريقات", "Frikat", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1515", 15, "Beni Aissi", "بني عيسي", "Beni Aissi", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1516", 15, "Beni Zmenzer", "بني زمنزر", "Beni Zmenzer", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1517", 15, "Iferhounene", "إيفرحونن", "Iferhounene", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1518", 15, "Azazga", "عزازقة", "Azazga", "15300", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1519", 15, "Iloula Oumalou", "ايلولة أومالو", "Iloula Oumalou", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1520", 15, "Yakourene", "إعكورن", "Yakourene", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1521", 15, "Larbae Nath Irathene", "الأربعاء ناث إيراثن", "Larbae Nath Irathene", "15500", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1522", 15, "Tizi Rached", "تيزي راشد", "Tizi Rached", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1523", 15, "Zekri", "زكري", "Zekri", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1524", 15, "Ouaguenoun", "واقنون", "Ouaguenoun", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1525", 15, "Ain Zaouia", "عين الزاوية", "Ain Zaouia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1526", 15, "M'Kira", "مكيرة", "M'Kira", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1527", 15, "Ait Yahia", "أيت يحيى", "Ait Yahia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1528", 15, "Ait Mahmoud", "أيت محمود", "Ait Mahmoud", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1529", 15, "Maatka", "المعاتقة", "Maatka", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1530", 15, "Ait Boumahdi", "أيت بومهدي", "Ait Boumahdi", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1531", 15, "Abi Youcef", "أبي يوسف", "Abi Youcef", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1532", 15, "Beni Douala", "بني دوالة", "Beni Douala", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1533", 15, "Illilten", "إيليلتن", "Illilten", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1534", 15, "Bouzguene", "بوزقن", "Bouzguene", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1535", 15, "Ait Agouacha", "أيت عقواشة", "Ait Agouacha", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1536", 15, "Ouadhia", "واضية", "Ouadhia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1537", 15, "Azzefoun", "أزفون", "Azzefoun", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1538", 15, "Tigzirt", "تقزيرت", "Tigzirt", "15600", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1539", 15, "Ait Aissa Mimoun", "أيت عيسى ميمون", "Ait Aissa Mimoun", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1540", 15, "Boghni", "بوغني", "Boghni", "15420", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1541", 15, "Ifigha", "ايفيغاء", "Ifigha", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1542", 15, "Ait Oumalou", "أيت أومالو", "Ait Oumalou", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1543", 15, "Tirmitine", "تيرمتين", "Tirmitine", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1544", 15, "Akerrou", "أقرو", "Akerrou", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1545", 15, "Yatafene", "يطافن", "Yatafene", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1546", 15, "Beni Ziki", "بني زيكي", "Beni Ziki", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1547", 15, "Draa Ben Kheda", "ذراع بن خدة", "Draa Ben Kheda", "15100", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1548", 15, "Ouacif", "واسيف", "Ouacif", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1549", 15, "Idjeur", "إيجر", "Idjeur", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1550", 15, "Mekla", "مقلع", "Mekla", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1551", 15, "Tizi N'Tleta", "تيزي نثلاثة", "Tizi N'Tleta", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1552", 15, "Beni Yenni", "بني يني", "Beni Yenni", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1553", 15, "Aghrib", "أغريب", "Aghrib", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1554", 15, "Iflissen", "افليسن", "Iflissen", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1555", 15, "Boudjima", "بوجيمة", "Boudjima", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1556", 15, "Ait Yahia Moussa", "أيت يحي موسى", "Ait Yahia Moussa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1557", 15, "Souk El Tenine", "سوق الاثنين", "Souk El Tenine", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1558", 15, "Ait Khellili", "أيت خليلي", "Ait Khellili", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1559", 15, "Sidi Naamane", "سيدي نعمان", "Sidi Naamane", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1560", 15, "Iboudrarene", "إبودرارن", "Iboudrarene", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1561", 15, "Agouni Gueghrane", "أقني قغران", "Agouni Gueghrane", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1562", 15, "Mizrana", "مزرانة", "Mizrana", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1563", 15, "Imsouhal", "إمسوحال", "Imsouhal", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1564", 15, "Tadmait", "تادمايت", "Tadmait", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1565", 15, "Ait Bouadou", "أيت بوعدو", "Ait Bouadou", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1566", 15, "Assi Youcef", "أسي يوسف", "Assi Youcef", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1567", 15, "Ait Toudert", "أيت تودرت", "Ait Toudert", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW16(): List<CommuneInfo> = listOf(
        CommuneInfo("1601", 16, "Alger-Centre", "الجزائر الوسطى", "Algiers Centre", "16000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1602", 16, "Sidi M'Hamed", "سيدي امحمد", "Sidi M'Hamed", "16014", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1603", 16, "El Madania", "المدنية", "El Madania", "16015", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1604", 16, "Mohamed Belouizdad", "محمد بلوزداد", "Mohamed Belouizdad", "16010", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1605", 16, "Bab El Oued", "باب الوادي", "Bab El Oued", "16008", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1606", 16, "Bologhine Ibnou Ziri", "بولوغين إبن زيري", "Bologhine Ibnou Ziri", "16090", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1607", 16, "Casbah", "القصبة", "Casbah", "16001", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1608", 16, "Oued Koriche", "وادي قريش", "Oued Koriche", "16009", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1609", 16, "Bir Mourad Raïs", "بئر مراد رايس", "Bir Mourad Rais", "16005", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1610", 16, "El Biar", "الأبيار", "El Biar", "16030", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1611", 16, "Bouzaréah", "بوزريعة", "Bouzareah", "16006", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1612", 16, "Birkhadem", "بئر خادم", "Birkhadem", "16330", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1613", 16, "El Harrach", "الحراش", "El Harrach", "16200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1614", 16, "Baraki", "براقي", "Baraki", "16210", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1615", 16, "Oued Smar", "وادي سمار", "Oued Smar", "16270", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1616", 16, "Bourouba", "بوروبة", "Bourouba", "16240", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1617", 16, "Hussein Dey", "حسين داي", "Hussein Dey", "16040", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1618", 16, "Kouba", "القبة", "Kouba", "16050", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1619", 16, "Bachdjarah", "باش جراح", "Bachdjarah", "16230", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1620", 16, "Dar El Beïda", "الدار البيضاء", "Dar El Beida", "16100", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1621", 16, "Bab Ezzouar", "باب الزوار", "Bab Ezzouar", "16024", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1622", 16, "Ben Aknoun", "بن عكنون", "Ben Aknoun", "16028", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1623", 16, "Dely Brahim", "دالي إبراهيم", "Dely Brahim", "16320", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1624", 16, "El Hammamet", "الحمامات", "El Hammamet", "16060", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1625", 16, "Raïs Hamidou", "الرايس حميدو", "Rais Hamidou", "16080", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1626", 16, "Djasr Kassentina", "جسر قسنطينة", "Djasr Kassentina", "16260", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1627", 16, "El Mouradia", "المرادية", "El Mouradia", "16032", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1628", 16, "Hydra", "حيدرة", "Hydra", "16035", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1629", 16, "Mohammadia", "المحمدية", "Mohammadia", "16058", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1630", 16, "Bordj El Kiffan", "برج الكيفان", "Bordj El Kiffan", "16120", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1631", 16, "El Magharia", "المغارية", "El Magharia", "16045", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1632", 16, "Beni Messous", "بني مسوس", "Beni Messous", "16206", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1633", 16, "Eucalyptus", "الكاليتوس", "Eucalyptus", "16220", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1634", 16, "Birtouta", "بئر توتة", "Birtouta", "16340", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1635", 16, "Tessala El Merdja", "تسالة المرجى", "Tessala El Merdja", "16345", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1636", 16, "Ouled Chebel", "أولاد الشبل", "Ouled Chebel", "16350", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1637", 16, "Sidi Moussa", "سيدي موسى", "Sidi Moussa", "16215", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1638", 16, "Aïn Taya", "عين طاية", "Ain Taya", "16110", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1639", 16, "Bordj El Bahri", "برج البحري", "Bordj El Bahri", "16112", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1640", 16, "El Marsa", "المرسى", "El Marsa", "16114", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1641", 16, "Haraoua", "الهراوة", "Haraoua", "16115", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1642", 16, "Rouïba", "الرويبة", "Rouiba", "16017", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1643", 16, "Reghaïa", "رغاية", "Reghaia", "16112", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1644", 16, "Aïn Benian", "عين البنيان", "Ain Benian", "16202", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1645", 16, "Staoueli", "سطاوالي", "Staoueli", "16101", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1646", 16, "Zéralda", "زرالدة", "Zeralda", "16063", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1647", 16, "Mahelma", "معالمة", "Mahelma", "16095", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1648", 16, "Rahmania", "الرحمانية", "Rahmania", "16096", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1649", 16, "Souidania", "سويدانية", "Souidania", "16094", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1650", 16, "Chéraga", "الشراقة", "Cheraga", "16012", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1651", 16, "Ouled Fayet", "أولاد فايت", "Ouled Fayet", "16092", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1652", 16, "El Achour", "العاشور", "El Achour", "16105", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1653", 16, "Draria", "درارية", "Draria", "16403", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1654", 16, "Douera", "الدويرة", "Douera", "16400", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1655", 16, "Baba Hassan", "بابا حسن", "Baba Hassan", "16402", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1656", 16, "Khraicia", "خرايسية", "Khraicia", "16404", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1657", 16, "Saoula", "السحاولة", "Saoula", "16335", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW17(): List<CommuneInfo> = listOf(
        CommuneInfo("1701", 17, "Djelfa", "الجلفة", "Djelfa", "17000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1702", 17, "Moudjebara", "مجبارة", "Moudjebara", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1703", 17, "El Guedid", "القديد", "El Guedid", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1704", 17, "Hassi Bahbah", "حاسي بحبح", "Hassi Bahbah", "17300", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1705", 17, "Ain Maabed", "عين معبد", "Ain Maabed", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1706", 17, "Sed Rahal", "سد الرحال", "Sed Rahal", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1707", 17, "Feidh El Botma", "فيض البطمة", "Feidh El Botma", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1708", 17, "Birine", "بيرين", "Birine", "17230", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1709", 17, "Bouira Lahdeb", "بويرة الأحدب", "Bouira Lahdeb", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1710", 17, "Zaccar", "زكار", "Zaccar", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1711", 17, "El Khemis", "الخميس", "El Khemis", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1712", 17, "Sidi Bayzid", "سيدي بايزيد", "Sidi Bayzid", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1713", 17, "Mliliha", "المليليحة", "Mliliha", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1714", 17, "El Idrissia", "الادريسية", "El Idrissia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1715", 17, "Douis", "دويس", "Douis", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1716", 17, "Hassi El Euch", "حاسي العش", "Hassi El Euch", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1717", 17, "Messaad", "مسعد", "Messaad", "17400", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1718", 17, "Guettara", "قطارة", "Guettara", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1719", 17, "Sidi Laadjel", "سيدي لعجال", "Sidi Laadjel", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1720", 17, "Had Sahary", "حد الصحارى", "Had Sahary", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1721", 17, "Guernini", "قرنيني", "Guernini", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1722", 17, "Selmana", "سلمانة", "Selmana", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1723", 17, "Ain Chouhada", "عين الشهداء", "Ain Chouhada", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1724", 17, "Oum Ladham", "أم العظام", "Oum Ladham", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1725", 17, "Dar Chioukh", "دار الشيوخ", "Dar Chioukh", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1726", 17, "Charef", "الشارف", "Charef", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1727", 17, "Beni Yagoub", "بنى يعقوب", "Beni Yagoub", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1728", 17, "Zaafrane", "زعفران", "Zaafrane", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1729", 17, "Deldoul", "دلدول", "Deldoul", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1730", 17, "Ain El Ibel", "عين الابل", "Ain El Ibel", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1731", 17, "Ain Oussera", "عين وسارة", "Ain Oussera", "17200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1732", 17, "Benhar", "بن هار", "Benhar", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1733", 17, "Hassi Fedoul", "حاسي فدول", "Hassi Fedoul", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1734", 17, "Amourah", "عمورة", "Amourah", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1735", 17, "Ain Fekka", "عين فقه", "Ain Fekka", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1736", 17, "Tadmit", "تاعظميت", "Tadmit", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW18(): List<CommuneInfo> = listOf(
        CommuneInfo("1801", 18, "Jijel", "جيجل", "Jijel", "18000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1802", 18, "Erraguene", "أراقن", "Erraguene", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1803", 18, "El Aouana", "العوانة", "El Aouana", "18120", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1804", 18, "Ziama Mansouria", "زيامة منصورية", "Ziama Mansouria", "18130", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1805", 18, "Taher", "الطاهير", "Taher", "18200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1806", 18, "Emir Abdelkader", "الامير عبد القادر", "Emir Abdelkader", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1807", 18, "Chekfa", "الشقفة", "Chekfa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1808", 18, "Chahana", "الشحنة", "Chahana", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1809", 18, "El Milia", "الميلية", "El Milia", "18300", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1810", 18, "Sidi Maarouf", "سيدي معروف", "Sidi Maarouf", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1811", 18, "Settara", "السطارة", "Settara", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1812", 18, "El Ancer", "العنصر", "El Ancer", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1813", 18, "Sidi Abdelaziz", "سيدي عبد العزيز", "Sidi Abdelaziz", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1814", 18, "Kaous", "قاوس", "Kaous", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1815", 18, "Ghebala", "غبالة", "Ghebala", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1816", 18, "Bouraoui Belhadef", "بوراوي بلهادف", "Bouraoui Belhadef", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1817", 18, "Djmila", "جيملة", "Djmila", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1818", 18, "Selma Benziada", "سلمى بن زيادة", "Selma Benziada", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1819", 18, "Boussif Ouled Askeur", "بوسيف أولاد عسكر", "Boussif Ouled Askeur", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1820", 18, "El Kennar Nouchfi", "القنار نشفي", "El Kennar Nouchfi", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1821", 18, "Ouled Yahia Khadrouch", "أولاد يحيى خدروش", "Ouled Yahia Khadrouch", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1822", 18, "Boudria Beni Yadjis", "بودريعة بني ياجيس", "Boudria Beni Yadjis", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1823", 18, "Kheiri Oued Adjoul", "خيري واد عجول", "Kheiri Oued Adjoul", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1824", 18, "Texenna", "تاكسنة", "Texenna", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1825", 18, "Djemaa Beni Habibi", "الجمعة بني حبيبي", "Djemaa Beni Habibi", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1826", 18, "Bordj Taher", "برج الطهر", "Bordj Taher", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1827", 18, "Ouled Rabah", "أولاد رابح", "Ouled Rabah", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1828", 18, "Oudjana", "وجانة", "Oudjana", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW19(): List<CommuneInfo> = listOf(
        CommuneInfo("1901", 19, "Sétif", "سطيف", "Setif", "19000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1902", 19, "Aïn El Kebira", "العين الكبيرة", "Ain El Kebira", "19400", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1903", 19, "Beni Aziz", "بنى عزيز", "Beni Aziz", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1904", 19, "Ouled Si Ahmed", "أولاد سي أحمد", "Ouled Si Ahmed", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1905", 19, "Boutaleb", "بوطالب", "Boutaleb", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1906", 19, "Ain Roua", "عين الروى", "Ain Roua", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1907", 19, "Draa Kebila", "ذراع قبيلة", "Draa Kebila", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1908", 19, "Bir El Arch", "بئر العرش", "Bir El Arch", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1909", 19, "Beni Chebana", "بنى شبانة", "Beni Chebana", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1910", 19, "Ouled Tebben", "أولاد تبان", "Ouled Tebben", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1911", 19, "Hamma", "الحامة", "Hamma", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1912", 19, "Maaouia", "معاوية", "Maaouia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1913", 19, "Ain Legradj", "عين لقراج", "Ain Legradj", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1914", 19, "Ain Abessa", "عين عباسة", "Ain Abessa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1915", 19, "Dehamcha", "الدهامشة", "Dehamcha", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1916", 19, "Babor", "بابور", "Babor", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1917", 19, "Guidjel", "قجال", "Guidjel", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1918", 19, "Ain El Hadjar", "عين الحجر", "Ain El Hadjar", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1919", 19, "Bousselam", "بوسلام", "Bousselam", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1920", 19, "El Eulma", "العلمة", "El Eulma", "19600", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1921", 19, "Djemila", "جميلة", "Djemila", "19680", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1922", 19, "Beni Ourtilane", "بنى ورثيلان", "Beni Ourtilane", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1923", 19, "Rosfa", "الرصفة", "Rosfa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1924", 19, "Ouled Adouane", "أولاد عدوان", "Ouled Adouane", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1925", 19, "Belaa", "بلعة", "Belaa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1926", 19, "Ain Arnat", "عين أرنات", "Ain Arnat", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1927", 19, "Amoucha", "عموشة", "Amoucha", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1928", 19, "Aïn Oulmene", "عين أولمان", "Ain Oulmene", "19200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1929", 19, "Beida Bordj", "بيضاء برج", "Beida Bordj", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1930", 19, "Bouandas", "بوعنداس", "Bouandas", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1931", 19, "Bazer Sakhra", "بازر الصخرة", "Bazer Sakhra", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1932", 19, "Hammam Soukhna", "حمام السخنة", "Hammam Soukhna", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1933", 19, "Mezloug", "مزلوق", "Mezloug", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1934", 19, "Bir Haddada", "بئر حدادة", "Bir Haddada", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1935", 19, "Serdj El Ghoul", "سرج الغول", "Serdj El Ghoul", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1936", 19, "Harbil", "حربيل", "Harbil", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1937", 19, "El Ouricia", "الأوريسية", "El Ouricia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1938", 19, "Tizi N'Bechar", "تيزي نبشار", "Tizi N'Bechar", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1939", 19, "Salah Bey", "صالح باي", "Salah Bey", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1940", 19, "Aïn Azel", "عين أزال", "Ain Azel", "19230", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1941", 19, "Guenzet", "قنزات", "Guenzet", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1942", 19, "Tala Ifacene", "تالة إيفاسن", "Tala Ifacene", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1943", 19, "Bougaa", "بوقاعة", "Bougaa", "19300", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1944", 19, "Beni Fouda", "بني فودة", "Beni Fouda", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1945", 19, "Tachouda", "تاشودة", "Tachouda", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1946", 19, "Beni Mouhli", "بني موحلي", "Beni Mouhli", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1947", 19, "Ouled Sabor", "أولاد صابر", "Ouled Sabor", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1948", 19, "Guellal", "قلال", "Guellal", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1949", 19, "Ain Sebt", "عين السبت", "Ain Sebt", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1950", 19, "Hammam Guergour", "حمام قرقور", "Hammam Guergour", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1951", 19, "Ait Noual M'Zada", "أيت نوال مزادة", "Ait Noual M'Zada", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1952", 19, "Ksar El Abtal", "قصر الأبطال", "Ksar El Abtal", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1953", 19, "Beni Hocine", "بني حسين", "Beni Hocine", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1954", 19, "Ait Tizi", "أيت تيزي", "Ait Tizi", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1955", 19, "Maoklane", "ماوكلان", "Maoklane", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1956", 19, "Guelta Zerga", "القلتة الزرقاء", "Guelta Zerga", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1957", 19, "Oued El Bared", "وادي البارد", "Oued El Bared", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1958", 19, "Taya", "الطاية", "Taya", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1959", 19, "El Ouldja", "الولجة", "El Ouldja", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("1960", 19, "Tella", "التلة", "Tella", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW20(): List<CommuneInfo> = listOf(
        CommuneInfo("2001", 20, "Saïda", "سعيدة", "Saida", "20000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2002", 20, "Doui Thabet", "دوي ثابت", "Doui Thabet", "20110", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2003", 20, "Ain Hadjar", "عين الحجر", "Ain Hadjar", "20100", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2004", 20, "Ouled Khaled", "أولاد خالد", "Ouled Khaled", "20140", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2005", 20, "Moulay Larbi", "مولاي العربي", "Moulay Larbi", "20200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2006", 20, "Youb", "يوب", "Youb", "20420", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2007", 20, "Hounet", "هونت", "Hounet", "20220", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2008", 20, "Sidi Amar", "سيدي عمار", "Sidi Amar", "20130", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2009", 20, "Sidi Boubekeur", "سيدي بوبكر", "Sidi Boubekeur", "20240", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2010", 20, "El Hassassna", "الحساسنة", "El Hassassna", "20120", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2011", 20, "Maamora", "المعمورة", "Maamora", "20300", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2012", 20, "Sidi Ahmed", "سيدي أحمد", "Sidi Ahmed", "20320", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2013", 20, "Ain Skhouna", "العين السخونة", "Ain Skhouna", "20310", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2014", 20, "Ouled Brahim", "أولاد إبراهيم", "Ouled Brahim", "20400", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2015", 20, "Tircine", "تيرسين", "Tircine", "20410", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2016", 20, "Aïn Soltane", "عين السلطان", "Ain Soltane", "20430", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW21(): List<CommuneInfo> = listOf(
        CommuneInfo("2101", 21, "Skikda", "سكيكدة", "Skikda", "21000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2102", 21, "Ain Zouit", "عين زويت", "Ain Zouit", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2103", 21, "El Hadaiek", "الحدائق", "El Hadaiek", "21110", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2104", 21, "Azzaba", "عزابة", "Azzaba", "21300", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2105", 21, "Djendel Saadi Med", "جندل سعدي محمد", "Djendel Saadi Med", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2106", 21, "Ain Cherchar", "عين شرشار", "Ain Cherchar", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2107", 21, "Bekkouche Lakhdar", "بكوش الاخضر", "Bekkouche Lakhdar", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2108", 21, "Ben Azzouz", "بن عزوز", "Ben Azzouz", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2109", 21, "Es Sebt", "السبت", "Es Sebt", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2110", 21, "Collo", "القل", "Collo", "21200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2111", 21, "Beni Zid", "بني زيد", "Beni Zid", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2112", 21, "Kerkera", "الكركرة", "Kerkera", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2113", 21, "Ouled Attia", "أولاد عطية", "Ouled Attia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2114", 21, "Oued Zhour", "وادى الزهور", "Oued Zhour", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2115", 21, "Zitouna", "الزيتونة", "Zitouna", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2116", 21, "El Harrouch", "الحروش", "El Harrouch", "21400", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2117", 21, "Zardezas", "زردازة", "Zardezas", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2118", 21, "Ouled Hebaba", "أولاد حبابة", "Ouled Hebaba", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2119", 21, "Sidi Mezghiche", "سيدي مزغيش", "Sidi Mezghiche", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2120", 21, "Emdjez Edchich", "مجاز الدشيش", "Emdjez Edchich", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2121", 21, "Beni Oulbane", "بني ولبان", "Beni Oulbane", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2122", 21, "Ain Bouziane", "عين بوزيان", "Ain Bouziane", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2123", 21, "Ramdane Djamel", "رمضان جمال", "Ramdane Djamel", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2124", 21, "Beni Bachir", "بني بشير", "Beni Bachir", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2125", 21, "Salah Bouchaour", "صالح بو الشعور", "Salah Bouchaour", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2126", 21, "Tamalous", "تمالوس", "Tamalous", "21230", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2127", 21, "Ain Kechera", "عين قشرة", "Ain Kechera", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2128", 21, "Oum Toub", "أم الطوب", "Oum Toub", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2129", 21, "Bein El Ouiden", "بين الويدان", "Bein El Ouiden", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2130", 21, "Filfila", "فلفلة", "Filfila", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2131", 21, "Cheraia", "الشرايع", "Cheraia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2132", 21, "Kanoua", "قنواع", "Kanoua", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2133", 21, "El Ghedir", "الغدير", "El Ghedir", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2134", 21, "Bouchetata", "بوشطاطة", "Bouchetata", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2135", 21, "Ouldja Boulbalout", "الولجة بوالبلوط", "Ouldja Boulbalout", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2136", 21, "Khenak Mayoun", "خناق مايون", "Khenak Mayoun", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2137", 21, "Hamadi Krouma", "حمادي كرومة", "Hamadi Krouma", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2138", 21, "El Marsa", "المرسى", "El Marsa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW22(): List<CommuneInfo> = listOf(
        CommuneInfo("2201", 22, "Sidi Bel Abbès", "سيدي بلعباس", "Sidi Bel Abbes", "22000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2202", 22, "Tessala", "تسالة", "Tessala", "22140", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2203", 22, "Sidi Brahim", "سيدي إبراهيم", "Sidi Brahim", "22110", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2204", 22, "Mostefa Ben Brahim", "مصطفى بن ابراهيم", "Mostefa Ben Brahim", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2205", 22, "Telagh", "تلاغ", "Telagh", "22400", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2206", 22, "Mezaourou", "مزاورو", "Mezaourou", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2207", 22, "Boukhanifis", "بوخنفيس", "Boukhanifis", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2208", 22, "Sidi Ali Boussidi", "سيدي علي بوسيدي", "Sidi Ali Boussidi", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2209", 22, "Badredine El Mokrani", "بدر الدين المقراني", "Badredine El Mokrani", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2210", 22, "Marhoum", "مرحوم", "Marhoum", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2211", 22, "Tafissour", "تفسور", "Tafissour", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2212", 22, "Amarnas", "العمارنة", "Amarnas", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2213", 22, "Tilmouni", "تلموني", "Tilmouni", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2214", 22, "Sidi Lahcene", "سيدي لحسن", "Sidi Lahcene", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2215", 22, "Ain Trid", "عين الثريد", "Ain Trid", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2216", 22, "Makedra", "مقدرة", "Makedra", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2217", 22, "Tenira", "تنيرة", "Tenira", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2218", 22, "Moulay Slissen", "مولاي سليسن", "Moulay Slissen", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2219", 22, "El Hacaiba", "الحصيبة", "El Hacaiba", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2220", 22, "Hassi Zahana", "حاسي زهانة", "Hassi Zahana", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2221", 22, "Tabia", "طابية", "Tabia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2222", 22, "Merine", "مرين", "Merine", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2223", 22, "Ras El Ma", "رأس الماء", "Ras El Ma", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2224", 22, "Ain Tindamine", "عين تندمين", "Ain Tindamine", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2225", 22, "Ain Kada", "عين قادة", "Ain Kada", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2226", 22, "M'Cid", "مسيد", "M'Cid", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2227", 22, "Sidi Khaled", "سيدي خالد", "Sidi Khaled", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2228", 22, "Aïn El Berd", "عين البرد", "Ain El Berd", "22130", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2229", 22, "Sfisef", "سفيزف", "Sfisef", "22200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2230", 22, "Ain Adden", "عين أدن", "Ain Adden", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2231", 22, "Oued Taourira", "وادي تاوريرة", "Oued Taourira", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2232", 22, "Dhaya", "الضاية", "Dhaya", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2233", 22, "Zerouala", "زروالة", "Zerouala", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2234", 22, "Lamtar", "لمطار", "Lamtar", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2235", 22, "Sidi Chaib", "سيدي شعيب", "Sidi Chaib", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2236", 22, "Sidi Daho De Zairs", "سيدي دحو الزاير", "Sidi Daho De Zairs", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2237", 22, "Oued Sebaa", "وادي السبع", "Oued Sebaa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2238", 22, "Boudjebaa El Bordj", "بوجبهة البرج", "Boudjebaa El Bordj", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2239", 22, "Sehala Thaoura", "سهالة الثورة", "Sehala Thaoura", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2240", 22, "Sidi Yacoub", "سيدي يعقوب", "Sidi Yacoub", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2241", 22, "Sidi Hamadouche", "سيدي حمادوش", "Sidi Hamadouche", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2242", 22, "Belarbi", "بلعربي", "Belarbi", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2243", 22, "Oued Sefioun", "وادي سفيون", "Oued Sefioun", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2244", 22, "Teghalimet", "تغاليمت", "Teghalimet", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2245", 22, "Ben Badis", "ابن باديس", "Ben Badis", "22300", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2246", 22, "Sidi Ali Benyoub", "سيدي علي بن يوب", "Sidi Ali Benyoub", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2247", 22, "Chetouane Belaila", "شيطوان بليلة", "Chetouane Belaila", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2248", 22, "Bir El Hammam", "بئر الحمام", "Bir El Hammam", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2249", 22, "Taoudmout", "تاودموت", "Taoudmout", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2250", 22, "Redjem Demouche", "رجم دموش", "Redjem Demouche", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2251", 22, "Benachiba Chelia", "بن عشيبة الشلية", "Benachiba Chelia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2252", 22, "Hassi Daho", "حاسي دحو", "Hassi Daho", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW23(): List<CommuneInfo> = listOf(
        CommuneInfo("2301", 23, "Annaba", "عنابة", "Annaba", "23000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2302", 23, "Berrahal", "برحال", "Berrahal", "23100", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2303", 23, "El Hadjar", "الحجار", "El Hadjar", "23200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2304", 23, "El Eulma", "العلمة", "El Eulma", "23310", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2305", 23, "El Bouni", "البوني", "El Bouni", "23005", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2306", 23, "Oued El Aneb", "وادي العنب", "Oued El Aneb", "23120", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2307", 23, "Cheurfa", "الشرفة", "Cheurfa", "23320", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2308", 23, "Seraïdi", "سرايدي", "Seraidi", "23150", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2309", 23, "Aïn Berda", "عين الباردة", "Ain Berda", "23300", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2310", 23, "Chetaïbi", "شطايبي", "Chetaibi", "23130", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2311", 23, "Sidi Amar", "سيدي عمار", "Sidi Amar", "23220", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2312", 23, "Treat", "التريعات", "Treat", "23110", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW24(): List<CommuneInfo> = listOf(
        CommuneInfo("2401", 24, "Guelma", "قالمة", "Guelma", "24000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2402", 24, "Nechmaya", "نشماية", "Nechmaya", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2403", 24, "Bouati Mahmoud", "بوعاتي محمود", "Bouati Mahmoud", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2404", 24, "Oued Zenati", "وادي الزناتي", "Oued Zenati", "24300", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2405", 24, "Tamlouka", "تاملوكة", "Tamlouka", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2406", 24, "Oued Fragha", "وادي فراغة", "Oued Fragha", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2407", 24, "Ain Sandel", "عين صندل", "Ain Sandel", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2408", 24, "Ras El Agba", "راس العقبة", "Ras El Agba", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2409", 24, "Dahouara", "الدهوارة", "Dahouara", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2410", 24, "Belkheir", "بلخير", "Belkheir", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2411", 24, "Ben Djarah", "بن جراح", "Ben Djarah", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2412", 24, "Bouhamdane", "بوحمدان", "Bouhamdane", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2413", 24, "Ain Makhlouf", "عين مخلوف", "Ain Makhlouf", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2414", 24, "Ain Ben Beida", "عين بن بيضاء", "Ain Ben Beida", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2415", 24, "Khezaras", "لخزارة", "Khezaras", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2416", 24, "Beni Mezline", "بني مزلين", "Beni Mezline", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2417", 24, "Bouhachana", "بوحشانة", "Bouhachana", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2418", 24, "Guelaat Bou Sbaa", "قلعة بوصبع", "Guelaat Bou Sbaa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2419", 24, "Hammam Debagh", "حمام دباغ", "Hammam Debagh", "24130", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2420", 24, "El Fedjoudj", "الفجوج", "El Fedjoudj", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2421", 24, "Bordj Sabat", "برج صباط", "Bordj Sabat", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2422", 24, "Hammam N'Bail", "حمام النبايل", "Hammam N'Bail", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2423", 24, "Ain Larbi", "عين العربي", "Ain Larbi", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2424", 24, "Medjez Amar", "مجاز عمار", "Medjez Amar", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2425", 24, "Bouchegouf", "بوشقوف", "Bouchegouf", "24200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2426", 24, "Héliopolis", "هيليوبوليس", "Heliopolis", "24100", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2427", 24, "Houari Boumediene", "هواري بومدين", "Houari Boumediene", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2428", 24, "Roknia", "الركنية", "Roknia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2429", 24, "Sellaoua Announa", "سلاوة عنونة", "Sellaoua Announa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2430", 24, "Medjez Sfa", "مجاز الصفاء", "Medjez Sfa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2431", 24, "Boumahra Ahmed", "بومهرة أحمد", "Boumahra Ahmed", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2432", 24, "Ain Reggada", "عين رقادة", "Ain Reggada", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2433", 24, "Oued Cheham", "وادي الشحم", "Oued Cheham", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2434", 24, "Djeballah Khemissi", "جبالة الخميسي", "Djeballah Khemissi", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW25(): List<CommuneInfo> = listOf(
        CommuneInfo("2501", 25, "Constantine", "قسنطينة", "Constantine", "25000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2502", 25, "Hamma Bouziane", "حامة بوزيان", "Hamma Bouziane", "25230", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2503", 25, "Ibn Badis", "ابن باديس الهرية", "Ibn Badis", "25120", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2504", 25, "Zighout Youcef", "زيغود يوسف", "Zighout Youcef", "25220", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2505", 25, "Didouche Mourad", "ديدوش مراد", "Didouche Mourad", "25200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2506", 25, "El Khroub", "الخروب", "El Khroub", "25100", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2507", 25, "Aïn Abid", "عين عبيد", "Ain Abid", "25130", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2508", 25, "Beni Hamidene", "بني حميدان", "Beni Hamidene", "25210", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2509", 25, "Ouled Rahmoune", "أولاد رحمون", "Ouled Rahmoune", "25110", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2510", 25, "Aïn Smara", "عين سمارة", "Ain Smara", "25140", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2511", 25, "Messaoud Boujeriou", "مسعود بوجريو", "Messaoud Boujeriou", "25160", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2512", 25, "Ibn Ziad", "ابن زياد", "Ibn Ziad", "25150", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW26(): List<CommuneInfo> = listOf(
        CommuneInfo("2601", 26, "Médéa", "المدية", "Medea", "26000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2602", 26, "Ouzera", "وزرة", "Ouzera", "26100", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2603", 26, "Ouled Maaref", "أولاد معرف", "Ouled Maaref", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2604", 26, "Ain Boucif", "عين بوسيف", "Ain Boucif", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2605", 26, "Aissaouia", "العيساوية", "Aissaouia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2606", 26, "Ouled Deid", "اولاد دايد", "Ouled Deid", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2607", 26, "El Omaria", "العمارية", "El Omaria", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2608", 26, "Derrag", "دراق", "Derrag", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2609", 26, "El Guelb El Kebir", "القلب الكبير", "El Guelb El Kebir", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2610", 26, "Bouaiche", "بوعيش", "Bouaiche", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2611", 26, "Mezghana", "مزغنة", "Mezghana", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2612", 26, "Ouled Brahim", "أولاد ابراهيم", "Ouled Brahim", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2613", 26, "Tizi Mahdi", "تيزي مهدي", "Tizi Mahdi", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2614", 26, "Sidi Ziane", "سيدي زيان", "Sidi Ziane", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2615", 26, "Tamesguida", "تامسقيدة", "Tamesguida", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2616", 26, "El Hamdania", "الحمدانية", "El Hamdania", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2617", 26, "Kef Lakhdar", "الكاف الاخضر", "Kef Lakhdar", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2618", 26, "Chellalet El Adhaoura", "شلالة العذاورة", "Chellalet El Adhaoura", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2619", 26, "Bouskene", "بوسكن", "Bouskene", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2620", 26, "Rebaia", "الربعية", "Rebaia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2621", 26, "Bouchrahil", "بوشراحيل", "Bouchrahil", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2622", 26, "Ouled Hellal", "أولاد هلال", "Ouled Hellal", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2623", 26, "Tafraout", "تفراوت", "Tafraout", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2624", 26, "Baata", "بعطة", "Baata", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2625", 26, "Boghar", "بوغار", "Boghar", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2626", 26, "Sidi Naamane", "سيدي نعمان", "Sidi Naamane", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2627", 26, "Ouled Bouachra", "أولاد بوعشرة", "Ouled Bouachra", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2628", 26, "Sidi Zahar", "سيدي زهار", "Sidi Zahar", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2629", 26, "Oued Harbil", "وادي حربيل", "Oued Harbil", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2630", 26, "Ben Chicao", "بن شكاو", "Ben Chicao", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2631", 26, "Sidi Damed", "سيدي دامد", "Sidi Damed", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2632", 26, "Aziz", "عزيز", "Aziz", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2633", 26, "Souagui", "السواقي", "Souagui", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2634", 26, "Zoubiria", "الزبيرية", "Zoubiria", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2635", 26, "Ksar El Boukhari", "قصر البخاري", "Ksar El Boukhari", "26300", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2636", 26, "El Azizia", "العزيزية", "El Azizia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2637", 26, "Djouab", "جواب", "Djouab", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2638", 26, "Chahbounia", "الشهبونية", "Chahbounia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2639", 26, "Meghraoua", "مغراوة", "Meghraoua", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2640", 26, "Cheniguel", "شنيقل", "Cheniguel", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2641", 26, "Ain Ouksir", "عين القصير", "Ain Ouksir", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2642", 26, "Oum El Djalil", "أم الجليل", "Oum El Djalil", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2643", 26, "Ouamri", "عوامري", "Ouamri", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2644", 26, "Si Mahdjoub", "سي المحجوب", "Si Mahdjoub", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2645", 26, "Tlatet Eddouair", "ثلاثة دوائر", "Tlatet Eddouair", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2646", 26, "Beni Slimane", "بني سليمان", "Beni Slimane", "26400", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2647", 26, "Berrouaghia", "البرواقية", "Berrouaghia", "26200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2648", 26, "Seghouane", "سغوان", "Seghouane", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2649", 26, "Mfatha", "مفاتحة", "Mfatha", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2650", 26, "Mihoub", "ميهوب", "Mihoub", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2651", 26, "Boughzoul", "بوغزول", "Boughzoul", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2652", 26, "Tablat", "تابلاط", "Tablat", "26600", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2653", 26, "Deux Bassins", "الحوضان", "Deux Bassins", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2654", 26, "Draa Essamar", "ذراع السمار", "Draa Essamar", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2655", 26, "Sidi Errabie", "سيدي الربيع", "Sidi Errabie", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2656", 26, "Bir Ben Abed", "بئر بن عابد", "Bir Ben Abed", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2657", 26, "El Ouinet", "العوينات", "El Ouinet", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2658", 26, "Ouled Antar", "أولاد عنتر", "Ouled Antar", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2659", 26, "Bouaichoun", "بوعيشون", "Bouaichoun", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2660", 26, "Hannacha", "حناشة", "Hannacha", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2661", 26, "Sedraia", "صدراية", "Sedraia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2662", 26, "Medjebar", "مجبر", "Medjebar", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2663", 26, "Khams Djouamaa", "خمس جوامع", "Khams Djouamaa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2664", 26, "Saneg", "سانق", "Saneg", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW27(): List<CommuneInfo> = listOf(
        CommuneInfo("2701", 27, "Mostaganem", "مستغانم", "Mostaganem", "27000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2702", 27, "Sayada", "صيادة", "Sayada", "27006", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2703", 27, "Fornaka", "فرناكة", "Fornaka", "27140", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2704", 27, "Stidia", "ستيدية", "Stidia", "27120", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2705", 27, "Aïn Nouïssy", "عين نويسي", "Ain Nouissy", "27130", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2706", 27, "Hassi Maameche", "حاسي ماماش", "Hassi Maameche", "27100", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2707", 27, "Ain Tadles", "عين تادلس", "Ain Tadles", "27200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2708", 27, "Sour", "سور", "Sour", "27210", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2709", 27, "Oued El Kheir", "وادي الخير", "Oued El Kheir", "27215", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2710", 27, "Sidi Belattar", "سيدي بلعطار", "Sidi Belattar", "27220", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2711", 27, "Kheiredine", "خير الدين", "Kheiredine", "27010", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2712", 27, "Sidi Ali", "سيدي علي", "Sidi Ali", "27300", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2713", 27, "Abdelmalek Ramdane", "عبد المالك رمضان", "Abdelmalek Ramdane", "27320", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2714", 27, "Hadjadj", "حجاج", "Hadjadj", "27310", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2715", 27, "Nekmaria", "نكمارية", "Nekmaria", "27340", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2716", 27, "Sidi Lakhdar", "سيدي لخضر", "Sidi Lakhdar", "27350", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2717", 27, "Achaacha", "عشعاشة", "Achaacha", "27330", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2718", 27, "Khadra", "خضراء", "Khadra", "27360", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2719", 27, "Bouguirat", "بوقيراط", "Bouguirat", "27240", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2720", 27, "Sirat", "سيرات", "Sirat", "27250", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2721", 27, "Aïn Sidi Cherif", "عين سيدي الشريف", "Ain Sidi Cherif", "27230", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2722", 27, "Mesra", "ماسرة", "Mesra", "27225", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2723", 27, "Mansourah", "منصورة", "Mansourah", "27235", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2724", 27, "Souaflia", "السوافلية", "Souaflia", "27245", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2725", 27, "Ouled Boughalem", "أولاد بوغالم", "Ouled Boughalem", "27335", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2726", 27, "Ouled Maallah", "أولاد مع الله", "Ouled Maallah", "27345", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2727", 27, "Mezghrane", "مزغران", "Mezghrane", "27105", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2728", 27, "Aïn Boudinar", "عين بودينار", "Ain Boudinar", "27015", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2729", 27, "Tazgait", "تزقايت", "Tazgait", "27315", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2730", 27, "Safsaf", "صفصاف", "Safsaf", "27255", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2731", 27, "Touahria", "الطواهرية", "Touahria", "27228", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2732", 27, "El Hassiane", "الحسيان", "El Hassiane", "27135", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW28(): List<CommuneInfo> = listOf(
        CommuneInfo("2801", 28, "M'Sila", "المسيلة", "M'Sila", "28000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2802", 28, "Maadid", "المعاضيد", "Maadid", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2803", 28, "Hammam Dhalaa", "حمام الضلعة", "Hammam Dhalaa", "28120", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2804", 28, "Ouled Derradj", "أولاد دراج", "Ouled Derradj", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2805", 28, "Tarmount", "تارمونت", "Tarmount", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2806", 28, "Mtarfa", "المطارفة", "Mtarfa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2807", 28, "Khoubana", "خبانة", "Khoubana", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2808", 28, "M'Cif", "مسيف", "M'Cif", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2809", 28, "Chellal", "شلال", "Chellal", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2810", 28, "Ouled Mahdi", "أولاد ماضي", "Ouled Mahdi", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2811", 28, "Magra", "مقرة", "Magra", "28150", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2812", 28, "Berhoum", "برهوم", "Berhoum", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2813", 28, "Ain Khadra", "عين خضراء", "Ain Khadra", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2814", 28, "Ouled Addi Guebala", "أولاد عدي لقبالة", "Ouled Addi Guebala", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2815", 28, "Belaiba", "بلعايبة", "Belaiba", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2816", 28, "Sidi Aïssa", "سيدي عيسى", "Sidi Aissa", "28300", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2817", 28, "Aïn El Hadjel", "عين الحجل", "Ain El Hadjel", "28310", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2818", 28, "Sidi Hadjeres", "سيدي هجرس", "Sidi Hadjeres", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2819", 28, "Ouanougha", "ونوغة", "Ouanougha", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2820", 28, "Bou Saâda", "بوسعادة", "Bou Saada", "28200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2821", 28, "Ouled Sidi Brahim", "أولاد سيدي ابراهيم", "Ouled Sidi Brahim", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2822", 28, "Sidi Ameur", "سيدي عامر", "Sidi Ameur", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2823", 28, "Tamsa", "تامسة", "Tamsa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2824", 28, "Ben Srour", "بن سرور", "Ben Srour", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2825", 28, "Ouled Slimane", "أولاد سليمان", "Ouled Slimane", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2826", 28, "El Houamed", "الحوامد", "El Houamed", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2827", 28, "El Hamel", "الهامل", "El Hamel", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2828", 28, "Ouled Mansour", "أولاد منصور", "Ouled Mansour", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2829", 28, "Maarif", "معاريف", "Maarif", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2830", 28, "Dehahna", "دهاهنة", "Dehahna", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2831", 28, "Bouti Sayah", "بوطي السايح", "Bouti Sayah", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2832", 28, "Khettouti Ced El Djir", "خطوطي سد الجير", "Khettouti Ced El Djir", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2833", 28, "Zarzour", "زرزور", "Zarzour", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2834", 28, "Mohamed Boudiaf", "محمد بوضياف", "Mohamed Boudiaf", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2835", 28, "Benzouh", "بن زوه", "Benzouh", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2836", 28, "Bir Fodda", "بئر فضة", "Bir Fodda", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2837", 28, "Ain Fares", "عين فارس", "Ain Fares", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2838", 28, "Sidi M'Hamed", "سيدي محمد", "Sidi M'Hamed", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2839", 28, "Menea", "مناعة", "Menea", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2840", 28, "Souamaa", "السوامع", "Souamaa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2841", 28, "Ain El Melh", "عين الملح", "Ain El Melh", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2842", 28, "Medjedel", "مجدل", "Medjedel", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2843", 28, "Slim", "سليم", "Slim", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2844", 28, "Ain Errich", "عين الريش", "Ain Errich", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2845", 28, "Beni Ilmane", "بني يلمان", "Beni Ilmane", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2846", 28, "Oulten", "ولتام", "Oulten", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2847", 28, "Djebel Messaad", "جبل مساعد", "Djebel Messaad", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW29(): List<CommuneInfo> = listOf(
        CommuneInfo("2901", 29, "Mascara", "معسكر", "Mascara", "29000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2902", 29, "Bou Hanifia", "بوحنيفية", "Bou Hanifia", "29200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2903", 29, "Tizi", "تيزي", "Tizi", "29100", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2904", 29, "Hacine", "حسين", "Hacine", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2905", 29, "Maoussa", "ماوسة", "Maoussa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2906", 29, "Tighennif", "تيغنيف", "Tighennif", "29500", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2907", 29, "El Hachem", "الحشم", "El Hachem", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2908", 29, "Sidi Kada", "سيدي قادة", "Sidi Kada", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2909", 29, "Zelamta", "زلامطة", "Zelamta", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2910", 29, "Oued El Abtal", "واد الابطال", "Oued El Abtal", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2911", 29, "Ain Ferah", "عين فراح", "Ain Ferah", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2912", 29, "Ghriss", "غريس", "Ghriss", "29120", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2913", 29, "Froha", "فروحة", "Froha", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2914", 29, "Matemore", "مطمور", "Matemore", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2915", 29, "Makdha", "ماقضة", "Makdha", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2916", 29, "Sidi Boussaid", "سيدي بوسعيد", "Sidi Boussaid", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2917", 29, "El Bordj", "البرج", "El Bordj", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2918", 29, "Ain Fekan", "عين فكان", "Ain Fekan", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2919", 29, "Benian", "بنيان", "Benian", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2920", 29, "Khalouia", "خلوية", "Khalouia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2921", 29, "El Menaouer", "المنور", "El Menaouer", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2922", 29, "Oued Taria", "واد التاغية", "Oued Taria", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2923", 29, "Aouf", "عوف", "Aouf", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2924", 29, "Ain Fares", "عين فارس", "Ain Fares", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2925", 29, "Ain Frass", "عين أفرص", "Ain Frass", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2926", 29, "Sig", "سيق", "Sig", "29300", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2927", 29, "Oggaz", "عقاز", "Oggaz", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2928", 29, "Alaimia", "العلايمية", "Alaimia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2929", 29, "El Gaada", "القعدة", "El Gaada", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2930", 29, "Zahana", "زهانة", "Zahana", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2931", 29, "Mohammadia", "المحمدية", "Mohammadia", "29400", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2932", 29, "Sidi Abdelmoumene", "سيدي عبد المومن", "Sidi Abdelmoumene", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2933", 29, "Ferraguig", "فراقيق", "Ferraguig", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2934", 29, "El Ghomri", "الغمري", "El Ghomri", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2935", 29, "Sedjerara", "سجرارة", "Sedjerara", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2936", 29, "Mocta Douz", "مقطع الدوز", "Mocta Douz", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2937", 29, "Bou Henni", "بوهني", "Bou Henni", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2938", 29, "El Guetna", "القيطنة", "El Guetna", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2939", 29, "El Mamounia", "المامونية", "El Mamounia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2940", 29, "El Keurt", "الكرط", "El Keurt", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2941", 29, "Gharrous", "غروس", "Gharrous", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2942", 29, "Guerdjoum", "غرجوم", "Guerdjoum", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2943", 29, "Chorfa", "شرفة", "Chorfa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2944", 29, "Ras Ain Amirouche", "راس عين عميروش", "Ras Ain Amirouche", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2945", 29, "Nesmoth", "نسمط", "Nesmoth", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2946", 29, "Sidi Abdeldjebar", "سيدي عبد الجبار", "Sidi Abdeldjebar", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("2947", 29, "Sehailia", "السهايلية", "Sehailia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW30(): List<CommuneInfo> = listOf(
        CommuneInfo("3001", 30, "Ouargla", "ورقلة", "Ouargla", "30000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3002", 30, "Aïn Beida", "عين البيضاء", "Ain Beida", "30003", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3003", 30, "N'Goussa", "نقوسة", "N'Goussa", "30120", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3004", 30, "Hassi Messaoud", "حاسي مسعود", "Hassi Messaoud", "30500", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3005", 30, "Rouissat", "الرويسات", "Rouissat", "30042", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3011", 30, "Sidi Khouiled", "سيدي خويلد", "Sidi Khouiled", "30100", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3012", 30, "Hassi Ben Abdellah", "حاسي بن عبد الله", "Hassi Ben Abdellah", "30110", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3021", 30, "El Borma", "البرمة", "El Borma", "30530", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW31(): List<CommuneInfo> = listOf(
        CommuneInfo("3101", 31, "Oran", "وهران", "Oran", "31000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3102", 31, "Gdyel", "قديل", "Gdyel", "31260", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3103", 31, "Bir El Djir", "بئر الجير", "Bir El Djir", "31130", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3104", 31, "Hassi Bounif", "حاسي بونيف", "Hassi Bounif", "31210", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3105", 31, "Es Senia", "السانية", "Es Senia", "31100", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3106", 31, "Arzew", "أرزيو", "Arzew", "31200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3107", 31, "Bethioua", "بطيوة", "Bethioua", "31215", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3108", 31, "Marsat El Hadjadj", "مرسى الحجاج", "Marsat El Hadjadj", "31240", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3109", 31, "Ain Turk", "عين الترك", "Ain Turk", "31300", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3110", 31, "El Ançor", "العنصر", "El Ancor", "31320", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3111", 31, "Oued Tlelat", "وادي تليلات", "Oued Tlelat", "31400", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3112", 31, "Tafraoui", "طفراوي", "Tafraoui", "31410", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3113", 31, "Sidi Chami", "سيدي الشحمي", "Sidi Chami", "31120", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3114", 31, "Boufatis", "بوفاتيس", "Boufatis", "31225", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3115", 31, "Mers El Kébir", "المرسى الكبير", "Mers El Kebir", "31310", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3116", 31, "Bousfer", "بوصفر", "Bousfer", "31330", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3117", 31, "El Kerma", "الكرمة", "El Kerma", "31110", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3118", 31, "El Braya", "البراية", "El Braya", "31430", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3119", 31, "Hassi Ben Okba", "حاسي بن عقبة", "Hassi Ben Okba", "31270", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3120", 31, "Ben Freha", "بن فريحة", "Ben Freha", "31280", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3121", 31, "Hassi Mefsoukh", "حاسي مفسوخ", "Hassi Mefsoukh", "31290", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3122", 31, "Sidi Ben Yabka", "سيدي بن يبقى", "Sidi Ben Yabka", "31265", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3123", 31, "Messerghin", "مسرغين", "Messerghin", "31180", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3124", 31, "Boutlélis", "بوتليليس", "Boutlelis", "31170", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3125", 31, "Ain Kerma", "عين الكرمة", "Ain Kerma", "31190", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3126", 31, "Ain Biya", "عين البية", "Ain Biya", "31230", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW32(): List<CommuneInfo> = listOf(
        CommuneInfo("3201", 32, "El Bayadh", "البيض", "El Bayadh", "32000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3202", 32, "Rogassa", "رقاصة", "Rogassa", "32150", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3203", 32, "Stitten", "ستيتن", "Stitten", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3204", 32, "Brezina", "بريزينة", "Brezina", "32420", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3205", 32, "Ghassoul", "الغاسول", "Ghassoul", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3206", 32, "Boualem", "بوعلام", "Boualem", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3207", 32, "El Abiodh Sidi Cheikh", "الأبيض سيدي الشيخ", "El Abiodh Sidi Cheikh", "32300", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3208", 32, "Ain El Orak", "عين العراك", "Ain El Orak", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3209", 32, "Arbaouet", "أربوات", "Arbaouet", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3210", 32, "Bougtoub", "بوقطب", "Bougtoub", "32200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3211", 32, "El Kheiter", "الخيثر", "El Kheiter", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3212", 32, "Kef El Ahmar", "الكاف الاحمر", "Kef El Ahmar", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3213", 32, "Boussemghoun", "بوسمغون", "Boussemghoun", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3214", 32, "Chellala", "شلالة", "Chellala", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3215", 32, "Kerakda", "كراكدة", "Kerakda", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3216", 32, "El Bnoud", "البنود", "El Bnoud", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3217", 32, "Cheguig", "الشقيق", "Cheguig", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3218", 32, "Sidi Ameur", "سيدي عمر", "Sidi Ameur", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3219", 32, "El Mehara", "المحرة", "El Mehara", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3220", 32, "Tousmouline", "توسمولين", "Tousmouline", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3221", 32, "Sidi Slimane", "سيدي سليمان", "Sidi Slimane", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3222", 32, "Sidi Tifour", "سيدي طيفور", "Sidi Tifour", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW33(): List<CommuneInfo> = listOf(
        CommuneInfo("3301", 33, "Illizi", "ايليزي", "Illizi", "33000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3303", 33, "Debdeb", "دبداب", "Debdeb", "33220", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3304", 33, "Bordj Omar Driss", "برج عمر إدريس", "Bordj Omar Driss", "33210", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3306", 33, "In Amenas", "ان أميناس", "In Amenas", "33200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW34(): List<CommuneInfo> = listOf(
        CommuneInfo("3401", 34, "Bordj Bou Arreridj", "برج بوعريريج", "Bordj Bou Arreridj", "34000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3402", 34, "Ras El Oued", "راس الواد", "Ras El Oued", "34200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3403", 34, "Bordj Zemoura", "برج زمورة", "Bordj Zemoura", "34150", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3404", 34, "Mansoura", "المنصورة", "Mansoura", "34100", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3405", 34, "El M'Hir", "المهير", "El M'Hir", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3406", 34, "Ben Daoud", "بن داود", "Ben Daoud", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3407", 34, "El Achir", "اليشير", "El Achir", "34070", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3408", 34, "Ain Taghrout", "عين تاغروت", "Ain Taghrout", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3409", 34, "Bordj Ghdir", "برج غدير", "Bordj Ghdir", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3410", 34, "Sidi Embarek", "سيدي امبارك", "Sidi Embarek", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3411", 34, "El Hamadia", "الحمادية", "El Hamadia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3412", 34, "Belimour", "بليمور", "Belimour", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3413", 34, "Medjana", "مجانة", "Medjana", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3414", 34, "Teniet Ennasr", "ثنية النصر", "Teniet Ennasr", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3415", 34, "Djaafra", "جعافرة", "Djaafra", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3416", 34, "El Main", "الماين", "El Main", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3417", 34, "Ouled Brahem", "أولاد براهم", "Ouled Brahem", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3418", 34, "Ouled Dahmane", "أولاد دحمان", "Ouled Dahmane", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3419", 34, "Hasnaoua", "حسناوة", "Hasnaoua", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3420", 34, "Khelil", "خليل", "Khelil", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3421", 34, "Taglait", "تقلعيت", "Taglait", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3422", 34, "Ksour", "القصور", "Ksour", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3423", 34, "Ouled Sidi Brahim", "أولاد سيدي براهيم", "Ouled Sidi Brahim", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3424", 34, "Tafreg", "تفرق", "Tafreg", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3425", 34, "Colla", "القلة", "Colla", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3426", 34, "Tixter", "تكستار", "Tixter", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3427", 34, "El Ach", "العش", "El Ach", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3428", 34, "El Anseur", "العناصر", "El Anseur", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3429", 34, "Tesmart", "تسامرت", "Tesmart", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3430", 34, "Ain Tasra", "عين تسرة", "Ain Tasra", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3431", 34, "Bir Kasdali", "بئر قاصد علي", "Bir Kasdali", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3432", 34, "Ghilassa", "غيلاسة", "Ghilassa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3433", 34, "Rabta", "الرابطة", "Rabta", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3434", 34, "Haraza", "حرازة", "Haraza", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW35(): List<CommuneInfo> = listOf(
        CommuneInfo("3501", 35, "Boumerdès", "بومرداس", "Boumerdes", "35000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3502", 35, "Boudouaou", "بودواو", "Boudouaou", "35400", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3504", 35, "Afir", "أعفير", "Afir", "35115", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3505", 35, "Bordj Menaïel", "برج منايل", "Bordj Menaiel", "35200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3506", 35, "Baghlia", "بغلية", "Baghlia", "35130", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3507", 35, "Sidi Daoud", "سيدي داود", "Sidi Daoud", "35140", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3508", 35, "Naciria", "الناصرية", "Naciria", "35220", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3509", 35, "Djinet", "جنات", "Djinet", "35210", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3510", 35, "Isser", "يسر", "Isser", "35230", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3511", 35, "Zemmouri", "زموري", "Zemmouri", "35460", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3512", 35, "Si Mustapha", "سي مصطفى", "Si Mustapha", "35270", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3513", 35, "Tidjelabine", "تيجلابين", "Tidjelabine", "35480", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3514", 35, "Chaabet El Ameur", "شعبة العامر", "Chaabet El Ameur", "35240", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3515", 35, "Thenia", "الثنية", "Thenia", "35470", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3518", 35, "Timezrit", "تمزريت", "Timezrit", "35250", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3519", 35, "Corso", "قورصو", "Corso", "35420", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3520", 35, "Ouled Moussa", "أولاد موسى", "Ouled Moussa", "35440", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3521", 35, "Larbatache", "الأربعطاش", "Larbatache", "35320", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3522", 35, "Bouzegza Keddara", "بوزقزة قدارة", "Bouzegza Keddara", "35430", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3525", 35, "Taourga", "تاورقة", "Taourga", "35135", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3526", 35, "Ouled Aïssa", "أولاد عيسى", "Ouled Aissa", "35225", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3527", 35, "Ben Choud", "بن شود", "Ben Choud", "35110", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3528", 35, "Dellys", "دلس", "Dellys", "35100", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3529", 35, "Ammal", "عمال", "Ammal", "35475", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3530", 35, "Beni Amrane", "بني عمران", "Beni Amrane", "35490", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3531", 35, "Souk El Had", "سوق الحد", "Souk El Had", "35495", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3532", 35, "Boudouaou El Bahri", "بودواو البحري", "Boudouaou El Bahri", "35410", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3533", 35, "Ouled Hedadj", "أولاد هداج", "Ouled Hedadj", "35405", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3535", 35, "Laghata", "لقاطة", "Laghata", "35205", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3536", 35, "Hammadi", "حمادي", "Hammadi", "35310", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3537", 35, "Khemis El Khechna", "خميس الخشنة", "Khemis El Khechna", "35300", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3538", 35, "El Kharrouba", "الخروبة", "El Kharrouba", "35415", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW36(): List<CommuneInfo> = listOf(
        CommuneInfo("3601", 36, "El Tarf", "الطارف", "El Tarf", "36000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3602", 36, "Bouhadjar", "بوحجار", "Bouhadjar", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3603", 36, "Ben M'Hidi", "بن مهيدي", "Ben M'Hidi", "36220", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3604", 36, "Bougous", "بوقوس", "Bougous", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3605", 36, "El Kala", "القالة", "El Kala", "36100", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3606", 36, "Ain El Assel", "عين العسل", "Ain El Assel", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3607", 36, "El Aioun", "العيون", "El Aioun", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3608", 36, "Bouteldja", "بوثلجة", "Bouteldja", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3609", 36, "Souarekh", "السوارخ", "Souarekh", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3610", 36, "Berrihane", "بريحان", "Berrihane", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3611", 36, "Lac Des Oiseaux", "بحيرة الطيور", "Lac Des Oiseaux", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3612", 36, "Cheffia", "الشافية", "Cheffia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3613", 36, "Dréan", "الذرعان", "Drean", "36300", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3614", 36, "Chihani", "شحاني", "Chihani", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3615", 36, "Chebaita Mokhtar", "شبيطة مختار", "Chebaita Mokhtar", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3616", 36, "Besbes", "البسباس", "Besbes", "36200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3617", 36, "Asfour", "عصفور", "Asfour", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3618", 36, "Echatt", "الشط", "Echatt", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3619", 36, "Zerizer", "زريزر", "Zerizer", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3620", 36, "Zitouna", "الزيتونة", "Zitouna", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3621", 36, "Ain Kerma", "عين الكرمة", "Ain Kerma", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3622", 36, "Oued Zitoun", "وادي الزيتون", "Oued Zitoun", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3623", 36, "Hammam Beni Salah", "حمام بني صالح", "Hammam Beni Salah", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3624", 36, "Raml Souk", "رمل السوق", "Raml Souk", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW37(): List<CommuneInfo> = listOf(
        CommuneInfo("3701", 37, "Tindouf", "تندوف", "Tindouf", "37000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3702", 37, "Oum El Assel", "أم العسل", "Oum El Assel", "37100", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW38(): List<CommuneInfo> = listOf(
        CommuneInfo("3801", 38, "Tissemssilt", "تيسمسيلت", "Tissemssilt", "38000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3802", 38, "Bordj Bou Naama", "برج بونعامة", "Bordj Bou Naama", "38200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3803", 38, "Theniet El Had", "ثنية الاحد", "Theniet El Had", "38300", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3804", 38, "Lazharia", "الازهرية", "Lazharia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3805", 38, "Beni Chaib", "بني شعيب", "Beni Chaib", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3806", 38, "Lardjem", "لرجام", "Lardjem", "38100", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3807", 38, "Melaab", "ملعب", "Melaab", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3808", 38, "Sidi Lantri", "سيدي العنتري", "Sidi Lantri", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3809", 38, "Bordj Emir Aek", "برج الامير عبد القادر", "Bordj Emir Aek", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3810", 38, "Laayoune", "العيون", "Laayoune", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3811", 38, "Khemisti", "خميستي", "Khemisti", "38140", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3812", 38, "Ouled Bessem", "أولاد بسام", "Ouled Bessem", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3813", 38, "Ammari", "عماري", "Ammari", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3814", 38, "Youssoufia", "اليوسفية", "Youssoufia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3815", 38, "Sidi Boutouchent", "سيدي بوتوشنت", "Sidi Boutouchent", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3816", 38, "Larbaa", "الاربعاء", "Larbaa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3817", 38, "Maacem", "المعاصم", "Maacem", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3818", 38, "Sidi Abed", "سيدي عابد", "Sidi Abed", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3819", 38, "Tamellaht", "تملاحت", "Tamellaht", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3820", 38, "Sidi Slimane", "سيدي سليمان", "Sidi Slimane", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3821", 38, "Boucaid", "بوقايد", "Boucaid", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3822", 38, "Beni Lahcene", "بني لحسن", "Beni Lahcene", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW39(): List<CommuneInfo> = listOf(
        CommuneInfo("3901", 39, "El Oued", "الوادي", "El Oued", "39000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3902", 39, "Robbah", "رباح", "Robbah", "39130", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3903", 39, "Oued El Alenda", "وادي العلندة", "Oued El Alenda", "39135", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3904", 39, "Bayadha", "البياضة", "Bayadha", "39150", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3905", 39, "Nakhla", "النخلة", "Nakhla", "39140", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3906", 39, "Guemar", "قمار", "Guemar", "39300", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3907", 39, "Kouinine", "كوينين", "Kouinine", "39430", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3908", 39, "Reguiba", "الرقيبة", "Reguiba", "39320", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3909", 39, "Hamraia", "حمراية", "Hamraia", "39330", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3910", 39, "Taghzout", "تاغزوت", "Taghzout", "39310", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3911", 39, "Debila", "الدبيلة", "Debila", "39200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3912", 39, "Hassani Abdelkrim", "حساني عبد الكريم", "Hassani Abdelkrim", "39210", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3913", 39, "Hassi Khelifa", "حاسي خليفة", "Hassi Khelifa", "39220", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3914", 39, "Taleb Larbi", "طالب العربي", "Taleb Larbi", "39230", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3915", 39, "Douar El Ma", "دوار الماء", "Douar El Ma", "39235", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3916", 39, "Sidi Aoun", "سيدي عون", "Sidi Aoun", "39215", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3917", 39, "Trifaoui", "الطريفاوي", "Trifaoui", "39225", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3918", 39, "Magrane", "المقرن", "Magrane", "39205", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3919", 39, "Ben Ghecha", "بن قشة", "Ben Ghecha", "39238", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3920", 39, "Ourmas", "ورماس", "Ourmas", "39305", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3925", 39, "El Ogla", "العقلة", "El Ogla", "39145", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("3926", 39, "Mih Ouensa", "ميه ونسي", "Mih Ouensa", "39110", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW40(): List<CommuneInfo> = listOf(
        CommuneInfo("4001", 40, "Khenchela", "خنشلة", "Khenchela", "40000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4002", 40, "M'Toussa", "متوسة", "M'Toussa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4003", 40, "Kais", "قايس", "Kais", "40200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4004", 40, "Baghai", "بغاي", "Baghai", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4005", 40, "El Hamma", "الحامة", "El Hamma", "40100", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4006", 40, "Ain Touila", "عين الطويلة", "Ain Touila", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4007", 40, "Taouzianet", "تاوزيانت", "Taouzianet", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4008", 40, "Bouhmama", "بوحمامة", "Bouhmama", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4009", 40, "El Oueldja", "الولجة", "El Oueldja", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4010", 40, "Remila", "الرميلة", "Remila", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4011", 40, "Chechar", "ششار", "Chechar", "40300", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4012", 40, "Djellal", "جلال", "Djellal", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4013", 40, "Babar", "بابار", "Babar", "40320", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4014", 40, "Tamsa", "طامزة", "Tamsa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4015", 40, "Ensigha", "انسيغة", "Ensigha", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4016", 40, "Ouled Rechache", "أولاد رشاش", "Ouled Rechache", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4017", 40, "El Mahmel", "المحمل", "El Mahmel", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4018", 40, "El Msara", "مصارة", "El Msara", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4019", 40, "Yabous", "يابوس", "Yabous", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4020", 40, "Khirane", "خيران", "Khirane", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4021", 40, "Chelia", "شلية", "Chelia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW41(): List<CommuneInfo> = listOf(
        CommuneInfo("4101", 41, "Souk Ahras", "سوق أهراس", "Souk Ahras", "41000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4102", 41, "Sedrata", "سدراتة", "Sedrata", "41200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4103", 41, "Hanancha", "الحنانشة", "Hanancha", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4104", 41, "Mechroha", "المشروحة", "Mechroha", "41400", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4105", 41, "Ouled Driss", "أولاد ادريس", "Ouled Driss", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4106", 41, "Tiffech", "تيفاش", "Tiffech", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4107", 41, "Zaarouria", "الزعرورية", "Zaarouria", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4108", 41, "Taoura", "تاورة", "Taoura", "41100", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4109", 41, "Drea", "الدريعة", "Drea", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4110", 41, "Haddada", "الحدادة", "Haddada", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4111", 41, "Kheddara", "الخضارة", "Kheddara", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4112", 41, "Merahna", "المراهنة", "Merahna", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4113", 41, "Ouled Moumen", "أولاد مومن", "Ouled Moumen", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4114", 41, "Bir Bouhouche", "بئر بوحوش", "Bir Bouhouche", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4115", 41, "M'daourouch", "مداوروش", "M'daourouch", "41300", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4116", 41, "Oum El Adhaim", "أم العظايم", "Oum El Adhaim", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4117", 41, "Ain Zana", "عين الزانة", "Ain Zana", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4118", 41, "Ain Soltane", "عين سلطان", "Ain Soltane", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4119", 41, "Ouillen", "ويلان", "Ouillen", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4120", 41, "Sidi Fredj", "سيدي فرج", "Sidi Fredj", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4121", 41, "Safel El Ouiden", "سافل الويدان", "Safel El Ouiden", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4122", 41, "Ragouba", "الراقوبة", "Ragouba", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4123", 41, "Khemissa", "خميسة", "Khemissa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4124", 41, "Oued Kebrit", "وادي الكبريت", "Oued Kebrit", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4125", 41, "Terraguelt", "ترقالت", "Terraguelt", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4126", 41, "Zouabi", "الزوابي", "Zouabi", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW42(): List<CommuneInfo> = listOf(
        CommuneInfo("4201", 42, "Tipaza", "تيبازة", "Tipaza", "42000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4202", 42, "Menaceur", "مناصر", "Menaceur", "42135", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4203", 42, "Larhat", "الأرهاط", "Larhat", "42125", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4204", 42, "Douaouda", "دواودة", "Douaouda", "42440", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4205", 42, "Bourkika", "بورقيقة", "Bourkika", "42220", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4206", 42, "Khemisti", "خميستي", "Khemisti", "42420", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4210", 42, "Aghbal", "أغبال", "Aghbal", "42128", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4212", 42, "Hadjout", "حجوط", "Hadjout", "42200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4213", 42, "Sidi Amar", "سيدي عامر", "Sidi Amar", "42140", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4214", 42, "Gouraya", "قوراية", "Gouraya", "42120", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4215", 42, "Nador", "الناظور", "Nador", "42145", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4216", 42, "Chaiba", "الشعيبة", "Chaiba", "42430", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4217", 42, "Aïn Tagourait", "عين تاقورايت", "Ain Tagourait", "42425", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4222", 42, "Cherchell", "شرشال", "Cherchell", "42100", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4223", 42, "Damous", "الداموس", "Damous", "42130", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4224", 42, "Merad", "مراد", "Merad", "42210", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4225", 42, "Fouka", "فوكة", "Fouka", "42435", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4226", 42, "Bou Ismaïl", "بواسماعيل", "Bou Ismail", "42415", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4227", 42, "Ahmer El Ain", "أحمر العين", "Ahmer El Ain", "42230", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4230", 42, "Bouharoun", "بوهارون", "Bouharoun", "42410", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4232", 42, "Sidi Ghiles", "سيدي غيلاس", "Sidi Ghiles", "42110", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4233", 42, "Messelmoun", "مسلمون", "Messelmoun", "42115", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4234", 42, "Sidi Rached", "سيدي راشد", "Sidi Rached", "42240", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4235", 42, "Koléa", "القليعة", "Kolea", "42400", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4236", 42, "Attatba", "الحطاطبة", "Attatba", "42450", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4240", 42, "Sidi Semiane", "سيدي سميان", "Sidi Semiane", "42118", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4241", 42, "Beni Milleuk", "بني ميلك", "Beni Milleuk", "42132", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4242", 42, "Hadjret Ennous", "حجرة النص", "Hadjret Ennous", "42112", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW43(): List<CommuneInfo> = listOf(
        CommuneInfo("4301", 43, "Mila", "ميلة", "Mila", "43000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4302", 43, "Ferdjioua", "فرجيوة", "Ferdjioua", "43200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4303", 43, "Chelghoum Laïd", "شلغوم العيد", "Chelghoum Laid", "43300", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4304", 43, "Oued Athmania", "وادي العثمانية", "Oued Athmania", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4305", 43, "Ain Melouk", "عين الملوك", "Ain Melouk", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4306", 43, "Telerghma", "التلاغمة", "Telerghma", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4307", 43, "Oued Seguen", "وادي سقان", "Oued Seguen", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4308", 43, "Tadjenanet", "تاجنانت", "Tadjenanet", "43400", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4309", 43, "Benyahia Abderrahmane", "بن يحي ع. رحمان", "Benyahia Abderrahmane", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4310", 43, "Oued Endja", "وادي النجاء", "Oued Endja", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4311", 43, "Ahmed Rachedi", "أحمد راشدي", "Ahmed Rachedi", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4312", 43, "Ouled Khelouf", "أولاد اخلوف", "Ouled Khelouf", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4313", 43, "Tiberguent", "تيبرقنت", "Tiberguent", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4314", 43, "Bouhatem", "بوحاتم", "Bouhatem", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4315", 43, "Rouached", "الرواشد", "Rouached", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4316", 43, "Tessala Lemtai", "تسالة لمطاعي", "Tessala Lemtai", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4317", 43, "Grarem Gouga", "القرارم قوقة", "Grarem Gouga", "43100", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4318", 43, "Sidi Merouane", "سيدي مروان", "Sidi Merouane", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4319", 43, "Tassadane Haddada", "تسدان حدادة", "Tassadane Haddada", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4320", 43, "Deradji Bousselah", "دراجي بوصلاح", "Deradji Bousselah", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4321", 43, "Minar Zarza", "مينار زارزة", "Minar Zarza", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4322", 43, "Amira Arras", "اعميرة اراس", "Amira Arras", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4323", 43, "Terrai Bainen", "ترعي باينان", "Terrai Bainen", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4324", 43, "Hamala", "حمالة", "Hamala", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4325", 43, "Ain Tinn", "عين التين", "Ain Tinn", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4326", 43, "El Mechira", "المشيرة", "El Mechira", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4327", 43, "Sidi Khelifa", "سيدي خليفة", "Sidi Khelifa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4328", 43, "Zeghaia", "زغاية", "Zeghaia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4329", 43, "El Ayadi Barbes", "العياضي برباس", "El Ayadi Barbes", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4330", 43, "Ain Beida Harriche", "عين البيضاء احريش", "Ain Beida Harriche", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4331", 43, "Yahia Beni Guecha", "يحيى بني قشة", "Yahia Beni Guecha", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4332", 43, "Chigara", "الشيقارة", "Chigara", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW44(): List<CommuneInfo> = listOf(
        CommuneInfo("4401", 44, "Aïn Defla", "عين الدفلى", "Ain Defla", "44000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4402", 44, "Miliana", "مليانة", "Miliana", "44200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4403", 44, "Boumedfaa", "بومدفع", "Boumedfaa", "44230", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4404", 44, "Khemis Miliana", "خميس مليانة", "Khemis Miliana", "44300", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4405", 44, "Hammam Righa", "حمام ريغة", "Hammam Righa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4406", 44, "Arib", "عريب", "Arib", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4407", 44, "Djelida", "جليدة", "Djelida", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4408", 44, "El Amra", "العامرة", "El Amra", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4409", 44, "Bourached", "بوراشد", "Bourached", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4410", 44, "El Attaf", "العطاف", "El Attaf", "44400", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4411", 44, "El Abadia", "العبادية", "El Abadia", "44440", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4412", 44, "Djendel", "جندل", "Djendel", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4413", 44, "Oued Cheurfa", "وادي الشرفاء", "Oued Cheurfa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4414", 44, "Ain Lechiakh", "عين الاشياخ", "Ain Lechiakh", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4415", 44, "Oued Djemaa", "واد الجمعة", "Oued Djemaa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4416", 44, "Rouina", "الروينة", "Rouina", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4417", 44, "Zeddine", "زدين", "Zeddine", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4418", 44, "El Hassania", "الحسانية", "El Hassania", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4419", 44, "Bir Ouled Khelifa", "بئر أولاد خليفة", "Bir Ouled Khelifa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4420", 44, "Ain Soltane", "عين السلطان", "Ain Soltane", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4421", 44, "Tarik Ibn Ziad", "طارق بن زياد", "Tarik Ibn Ziad", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4422", 44, "Bordj Emir Khaled", "برج الأمير خالد", "Bordj Emir Khaled", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4423", 44, "Ain Torki", "عين التركي", "Ain Torki", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4424", 44, "Sidi Lakhdar", "سيدي الاخضر", "Sidi Lakhdar", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4425", 44, "Ben Allel", "بن علال", "Ben Allel", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4426", 44, "Ain Benian", "عين البنيان", "Ain Benian", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4427", 44, "Hoceinia", "الحسينية", "Hoceinia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4428", 44, "Barbouche", "بربوش", "Barbouche", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4429", 44, "Djemaa Ouled Cheikh", "جمعة أولاد الشيخ", "Djemaa Ouled Cheikh", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4430", 44, "Mekhatria", "المخاطرية", "Mekhatria", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4431", 44, "Bathia", "بطحية", "Bathia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4432", 44, "Tacheta Zegagha", "تاشتة زقاغة", "Tacheta Zegagha", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4433", 44, "Ain Bouyahia", "عين بويحي", "Ain Bouyahia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4434", 44, "El Maine", "الماين", "El Maine", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4435", 44, "Tiberkanine", "تبركانين", "Tiberkanine", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4436", 44, "Belaas", "بلعاص", "Belaas", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW45(): List<CommuneInfo> = listOf(
        CommuneInfo("4501", 45, "Naâma", "النعامة", "Naama", "45000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4502", 45, "Mecheria", "مشرية", "Mecheria", "45100", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4503", 45, "Aïn Sefra", "عين الصفراء", "Ain Sefra", "45200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4504", 45, "Tiout", "تيوت", "Tiout", "45220", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4505", 45, "Sfissifa", "سفيسيفة", "Sfissifa", "45210", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4506", 45, "Moghrar", "مغرار", "Moghrar", "45230", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4507", 45, "Assela", "عسلة", "Assela", "45110", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4508", 45, "Djenien Bourzeg", "جنين بورزق", "Djenien Bourzeg", "45240", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4509", 45, "Aïn Ben Khelil", "عين بن خليل", "Ain Ben Khelil", "45120", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4510", 45, "Mekmen Ben Amar", "مكمن بن عمار", "Mekmen Ben Amar", "45130", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4511", 45, "Kasdir", "القصدير", "Kasdir", "45140", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4512", 45, "El Biodh", "البيوض", "El Biodh", "45150", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW46(): List<CommuneInfo> = listOf(
        CommuneInfo("4601", 46, "Aïn Témouchent", "عين تموشنت", "Ain Temouchent", "46000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4602", 46, "Chaabet El Ham", "شعبة اللحم", "Chaabet El Ham", "46110", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4603", 46, "Aïn Kihal", "عين الكيحل", "Ain Kihal", "46130", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4604", 46, "Hammam Bou Hadjar", "حمام بوحجر", "Hammam Bou Hadjar", "46200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4605", 46, "Bou Zedjar", "بوزجار", "Bou Zedjar", "46240", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4606", 46, "Oued Berkeche", "وادي برقش", "Oued Berkeche", "46210", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4607", 46, "Aghlal", "أغلال", "Aghlal", "46140", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4608", 46, "Terga", "تارقة", "Terga", "46120", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4609", 46, "Aïn El Arbaa", "عين الأربعاء", "Ain El Arbaa", "46220", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4610", 46, "Tamzoura", "تامزورة", "Tamzoura", "46225", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4611", 46, "Chentouf", "شنتوف", "Chentouf", "46215", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4612", 46, "Sidi Ben Adda", "سيدي بن عدة", "Sidi Ben Adda", "46005", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4613", 46, "Aoubellil", "عقب الليل", "Aoubellil", "46145", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4614", 46, "El Malah", "المالح", "El Malah", "46100", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4615", 46, "Sidi Boumediene", "سيدي بومدين", "Sidi Boumediene", "46235", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4616", 46, "Oued Sebbah", "وادي الصباح", "Oued Sebbah", "46228", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4617", 46, "Ouled Boudjemaa", "أولاد بوجمعة", "Ouled Boudjemaa", "46125", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4618", 46, "Aïn Tolba", "عين الطلبة", "Ain Tolba", "46135", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4619", 46, "El Amria", "العامرية", "El Amria", "46230", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4620", 46, "Hassi El Ghella", "حاسي الغلة", "Hassi El Ghella", "46232", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4621", 46, "Hassassna", "الحساسنة", "Hassassna", "46205", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4622", 46, "Ouled Kihal", "أولاد الكيحل", "Ouled Kihal", "46138", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4623", 46, "Beni Saf", "بني صاف", "Beni Saf", "46300", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4624", 46, "Sidi Safi", "سيدي الصافي", "Sidi Safi", "46310", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4625", 46, "Oulhaca Gheraba", "ولهاصة الغرابة", "Oulhaca Gheraba", "46320", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4626", 46, "Sidi Ourrach", "سيدي ورياش", "Sidi Ourrach", "46315", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4627", 46, "Emir Abdelkader", "الأمير عبد القادر", "Emir Abdelkader", "46305", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4628", 46, "El Messaid", "المساعيد", "El Messaid", "46238", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW47(): List<CommuneInfo> = listOf(
        CommuneInfo("4701", 47, "Ghardaïa", "غرداية", "Ghardaia", "47000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4703", 47, "Dhayet Ben Dhaoua", "ضاية بن ضحوة", "Dhayet Ben Dhaoua", "47130", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4704", 47, "Berriane", "بريان", "Berriane", "47100", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4705", 47, "Metlili", "متليلي", "Metlili", "47200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4706", 47, "El Guerrara", "القرارة", "El Guerrara", "47110", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4707", 47, "El Atteuf", "العطف", "El Atteuf", "47120", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4708", 47, "Zelfana", "زلفانة", "Zelfana", "47150", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4709", 47, "Sebseb", "سبسب", "Sebseb", "47210", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4710", 47, "Bounoura", "بونورة", "Bounoura", "47005", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4713", 47, "Mansoura", "المنصورة", "Mansoura", "47220", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW48(): List<CommuneInfo> = listOf(
        CommuneInfo("4801", 48, "Relizane", "غليزان", "Relizane", "48000", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4802", 48, "Oued Rhiou", "وادي رهيو", "Oued Rhiou", "48300", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4803", 48, "Belaassel Bouzegza", "بلعسل بوزقزة", "Belaassel Bouzegza", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4804", 48, "Sidi Saada", "سيدي سعادة", "Sidi Saada", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4805", 48, "Ouled Aich", "أولاد يعيش", "Ouled Aich", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4806", 48, "Sidi Lazreg", "سيدي لزرق", "Sidi Lazreg", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4807", 48, "El H'Madna", "الحمادنة", "El H'Madna", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4808", 48, "Sidi M'Hamed Ben Ali", "سيدي امحمد بن علي", "Sidi M'Hamed Ben Ali", "48250", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4809", 48, "Mediouna", "مديونة", "Mediouna", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4810", 48, "Sidi Khettab", "سيدي خطاب", "Sidi Khettab", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4811", 48, "Ammi Moussa", "عمي موسى", "Ammi Moussa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4812", 48, "Zemmoura", "زمورة", "Zemmoura", "48100", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4813", 48, "Beni Dergoun", "بني درقن", "Beni Dergoun", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4814", 48, "Djidiouia", "جديوية", "Djidiouia", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4815", 48, "El Guettar", "القطار", "El Guettar", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4816", 48, "El Hamri", "الحمري", "El Hamri", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4817", 48, "El Matmar", "المطمر", "El Matmar", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4818", 48, "Sidi M'Hamed Benaouda", "سيدي محمد بن عودة", "Sidi M'Hamed Benaouda", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4819", 48, "Ain Tarek", "عين طارق", "Ain Tarek", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4820", 48, "Oued Essalem", "وادي السلام", "Oued Essalem", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4821", 48, "Ouarizane", "واريزان", "Ouarizane", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4822", 48, "Mazouna", "مازونة", "Mazouna", "48200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4823", 48, "Kalaa", "القلعة", "Kalaa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4824", 48, "Ain Rahma", "عين الرحمة", "Ain Rahma", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4825", 48, "Yellel", "يلل", "Yellel", "48120", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4826", 48, "Oued El Djemaa", "وادي الجمعة", "Oued El Djemaa", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4827", 48, "Ramka", "الرمكة", "Ramka", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4828", 48, "Mendes", "منداس", "Mendes", "48140", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4829", 48, "Lahlef", "لحلاف", "Lahlef", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4830", 48, "Beni Zentis", "بني زنطيس", "Beni Zentis", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4831", 48, "Souk El Had", "سوق الحد", "Souk El Had", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4832", 48, "Dar Ben Abdellah", "دار بن عبد الله", "Dar Ben Abdellah", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4833", 48, "El Hassi", "الحاسي", "El Hassi", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4834", 48, "Had Echkalla", "حد الشكالة", "Had Echkalla", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4835", 48, "Ben Daoud", "بن داود", "Ben Daoud", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4836", 48, "El Ouldja", "الولجة", "El Ouldja", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4837", 48, "Merdja Sidi Abed", "مرجة سيدي عابد", "Merdja Sidi Abed", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4838", 48, "Ouled Sidi Mihoub", "أولاد سيدي الميهوب", "Ouled Sidi Mihoub", "", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW49(): List<CommuneInfo> = listOf(
        CommuneInfo("4901", 49, "Timimoun", "تيميمون", "Timimoun", "01400", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4902", 49, "Charouine", "شروين", "Charouine", "01440", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4903", 49, "Ksar Kaddour", "قصر قدور", "Ksar Kaddour", "01415", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4904", 49, "Ouled Saïd", "أولاد سعيد", "Ouled Said", "01410", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4905", 49, "Tinerkouk", "تينركوك", "Tinerkouk", "01430", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4906", 49, "Deldoul", "دلدول", "Deldoul", "01425", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4907", 49, "Metarfa", "المطارفة", "Metarfa", "01428", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4908", 49, "Aougrout", "أوقروت", "Aougrout", "01420", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4909", 49, "Talmine", "طالمين", "Talmine", "01435", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("4910", 49, "Ouled Aïssa", "أولاد عيسى", "Ouled Aissa", "01445", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW50(): List<CommuneInfo> = listOf(
        CommuneInfo("5001", 50, "Bordj Badji Mokhtar", "برج باجي مختار", "Bordj Badji Mokhtar", "01320", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("5002", 50, "Timiaouine", "تيمياوين", "Timiaouine", "01330", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW51(): List<CommuneInfo> = listOf(
        CommuneInfo("5101", 51, "Ouled Djellal", "أولاد جلال", "Ouled Djellal", "07400", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("5102", 51, "Ras El Miaad", "رأس الميعاد", "Ras El Miaad", "07440", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("5103", 51, "Besbes", "البسباس", "Besbes", "07435", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("5104", 51, "Sidi Khaled", "سيدي خالد", "Sidi Khaled", "07430", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("5105", 51, "Doucen", "الدوسن", "Doucen", "07410", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("5106", 51, "Chaïba", "الشعيبة", "Chaiba", "07420", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW52(): List<CommuneInfo> = listOf(
        CommuneInfo("5201", 52, "Béni Abbès", "بني عباس", "Beni Abbes", "08300", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("5202", 52, "Ouled Khodeir", "أولاد خضير", "Ouled Khodeir", "08340", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("5203", 52, "Timoudi", "تيمودي", "Timoudi", "08335", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("5204", 52, "Beni Ikhlef", "بني يخلف", "Beni Ikhlef", "08325", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("5205", 52, "Igli", "إقلي", "Igli", "08240", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("5206", 52, "Tabelbala", "تبلبلة", "Tabelbala", "08350", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("5207", 52, "El Ouata", "الوطاء", "El Ouata", "08320", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("5208", 52, "Kerzaz", "كرزاز", "Kerzaz", "08330", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("5209", 52, "Ksabi", "قصابي", "Ksabi", "08345", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("5210", 52, "Tamtert", "تامترت", "Tamtert", "08310", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW53(): List<CommuneInfo> = listOf(
        CommuneInfo("5301", 53, "In Salah", "إن صالح", "In Salah", "11200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("5302", 53, "In Ghar", "ان غار", "In Ghar", "11210", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("5303", 53, "Foggaret Ezzaouia", "فقارة الزاوية", "Foggaret Ezzaouia", "11220", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW54(): List<CommuneInfo> = listOf(
        CommuneInfo("5401", 54, "In Guezzam", "إن قزام", "In Guezzam", "11130", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("5402", 54, "Tin Zaouatine", "تين زواتين", "Tin Zaouatine", "11140", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW55(): List<CommuneInfo> = listOf(
        CommuneInfo("5501", 55, "Touggourt", "توقرت", "Touggourt", "30200", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("5502", 55, "Blidat Ameur", "بليدة عامر", "Blidat Ameur", "30245", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("5503", 55, "Tebesbest", "تيبسبست", "Tebesbest", "30202", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("5504", 55, "Nezla", "نزلة", "Nezla", "30203", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("5505", 55, "Zaouia El Abidia", "الزاوية العابدية", "Zaouia El Abidia", "30204", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("5506", 55, "Sidi Slimane", "سيدي سليمان", "Sidi Slimane", "30230", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("5507", 55, "El Hadjira", "الحجيرة", "El Hadjira", "30400", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("5508", 55, "Taibet", "الطيبات", "Taibet", "30250", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("5509", 55, "Tamacine", "تماسين", "Tamacine", "30240", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("5510", 55, "Benaceur", "بن ناصر", "Benaceur", "30260", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("5511", 55, "M'Naguar", "المنقر", "M'Naguar", "30255", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("5512", 55, "Megarine", "المقارين", "Megarine", "30220", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("5513", 55, "El Allia", "العالية", "El Allia", "30410", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW56(): List<CommuneInfo> = listOf(
        CommuneInfo("5601", 56, "Djanet", "جانت", "Djanet", "33100", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("5602", 56, "Bordj El Haouasse", "برج الحواس", "Bordj El Haouasse", "33110", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW57(): List<CommuneInfo> = listOf(
        CommuneInfo("5701", 57, "El Megaier", "المغير", "El Megaier", "39400", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("5702", 57, "Still", "سطيل", "Still", "39415", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("5703", 57, "M'Rara", "مرارة", "M'Rara", "39270", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("5704", 57, "Sidi Khelil", "سيدي خليل", "Sidi Khelil", "39420", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("5705", 57, "Tendla", "تندلة", "Tendla", "39260", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("5706", 57, "Djamaa", "جامعة", "Djamaa", "39240", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("5707", 57, "Oum Touyour", "أم الطيور", "Oum Touyour", "39410", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("5708", 57, "Sidi Amrane", "سيدي عمران", "Sidi Amrane", "39250", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )

    private fun communesW58(): List<CommuneInfo> = listOf(
        CommuneInfo("5801", 58, "El Meniaa", "المنيعة", "El Meniaa", "47300", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("5802", 58, "Hassi Fehal", "حاسي الفحل", "Hassi Fehal", "47310", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE),
        CommuneInfo("5803", 58, "Hassi El Gara", "حاسي القارة", "Hassi El Gara", "47302", sourceLabel = ONS_SOURCE, verifiedDate = VERIFICATION_DATE)
    )
}
