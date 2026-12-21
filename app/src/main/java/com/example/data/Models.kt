package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class InterestStatus {
    PENDING,
    ACCEPTED,
    DECLINED;

    companion object {
        fun fromRaw(raw: String?): InterestStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

object MatrimonyOptions {
    val genders = listOf("Female", "Male", "Other")
    val lookingFor = listOf("Male", "Female", "Any")
    val maritalStatuses = listOf("Never Married", "Divorced", "Widowed", "Awaiting Divorce")
    val religions = listOf(
        "Hindu", "Muslim", "Christian", "Sikh", "Jain", "Buddhist",
        "Parsi", "Jewish", "Spiritual", "No Religion", "Other"
    )
    val motherTongues = listOf(
        "Hindi", "English", "Bengali", "Telugu", "Marathi", "Tamil",
        "Urdu", "Gujarati", "Kannada", "Malayalam", "Punjabi", "Odia",
        "Assamese", "Other"
    )
    val diets = listOf("Vegetarian", "Non-Vegetarian", "Vegan", "Eggetarian", "Jain")
    val incomes = listOf(
        "Prefer not to say", "Under 5 LPA", "5-10 LPA", "10-15 LPA",
        "15-25 LPA", "25-50 LPA", "50 LPA+", "International"
    )
    val educationLevels = listOf(
        "B.Tech / B.E.", "M.Tech / M.S.", "MBBS / MD", "MBA / PGDM",
        "B.Com / M.Com / CA", "B.Sc / M.Sc", "B.A / M.A", "LLB / LLM",
        "Ph.D", "Diploma", "Other"
    )
    val hobbySuggestions = listOf(
        "Travel", "Reading", "Music", "Cooking", "Fitness", "Yoga",
        "Photography", "Art", "Movies", "Hiking", "Dancing", "Gardening",
        "Coffee", "Volunteering", "Chess", "Cricket"
    )
    val icebreakers = listOf(
        "Namaste! I enjoyed reading your profile.",
        "Hi! What do your ideal weekends look like?",
        "Lovely to connect! Which book or trip inspired you lately?",
        "Hello! Happy to match with you on Sangam."
    )
}

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val shortlistedUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatrimonyProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val gender: String = "Female",
    val lookingFor: String = "Male",
    val age: Int = 26,
    val heightCm: Int = 165,
    val maritalStatus: String = "Never Married",
    val religion: String = "Hindu",
    val motherTongue: String = "Hindi",
    val community: String = "",
    val education: String = "B.Tech / B.E.",
    val occupation: String = "",
    val annualIncome: String = "",
    val city: String = "",
    val state: String = "",
    val country: String = "India",
    val diet: String = "Vegetarian",
    val about: String = "",
    val familyDetails: String = "",
    val hobbies: List<String> = emptyList(),
    val photoDataUri: String = "",
    val prefMinAge: Int = 23,
    val prefMaxAge: Int = 34,
    val prefReligion: String = "Any",
    val prefCity: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun shortMeta(): String = listOfNotNull(
        "$age yrs",
        city.takeIf { it.isNotBlank() },
        occupation.takeIf { it.isNotBlank() }
    ).joinToString(" • ")

    fun formattedHeight(): String {
        val totalInches = (heightCm / 2.54).toInt()
        val feet = totalInches / 12
        val inches = totalInches % 12
        return "$feet'$inches\" ($heightCm cm)"
    }

    fun completenessPercent(): Int {
        var filled = 0
        val total = 10
        if (fullName.trim().length >= 2) filled++
        if (occupation.isNotBlank()) filled++
        if (education.isNotBlank()) filled++
        if (city.isNotBlank()) filled++
        if (about.isNotBlank()) filled++
        if (familyDetails.isNotBlank()) filled++
        if (community.isNotBlank()) filled++
        if (annualIncome.isNotBlank()) filled++
        if (hobbies.isNotEmpty()) filled++
        if (photoDataUri.isNotBlank()) filled++
        return (filled * 100) / total
    }

    fun compatibilityWith(myProfile: MatrimonyProfile?): Int? {
        if (myProfile == null) return null
        var score = 50
        if (age in myProfile.prefMinAge..myProfile.prefMaxAge) score += 15
        if (myProfile.prefReligion == "Any" || myProfile.prefReligion.equals(religion, true)) score += 10
        if (myProfile.prefCity.isNotBlank() && myProfile.prefCity.equals(city, true)) score += 10
        else if (myProfile.city.equals(city, true) && city.isNotBlank()) score += 8
        if (myProfile.motherTongue.equals(motherTongue, true)) score += 5
        val sharedHobbies = hobbies.intersect(myProfile.hobbies.toSet()).size
        score += (sharedHobbies * 3).coerceAtMost(10)
        return score.coerceIn(50, 98)
    }
}

@Keep
@IgnoreExtraProperties
data class InterestRequest(
    @DocumentId val id: String = "",
    val fromUid: String = "",
    val toUid: String = "",
    val participantUids: List<String> = emptyList(),
    val fromName: String = "",
    val toName: String = "",
    val fromMeta: String = "",
    val toMeta: String = "",
    val status: String = InterestStatus.PENDING.name,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: InterestStatus
        get() = InterestStatus.fromRaw(status)

    fun otherUid(myUid: String): String = if (fromUid == myUid) toUid else fromUid
    fun otherName(myUid: String): String = if (fromUid == myUid) toName else fromName
    fun otherMeta(myUid: String): String = if (fromUid == myUid) toMeta else fromMeta
}

@Keep
@IgnoreExtraProperties
data class ChatThread(
    @DocumentId val id: String = "",
    val userA: String = "",
    val userB: String = "",
    val participantUids: List<String> = emptyList(),
    val nameA: String = "",
    val nameB: String = "",
    val metaA: String = "",
    val metaB: String = "",
    val lastMessage: String = "",
    val lastSenderUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun partnerUid(myUid: String): String = if (userA == myUid) userB else userA
    fun partnerName(myUid: String): String = if (userA == myUid) nameB else nameA
    fun partnerMeta(myUid: String): String = if (userA == myUid) metaB else metaA
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val participantUids: List<String> = emptyList(),
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class PartnerFilter(
    val query: String = "",
    val gender: String = "Any",
    val minAge: Int = 18,
    val maxAge: Int = 60,
    val minHeightCm: Int = 135,
    val maxHeightCm: Int = 215,
    val religion: String = "Any",
    val motherTongue: String = "Any",
    val maritalStatus: String = "Any",
    val diet: String = "Any",
    val cityQuery: String = "",
    val educationQuery: String = ""
) {
    fun activeCount(): Int {
        var count = 0
        if (gender != "Any") count++
        if (minAge > 18 || maxAge < 60) count++
        if (minHeightCm > 135 || maxHeightCm < 215) count++
        if (religion != "Any") count++
        if (motherTongue != "Any") count++
        if (maritalStatus != "Any") count++
        if (diet != "Any") count++
        if (cityQuery.isNotBlank()) count++
        if (educationQuery.isNotBlank()) count++
        return count
    }

    fun matches(profile: MatrimonyProfile): Boolean {
        if (gender != "Any" && !profile.gender.equals(gender, ignoreCase = true)) return false
        if (profile.age !in minAge..maxAge) return false
        if (profile.heightCm !in minHeightCm..maxHeightCm) return false
        if (religion != "Any" && !profile.religion.equals(religion, ignoreCase = true)) return false
        if (motherTongue != "Any" && !profile.motherTongue.equals(motherTongue, ignoreCase = true)) return false
        if (maritalStatus != "Any" && !profile.maritalStatus.equals(maritalStatus, ignoreCase = true)) return false
        if (diet != "Any" && !profile.diet.equals(diet, ignoreCase = true)) return false
        if (cityQuery.isNotBlank()) {
            val cityHit = profile.city.contains(cityQuery, true) ||
                profile.state.contains(cityQuery, true) ||
                profile.country.contains(cityQuery, true)
            if (!cityHit) return false
        }
        if (educationQuery.isNotBlank() && !profile.education.contains(educationQuery, true)) return false
        if (query.isNotBlank()) {
            val q = query.trim()
            val hit = profile.fullName.contains(q, true) ||
                profile.city.contains(q, true) ||
                profile.state.contains(q, true) ||
                profile.occupation.contains(q, true) ||
                profile.education.contains(q, true) ||
                profile.religion.contains(q, true) ||
                profile.community.contains(q, true) ||
                profile.motherTongue.contains(q, true) ||
                profile.about.contains(q, true) ||
                profile.hobbies.any { it.contains(q, true) }
            if (!hit) return false
        }
        return true
    }
}

fun buildChatId(uid1: String, uid2: String): String {
    val pair = listOf(uid1, uid2).sorted()
    return "${pair[0]}_${pair[1]}"
}

fun buildInterestId(fromUid: String, toUid: String): String = "${fromUid}_${toUid}"
