package com.example.data

import com.example.R

data class BeautyCategory(
    val id: String,
    val nameFr: String,
    val nameAr: String,
    val nameEn: String,
    val subtitleFr: String,
    val subtitleAr: String,
    val subtitleEn: String,
    val imageRes: Int
)

data class ServiceOffering(
    val id: String,
    val establishmentId: String,
    val categoryId: String,
    val nameFr: String,
    val nameAr: String,
    val nameEn: String,
    val descriptionFr: String,
    val descriptionAr: String,
    val descriptionEn: String,
    val durationMinutes: Int,
    val priceDzd: Int,
    val isPopular: Boolean = false
)

data class RitualPack(
    val id: String,
    val nameFr: String,
    val nameAr: String,
    val nameEn: String,
    val includedFr: String,
    val includedAr: String,
    val includedEn: String,
    val bonusMinutes: Int,
    val netAddDzd: Int,
    val savingsDzd: Int
)

data class LoyaltyTierInfo(
    val key: String,
    val titleFr: String,
    val titleAr: String,
    val titleEn: String,
    val minPoints: Int,
    val nextTierPoints: Int,
    val privilegeFr: String,
    val privilegeAr: String,
    val privilegeEn: String
)

data class ProfessionalProfile(
    val id: String,
    val establishmentId: String,
    val nameFr: String,
    val nameAr: String,
    val nameEn: String,
    val titleFr: String,
    val titleAr: String,
    val titleEn: String,
    val bioFr: String,
    val bioAr: String,
    val bioEn: String,
    val experienceYears: Int,
    val rating: Double,
    val reviewCount: Int,
    val specialtiesFr: List<String>,
    val specialtiesAr: List<String>,
    val specialtiesEn: List<String>,
    val availableSlots: List<String>,
    val imageRes: Int
)

data class GalleryPhoto(
    val id: String,
    val establishmentId: String,
    val captionFr: String,
    val captionAr: String,
    val captionEn: String,
    val tagFr: String,
    val tagAr: String,
    val tagEn: String,
    val imageRes: Int
)

data class Establishment(
    val id: String,
    val nameFr: String,
    val nameAr: String,
    val nameEn: String,
    val taglineFr: String,
    val taglineAr: String,
    val taglineEn: String,
    val wilayaCode: Int,
    val communeCode: String,
    val communeNameFr: String,
    val communeNameAr: String,
    val communeNameEn: String,
    val addressFr: String,
    val addressAr: String,
    val addressEn: String,
    val distanceKm: Double,
    val rating: Double,
    val reviewCount: Int,
    val phone: String,
    val openingHoursFr: String,
    val openingHoursAr: String,
    val openingHoursEn: String,
    val isVerifiedDemo: Boolean = true,
    val categoryIds: List<String>,
    val startingPriceDzd: Int,
    val heroImageRes: Int
)

data class ProductCategory(
    val id: String,
    val nameFr: String,
    val nameAr: String,
    val nameEn: String,
    val subtitleFr: String = "",
    val subtitleAr: String = "",
    val subtitleEn: String = "",
    val imageRes: Int = R.drawable.img_product_argan_elixir_1795913055068
)

data class BeautyPromoBanner(
    val id: String,
    val badgeFr: String,
    val badgeAr: String,
    val badgeEn: String,
    val titleFr: String,
    val titleAr: String,
    val titleEn: String,
    val subtitleFr: String,
    val subtitleAr: String,
    val subtitleEn: String,
    val ctaFr: String,
    val ctaAr: String,
    val ctaEn: String,
    val targetCategoryId: String,
    val targetProductId: String? = null,
    val imageRes: Int
)

data class BeautyProduct(
    val id: String,
    val categoryId: String,
    val brandFr: String,
    val brandAr: String,
    val brandEn: String,
    val nameFr: String,
    val nameAr: String,
    val nameEn: String,
    val descriptionFr: String,
    val descriptionAr: String,
    val descriptionEn: String,
    val originFr: String,
    val originAr: String,
    val originEn: String,
    val volumeLabel: String,
    val priceDzd: Int,
    val rating: Double,
    val stockCount: Int,
    val imageRes: Int,
    val isDemoRecord: Boolean = true,
    val isPopular: Boolean = false,
    val isNewArrival: Boolean = false,
    val galleryRes: List<Int> = listOf(imageRes),
    val usageTipsFr: String = "",
    val usageTipsAr: String = "",
    val usageTipsEn: String = "",
    val createdOrder: Int = 0
)

object BeautizyCatalog {
    fun resolveDrawable(key: String): Int = when (key) {
        "hero_oran" -> R.drawable.img_hero_salon_oran_1795913052267
        "coiffure" -> R.drawable.img_service_coiffure_luxe_1795913052869
        "hammam" -> R.drawable.img_service_hammam_spa_1795913054408
        "elixir", "product_argan" -> R.drawable.img_product_argan_elixir_1795913055068
        "makeup" -> R.drawable.img_luxury_makeup_1796002591504
        "perfume" -> R.drawable.img_luxury_perfume_1796002595220
        "nails" -> R.drawable.img_luxury_nails_1796002593553
        "accessories" -> R.drawable.img_luxury_accessories_1796002596661
        "studio_perfume" -> R.drawable.img_studio_perfume_night_1796508669839
        "studio_serum" -> R.drawable.img_studio_serum_travertine_1796508670402
        "studio_spa" -> R.drawable.img_studio_spa_ritual_1796508670299
        "studio_hair" -> R.drawable.img_studio_hair_editorial_1796508671115
        "tuile_coiffure" -> R.drawable.img_tuile_coiffure_prune
        "tuile_ongles" -> R.drawable.img_tuile_ongles_prune
        "tuile_maquillage" -> R.drawable.img_tuile_maquillage_prune
        else -> R.drawable.img_hero_salon_oran_1795913052267
    }

    fun resolveDrawableKey(imageRes: Int): String = when (imageRes) {
        R.drawable.img_hero_salon_oran_1795913052267 -> "hero_oran"
        R.drawable.img_service_coiffure_luxe_1795913052869 -> "coiffure"
        R.drawable.img_service_hammam_spa_1795913054408 -> "hammam"
        R.drawable.img_product_argan_elixir_1795913055068 -> "elixir"
        R.drawable.img_luxury_makeup_1796002591504 -> "makeup"
        R.drawable.img_luxury_perfume_1796002595220 -> "perfume"
        R.drawable.img_luxury_nails_1796002593553 -> "nails"
        R.drawable.img_luxury_accessories_1796002596661 -> "accessories"
        R.drawable.img_studio_perfume_night_1796508669839 -> "studio_perfume"
        R.drawable.img_studio_serum_travertine_1796508670402 -> "studio_serum"
        R.drawable.img_studio_spa_ritual_1796508670299 -> "studio_spa"
        R.drawable.img_studio_hair_editorial_1796508671115 -> "studio_hair"
        R.drawable.img_tuile_coiffure_prune -> "tuile_coiffure"
        R.drawable.img_tuile_ongles_prune -> "tuile_ongles"
        R.drawable.img_tuile_maquillage_prune -> "tuile_maquillage"
        else -> "hero_oran"
    }

    val beautyCategories = listOf(
        BeautyCategory(
            id = "cat_coiffure",
            nameFr = "Coiffure & Balayage",
            nameAr = "حلاقة وتصفيف الشعر",
            nameEn = "Hair & Balayage",
            subtitleFr = "Coupe haute couture, brushing, kératine & coloration",
            subtitleAr = "قص احترافي، سيشوار، كيراتين وصبغة فاخرة",
            subtitleEn = "Signature cuts, blowouts, organic keratin & gloss color",
            imageRes = R.drawable.img_tuile_coiffure_prune
        ),
        BeautyCategory(
            id = "cat_hammam",
            nameFr = "Hammam Royal & Spa",
            nameAr = "حمام ملكي وسبا",
            nameEn = "Royal Hammam & Spa",
            subtitleFr = "Rituels au savon noir, rhassoul de l'Atlas & massages",
            subtitleAr = "طقوس الصابون البلدي، الغاسول والتدليك الاسترخائي",
            subtitleEn = "Black soap rituals, Atlas rhassoul & warm argan massage",
            imageRes = R.drawable.img_studio_spa_ritual_1796508670299
        ),
        BeautyCategory(
            id = "cat_visage",
            nameFr = "Soins Visage & Éclat",
            nameAr = "عناية بالبشرة ونضارة",
            nameEn = "Facial Care & Glow",
            subtitleFr = "Hydrafacial, élixir de figue de barbarie & anti-âge",
            subtitleAr = "هيدرافيشل، إكسير التين الشوكي وعلاجات النضارة",
            subtitleEn = "Hydrafacial, prickly pear elixir & brightening protocols",
            imageRes = R.drawable.img_studio_serum_travertine_1796508670402
        ),
        BeautyCategory(
            id = "cat_mariage",
            nameFr = "Mariée & Haute Beauté",
            nameAr = "تجهيز العرائس والمكياج",
            nameEn = "Bridal & Haute Beauty",
            subtitleFr = "Forfait Tasdira algérienne, maquillage & coiffure",
            subtitleAr = "باقة التصديرة الجزائرية، مكياج وتسريحات العروس",
            subtitleEn = "Algerian Tasdira bridal suite, makeup & couture styling",
            imageRes = R.drawable.img_tuile_maquillage_prune
        ),
        BeautyCategory(
            id = "cat_onglerie",
            nameFr = "Onglerie & Manucure",
            nameAr = "العناية بالأظافر والمانيكير",
            nameEn = "Nails & Manicure",
            subtitleFr = "Gel russe, vernis semi-permanent & beauté des pieds",
            subtitleAr = "جل روسي، طلاء دائم وعناية متكاملة بالقدمين",
            subtitleEn = "Russian manicure, BIAB gel & spa pedicure",
            imageRes = R.drawable.img_tuile_ongles_prune
        ),
        BeautyCategory(
            id = "cat_barbier",
            nameFr = "Barbier & Grooming",
            nameAr = "حلاقة رجالية وعناية باللحية",
            nameEn = "Barber & Grooming",
            subtitleFr = "Taille de barbe à la serviette chaude & soin vapeur",
            subtitleAr = "تحديد اللحية بالمنشفة الساخنة وعناية البخار",
            subtitleEn = "Hot towel beard ritual, precision fade & ozone facial",
            imageRes = R.drawable.img_service_coiffure_luxe_1795913052869
        )
    )

    val establishments = listOf(
        Establishment(
            id = "est_oran_vero_akid",
            nameFr = "Maison Vero Luxe — Akid Lotfi [DÉMO]",
            nameAr = "ميزون فيرو لوكس — العقيد لطفي [تجريبي]",
            nameEn = "Maison Vero Luxe — Akid Lotfi [DEMO]",
            taglineFr = "Flagship Oran • Haute Coiffure, Balayage & Institut Visage",
            taglineAr = "الفرع الرئيسي بوهران • تصفيف شعر راقٍ وعناية بالبشرة",
            taglineEn = "Oran Flagship • Haute Hair Styling, Balayage & Facial Institute",
            wilayaCode = 31,
            communeCode = "3103",
            communeNameFr = "Bir El Djir",
            communeNameAr = "بئر الجير",
            communeNameEn = "Bir El Djir",
            addressFr = "Boulevard Akid Lotfi, Résidence Les Palmiers, Bir El Djir, Oran",
            addressAr = "نهج العقيد لطفي، إقامة النخيل، بئر الجير، وهران",
            addressEn = "Akid Lotfi Blvd, Les Palmiers Residence, Bir El Djir, Oran",
            distanceKm = 1.2,
            rating = 4.9,
            reviewCount = 148,
            phone = "+213 41 72 40 15",
            openingHoursFr = "Sam – Jeu : 09h00 – 20h00 • Ven : 14h30 – 20h30",
            openingHoursAr = "السبت – الخميس: 09:00 – 20:00 • الجمعة: 14:30 – 20:30",
            openingHoursEn = "Sat – Thu: 09:00 – 20:00 • Fri: 14:30 – 20:30",
            isVerifiedDemo = true,
            categoryIds = listOf("cat_coiffure", "cat_visage", "cat_mariage", "cat_onglerie"),
            startingPriceDzd = 2500,
            heroImageRes = R.drawable.img_hero_salon_oran_1795913052267
        ),
        Establishment(
            id = "est_oran_dar_elhanna",
            nameFr = "Dar El Hanna Hammam & Spa [DÉMO]",
            nameAr = "دار الحنة حمام وسبا ملكي [تجريبي]",
            nameEn = "Dar El Hanna Hammam & Spa [DEMO]",
            taglineFr = "Rituels Hammam Oranais, Savon Noir & Argan Bio",
            taglineAr = "طقوس الحمام الوهراني الأصيل، الصابون البلدي وزيت الأركان",
            taglineEn = "Authentic Oran Hammam Rituals, Black Soap & Organic Argan",
            wilayaCode = 31,
            communeCode = "3101",
            communeNameFr = "Oran",
            communeNameAr = "وهران",
            communeNameEn = "Oran",
            addressFr = "Quartier Front de Mer, Avenue Cheikh Abdelkader, Oran Centre",
            addressAr = "واجهة البحر، شارع الشيخ عبد القادر، وسط وهران",
            addressEn = "Front de Mer District, Cheikh Abdelkader Ave, Downtown Oran",
            distanceKm = 2.4,
            rating = 4.8,
            reviewCount = 112,
            phone = "+213 41 33 88 90",
            openingHoursFr = "Tous les jours : 09h30 – 21h00",
            openingHoursAr = "يومياً: 09:30 – 21:00",
            openingHoursEn = "Daily: 09:30 – 21:00",
            isVerifiedDemo = true,
            categoryIds = listOf("cat_hammam", "cat_visage", "cat_mariage"),
            startingPriceDzd = 3500,
            heroImageRes = R.drawable.img_studio_spa_ritual_1796508670299
        ),
        Establishment(
            id = "est_oran_canastel_studio",
            nameFr = "L'Atelier d'Or — Canastel & Ain El Turk [DÉMO]",
            nameAr = "ورشة الذهب للتجميل — عين الترك [تجريبي]",
            nameEn = "L'Atelier d'Or — Canastel & Ain El Turk [DEMO]",
            taglineFr = "Spécialiste Mariée Tasdira, Kératine & Onglerie Russe",
            taglineAr = "تخصص تصديرة العروس، بروتين الشعر والأظافر الروسية",
            taglineEn = "Bridal Tasdira Specialist, Organic Keratin & Russian Nails",
            wilayaCode = 31,
            communeCode = "3109",
            communeNameFr = "Aïn El Turk",
            communeNameAr = "عين الترك",
            communeNameEn = "Ain El Turk",
            addressFr = "Corniche d'Oran, Route des Dunes, Aïn El Turk, Oran",
            addressAr = "كورنيش وهران، طريق الكثبان، عين الترك، وهران",
            addressEn = "Oran Corniche, Dunes Road, Ain El Turk, Oran",
            distanceKm = 4.8,
            rating = 4.7,
            reviewCount = 86,
            phone = "+213 550 91 23 44",
            openingHoursFr = "Sam – Jeu : 09h30 – 19h30",
            openingHoursAr = "السبت – الخميس: 09:30 – 19:30",
            openingHoursEn = "Sat – Thu: 09:30 – 19:30",
            isVerifiedDemo = true,
            categoryIds = listOf("cat_coiffure", "cat_mariage", "cat_onglerie"),
            startingPriceDzd = 2000,
            heroImageRes = R.drawable.img_studio_hair_editorial_1796508671115
        ),
        Establishment(
            id = "est_oran_senia_barber",
            nameFr = "Le Gentilhomme d'Oran — Es Senia [DÉMO]",
            nameAr = "صالون النخبة للرجال — السانية [تجريبي]",
            nameEn = "Le Gentilhomme Oran — Es Senia [DEMO]",
            taglineFr = "Barbier de Luxe, Coupe Ciseaux & Soin Visage Homme",
            taglineAr = "حلاقة رجالية فاخرة، عناية باللحية وتنظيف البشرة",
            taglineEn = "Luxury Barber Lounge, Scissor Cuts & Men's Facial",
            wilayaCode = 31,
            communeCode = "3105",
            communeNameFr = "Es Senia",
            communeNameAr = "السانية",
            communeNameEn = "Es Senia",
            addressFr = "Avenue des Martyrs, pôle universitaire Es Senia, Oran",
            addressAr = "شارع الشهداء، القطب الجامعي السانية، وهران",
            addressEn = "Martyrs Avenue, University Hub, Es Senia, Oran",
            distanceKm = 5.6,
            rating = 4.9,
            reviewCount = 94,
            phone = "+213 661 18 74 30",
            openingHoursFr = "Tous les jours : 10h00 – 22h00",
            openingHoursAr = "يومياً: 10:00 – 22:00",
            openingHoursEn = "Daily: 10:00 – 22:00",
            isVerifiedDemo = true,
            categoryIds = listOf("cat_barbier", "cat_visage"),
            startingPriceDzd = 1500,
            heroImageRes = R.drawable.img_service_coiffure_luxe_1795913052869
        ),
        Establishment(
            id = "est_alger_hydra_luxe",
            nameFr = "Vero Signature — Hydra Alger [DÉMO]",
            nameAr = "فيرو سيغنتشر — حيدرة الجزائر [تجريبي]",
            nameEn = "Vero Signature — Hydra Algiers [DEMO]",
            taglineFr = "Institut Haute Beauté, Hydrafacial & Balayage Parisien",
            taglineAr = "معهد التجميل الراقي، هيدرافيشل وبالياج احترافي",
            taglineEn = "Haute Beauty Institute, Hydrafacial & Couture Balayage",
            wilayaCode = 16,
            communeCode = "1628",
            communeNameFr = "Hydra",
            communeNameAr = "حيدرة",
            communeNameEn = "Hydra",
            addressFr = "Chemin Mackley, Val d'Hydra, Alger",
            addressAr = "طريق ماكلي، فال ديدرا، حيدرة، الجزائر",
            addressEn = "Mackley Road, Val d'Hydra, Algiers",
            distanceKm = 3.1,
            rating = 4.9,
            reviewCount = 205,
            phone = "+213 23 48 11 22",
            openingHoursFr = "Sam – Jeu : 09h00 – 20h00",
            openingHoursAr = "السبت – الخميس: 09:00 – 20:00",
            openingHoursEn = "Sat – Thu: 09:00 – 20:00",
            isVerifiedDemo = true,
            categoryIds = listOf("cat_coiffure", "cat_visage", "cat_hammam", "cat_mariage"),
            startingPriceDzd = 3000,
            heroImageRes = R.drawable.img_studio_serum_travertine_1796508670402
        ),
        Establishment(
            id = "est_tlemcen_andalous",
            nameFr = "Palais Zianide Spa & Beauté — Tlemcen [DÉMO]",
            nameAr = "قصر الزيانيين سبا وتجميل — تلمسان [تجريبي]",
            nameEn = "Palais Zianide Spa & Beauty — Tlemcen [DEMO]",
            taglineFr = "Hammam Andalou, Soins Chadda Tlemcenienne & Spa",
            taglineAr = "حمام أندلسي، تجهيز العروس بالشدة التلمسانية وسبا",
            taglineEn = "Andalusian Hammam, Tlemcen Chadda Bridal & Spa",
            wilayaCode = 13,
            communeCode = "1301",
            communeNameFr = "Tlemcen",
            communeNameAr = "تلمسان",
            communeNameEn = "Tlemcen",
            addressFr = "Plateau Lalla Setti, Tlemcen Centre",
            addressAr = "هضبة لالا ستي، وسط مدينة تلمسان",
            addressEn = "Lalla Setti Plateau, Downtown Tlemcen",
            distanceKm = 2.0,
            rating = 4.8,
            reviewCount = 77,
            phone = "+213 43 27 50 10",
            openingHoursFr = "Sam – Jeu : 09h00 – 19h30",
            openingHoursAr = "السبت – الخميس: 09:00 – 19:30",
            openingHoursEn = "Sat – Thu: 09:00 – 19:30",
            isVerifiedDemo = true,
            categoryIds = listOf("cat_hammam", "cat_mariage", "cat_coiffure"),
            startingPriceDzd = 2800,
            heroImageRes = R.drawable.img_service_hammam_spa_1795913054408
        ),
        Establishment(
            id = "est_constantine_cirta",
            nameFr = "Atelier Cirta Royal — Constantine [DÉMO]",
            nameAr = "ورشة سيرتا الملكية — قسنطينة [تجريبي]",
            nameEn = "Atelier Cirta Royal — Constantine [DEMO]",
            taglineFr = "Haute Coiffure, Fergani Bridal & Soins à l'Eau de Rose",
            taglineAr = "تصفيف راقٍ، تجهيز العروس القسنطينية وعناية بماء الورد",
            taglineEn = "Haute Hair, Fergani Bridal & Rosewater Facial Rituals",
            wilayaCode = 25,
            communeCode = "2501",
            communeNameFr = "Constantine",
            communeNameAr = "قسنطينة",
            communeNameEn = "Constantine",
            addressFr = "Cité Boussouf, Nouvelle Ville Ali Mendjeli, Constantine",
            addressAr = "حي بوصوف ومدينة علي منجلي، قسنطينة",
            addressEn = "Boussouf & Ali Mendjeli District, Constantine",
            distanceKm = 1.9,
            rating = 4.8,
            reviewCount = 91,
            phone = "+213 31 92 44 00",
            openingHoursFr = "Sam – Jeu : 09h00 – 19h30",
            openingHoursAr = "السبت – الخميس: 09:00 – 19:30",
            openingHoursEn = "Sat – Thu: 09:00 – 19:30",
            isVerifiedDemo = true,
            categoryIds = listOf("cat_coiffure", "cat_mariage", "cat_visage"),
            startingPriceDzd = 2500,
            heroImageRes = R.drawable.img_studio_perfume_night_1796508669839
        )
    )

    val services = listOf(
        ServiceOffering(
            id = "srv_1",
            establishmentId = "est_oran_vero_akid",
            categoryId = "cat_coiffure",
            nameFr = "Balayage Signature Or & Brushing Wavy",
            nameAr = "بالياج ذهبي خاص مع سيشوار مموج",
            nameEn = "Signature Gold Balayage & Wavy Blowout",
            descriptionFr = "Éclaircissement sur-mesure sans ammoniaque, patine gloss dorée et brushing red carpet.",
            descriptionAr = "تفتيح خصلات احترافي بدون أمونيا مع ماسك اللمعان الذهبي وسيشوار فاخر.",
            descriptionEn = "Ammonia-free bespoke lightening, champagne gold gloss glaze and red-carpet waves.",
            durationMinutes = 120,
            priceDzd = 8500,
            isPopular = true
        ),
        ServiceOffering(
            id = "srv_2",
            establishmentId = "est_oran_vero_akid",
            categoryId = "cat_coiffure",
            nameFr = "Soin Botox & Kératine Bio à l'Argan",
            nameAr = "علاج البوتوكس والكيراتين الحيوي بالأركان",
            nameEn = "Organic Argan Hair Botox & Keratin",
            descriptionFr = "Reconstruction profonde de la fibre capillaire, brillance miroir garantie 4 mois.",
            descriptionAr = "ترميم عميق لألياف الشعر ولمعان حريري يدوم حتى 4 أشهر.",
            descriptionEn = "Deep hair fiber repair with mirror-like shine lasting up to 4 months.",
            durationMinutes = 150,
            priceDzd = 12000,
            isPopular = true
        ),
        ServiceOffering(
            id = "srv_3",
            establishmentId = "est_oran_vero_akid",
            categoryId = "cat_visage",
            nameFr = "Soin Hydrafacial Royal & Figue de Barbarie",
            nameAr = "هيدرافيشل ملكي بإكسير التين الشوكي",
            nameEn = "Royal Hydrafacial & Prickly Pear Elixir",
            descriptionFr = "Nettoyage profond en 6 étapes, infusion de sérum pur de figue de barbarie algérienne.",
            descriptionAr = "تنظيف عميق في 6 مراحل مع تشريب البشرة بسيروم التين الشوكي الجزائري النقي.",
            descriptionEn = "6-step deep pore cleansing infused with pure Algerian prickly pear seed oil.",
            durationMinutes = 60,
            priceDzd = 6500,
            isPopular = true
        ),
        ServiceOffering(
            id = "srv_4",
            establishmentId = "est_oran_vero_akid",
            categoryId = "cat_onglerie",
            nameFr = "Manucure Russe & Vernis Semi-Permanent Or",
            nameAr = "مانيكير روسي وطلاء أظافر دائم ذهبي",
            nameEn = "Russian Manicure & Champagne Gel Polish",
            descriptionFr = "Soin complet des cuticules, renforcement BIAB et finition nude ou dorée.",
            descriptionAr = "عناية دقيقة بالجلد المحيط، تقوية الأظافر وطلاء نيود أو ذهبي فاخر.",
            descriptionEn = "Precision cuticle care, BIAB reinforcement and nude or champagne gold finish.",
            durationMinutes = 50,
            priceDzd = 2500,
            isPopular = false
        ),
        ServiceOffering(
            id = "srv_5",
            establishmentId = "est_oran_dar_elhanna",
            categoryId = "cat_hammam",
            nameFr = "Rituel Hammam Sultane d'Oran (90 min)",
            nameAr = "طقوس حمام سلطانة وهران الملكي (90 دقيقة)",
            nameEn = "Oran Sultana Royal Hammam Ritual (90 min)",
            descriptionFr = "Bain de vapeur à l'eucalyptus, gommage kessa au savon noir beldi, enveloppement au rhassoul et massage à l'huile d'argan tiède.",
            descriptionAr = "حمام بخار بالأوكالبتوس، تقشير بالصابون البلدي، قناع الغاسول وتدليك بزيت الأركان الدافئ.",
            descriptionEn = "Eucalyptus steam bath, beldi black soap kessa exfoliation, rhassoul clay wrap and warm argan oil massage.",
            durationMinutes = 90,
            priceDzd = 5500,
            isPopular = true
        ),
        ServiceOffering(
            id = "srv_6",
            establishmentId = "est_oran_dar_elhanna",
            categoryId = "cat_hammam",
            nameFr = "Massage Relaxant aux Pierres Chaudes & Fleur d'Oranger",
            nameAr = "تدليك استرخائي بالأحجار الساخنة وزهر البرتقال",
            nameEn = "Hot Stone & Orange Blossom Massage",
            descriptionFr = "Détente musculaire profonde aux huiles essentielles naturelles de Blida.",
            descriptionAr = "استرخاء عضلي عميق بالزيوت العطرية الطبيعية المستخلصة من البليدة.",
            descriptionEn = "Deep muscular relaxation with pure Blida orange blossom essential oils.",
            durationMinutes = 60,
            priceDzd = 4500,
            isPopular = false
        ),
        ServiceOffering(
            id = "srv_7",
            establishmentId = "est_oran_canastel_studio",
            categoryId = "cat_mariage",
            nameFr = "Forfait Mariée Tasdira Royale (7 Tenues)",
            nameAr = "باقة عروس التصديرة الملكية الشاملة",
            nameEn = "Royal Tasdira Bridal Suite (7 Outfits)",
            descriptionFr = "Maquillage haute tenue waterproof, chignon Blouza Oranaise & Karakou, faux-cils soie et accompagnement VIP.",
            descriptionAr = "مكياج احترافي مقاوم للماء، تسريحات البلوزة الوهرانية والكراكو مع مرافقة خاصة للعروس.",
            descriptionEn = "Waterproof couture makeup, Oran Blouza & Karakou styling with full VIP bridal assistance.",
            durationMinutes = 240,
            priceDzd = 35000,
            isPopular = true
        ),
        ServiceOffering(
            id = "srv_8",
            establishmentId = "est_oran_senia_barber",
            categoryId = "cat_barbier",
            nameFr = "Coupe Signature + Rituel Barbe Serviette Chaude",
            nameAr = "قص شعر احترافي + طقوس اللحية بالمنشفة الساخنة",
            nameEn = "Signature Fade + Hot Towel Beard Ritual",
            descriptionFr = "Dégradé précision, rasage au coupe-chou, vapeur d'ozone et baume au bois de cèdre de l'Atlas.",
            descriptionAr = "تدريج دقيق، تحديد اللحية بالموس التقليدي، بخار الأوزون وبلسم خشب الأرز الأطلسي.",
            descriptionEn = "Precision fade, straight-razor shave, ozone steam and Atlas cedarwood beard balm.",
            durationMinutes = 45,
            priceDzd = 1800,
            isPopular = true
        )
    )

    val professionals = listOf(
        ProfessionalProfile(
            id = "pro_1",
            establishmentId = "est_oran_vero_akid",
            nameFr = "Yasmine Khelifi",
            nameAr = "ياسمين خليفي",
            nameEn = "Yasmine Khelifi",
            titleFr = "Directrice Artistique & Experte Coloriste",
            titleAr = "المديرة الفنية وخبيرة صبغات الشعر",
            titleEn = "Artistic Director & Master Colorist",
            bioFr = "Formée à Paris et Oran, spécialiste du balayage doré méditerranéen et des soins reconstructeurs sur cheveux bouclés et bruns.",
            bioAr = "خبيرة معتمدة في البالياج الذهبي المتوسطي وعلاجات ترميم الشعر الطبيعي.",
            bioEn = "Trained in Paris and Oran, specializing in Mediterranean gold balayage and natural hair repair.",
            experienceYears = 11,
            rating = 4.95,
            reviewCount = 92,
            specialtiesFr = listOf("Balayage Or", "Kératine Bio", "Coiffure Mariée"),
            specialtiesAr = listOf("بالياج ذهبي", "كيراتين حيوي", "تسريحات عرائس"),
            specialtiesEn = listOf("Gold Balayage", "Organic Keratin", "Bridal Hair"),
            availableSlots = listOf("10:00", "11:30", "14:00", "15:30", "17:00"),
            imageRes = R.drawable.img_studio_hair_editorial_1796508671115
        ),
        ProfessionalProfile(
            id = "pro_2",
            establishmentId = "est_oran_vero_akid",
            nameFr = "Meriem Bensalah",
            nameAr = "مريم بن صالح",
            nameEn = "Meriem Bensalah",
            titleFr = "Facialiste & Experte Hydrafacial",
            titleAr = "أخصائية العناية بالبشرة والهيدرافيشل",
            titleEn = "Lead Facialist & Hydrafacial Specialist",
            bioFr = "Spécialiste en dermo-cosmétique naturelle algérienne et protocoles anti-âge à l'huile de figue de barbarie.",
            bioAr = "متخصصة في التجميل الطبيعي الجزائري وبروتوكولات نضارة البشرة بزيت التين الشوكي.",
            bioEn = "Specialist in Algerian botanical dermocosmetics and prickly pear glow facials.",
            experienceYears = 8,
            rating = 4.9,
            reviewCount = 64,
            specialtiesFr = listOf("Hydrafacial", "Dermaplaning", "Éclat Mariée"),
            specialtiesAr = listOf("هيدرافيشل", "تقشير البشرة", "نضارة العروس"),
            specialtiesEn = listOf("Hydrafacial", "Dermaplaning", "Bridal Glow"),
            availableSlots = listOf("09:30", "11:00", "13:30", "16:00", "18:00"),
            imageRes = R.drawable.img_studio_serum_travertine_1796508670402
        ),
        ProfessionalProfile(
            id = "pro_3",
            establishmentId = "est_oran_dar_elhanna",
            nameFr = "Khadidja Mansouri",
            nameAr = "خديجة منصوري",
            nameEn = "Khadidja Mansouri",
            titleFr = "Maître Praticienne Hammam & Aromathérapie",
            titleAr = "خبيرة الحمام الملكي والعلاج بالزيوت العطرية",
            titleEn = "Master Hammam & Aromatherapy Therapist",
            bioFr = "Gardienne des rituels traditionnels du Hammam Oranais revisités avec des soins botaniques certifiés.",
            bioAr = "خبيرة في طقوس الحمام الوهراني الأصيل الممزوج بالزيوت النباتية الطبيعية.",
            bioEn = "Custodian of traditional Oran Hammam rituals elevated with certified botanical oils.",
            experienceYears = 14,
            rating = 4.92,
            reviewCount = 81,
            specialtiesFr = listOf("Hammam Royal", "Massage Argan", "Rhassoul Atlas"),
            specialtiesAr = listOf("حمام ملكي", "تدليك الأركان", "غاسول الأطلس"),
            specialtiesEn = listOf("Royal Hammam", "Argan Massage", "Atlas Rhassoul"),
            availableSlots = listOf("10:00", "12:00", "14:30", "16:30", "18:30"),
            imageRes = R.drawable.img_studio_spa_ritual_1796508670299
        ),
        ProfessionalProfile(
            id = "pro_4",
            establishmentId = "est_oran_canastel_studio",
            nameFr = "Nesrine Bouzidi",
            nameAr = "نسرين بوزيدي",
            nameEn = "Nesrine Bouzidi",
            titleFr = "Make-up Artist Haute Couture & Tasdira",
            titleAr = "خبيرة مكياج العرائس والتصديرة الجزائرية",
            titleEn = "Haute Couture Bridal & Tasdira Makeup Artist",
            bioFr = "Référence à Oran pour la mise en beauté des mariées et les harmonies modernes du patrimoine algérien.",
            bioAr = "مرجع في وهران لمكياج العرائس العصري المتناغم مع الأزياء التقليدية الجزائرية.",
            bioEn = "Oran's reference for modern bridal beauty harmonized with Algerian cultural couture.",
            experienceYears = 9,
            rating = 4.88,
            reviewCount = 73,
            specialtiesFr = listOf("Maquillage Mariée", "Contouring", "Manucure Russe"),
            specialtiesAr = listOf("مكياج عروس", "كونتورينغ", "مانيكير روسي"),
            specialtiesEn = listOf("Bridal Makeup", "Contouring", "Russian Manicure"),
            availableSlots = listOf("09:00", "11:00", "14:00", "16:30"),
            imageRes = R.drawable.img_luxury_makeup_1796002591504
        )
    )

    val galleryPhotos = listOf(
        GalleryPhoto(
            id = "gal_1",
            establishmentId = "est_oran_vero_akid",
            captionFr = "Espace Coiffure & Miroirs Arche Or — Maison Vero Oran",
            captionAr = "جناح تصفيف الشعر والمرايا الذهبية المقوسة — ميزون فيرو وهران",
            captionEn = "Hair Lounge & Gold Arch Mirrors — Maison Vero Oran",
            tagFr = "Architecture & Intérieur",
            tagAr = "التصميم الداخلي",
            tagEn = "Interior Design",
            imageRes = R.drawable.img_hero_salon_oran_1795913052267
        ),
        GalleryPhoto(
            id = "gal_2",
            establishmentId = "est_oran_vero_akid",
            captionFr = "Rituel Coiffure Cachemire & Peigne Or Champagne",
            captionAr = "جناح التصفيف الفاخر ومشط الشامبانيا الذهبي",
            captionEn = "Cashmere Hair Lounge & Champagne Gold Atelier",
            tagFr = "Coiffure & Coloration",
            tagAr = "تصفيف وصبغة",
            tagEn = "Hair & Color",
            imageRes = R.drawable.img_studio_hair_editorial_1796508671115
        ),
        GalleryPhoto(
            id = "gal_3",
            establishmentId = "est_oran_dar_elhanna",
            captionFr = "Sanctuaire Hammam & Arches de Pierre Dorée",
            captionAr = "جناح الحمام الملكي والأقواس الحجرية الدافئة",
            captionEn = "Limestone Arches & Royal Hammam Sanctuary",
            tagFr = "Hammam & Spa",
            tagAr = "حمام وسبا",
            tagEn = "Hammam & Spa",
            imageRes = R.drawable.img_studio_spa_ritual_1796508670299
        ),
        GalleryPhoto(
            id = "gal_4",
            establishmentId = "est_oran_vero_akid",
            captionFr = "Gamme Élixir Travertin & Haute Parfumerie Nocturne",
            captionAr = "مجموعة إكسير الترافرتين والعطور الليلية الفاخرة",
            captionEn = "Travertine Elixir & Nocturnal Fragrance Atelier",
            tagFr = "Soins Botaniques",
            tagAr = "مستحضرات طبيعية",
            tagEn = "Botanical Care",
            imageRes = R.drawable.img_studio_serum_travertine_1796508670402
        )
    )

    val productCategories = listOf(
        ProductCategory(
            id = "pcat_all",
            nameFr = "Tous",
            nameAr = "الكل",
            nameEn = "All",
            subtitleFr = "Toute la collection Beauty Luxury",
            subtitleAr = "جميع مستحضرات الجمال الفاخرة",
            subtitleEn = "Complete Beauty Luxury collection",
            imageRes = R.drawable.img_studio_serum_travertine_1796508670402
        ),
        ProductCategory(
            id = "pcat_serums",
            nameFr = "Soins du visage",
            nameAr = "العناية بالوجه",
            nameEn = "Facial Skincare",
            subtitleFr = "Élixirs, sérums éclat & hydratation",
            subtitleAr = "إكسير، سيروم الإشراقة والترطيب",
            subtitleEn = "Elixirs, radiance serums & hydration",
            imageRes = R.drawable.img_studio_serum_travertine_1796508670402
        ),
        ProductCategory(
            id = "pcat_maquillage",
            nameFr = "Maquillage",
            nameAr = "المكياج",
            nameEn = "Makeup",
            subtitleFr = "Velours lèvres, blush satiné & lumière",
            subtitleAr = "أحمر شفاه مخملي، بلاش وإضاءة",
            subtitleEn = "Velvet lips, satin blush & champagne glow",
            imageRes = R.drawable.img_luxury_makeup_1796002591504
        ),
        ProductCategory(
            id = "pcat_cheveux",
            nameFr = "Cheveux",
            nameAr = "الشعر",
            nameEn = "Hair Care",
            subtitleFr = "Kératine botanique, masques & huiles",
            subtitleAr = "كيراتين نباتي، ماسكات وزيوت للشعر",
            subtitleEn = "Botanical keratin, repair masks & oils",
            imageRes = R.drawable.img_studio_hair_editorial_1796508671115
        ),
        ProductCategory(
            id = "pcat_parfums",
            nameFr = "Parfums",
            nameAr = "العطور",
            nameEn = "Perfumes",
            subtitleFr = "Eaux de parfum, brumes ambre & jasmin",
            subtitleAr = "عطور فاخرة ومعطرات العنبر والياسمين",
            subtitleEn = "Eau de parfum, amber & jasmine mists",
            imageRes = R.drawable.img_studio_perfume_night_1796508669839
        ),
        ProductCategory(
            id = "pcat_onglerie",
            nameFr = "Onglerie",
            nameAr = "الأظافر",
            nameEn = "Nail Care",
            subtitleFr = "Vernis nude satiné & huiles cuticules",
            subtitleAr = "طلاء أظافر نود وزيوت العناية",
            subtitleEn = "Satin nude lacquers & cuticle care",
            imageRes = R.drawable.img_luxury_nails_1796002593553
        ),
        ProductCategory(
            id = "pcat_hammam",
            nameFr = "Bien-être",
            nameAr = "الاسترخاء والعناية",
            nameEn = "Wellness",
            subtitleFr = "Rituels hammam, savon noir & détente",
            subtitleAr = "طقوس الحمام، الصابون البلدي والاسترخاء",
            subtitleEn = "Hammam rituals, beldi soap & calm",
            imageRes = R.drawable.img_studio_spa_ritual_1796508670299
        ),
        ProductCategory(
            id = "pcat_accessoires",
            nameFr = "Accessoires",
            nameAr = "الإكسسوارات",
            nameEn = "Accessories",
            subtitleFr = "Gua Sha quartz rose, rouleaux & pinceaux",
            subtitleAr = "غوا شا كوارتز وردي، رولر وفرش فاخرة",
            subtitleEn = "Rose quartz gua sha, rollers & brushes",
            imageRes = R.drawable.img_luxury_accessories_1796002596661
        )
    )

    /**
     * The 7 dedicated Beauty Luxury categories (excluding the "All" filter entry).
     */
    val sevenBeautyLuxuryCategories: List<ProductCategory>
        get() = productCategories.filter { it.id != "pcat_all" }

    /**
     * Functional promotional banners for HomeScreen — every banner routes to a real category or product.
     */
    val luxuryPromoBanners = listOf(
        BeautyPromoBanner(
            id = "promo_edition_satin",
            badgeFr = "ÉDITION SATIN • DÉMO",
            badgeAr = "إصدار الساتان • تجريبي",
            badgeEn = "SATIN EDITION • DEMO",
            titleFr = "Collection Maquillage Rose Poudré",
            titleAr = "مجموعة مكياج الوردي البودري",
            titleEn = "Powder Rose Makeup Collection",
            subtitleFr = "Textures velours & fini lumière champagne dès 2 400 DA",
            subtitleAr = "قوام مخملي ولمعان شامبانيا ابتداءً من 2400 د.ج",
            subtitleEn = "Velvet textures & champagne finish from 2,400 DZD",
            ctaFr = "Découvrir",
            ctaAr = "اكتشف الآن",
            ctaEn = "Discover",
            targetCategoryId = "pcat_maquillage",
            imageRes = R.drawable.img_luxury_makeup_1796002591504
        ),
        BeautyPromoBanner(
            id = "promo_parfums_signature",
            badgeFr = "NOUVEAUTÉS • DÉMO",
            badgeAr = "جديدنا • تجريبي",
            badgeEn = "NEW ARRIVALS • DEMO",
            titleFr = "Parfums Fleur d'Oranger & Ambre",
            titleAr = "عطور زهر البرتقال والعنبر الذهبي",
            titleEn = "Orange Blossom & Amber Fragrances",
            subtitleFr = "Essences lumineuses inspirées de la Mitidja & d'Oran",
            subtitleAr = "نفحات مشرقة مستوحاة من متيجة ووهران",
            subtitleEn = "Luminous essences inspired by Mitidja & Oran",
            ctaFr = "Explorer les parfums",
            ctaAr = "تصفح العطور",
            ctaEn = "Explore perfumes",
            targetCategoryId = "pcat_parfums",
            imageRes = R.drawable.img_studio_perfume_night_1796508669839
        ),
        BeautyPromoBanner(
            id = "promo_rituel_visage",
            badgeFr = "BEST-SELLER • DÉMO",
            badgeAr = "الأكثر طلباً • تجريبي",
            badgeEn = "BESTSELLER • DEMO",
            titleFr = "Rituel Éclat Visage & Quartz Rose",
            titleAr = "روتين إشراقة الوجه وكوارتز وردي",
            titleEn = "Facial Glow & Rose Quartz Ritual",
            subtitleFr = "Associez l'Élixir Figue de Barbarie au Gua Sha sculpture",
            subtitleAr = "اجمع بين إكسير التين الشوكي وأداة غوا شا للنحت",
            subtitleEn = "Pair Prickly Pear Elixir with Rose Quartz Gua Sha",
            ctaFr = "Voir l'élixir",
            ctaAr = "عرض الإكسير",
            ctaEn = "View elixir",
            targetCategoryId = "pcat_serums",
            targetProductId = "prod_elixir_barbarie",
            imageRes = R.drawable.img_studio_serum_travertine_1796508670402
        )
    )

    val marketplaceProducts = listOf(
        // 1. Soins du visage (pcat_serums)
        BeautyProduct(
            id = "prod_elixir_barbarie",
            categoryId = "pcat_serums",
            brandFr = "Atelier Botanique DZ [DÉMO]",
            brandAr = "أتيليه بوتانيك الجزائر [تجريبي]",
            brandEn = "Atelier Botanique DZ [DEMO]",
            nameFr = "Élixir Pur Huile de Pépins de Figue de Barbarie",
            nameAr = "إكسير زيت بذور التين الشوكي الجزائري النقي",
            nameEn = "Pure Algerian Prickly Pear Seed Oil Elixir",
            descriptionFr = "Pressée à froid dans les Aurès (Souk Ahras). Ultra-concentrée en vitamine E et stérols pour un effet liftant et éclat immédiat.",
            descriptionAr = "معصور على البارد من تين الأوراس وسوق أهراس، غني بفيتامين E لشد البشرة وإشراقتها الفورية.",
            descriptionEn = "Cold-pressed in the Aures (Souk Ahras). Rich in Vitamin E for immediate glow and lifting.",
            originFr = "Origine : Souk Ahras & Oran, Algérie",
            originAr = "المصدر: سوق أهراس ووهران، الجزائر",
            originEn = "Origin: Souk Ahras & Oran, Algeria",
            volumeLabel = "30 ml",
            priceDzd = 4800,
            rating = 4.95,
            stockCount = 18,
            imageRes = R.drawable.img_product_argan_elixir_1795913055068,
            isDemoRecord = true,
            isPopular = true,
            isNewArrival = false,
            galleryRes = listOf(
                R.drawable.img_product_argan_elixir_1795913055068,
                R.drawable.img_studio_serum_travertine_1796508670402,
                R.drawable.img_luxury_accessories_1796002596661
            ),
            usageTipsFr = "Appliquer 3 gouttes le soir sur peau propre et masser délicatement du centre vers l'extérieur.",
            usageTipsAr = "ضعي 3 قطرات مساءً على بشرة نظيفة مع تدليك لطيف من الوسط نحو الخارج.",
            usageTipsEn = "Apply 3 drops at night on clean skin and massage gently outward.",
            createdOrder = 10
        ),
        BeautyProduct(
            id = "prod_creme_soie_visage",
            categoryId = "pcat_serums",
            brandFr = "Atelier Botanique DZ [DÉMO]",
            brandAr = "أتيليه بوتانيك الجزائر [تجريبي]",
            brandEn = "Atelier Botanique DZ [DEMO]",
            nameFr = "Crème Velours Hydratation Satinée & Acide Hyaluronique",
            nameAr = "كريم مخملي للترطيب الحريري بحمض الهيالورونيك",
            nameEn = "Satin Hydration Velvet Cream & Hyaluronic Acid",
            descriptionFr = "Soin jour/nuit à texture nuage enrichi en eau florale de néroli pour repulper et illuminer durablement le teint.",
            descriptionAr = "عناية نهارية وليلية بقوام خفيف غني بماء زهر النيرولي لترطيب وإشراقة تدوم طويلاً.",
            descriptionEn = "Cloud-textured day & night moisturizer infused with neroli hydrosol for lasting radiance.",
            originFr = "Formulation Démo — Algérie",
            originAr = "تركيبة تجريبية — الجزائر",
            originEn = "Demo Formula — Algeria",
            volumeLabel = "50 ml",
            priceDzd = 3900,
            rating = 4.89,
            stockCount = 22,
            imageRes = R.drawable.img_studio_serum_travertine_1796508670402,
            isDemoRecord = true,
            isPopular = false,
            isNewArrival = true,
            galleryRes = listOf(
                R.drawable.img_studio_serum_travertine_1796508670402,
                R.drawable.img_product_argan_elixir_1795913055068
            ),
            usageTipsFr = "Chauffer une noisette entre les doigts et lisser sur le visage et le cou matin et soir.",
            usageTipsAr = "دلكي كمية صغيرة على الوجه والرقبة صباحاً ومساءً.",
            usageTipsEn = "Warm a pearl-sized amount between fingers and smooth over face and neck morning and night.",
            createdOrder = 14
        ),

        // 2. Maquillage (pcat_maquillage)
        BeautyProduct(
            id = "prod_rouge_velours_nude",
            categoryId = "pcat_maquillage",
            brandFr = "Maison Satin Démo [DÉMO]",
            brandAr = "دار الساتان التجريبية [تجريبي]",
            brandEn = "Maison Satin Demo [DEMO]",
            nameFr = "Rouge à Lèvres Velours Rose Poudré & Écrin Or",
            nameAr = "أحمر شفاه مخملي وردي بودري بعبوة ذهبية",
            nameEn = "Powder Rose Velvet Lipstick in Brushed Gold Case",
            descriptionFr = "Pigmentation haute couvrance au fini mat velouté confortable, enrichi en beurre de karité et huile d'amande douce.",
            descriptionAr = "ثبات عالٍ ولون غني بلمسة مخملية مريحة مع زبدة الشيا وزيت اللوز الحلو.",
            descriptionEn = "High-pigment comfortable velvet-matte lipstick infused with shea butter and sweet almond oil.",
            originFr = "Collection Démo Beauty Luxury",
            originAr = "مجموعة تجريبية للجمال الفاخر",
            originEn = "Beauty Luxury Demo Collection",
            volumeLabel = "3.8 g",
            priceDzd = 2600,
            rating = 4.94,
            stockCount = 27,
            imageRes = R.drawable.img_luxury_makeup_1796002591504,
            isDemoRecord = true,
            isPopular = true,
            isNewArrival = true,
            galleryRes = listOf(
                R.drawable.img_luxury_makeup_1796002591504,
                R.drawable.img_luxury_accessories_1796002596661
            ),
            usageTipsFr = "Dessiner d'abord l'arc de Cupidon puis estomper au doigt pour un effet velours naturel.",
            usageTipsAr = "حددي الشفاه أولاً ثم وزعي اللون برفق لإطلالة مخملية ناعمة.",
            usageTipsEn = "Trace the Cupid's bow first, then gently tap with fingertip for a soft velvet finish.",
            createdOrder = 13
        ),
        BeautyProduct(
            id = "prod_duo_blush_champagne",
            categoryId = "pcat_maquillage",
            brandFr = "Maison Satin Démo [DÉMO]",
            brandAr = "دار الساتان التجريبية [تجريبي]",
            brandEn = "Maison Satin Demo [DEMO]",
            nameFr = "Duo Blush Satiné & Enlumineur Éclat Champagne",
            nameAr = "ثنائي بلاش ساتان وإضاءة شامبانيا مشرقة",
            nameEn = "Satin Rose Blush & Champagne Highlighter Duo",
            descriptionFr = "Poudre micronisée ultra-fine qui fond sur la peau pour sculpter les pommettes d'un halo lumineux sans effet matière.",
            descriptionAr = "بودرة فائقة النعومة تندمج مع البشرة لإبراز الوجنتين بإشراقة طبيعية راقية.",
            descriptionEn = "Ultra-fine micronized powder that melts seamlessly onto cheekbones for a luminous satin glow.",
            originFr = "Collection Démo Beauty Luxury",
            originAr = "مجموعة تجريبية للجمال الفاخر",
            originEn = "Beauty Luxury Demo Collection",
            volumeLabel = "12 g",
            priceDzd = 3400,
            rating = 4.91,
            stockCount = 19,
            imageRes = R.drawable.img_luxury_accessories_1796002596661,
            isDemoRecord = true,
            isPopular = false,
            isNewArrival = true,
            galleryRes = listOf(
                R.drawable.img_luxury_accessories_1796002596661,
                R.drawable.img_luxury_makeup_1796002591504
            ),
            usageTipsFr = "Balayer le blush sur le haut des pommettes et déposer une touche champagne sur l'arête du nez.",
            usageTipsAr = "ضعي البلاش على أعلى الوجنتين ولمسة من الإضاءة على عظمة الخد.",
            usageTipsEn = "Sweep blush across upper cheekbones and dab champagne glow onto high points.",
            createdOrder = 12
        ),

        // 3. Cheveux (pcat_cheveux)
        BeautyProduct(
            id = "prod_argan_tindouf",
            categoryId = "pcat_cheveux",
            brandFr = "Trésors de Tindouf [DÉMO]",
            brandAr = "كنوز تندوف [تجريبي]",
            brandEn = "Treasures of Tindouf [DEMO]",
            nameFr = "Sérum Capillaire Or à l'Argan & Kératine Végétale",
            nameAr = "سيروم الشعر الذهبي بالأركان والكيراتين النباتي",
            nameEn = "Golden Argan & Botanical Keratin Hair Serum",
            descriptionFr = "Nourrit les pointes, protège de la chaleur du brushing et apporte une brillance soyeuse sans alourdir.",
            descriptionAr = "يغذي أطراف الشعر، يحمي من حرارة السيشوار ويمنح لمعاناً حريرياً فائقاً.",
            descriptionEn = "Nourishes dry ends, shields from blowout heat and imparts weightless silk shine.",
            originFr = "Origine : Sud-Ouest Algérien (Tindouf)",
            originAr = "المصدر: الجنوب الغربي الجزائري (تندوف)",
            originEn = "Origin: Southwest Algeria (Tindouf)",
            volumeLabel = "50 ml",
            priceDzd = 3200,
            rating = 4.85,
            stockCount = 25,
            imageRes = R.drawable.img_service_coiffure_luxe_1795913052869,
            isDemoRecord = true,
            isPopular = true,
            isNewArrival = false,
            galleryRes = listOf(
                R.drawable.img_service_coiffure_luxe_1795913052869,
                R.drawable.img_studio_hair_editorial_1796508671115
            ),
            usageTipsFr = "Répartir 2 pressions sur longueurs et pointes humides avant le séchage ou sur cheveux secs.",
            usageTipsAr = "وزعي ضغطتين على أطراف الشعر الرطب قبل التجفيف أو على الشعر الجاف.",
            usageTipsEn = "Smooth 2 pumps through damp lengths before styling or on dry ends for mirror shine.",
            createdOrder = 7
        ),
        BeautyProduct(
            id = "prod_masque_keratine_or",
            categoryId = "pcat_cheveux",
            brandFr = "Atelier Capillaire Oran [DÉMO]",
            brandAr = "أتيليه الشعر وهران [تجريبي]",
            brandEn = "Oran Hair Studio [DEMO]",
            nameFr = "Masque Réparateur Intense Or 24K & Beurre de Karité",
            nameAr = "ماسك الترميم المكثف بالذهب وزبدة الشيا",
            nameEn = "24K Gold & Shea Butter Intense Repair Hair Mask",
            descriptionFr = "Traitement professionnel post-balayage et post-kératine sans sulfates ni parabènes.",
            descriptionAr = "علاج احترافي للشعر بعد الصبغة والكيراتين خالٍ من السلفات والبارابين.",
            descriptionEn = "Sulfate-free and paraben-free salon repair treatment after balayage or keratin.",
            originFr = "Formulation Professionnelle — Oran",
            originAr = "تركيبة صالونات احترافية — وهران",
            originEn = "Professional Salon Formula — Oran",
            volumeLabel = "200 ml",
            priceDzd = 4100,
            rating = 4.92,
            stockCount = 21,
            imageRes = R.drawable.img_studio_hair_editorial_1796508671115,
            isDemoRecord = true,
            isPopular = false,
            isNewArrival = false,
            galleryRes = listOf(
                R.drawable.img_studio_hair_editorial_1796508671115,
                R.drawable.img_service_coiffure_luxe_1795913052869
            ),
            usageTipsFr = "Laisser poser 10 minutes sous serviette tiède après le shampoing puis rincer abondamment.",
            usageTipsAr = "اتركيه 10 دقائق تحت منشفة دافئة بعد الشامبو ثم اشطفيه جيداً.",
            usageTipsEn = "Leave on for 10 minutes under a warm towel after shampooing, then rinse thoroughly.",
            createdOrder = 6
        ),

        // 4. Parfums (pcat_parfums)
        BeautyProduct(
            id = "prod_brume_jasmin_blida",
            categoryId = "pcat_parfums",
            brandFr = "Maison Parfums Démo [DÉMO]",
            brandAr = "دار العطور التجريبية [تجريبي]",
            brandEn = "Maison Parfums Demo [DEMO]",
            nameFr = "Brume Corps & Cheveux Fleur d'Oranger & Ambre Doré",
            nameAr = "معطر الجسم والشعر بزهر البرتقال والعنبر الذهبي",
            nameEn = "Orange Blossom & Golden Amber Hair & Body Mist",
            descriptionFr = "Distillat naturel de fleur d'oranger de la Mitidja réchauffé de notes de musc blanc et d'ambre.",
            descriptionAr = "مستخلص طبيعي من زهر البرتقال لسهل متيجة مع نفحات المسك الأبيض والعنبر الدافئ.",
            descriptionEn = "Natural Mitidja orange blossom distillate warmed with white musk and golden amber.",
            originFr = "Origine : Blida & Oran, Algérie",
            originAr = "المصدر: البليدة ووهران، الجزائر",
            originEn = "Origin: Blida & Oran, Algeria",
            volumeLabel = "100 ml",
            priceDzd = 3600,
            rating = 4.88,
            stockCount = 14,
            imageRes = R.drawable.img_luxury_perfume_1796002595220,
            isDemoRecord = true,
            isPopular = true,
            isNewArrival = false,
            galleryRes = listOf(
                R.drawable.img_luxury_perfume_1796002595220,
                R.drawable.img_studio_perfume_night_1796508669839
            ),
            usageTipsFr = "Vaporiser en nuage léger sur les points de pulsation et la brosse à cheveux.",
            usageTipsAr = "رشي برفق على نقاط النبض وعلى فرشاة الشعر لثبات ناعم.",
            usageTipsEn = "Mist lightly onto pulse points and hairbrush for a delicate lingering sillage.",
            createdOrder = 8
        ),
        BeautyProduct(
            id = "prod_edp_ambre_satin",
            categoryId = "pcat_parfums",
            brandFr = "Maison Parfums Démo [DÉMO]",
            brandAr = "دار العطور التجريبية [تجريبي]",
            brandEn = "Maison Parfums Demo [DEMO]",
            nameFr = "Eau de Parfum Ambre Blanc, Jasmin & Bois de Cèdre",
            nameAr = "عطر أو دو بارفان العنبر الأبيض والياسمين وخشب الأرز",
            nameEn = "White Amber, Jasmine & Cedarwood Eau de Parfum",
            descriptionFr = "Sillage raffiné et solaire mêlant pétales de jasmin blanc, vanille douce et cèdre de l'Atlas dans un flacon facetté.",
            descriptionAr = "عطر فاخر يمزج بتلات الياسمين الأبيض بالفانيليا الناعمة وخشب أرز الأطلس في زجاجة مصقولة.",
            descriptionEn = "Radiant couture fragrance blending white jasmine petals, soft vanilla, and Atlas cedarwood.",
            originFr = "Création Démo — Algérie",
            originAr = "إصدار تجريبي — الجزائر",
            originEn = "Demo Creation — Algeria",
            volumeLabel = "75 ml",
            priceDzd = 6900,
            rating = 4.97,
            stockCount = 11,
            imageRes = R.drawable.img_studio_perfume_night_1796508669839,
            isDemoRecord = true,
            isPopular = true,
            isNewArrival = true,
            galleryRes = listOf(
                R.drawable.img_studio_perfume_night_1796508669839,
                R.drawable.img_luxury_perfume_1796002595220
            ),
            usageTipsFr = "Appliquer à 15 cm sur la nuque et les poignets sans frotter pour préserver les notes de tête.",
            usageTipsAr = "يرش على بعد 15 سم على العنق والمعصمين دون فرك للحفاظ على تدرج النفحات.",
            usageTipsEn = "Spray 15 cm from neck and wrists without rubbing to preserve top notes.",
            createdOrder = 15
        ),

        // 5. Onglerie (pcat_onglerie)
        BeautyProduct(
            id = "prod_trio_vernis_nude",
            categoryId = "pcat_onglerie",
            brandFr = "Atelier Ongles Satin [DÉMO]",
            brandAr = "أتيليه الأظافر الساتاني [تجريبي]",
            brandEn = "Satin Nails Studio [DEMO]",
            nameFr = "Coffret Trio Vernis Nude, Rose Poudré & Champagne",
            nameAr = "مجموعة ثلاثية لطلاء الأظافر نود ووردي بودري وشامبانيا",
            nameEn = "Nude, Powder Rose & Champagne Nail Lacquer Trio",
            descriptionFr = "Formule brillante longue tenue à séchage rapide et pinceau panoramique pour une manucure salon à domicile.",
            descriptionAr = "تركيبة لامعة طويلة الثبات وسريعة الجفاف بفرشاة عريضة لمانيكير احترافي في المنزل.",
            descriptionEn = "High-gloss quick-dry formula with panoramic brush for a salon-worthy manicure at home.",
            originFr = "Collection Démo Beauty Luxury",
            originAr = "مجموعة تجريبية للجمال الفاخر",
            originEn = "Beauty Luxury Demo Collection",
            volumeLabel = "3 x 11 ml",
            priceDzd = 2400,
            rating = 4.87,
            stockCount = 30,
            imageRes = R.drawable.img_luxury_nails_1796002593553,
            isDemoRecord = true,
            isPopular = true,
            isNewArrival = true,
            galleryRes = listOf(
                R.drawable.img_luxury_nails_1796002593553,
                R.drawable.img_luxury_makeup_1796002591504
            ),
            usageTipsFr = "Poser deux couches fines après une base protectrice puis sceller au top coat brillance.",
            usageTipsAr = "ضعي طبقتين رقيقتين بعد الطبقة الواقية للحصول على لمعان مثالي.",
            usageTipsEn = "Apply two thin coats over a protective base coat and seal with glossy top coat.",
            createdOrder = 11
        ),
        BeautyProduct(
            id = "prod_huile_cuticules_or",
            categoryId = "pcat_onglerie",
            brandFr = "Atelier Ongles Satin [DÉMO]",
            brandAr = "أتيليه الأظافر الساتاني [تجريبي]",
            brandEn = "Satin Nails Studio [DEMO]",
            nameFr = "Sérum Fortifiant Ongles & Huile Cuticules Amande-Argan",
            nameAr = "سيروم مقوي للأظافر وزيت الجلد المحيط باللوز والأركان",
            nameEn = "Almond & Argan Nail Strengthener & Cuticle Oil",
            descriptionFr = "Nourrit instantanément le contour de l'ongle, prévient le dédoublement et laisse un fini satiné non gras.",
            descriptionAr = "يغذي محيط الأظافر فوراً ويقويها بلمسة حريرية غير دهنية.",
            descriptionEn = "Instantly nourishes nail contours, prevents peeling and leaves a non-greasy satin sheen.",
            originFr = "Formulation Démo — Algérie",
            originAr = "تركيبة تجريبية — الجزائر",
            originEn = "Demo Formula — Algeria",
            volumeLabel = "15 ml",
            priceDzd = 1650,
            rating = 4.82,
            stockCount = 36,
            imageRes = R.drawable.img_studio_serum_travertine_1796508670402,
            isDemoRecord = true,
            isPopular = false,
            isNewArrival = false,
            galleryRes = listOf(
                R.drawable.img_studio_serum_travertine_1796508670402,
                R.drawable.img_luxury_nails_1796002593553
            ),
            usageTipsFr = "Déposer une goutte à la base de chaque ongle le soir et masser jusqu'à absorption.",
            usageTipsAr = "ضعي قطرة على قاعدة كل ظفر مساءً ودلكي حتى الامتصاص.",
            usageTipsEn = "Place one drop at the base of each nail every evening and massage until absorbed.",
            createdOrder = 5
        ),

        // 6. Bien-être (pcat_hammam)
        BeautyProduct(
            id = "prod_savon_noir_eucalyptus",
            categoryId = "pcat_hammam",
            brandFr = "Dar El Hanna Oran [DÉMO]",
            brandAr = "دار الحنة وهران [تجريبي]",
            brandEn = "Dar El Hanna Oran [DEMO]",
            nameFr = "Coffret Savon Noir Beldi, Gant Kessa & Rhassoul Royal",
            nameAr = "مجموعة الصابون البلدي، كيس التقشير والغاسول الملكي",
            nameEn = "Beldi Black Soap, Kessa Glove & Royal Rhassoul Box",
            descriptionFr = "Préparé artisanalement à l'huile d'olive de Kabylie et feuilles d'eucalyptus d'Oran pour une peau de satin.",
            descriptionAr = "محضر تقليدياً بزيت الزيتون القبائلي وأوراق الأوكالبتوس الوهراني لبشرة ناعمة كالحرير.",
            descriptionEn = "Artisan-crafted with Kabyle olive oil and Oran eucalyptus leaves for satin-smooth skin.",
            originFr = "Origine : Oran & Béjaïa, Algérie",
            originAr = "المصدر: وهران وبجاية، الجزائر",
            originEn = "Origin: Oran & Bejaia, Algeria",
            volumeLabel = "250 g + Gant",
            priceDzd = 2900,
            rating = 4.90,
            stockCount = 32,
            imageRes = R.drawable.img_service_hammam_spa_1795913054408,
            isDemoRecord = true,
            isPopular = true,
            isNewArrival = false,
            galleryRes = listOf(
                R.drawable.img_service_hammam_spa_1795913054408,
                R.drawable.img_studio_spa_ritual_1796508670299
            ),
            usageTipsFr = "Appliquer sur peau humide et chaude pendant 5 minutes, rincer puis exfolier au gant Kessa.",
            usageTipsAr = "يوضع على بشرة دافئة ورطبة لمدة 5 دقائق ثم يشطف ويدلك بكيس الكيسة.",
            usageTipsEn = "Apply onto warm damp skin for 5 minutes, rinse well, then gently exfoliate with Kessa glove.",
            createdOrder = 4
        ),
        BeautyProduct(
            id = "prod_bougie_massage_neroli",
            categoryId = "pcat_hammam",
            brandFr = "Dar El Hanna Oran [DÉMO]",
            brandAr = "دار الحنة وهران [تجريبي]",
            brandEn = "Dar El Hanna Oran [DEMO]",
            nameFr = "Huile de Massage Relaxante Néroli, Lavande & Bois Doux",
            nameAr = "زيت التدليك المهدئ بزهر النيرولي والخزامى",
            nameEn = "Neroli, Lavender & Soft Wood Relaxing Massage Oil",
            descriptionFr = "Synergie d'huiles végétales soyeuses pour dénouer les tensions et parfumer délicatement la peau après le bain.",
            descriptionAr = "مزيج زيوت نباتية ناعمة لتخفيف التوتر وتعطير البشرة برقة بعد الاستحمام.",
            descriptionEn = "Silky botanical oil blend that eases tension and delicately scents skin after bath rituals.",
            originFr = "Rituel Spa Démo — Algérie",
            originAr = "طقوس سبا تجريبية — الجزائر",
            originEn = "Demo Spa Ritual — Algeria",
            volumeLabel = "150 ml",
            priceDzd = 2750,
            rating = 4.86,
            stockCount = 24,
            imageRes = R.drawable.img_studio_spa_ritual_1796508670299,
            isDemoRecord = true,
            isPopular = false,
            isNewArrival = true,
            galleryRes = listOf(
                R.drawable.img_studio_spa_ritual_1796508670299,
                R.drawable.img_studio_perfume_night_1796508669839
            ),
            usageTipsFr = "Chauffer quelques gouttes dans les paumes et masser les épaules et les jambes par mouvements lents.",
            usageTipsAr = "دفئي بضع قطرات بين اليدين ودلكي الكتفين والساقين بحركات بطيئة.",
            usageTipsEn = "Warm a few drops in palms and massage shoulders and legs with slow sweeping strokes.",
            createdOrder = 9
        ),

        // 7. Accessoires (pcat_accessoires)
        BeautyProduct(
            id = "prod_coffret_guasha_quartz",
            categoryId = "pcat_accessoires",
            brandFr = "Atelier Objets Beauté [DÉMO]",
            brandAr = "أتيليه إكسسوارات الجمال [تجريبي]",
            brandEn = "Beauty Objects Studio [DEMO]",
            nameFr = "Coffret Gua Sha Quartz Rose & Rouleau Visage Or Brossé",
            nameAr = "طقم غوا شا كوارتز وردي ورولر وجه بلمسة ذهبية",
            nameEn = "Rose Quartz Gua Sha & Brushed Gold Facial Roller Set",
            descriptionFr = "Duo sculptural de massage facial drainant pour décongestionner le contour des yeux et sublimer l'ovale du visage.",
            descriptionAr = "ثنائي تدليك احترافي لنحت الوجه وتنشيط الإشراقة وتخفيف انتفاخ محيط العينين.",
            descriptionEn = "Sculpting facial massage duo designed to depuff eye contours and enhance facial radiance.",
            originFr = "Édition Démo Beauty Luxury",
            originAr = "إصدار تجريبي للجمال الفاخر",
            originEn = "Beauty Luxury Demo Edition",
            volumeLabel = "Coffret 2 pièces",
            priceDzd = 3500,
            rating = 4.93,
            stockCount = 20,
            imageRes = R.drawable.img_luxury_accessories_1796002596661,
            isDemoRecord = true,
            isPopular = true,
            isNewArrival = true,
            galleryRes = listOf(
                R.drawable.img_luxury_accessories_1796002596661,
                R.drawable.img_studio_serum_travertine_1796508670402
            ),
            usageTipsFr = "Placer 10 minutes au frais avant utilisation avec votre sérum visage habituel.",
            usageTipsAr = "ضعيه 10 دقائق في مكان بارد قبل الاستعمال مع السيروم اليومي.",
            usageTipsEn = "Chill for 10 minutes before gliding smoothly over facial oil or serum.",
            createdOrder = 16
        ),
        BeautyProduct(
            id = "prod_set_pinceaux_velours",
            categoryId = "pcat_accessoires",
            brandFr = "Atelier Objets Beauté [DÉMO]",
            brandAr = "أتيليه إكسسوارات الجمال [تجريبي]",
            brandEn = "Beauty Objects Studio [DEMO]",
            nameFr = "Set 3 Pinceaux Teint & Yeux Poignée Velours Champagne",
            nameAr = "طقم 3 فرش للوجه والعيون بمقبض مخملي شامبانيا",
            nameEn = "3-Piece Velvet Champagne Face & Eye Brush Set",
            descriptionFr = "Fibres synthétiques ultra-douces haute densité pour une application homogène des poudres, blushs et enlumineurs.",
            descriptionAr = "شعيرات ناعمة عالية الكثافة لتوزيع متجانس للبودرة والبلاش والإضاءة.",
            descriptionEn = "Ultra-soft high-density vegan bristles for effortless blending of powders, blush, and glow.",
            originFr = "Édition Démo Beauty Luxury",
            originAr = "إصدار تجريبي للجمال الفاخر",
            originEn = "Beauty Luxury Demo Edition",
            volumeLabel = "Set 3 pinceaux",
            priceDzd = 2200,
            rating = 4.84,
            stockCount = 29,
            imageRes = R.drawable.img_studio_hair_editorial_1796508671115,
            isDemoRecord = true,
            isPopular = false,
            isNewArrival = false,
            galleryRes = listOf(
                R.drawable.img_studio_hair_editorial_1796508671115,
                R.drawable.img_luxury_makeup_1796002591504
            ),
            usageTipsFr = "Nettoyer une fois par semaine à l'eau tiède savonneuse et sécher à plat.",
            usageTipsAr = "نظفي الفرش أسبوعياً بماء فاتر وصابون لطيف واتركيها تجف أفقياً.",
            usageTipsEn = "Clean weekly with gentle warm soapy water and lay flat to dry.",
            createdOrder = 3
        )
    )

    val ritualPacks = listOf(
        RitualPack(
            id = "pack_eclat_argan",
            nameFr = "Duo Soin + Brushing Oran",
            nameAr = "ثنائي العناية والتمشيط وهران",
            nameEn = "Care + Oran Blowout Duo",
            includedFr = "Bain d'huile tiède + Brushing soie",
            includedAr = "حمام زيت دافئ + تمشيط حريري",
            includedEn = "Warm oil bath + Silk blowout",
            bonusMinutes = 25,
            netAddDzd = 1500,
            savingsDzd = 600
        ),
        RitualPack(
            id = "pack_hammam_kessa",
            nameFr = "Rituel Hammam & Masque Rose",
            nameAr = "طقوس الحمام وقناع الورد",
            nameEn = "Hammam & Rose Clay Ritual",
            includedFr = "Gommage Kessa + Enveloppement jasmin",
            includedAr = "تقشير بالكيسة + قناع الياسمين",
            includedEn = "Kessa exfoliation + Jasmine wrap",
            bonusMinutes = 35,
            netAddDzd = 2200,
            savingsDzd = 900
        ),
        RitualPack(
            id = "pack_prive_mariage",
            nameFr = "Signature Éclat Cérémonie",
            nameAr = "باقة إشراقة المناسبات الخاصة",
            nameEn = "Ceremony Radiance Signature",
            includedFr = "Ampoule éclat + Retouche ongles & cils",
            includedAr = "أمبولة إشراقة + عناية الأظافر والرموش",
            includedEn = "Glow ampoule + Nail & lash touch-up",
            bonusMinutes = 40,
            netAddDzd = 2800,
            savingsDzd = 1200
        )
    )

    fun evaluatePromoDiscount(code: String, baseAmountDzd: Int): Int {
        val normalized = code.trim().uppercase()
        if (baseAmountDzd <= 0) return 0
        return when (normalized) {
            "BEAUTIZY10" -> if (baseAmountDzd >= 1000) ((baseAmountDzd * 10) / 100).coerceAtMost(2500) else 0
            "ORAN500", "ORANVIP" -> if (baseAmountDzd >= 1500) 500 else 0
            "LUXE15" -> if (baseAmountDzd >= 3000) ((baseAmountDzd * 15) / 100).coerceAtMost(3500) else 0
            else -> 0
        }
    }

    fun resolveLoyaltyTier(points: Int): LoyaltyTierInfo {
        return when {
            points >= 700 -> LoyaltyTierInfo(
                key = "PRIVE_ORAN",
                titleFr = "Cercle Privé Oran",
                titleAr = "نادي وهران الخاص",
                titleEn = "Prive Oran Circle",
                minPoints = 700,
                nextTierPoints = 1200,
                privilegeFr = "Accès prioritaire + -15% code LUXE15",
                privilegeAr = "أولوية الحجز + خصم 15% برمز LUXE15",
                privilegeEn = "Priority booking + 15% off with LUXE15"
            )
            points >= 250 -> LoyaltyTierInfo(
                key = "CHAMPAGNE_OR",
                titleFr = "Membre Champagne Or",
                titleAr = "عضوية شامبانيا الذهبية",
                titleEn = "Champagne Gold Member",
                minPoints = 250,
                nextTierPoints = 700,
                privilegeFr = "Livraison Stop-Desk réduite + code BEAUTIZY10",
                privilegeAr = "توصيل مخفض + رمز BEAUTIZY10",
                privilegeEn = "Reduced Stop-Desk + BEAUTIZY10 code"
            )
            else -> LoyaltyTierInfo(
                key = "SATIN",
                titleFr = "Membre Satin",
                titleAr = "عضوية الساتان",
                titleEn = "Satin Member",
                minPoints = 0,
                nextTierPoints = 250,
                privilegeFr = "Bienvenue ! Code ORAN500 (-500 DA) actif",
                privilegeAr = "مرحباً! رمز ORAN500 لخصم 500 د.ج مفعل",
                privilegeEn = "Welcome! ORAN500 (-500 DZD) code active"
            )
        }
    }
}

/**
 * What one salon offers. A salon shows only its own services and its own team: it never borrows
 * those of another salon. A salon with nothing published shows nothing to book.
 */
object SalonOffer {
    /** Time slots offered when a salon has not listed its team: the booking goes to the salon itself. */
    val SALON_TEAM_SLOTS = listOf("09:30", "11:00", "14:00", "16:00")

    fun services(establishmentId: String, customServices: List<CustomServiceEntity>): List<ServiceOffering> {
        val published = customServices
            .filter { it.isAvailable && it.establishmentId == establishmentId }
            .map {
                ServiceOffering(
                    id = "custom_${it.id}",
                    establishmentId = establishmentId,
                    categoryId = it.categoryId,
                    nameFr = it.nameFr,
                    nameAr = it.nameAr,
                    nameEn = it.nameFr,
                    descriptionFr = "Prestation publiée par le salon",
                    descriptionAr = "خدمة منشورة من طرف الصالون",
                    descriptionEn = "Service published by salon",
                    durationMinutes = it.durationMinutes,
                    priceDzd = it.priceDzd,
                    isPopular = true
                )
            }
        return published + BeautizyCatalog.services.filter { it.establishmentId == establishmentId }
    }

    fun professionals(establishmentId: String): List<ProfessionalProfile> =
        BeautizyCatalog.professionals.filter { it.establishmentId == establishmentId }

    /** Stands for "any member of this salon's team" when the salon lists nobody. */
    fun salonTeam(establishment: Establishment): ProfessionalProfile = ProfessionalProfile(
        id = "team_${establishment.id}",
        establishmentId = establishment.id,
        nameFr = "Équipe du salon",
        nameAr = "فريق الصالون",
        nameEn = "Salon team",
        titleFr = "Le salon choisit la personne disponible",
        titleAr = "يختار الصالون الشخص المتاح",
        titleEn = "The salon picks who is available",
        bioFr = "",
        bioAr = "",
        bioEn = "",
        experienceYears = 0,
        rating = 0.0,
        reviewCount = 0,
        specialtiesFr = emptyList(),
        specialtiesAr = emptyList(),
        specialtiesEn = emptyList(),
        availableSlots = SALON_TEAM_SLOTS,
        imageRes = establishment.heroImageRes
    )
}
