# LICENSE MATRIX — AUDIT INDIVIDUEL DES DÉPENDANCES ET RESSOURCES (BEAUTIZY DZ)

**Date d'audit :** 2026-11-29  
**Règle stricte appliquée :** Aucune généralisation (« tout Apache-2.0 » interdit). Chaque bibliothèque, plugin, police, image, icône, texture et modèle 3D est audité séparément. Tout élément dont les droits commerciaux ne sont pas clairement établis est signalé **À EXCLURE / REMPLACER AVANT PUBLICATION COMMERCIALE**.

---

## 1. Bibliothèques Actives dans `app/build.gradle.kts` (Production)

| Artefact / Groupe | Version | Licence Vérifiée Individuellement | URL Officielle | Usage Prévu | Restrictions / Attribution | Statut Commercial |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `androidx.compose:compose-bom` (`ui`, `ui-graphics`, `ui-tooling-preview`, `material3`) | `2024.09.00` | **Apache-2.0** | https://developer.android.com/jetpack/compose | Interface native Compose & Material 3 | Inclure notice Apache-2.0 dans `THIRD_PARTY_NOTICES.md` | **AUTORISÉ** |
| `androidx.compose.material:material-icons-core` & `material-icons-extended` | BOM `2024.09.00` | **Apache-2.0** (code et glyphes Material Icons) | https://github.com/google/material-design-icons | Icônes vectorielles UI (FR/AR) | Inclure notice Apache-2.0 | **AUTORISÉ** |
| `androidx.core:core-ktx` | `1.18.0` | **Apache-2.0** | https://developer.android.com/jetpack/androidx/releases/core | Utilitaires AndroidX Kotlin | Notice Apache-2.0 | **AUTORISÉ** |
| `androidx.activity:activity-compose` | `1.10.1` | **Apache-2.0** | https://developer.android.com/jetpack/androidx/releases/activity | `ComponentActivity`, `enableEdgeToEdge()`, `BackHandler` | Notice Apache-2.0 | **AUTORISÉ** |
| `androidx.lifecycle:lifecycle-runtime-ktx`, `lifecycle-runtime-compose`, `lifecycle-viewmodel-compose` | `2.8.7` | **Apache-2.0** | https://developer.android.com/jetpack/androidx/releases/lifecycle | `ViewModel`, `collectAsStateWithLifecycle` | Notice Apache-2.0 | **AUTORISÉ** |
| `androidx.room:room-runtime`, `room-ktx`, `room-compiler` | `2.7.0` | **Apache-2.0** | https://developer.android.com/jetpack/androidx/releases/room | Base SQLite locale (18 tables, migrations) | Notice Apache-2.0 | **AUTORISÉ** |
| `androidx.datastore:datastore-preferences` | `1.1.7` | **Apache-2.0** | https://developer.android.com/jetpack/androidx/releases/datastore | Préférences locales (langue, wilaya, rôle) | Notice Apache-2.0 | **AUTORISÉ** |
| `org.jetbrains.kotlinx:kotlinx-coroutines-core` & `kotlinx-coroutines-android` | `1.10.2` | **Apache-2.0** | https://github.com/Kotlin/kotlinx.coroutines | Concurrence asynchrone & `Flow` | Notice Apache-2.0 | **AUTORISÉ** |

---

## 2. Dépendances de Tests Uniquement (`testImplementation` / `androidTestImplementation` / `debugImplementation`)

| Artefact | Version | Licence Vérifiée Individuellement | URL Officielle | Usage Prévu | Restrictions / Attribution | Statut Commercial |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `junit:junit` | `4.13.2` | **Eclipse Public License 1.0 (EPL-1.0)** *(NON Apache-2.0)* | https://junit.org/junit4/ | Tests unitaires JVM (non embarqué dans l'APK release) | Copyleft faible EPL-1.0 — limité aux tests locaux uniquement | **AUTORISÉ (Tests uniquement)** |
| `org.robolectric:robolectric` | `4.16.1` | **MIT License** (avec composants sous Apache-2.0) *(NON purement Apache-2.0)* | https://github.com/robolectric/robolectric | Tests Android locaux sans émulateur (non embarqué dans l'APK) | Notice MIT — limité aux tests locaux uniquement | **AUTORISÉ (Tests uniquement)** |
| `org.jetbrains.kotlinx:kotlinx-coroutines-test` | `1.10.2` | **Apache-2.0** | https://github.com/Kotlin/kotlinx.coroutines | Tests coroutines | Tests uniquement | **AUTORISÉ (Tests uniquement)** |
| `androidx.test:core`, `androidx.test.ext:junit`, `androidx.test:runner`, `androidx.test.espresso:espresso-core` | `1.6.1` / `1.3.0` / `1.6.2` / `3.7.0` | **Apache-2.0** | https://github.com/android/android-test | Support tests AndroidX | Tests uniquement | **AUTORISÉ (Tests uniquement)** |
| `androidx.compose.ui:ui-test-junit4`, `ui-test-manifest`, `ui-tooling` | BOM `2024.09.00` | **Apache-2.0** | https://developer.android.com/jetpack/compose | Tests UI Compose & debug preview | Debug/Tests uniquement | **AUTORISÉ (Debug/Tests)** |

---

## 3. Plugins Gradle & Dépendances Commentées (Inactives)

| Plugin / Dépendance | Version | Licence Vérifiée | Statut dans `app/build.gradle.kts` | Décision |
| :--- | :--- | :--- | :--- | :--- |
| `com.android.application` (AGP) | `9.1.1` | **Apache-2.0** | Actif (build uniquement) | Autorisé |
| `org.jetbrains.kotlin.plugin.compose` | `2.4.21` | **Apache-2.0** | Actif (build uniquement) | Autorisé |
| `com.google.devtools.ksp` | `2.3.5` | **Apache-2.0** | Actif (génération code Room) | Autorisé |
| `com.google.android.libraries.mapsplatform.secrets-gradle-plugin` | `2.0.1` | **Apache-2.0** | Actif (build template) | Autorisé |
| `com.google.gms.google-services` | `4.5.0` | **Apache-2.0** (plugin Gradle) | Actif (mode `WARN`, non utilisé) | Autorisé |
| `play-services-location`, `firebase-*`, `credentials-play-services-auth` | Commentées | **Android SDK License / Google APIs Terms (Propriétaire)** | **INACTIVES (commentées)** | **EXCLUES** (non nécessaires, hors mode 0 DA pur offline) |

---

## 4. Polices de Caractères Locales (`app/src/main/res/font/`)

| Fichier Local | Taille | Auteur / Source Officielle | Licence Vérifiée Individuellement | Restrictions / Attribution | Statut Commercial |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `poppins.ttf` | `16 Ko` | Indian Type Foundry (Google Fonts : https://fonts.google.com/specimen/Poppins) | **SIL Open Font License 1.1 (OFL-1.1)** | Usage commercial autorisé ; revente isolée de la police interdite ; inclure texte OFL-1.1 dans `THIRD_PARTY_NOTICES.md` | **AUTORISÉ** |
| `playfair_display.ttf` | `53 Ko` | Claus Eggers Sørensen (Google Fonts : https://fonts.google.com/specimen/Playfair+Display) | **SIL Open Font License 1.1 (OFL-1.1)** | Idem OFL-1.1 | **AUTORISÉ** |
| `cairo.ttf` | `33 Ko` | Mohamed Gaber (Google Fonts : https://fonts.google.com/specimen/Cairo) | **SIL Open Font License 1.1 (OFL-1.1)** | Idem OFL-1.1 | **AUTORISÉ** |

---

## 5. Images, Icônes, Textures et Modèles 3D (`app/src/main/res/drawable/` & Future Phase 6)

| Ressource | Type / Taille | Origine Réelle | Licence & Droits Commerciaux | Action Requise |
| :--- | :--- | :--- | :--- | :--- |
| `ic_launcher_background.xml`, `ic_launcher_foreground.xml` | Vector Drawables (`629 o`) | Générés localement dans le projet | Propriété du projet `BEAUTIZY DZ` | **AUTORISÉ** (remplaçable par identité finale Beauty Luxury) |
| `img_app_logo_icon_1795913050078.jpg` (`577 Ko`) | Image raster JPG | Générée antérieurement via outil IA (AI Studio) | **NON ÉTABLIE SOUS LICENCE LIBRE (CC0/MIT)** — soumise aux conditions d'utilisation IA générative ; poids excessif (`577 Ko`) | **À REMPLACER / EXCLURE** avant mise en production commerciale |
| `img_hero_salon_oran_1795913052267.jpg` (`811 Ko`) | Image raster JPG | Générée antérieurement via outil IA (AI Studio) | **NON ÉTABLIE SOUS LICENCE LIBRE (CC0/MIT)** ; poids excessif (`811 Ko`) | **À REMPLACER / EXCLURE** avant mise en production commerciale |
| `img_product_argan_elixir_1795913055068.jpg` (`804 Ko`) | Image raster JPG | Générée antérieurement via outil IA (AI Studio) | **NON ÉTABLIE SOUS LICENCE LIBRE (CC0/MIT)** ; poids excessif (`804 Ko`) | **À REMPLACER / EXCLURE** avant mise en production commerciale |
| `img_service_coiffure_luxe_1795913052869.jpg` (`784 Ko`) | Image raster JPG | Générée antérieurement via outil IA (AI Studio) | **NON ÉTABLIE SOUS LICENCE LIBRE (CC0/MIT)** ; poids excessif (`784 Ko`) | **À REMPLACER / EXCLURE** avant mise en production commerciale |
| `img_service_hammam_spa_1795913054408.jpg` (`831 Ko`) | Image raster JPG | Générée antérieurement via outil IA (AI Studio) | **NON ÉTABLIE SOUS LICENCE LIBRE (CC0/MIT)** ; poids excessif (`831 Ko`) | **À REMPLACER / EXCLURE** avant mise en production commerciale |
| **Moteur 3D PBR candidat (Phase 6)** : `com.google.android.filament:filament-android` + `gltfio-android` | Bibliothèque native (non installée) | https://github.com/google/filament | **Apache-2.0** (vérifié sur dépôt officiel Google Filament) | **CANDIDAT AUTORISÉ** (soumis à validation avant ajout Phase 6) |
| **HDRI / Textures PBR candidates (Phase 6)** : Poly Haven / AmbientCG | Textures `.ktx` / PBR (non installées) | https://polyhaven.com / https://ambientcg.com | **CC0 1.0 Universal (Domaine Public)** | **CANDIDAT AUTORISÉ** (vérification individuelle de chaque fichier lors de la Phase 6) |
| **Modèles 3D cosmétiques (Phase 6)** : flacon parfum, pot crème, sérum pipette (`.glb`) | Maillages 3D (non installés) | Création originale Blender / procédurale dédiée `BEAUTIZY DZ` ou source **CC0** vérifiée fichier par fichier | **Propriété exclusive BEAUTIZY DZ** ou **CC0 1.0** | **OBLIGATOIRE :** aucun modèle 3D tiers sans URL officielle et licence individuelle vérifiée |
