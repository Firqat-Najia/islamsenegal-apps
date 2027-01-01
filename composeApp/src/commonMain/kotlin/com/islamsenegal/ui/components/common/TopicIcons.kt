package com.islamsenegal.ui.components.common

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CallSplit
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.ChildCare
import androidx.compose.material.icons.outlined.Diamond
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.Flare
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.HistoryEdu
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.LocalLibrary
import androidx.compose.material.icons.outlined.LooksOne
import androidx.compose.material.icons.outlined.Luggage
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.QuestionAnswer
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.RiceBowl
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Stars
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.TheaterComedy
import androidx.compose.material.icons.outlined.TipsAndUpdates
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.Wc
import androidx.compose.material.icons.outlined.Woman
import androidx.compose.material.icons.outlined.Work
import androidx.compose.ui.graphics.vector.ImageVector
import com.islamsenegal.data.models.WrittenFatwaThemeCard
import com.islamsenegal.fatawa.ThemeIconKind

// Keyed by backend id (GET tag/category/10): ids survive renames in the admin.
// Tags added later fall back to the Fatawa tab icon until they are mapped here.
private val fatawaTagIcons: Map<Int, ImageVector> =
    mapOf(
        0 to Icons.Outlined.Apps, // Tout
        1 to Icons.AutoMirrored.Outlined.MenuBook, // Quran
        3 to Icons.Outlined.VolunteerActivism, // Zakat
        4 to Icons.Outlined.RiceBowl, // Zakat al-Fitr
        5 to Icons.Outlined.Pets, // Aïd al-Adha
        6 to Icons.Outlined.RecordVoiceOver, // Prophètes et Messagers
        7 to Icons.Outlined.Luggage, // Voyage
        8 to Icons.Outlined.Restore, // Péchés et Repentir
        9 to Icons.Outlined.Gavel, // Fiqh / Jurisprudence
        10 to Icons.Outlined.Diamond, // Mariage
        11 to Icons.AutoMirrored.Outlined.CallSplit, // Divorce
        12 to Icons.Outlined.WaterDrop, // Purification
        13 to Icons.Outlined.HourglassEmpty, // Mort et Funérailles
        14 to Icons.Outlined.Celebration, // Fêtes en Islam
        15 to Icons.Outlined.TravelExplore, // Pèlerinage
        16 to Icons.Outlined.TravelExplore, // Omra
        17 to Icons.Outlined.NightsStay, // Jeûne - Ramadan
        18 to Icons.Outlined.Shield, // Médecine Prophétique - Exorcisme
        19 to Icons.Outlined.Wc, // Sexualité
        21 to Icons.Outlined.FamilyRestroom, // Famille
        22 to Icons.Outlined.Person, // Al Mahdi
        23 to Icons.Outlined.Route, // Sunnah
        24 to Icons.Outlined.Balance, // Le jour dernier
        25 to Icons.Outlined.HistoryEdu, // Sîra - Biographie
        26 to Icons.Outlined.AutoAwesome, // L'Ange Djibril
        27 to Icons.Outlined.FormatQuote, // Hadith
        28 to Icons.Outlined.Person, // Omar Ibn Al-Khattâb
        29 to Icons.Outlined.Schedule, // Le Temps
        30 to Icons.Outlined.AutoAwesome, // Anges
        31 to Icons.Outlined.Wc, // L'homosexualité
        32 to Icons.Outlined.LooksOne, // Tawhîd
        33 to Icons.Outlined.Mosque, // La Prière
        35 to Icons.Outlined.Groups, // Les Compagnons
        36 to Icons.Outlined.Newspaper, // Actualité
        37 to Icons.Outlined.AutoStories, // Histoires rares
        39 to Icons.Outlined.HistoryEdu, // La Sira du Prophète ﷺ
        40 to Icons.Outlined.Flare, // Les Noms d'Allah ﷻ
        41 to Icons.Outlined.Stars, // Le Messager d'Allah ﷺ
        42 to Icons.Outlined.School, // Savants et Hommes Pieux
        43 to Icons.Outlined.Lightbulb, // Aqidah
        44 to Icons.Outlined.Woman, // La Femme Musulmane
        45 to Icons.Outlined.ChildCare, // Education des Enfants
        46 to Icons.Outlined.HealthAndSafety, // Médecine Prophétique, Santé
        47 to Icons.Outlined.Handshake, // Les Règles de Politesse
        48 to Icons.Outlined.Balance, // Le Jugement dernier
        49 to Icons.Outlined.Category, // Divers
        50 to Icons.Outlined.AutoFixHigh, // Sorcellerie
        51 to Icons.Outlined.TheaterComedy, // L'hypocrisie - An Nifaq
        52 to Icons.Outlined.Today, // Rappel du jour
    )

// Keyed by backend id (GET category).
private val categoryIcons: Map<Int, ImageVector> =
    mapOf(
        4 to Icons.Outlined.Category, // Autres
        5 to Icons.Outlined.Mic, // Conférences
        6 to Icons.Outlined.School, // Cours - Dourous
        7 to Icons.Outlined.LocalLibrary, // Tafsir
        8 to Icons.Outlined.Campaign, // Khutbah (Sermon)
        9 to Icons.AutoMirrored.Outlined.MenuBook, // Quran
        10 to Icons.Outlined.QuestionAnswer, // Fatawa
        11 to Icons.Outlined.Forum, // Interviews
        12 to Icons.Outlined.TipsAndUpdates, // Rappels
    )

fun fatawaTagIcon(tagId: Int?): ImageVector = fatawaTagIcons[tagId] ?: Icons.Outlined.QuestionAnswer

// Published written themes use the same local symbols as their closest audio topics.
// Slugs identify the themes even if their display titles are edited.
fun writtenFatwaThemeIcon(theme: WrittenFatwaThemeCard): ImageVector =
    when (theme.slug) {
        "adhan-et-acte-de-priere" -> fatawaTagIcon(33)
        "coran-recitation-exegese" -> fatawaTagIcon(1)
        "delits-et-compensations" -> fatawaTagIcon(9)
        "doctrine-methode-et-predication" -> fatawaTagIcon(43)
        "droits-devoirs-interdictions" -> Icons.Outlined.Balance
        "ethique-vetement-nourriture" -> fatawaTagIcon(47)
        "famille-mariage-divorce-heritage" -> fatawaTagIcon(21)
        "le-jeune" -> fatawaTagIcon(17)
        "purete-rituelle-tahara" -> fatawaTagIcon(12)
        "recherche-et-valeur-du-savoir" -> fatawaTagIcon(42)
        "transactions-et-baux" -> Icons.Outlined.Storefront
        "vie-du-prophete-expeditions" -> fatawaTagIcon(39)
        "zakat-et-dons-charitables" -> fatawaTagIcon(3)
        else ->
            when (ThemeIconKind.forThemeName(theme.name)) {
                ThemeIconKind.Prayer -> fatawaTagIcon(33)
                ThemeIconKind.Fasting -> fatawaTagIcon(17)
                ThemeIconKind.Marriage -> fatawaTagIcon(10)
                ThemeIconKind.Zakat -> fatawaTagIcon(3)
                ThemeIconKind.Creed -> fatawaTagIcon(43)
                ThemeIconKind.Family -> fatawaTagIcon(21)
                ThemeIconKind.Commerce -> Icons.Outlined.Storefront
                ThemeIconKind.Purification -> fatawaTagIcon(12)
                ThemeIconKind.Work -> Icons.Outlined.Work
                ThemeIconKind.Book -> Icons.Outlined.AutoStories
            }
    }

fun categoryIcon(categoryId: Int?): ImageVector = categoryIcons[categoryId] ?: Icons.Outlined.Headphones
