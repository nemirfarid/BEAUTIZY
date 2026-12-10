# AUDIT PROTOCOL — BEAUTIZY DZ & DZ PREMIUM UI FACTORY V1

Ce protocole encadre strictement tout audit technique, juridique et de sécurité avant, pendant et après chaque phase de développement.

---

## 1. Vérification d'Indépendance du Projet (Obligatoire)

- **Projet audité :** `BEAUTIZY DZ` dans `/app/applet`.
- **Preuves factuelles relevées en Phase 0/1 :**
  1. `settings.gradle.kts` : `rootProject.name = "BEAUTIZY DZ"`.
  2. `app/build.gradle.kts` : `applicationId = "com.aistudio.beautizydz.vrluxe"`, `namespace = "com.example"`.
  3. `BeautizyDatabase.kt` : base locale `"beautizy_dz_room.db"` (Room v3, 18 tables), préférences `"beautizy_dz_prefs"`.
  4. Recherche `grep` exhaustive sur `app/src`, `settings.gradle.kts` et `metadata.json` pour `BEAUTY DZ|beautydz|beauty_dz` : **`ZERO_MATCHES_OLD_BEAUTY_DZ`**.
  5. Aucune table, aucun fichier source, aucune image et aucun logo de l'ancien projet `BEAUTY DZ` n'est présent ni réutilisé.

---

## 2. Protocole de Sauvegarde Indépendante & Intégrité SHA-256

> **Règle fondamentale :** Les empreintes SHA-256 enregistrées dans `SHA256_BACKUP_MANIFEST.json` constituent une référence de contrôle d'intégrité ; **elles ne remplacent pas une sauvegarde physique indépendante**.

Avant le lancement de toute phase de modification de code (à partir de la Phase 2) :

1. **Identification exacte du périmètre** : Lister explicitement les fichiers qui seront créés et les fichiers existants autorisés à être modifiés.
2. **Création d'une sauvegarde indépendante** :
   - Copier les fichiers ciblés (et l'archive complète `app/src/` + fichiers Gradle) dans un répertoire de sauvegarde horodaté indépendant (ex. `/.backups/phase_X_YYYYMMDD_HHMMSS/` ou archive `.tar.gz` externe hors `app/src`).
   - Générer un fichier `backup_sha256.txt` pour la sauvegarde indépendante.
3. **Vérification de la sauvegarde** :
   - Comparer les empreintes SHA-256 de la copie de sauvegarde avec celles des fichiers originaux dans `/app/applet`.
   - Aucune édition ne commence tant que la comparaison n'affiche pas **100 % de concordance**.
4. **Exécution chirurgicale** :
   - Modifier uniquement les fichiers explicitement autorisés.
   - Ne jamais supprimer, réinitialiser Room (`beautizy_dz_room.db`), exécuter une migration destructive ni remplacer un fichier non autorisé.
5. **Contrôle post-modification** :
   - Recalculer les SHA-256 de tous les fichiers non concernés par la phase et vérifier qu'aucun octet n'a changé (`0 modification inattendue`).
   - Produire le rapport comparatif avant/après.

---

## 3. Contrôles de Qualité par Phase

| Domaine | Critère d'Acceptation Obligatoire | Méthode de Vérification |
| :--- | :--- | :--- |
| **Données & Room** | 18 tables intactes, 0 perte sur migrations `1->2->3`, 0 donnée réelle inventée | `RoomTechnicalAuditor` + tests migration Robolectric |
| **Sécurité 4 Rôles** | Isolement `CUSTOMER`, `PROFESSIONAL`, `MERCHANT`, `ADMIN` + motif obligatoire audit | `RoleSecurityManager` + tests unitaires |
| **Licences** | 100 % des dépendances/assets validés individuellement ; tout asset non prouvé exclu | `LICENSE_MATRIX.md` + `THIRD_PARTY_NOTICES.md` |
| **Rendu 3D & Perf** | Distinction 2.5D / 3D PBR, fallback 2D fonctionnel en mode `Lite`, respect budget RAM/taille | Mesure taille assets + tests des 3 `RenderTier` |
| **RTL/LTR & A11y** | FR (LTR), AR (RTL), EN (LTR), cibles >= `48.dp`, `contentDescription`, `testTag` | Tests Compose Robolectric + vérification manuelle |
