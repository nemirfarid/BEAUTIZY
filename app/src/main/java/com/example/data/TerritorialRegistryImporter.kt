package com.example.data

import org.json.JSONArray
import org.json.JSONObject

enum class TerritorialImportIssueType {
    DUPLICATE_IN_BATCH,
    ALREADY_EXISTS_PRESERVED,
    INVALID_APC_CODE,
    WILAYA_MISMATCH,
    MISSING_FR_OR_AR_NAME,
    UNVERIFIED_SOURCE_NOT_PROMOTED,
    SYNTAX_ERROR
}

data class TerritorialImportIssue(
    val rowNumber: Int,
    val code: String,
    val type: TerritorialImportIssueType,
    val message: String,
    val isFatalError: Boolean
)

data class TerritorialImportPreviewReport(
    val sourceLabel: String,
    val totalRowsParsed: Int,
    val validNewCommunes: List<CommuneInfo>,
    val preservedExistingCount: Int,
    val duplicateInBatchCount: Int,
    val invalidApcCodeCount: Int,
    val wilayaMismatchCount: Int,
    val missingNameCount: Int,
    val unverifiedNotPromotedCount: Int,
    val fatalErrorsCount: Int,
    val issues: List<TerritorialImportIssue>,
    val canCommit: Boolean
)

data class TerritorialCommitResult(
    val success: Boolean,
    val importedCount: Int,
    val preservedCount: Int,
    val message: String,
    val updatedAudit: TerritorialAuditReport
)

/**
 * Système d'importation territoriale contrôlée (CSV / JSON) — Phase P1.
 *
 * Garanties :
 * - Prévisualise les nouvelles communes avant toute application.
 * - Détecte les doublons dans le lot et vis-à-vis des communes déjà vérifiées.
 * - Détecte les codes ONS/APC inexistants ou hors plafond officiel de la wilaya.
 * - Détecte les mauvais rattachements à une wilaya.
 * - Signale les noms français ou arabes manquants.
 * - Préserve intégralement les communes officielles existantes sans jamais les écraser.
 * - Ne convertit jamais automatiquement une donnée non vérifiée en donnée officielle.
 * - Permet de rejeter toute importation contenant des erreurs.
 */
object TerritorialRegistryImporter {

    /**
     * Format CSV attendu (avec ou sans en-tête) :
     * code,wilayaCode,nameFr,nameAr[,postalCode,nameEn]
     * Exemple : 0203,02,Beni Haoua,بني حواء,02220,Beni Haoua
     */
    fun previewCsvImport(
        rawCsv: String,
        sourceLabel: String = "CSV_IMPORT",
        markAsVerifiedOfficial: Boolean = true
    ): TerritorialImportPreviewReport {
        val lines = rawCsv.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }

        val candidateRows = mutableListOf<RawCommuneCandidate>()
        val syntaxIssues = mutableListOf<TerritorialImportIssue>()

        lines.forEachIndexed { idx, line ->
            val rowNum = idx + 1
            val lower = line.lowercase()
            if (idx == 0 && (lower.startsWith("code,") || lower.startsWith("code;"))) {
                return@forEachIndexed
            }
            val delimiter = if (line.contains(";")) ';' else ','
            val parts = line.split(delimiter).map { it.trim().removeSurrounding("\"") }
            if (parts.size < 4) {
                syntaxIssues.add(
                    TerritorialImportIssue(
                        rowNumber = rowNum,
                        code = parts.firstOrNull().orEmpty(),
                        type = TerritorialImportIssueType.SYNTAX_ERROR,
                        message = "Ligne CSV invalide (colonnes attendues : code,wilayaCode,nameFr,nameAr[,postalCode,nameEn]).",
                        isFatalError = true
                    )
                )
            } else {
                val code = parts[0]
                val wilayaCodeStr = parts[1]
                val nameFr = parts[2]
                val nameAr = parts[3]
                val postalCode = parts.getOrNull(4)?.takeIf { it.isNotBlank() } ?: "${code}0"
                val nameEn = parts.getOrNull(5)?.takeIf { it.isNotBlank() } ?: nameFr
                candidateRows.add(
                    RawCommuneCandidate(
                        rowNumber = rowNum,
                        code = code,
                        wilayaCodeStr = wilayaCodeStr,
                        nameFr = nameFr,
                        nameAr = nameAr,
                        nameEn = nameEn,
                        postalCode = postalCode
                    )
                )
            }
        }

        return evaluateCandidates(
            candidates = candidateRows,
            initialIssues = syntaxIssues,
            sourceLabel = sourceLabel,
            markAsVerifiedOfficial = markAsVerifiedOfficial
        )
    }

    /**
     * Format JSON attendu :
     * Tableau JSON d'objets ou objet contenant `communes: [ { "code": "...", "wilayaCode": 2, "nameFr": "...", "nameAr": "...", "postalCode": "..." } ]`
     */
    fun previewJsonImport(
        rawJson: String,
        sourceLabel: String = "JSON_IMPORT",
        markAsVerifiedOfficial: Boolean = true
    ): TerritorialImportPreviewReport {
        val candidateRows = mutableListOf<RawCommuneCandidate>()
        val syntaxIssues = mutableListOf<TerritorialImportIssue>()

        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) {
            syntaxIssues.add(
                TerritorialImportIssue(
                    rowNumber = 1,
                    code = "",
                    type = TerritorialImportIssueType.SYNTAX_ERROR,
                    message = "Contenu JSON vide.",
                    isFatalError = true
                )
            )
            return evaluateCandidates(emptyList(), syntaxIssues, sourceLabel, markAsVerifiedOfficial)
        }

        try {
            val array = if (trimmed.startsWith("[")) {
                JSONArray(trimmed)
            } else {
                val root = JSONObject(trimmed)
                root.optJSONArray("communes") ?: JSONArray()
            }

            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i)
                if (obj == null) {
                    syntaxIssues.add(
                        TerritorialImportIssue(
                            rowNumber = i + 1,
                            code = "",
                            type = TerritorialImportIssueType.SYNTAX_ERROR,
                            message = "Entrée JSON #$i non valide.",
                            isFatalError = true
                        )
                    )
                    continue
                }
                val code = obj.optString("code", "").trim()
                val wilayaCodeStr = obj.opt("wilayaCode")?.toString()?.trim().orEmpty()
                val nameFr = obj.optString("nameFr", "").trim()
                val nameAr = obj.optString("nameAr", "").trim()
                val postalCode = obj.optString("postalCode", "${code}0").trim().ifEmpty { "${code}0" }
                val nameEn = obj.optString("nameEn", nameFr).trim().ifEmpty { nameFr }
                candidateRows.add(
                    RawCommuneCandidate(
                        rowNumber = i + 1,
                        code = code,
                        wilayaCodeStr = wilayaCodeStr,
                        nameFr = nameFr,
                        nameAr = nameAr,
                        nameEn = nameEn,
                        postalCode = postalCode
                    )
                )
            }
        } catch (e: Exception) {
            syntaxIssues.add(
                TerritorialImportIssue(
                    rowNumber = 1,
                    code = "",
                    type = TerritorialImportIssueType.SYNTAX_ERROR,
                    message = "Erreur de syntaxe JSON : ${e.message ?: "format invalide"}",
                    isFatalError = true
                )
            )
        }

        return evaluateCandidates(
            candidates = candidateRows,
            initialIssues = syntaxIssues,
            sourceLabel = sourceLabel,
            markAsVerifiedOfficial = markAsVerifiedOfficial
        )
    }

    fun commitApprovedImport(
        preview: TerritorialImportPreviewReport,
        rejectOnAnyError: Boolean = true
    ): TerritorialCommitResult {
        if (rejectOnAnyError && preview.fatalErrorsCount > 0) {
            return TerritorialCommitResult(
                success = false,
                importedCount = 0,
                preservedCount = preview.preservedExistingCount,
                message = "Importation rejetée : ${preview.fatalErrorsCount} erreur(s) bloquante(s) détectée(s).",
                updatedAudit = AlgeriaGeoData.auditTerritorialIntegrity()
            )
        }

        if (preview.validNewCommunes.isEmpty()) {
            return TerritorialCommitResult(
                success = false,
                importedCount = 0,
                preservedCount = preview.preservedExistingCount,
                message = "Aucune nouvelle commune officielle valide à importer.",
                updatedAudit = AlgeriaGeoData.auditTerritorialIntegrity()
            )
        }

        val added = AlgeriaGeoData.applyControlledImportedCommunes(preview.validNewCommunes)
        val audit = AlgeriaGeoData.auditTerritorialIntegrity()
        return TerritorialCommitResult(
            success = added > 0,
            importedCount = added,
            preservedCount = preview.preservedExistingCount,
            message = "Importation contrôlée réussie : $added nouvelle(s) commune(s) officielle(s) ajoutée(s), ${preview.preservedExistingCount} commune(s) existante(s) préservée(s).",
            updatedAudit = audit
        )
    }

    private data class RawCommuneCandidate(
        val rowNumber: Int,
        val code: String,
        val wilayaCodeStr: String,
        val nameFr: String,
        val nameAr: String,
        val nameEn: String,
        val postalCode: String
    )

    private fun evaluateCandidates(
        candidates: List<RawCommuneCandidate>,
        initialIssues: List<TerritorialImportIssue>,
        sourceLabel: String,
        markAsVerifiedOfficial: Boolean
    ): TerritorialImportPreviewReport {
        val issues = initialIssues.toMutableList()
        val validNew = mutableListOf<CommuneInfo>()
        val seenCodesInBatch = mutableSetOf<String>()
        val existingVerifiedByCode = AlgeriaGeoData.allWilayas
            .flatMap { AlgeriaGeoData.getCommunesForWilaya(it.code, verifiedOnly = true) }
            .associateBy { it.code }

        var preservedExistingCount = 0
        var duplicateInBatchCount = 0
        var invalidApcCodeCount = 0
        var wilayaMismatchCount = 0
        var missingNameCount = 0
        var unverifiedNotPromotedCount = 0

        for (row in candidates) {
            // 1. Check duplicate inside current batch
            if (row.code.isNotEmpty() && !seenCodesInBatch.add(row.code)) {
                duplicateInBatchCount++
                issues.add(
                    TerritorialImportIssue(
                        rowNumber = row.rowNumber,
                        code = row.code,
                        type = TerritorialImportIssueType.DUPLICATE_IN_BATCH,
                        message = "Doublon détecté dans le fichier d'import pour le code commune ${row.code}.",
                        isFatalError = true
                    )
                )
                continue
            }

            // 2. Check existing verified official commune preservation
            val existing = existingVerifiedByCode[row.code]
            if (existing != null && existing.verificationState == CommuneVerificationState.VERIFIED_OFFICIAL) {
                preservedExistingCount++
                issues.add(
                    TerritorialImportIssue(
                        rowNumber = row.rowNumber,
                        code = row.code,
                        type = TerritorialImportIssueType.ALREADY_EXISTS_PRESERVED,
                        message = "Commune officielle ${row.code} (${existing.nameFr}) déjà présente : préservée sans écrasement.",
                        isFatalError = false
                    )
                )
                continue
            }

            // 3. Check wilaya existence & code attachment
            val wilayaInt = row.wilayaCodeStr.toIntOrNull()
            val codePrefixInt = if (row.code.length == 4) row.code.take(2).toIntOrNull() else null
            val wilayaExists = wilayaInt != null && wilayaInt in 1..58
            if (!wilayaExists || codePrefixInt == null || codePrefixInt != wilayaInt) {
                wilayaMismatchCount++
                issues.add(
                    TerritorialImportIssue(
                        rowNumber = row.rowNumber,
                        code = row.code,
                        type = TerritorialImportIssueType.WILAYA_MISMATCH,
                        message = "Mauvais rattachement wilaya : le code ${row.code} ne correspond pas à la wilaya '${row.wilayaCodeStr}'.",
                        isFatalError = true
                    )
                )
                continue
            }

            // 4. Check official APC slot ceiling for the wilaya
            if (!AlgeriaGeoData.isValidOfficialApcSlot(row.code, wilayaInt!!)) {
                invalidApcCodeCount++
                issues.add(
                    TerritorialImportIssue(
                        rowNumber = row.rowNumber,
                        code = row.code,
                        type = TerritorialImportIssueType.INVALID_APC_CODE,
                        message = "Code APC ${row.code} inexistant ou hors plafond officiel de la wilaya ${row.wilayaCodeStr}.",
                        isFatalError = true
                    )
                )
                continue
            }

            // 5. Check FR / AR names presence and non-synthetic quality
            val hasValidFr = row.nameFr.length >= 2 && !row.nameFr.contains("manquant", ignoreCase = true)
            val hasValidAr = row.nameAr.length >= 2 && !row.nameAr.contains("غير مستكمل")
            if (!hasValidFr || !hasValidAr) {
                missingNameCount++
                issues.add(
                    TerritorialImportIssue(
                        rowNumber = row.rowNumber,
                        code = row.code,
                        type = TerritorialImportIssueType.MISSING_FR_OR_AR_NAME,
                        message = "Nom français ou arabe manquant/invalide pour le code ${row.code}.",
                        isFatalError = true
                    )
                )
                continue
            }

            // 6. Never auto-promote unverified source data to VERIFIED_OFFICIAL
            if (!markAsVerifiedOfficial) {
                unverifiedNotPromotedCount++
                issues.add(
                    TerritorialImportIssue(
                        rowNumber = row.rowNumber,
                        code = row.code,
                        type = TerritorialImportIssueType.UNVERIFIED_SOURCE_NOT_PROMOTED,
                        message = "Source non vérifiée : la commune ${row.code} (${row.nameFr}) n'est pas promue en VERIFIED_OFFICIAL.",
                        isFatalError = true
                    )
                )
                continue
            }

            validNew.add(
                CommuneInfo(
                    code = row.code,
                    wilayaCode = wilayaInt,
                    nameFr = row.nameFr,
                    nameAr = row.nameAr,
                    nameEn = row.nameEn,
                    postalCode = row.postalCode,
                    isVerifiedOfficial = true,
                    verificationState = CommuneVerificationState.VERIFIED_OFFICIAL,
                    sourceLabel = "Import contrôlé ($sourceLabel)"
                )
            )
        }

        val fatalErrorsCount = issues.count { it.isFatalError }
        return TerritorialImportPreviewReport(
            sourceLabel = sourceLabel,
            totalRowsParsed = candidates.size,
            validNewCommunes = validNew,
            preservedExistingCount = preservedExistingCount,
            duplicateInBatchCount = duplicateInBatchCount,
            invalidApcCodeCount = invalidApcCodeCount,
            wilayaMismatchCount = wilayaMismatchCount,
            missingNameCount = missingNameCount,
            unverifiedNotPromotedCount = unverifiedNotPromotedCount,
            fatalErrorsCount = fatalErrorsCount,
            issues = issues,
            canCommit = validNew.isNotEmpty() && fatalErrorsCount == 0
        )
    }
}
