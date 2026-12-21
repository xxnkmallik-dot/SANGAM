package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SangamRepository(private val db: FirebaseFirestore) {

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    // --- Real-time Streams ---

    fun observeMyAccount(uid: String): Flow<UserAccount?> = flow {
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserAccount::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeMyProfile(uid: String): Flow<MatrimonyProfile?> = flow {
        val path = "profiles/$uid"
        emitAll(
            db.collection("profiles").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            MatrimonyProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeActiveProfiles(uid: String): Flow<List<MatrimonyProfile>> = flow {
        val path = "profiles"
        emitAll(
            db.collection(path)
                .whereEqualTo("active", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MatrimonyProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeInterests(uid: String): Flow<List<InterestRequest>> = flow {
        val path = "interests"
        emitAll(
            db.collection(path)
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        InterestRequest::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeChats(uid: String): Flow<List<ChatThread>> = flow {
        val path = "chats"
        emitAll(
            db.collection(path)
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatThread::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeMessages(uid: String, chatId: String): Flow<List<ChatMessage>> = flow {
        val path = "chats/$chatId/messages"
        emitAll(
            db.collection("chats").document(chatId).collection("messages")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    private fun logStreamErrorIfActive(
        uid: String,
        error: Throwable,
        op: OperationType,
        path: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: (error as? Exception)
        if (rootError != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(rootError, op, path)
        }
    }

    // --- One-Shot Mutations (Result<T>) ---

    suspend fun ensureUserAccount(email: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "email" to email.take(120),
                    "shortlistedUids" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleShortlist(targetUid: String, currentList: List<String>): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            require(targetUid.isNotBlank() && targetUid != uid) { "Invalid profile to shortlist." }
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val updated = if (currentList.contains(targetUid)) {
                currentList - targetUid
            } else {
                (currentList + targetUid).distinct().take(100)
            }
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "email" to (auth.currentUser?.email ?: "").take(120),
                        "shortlistedUids" to updated,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "shortlistedUids" to updated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveProfile(profile: MatrimonyProfile, isExisting: Boolean): Result<Unit> {
        var docPath = "profiles/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("profiles").document(uid)
            docPath = ref.path

            val cleanName = profile.fullName.trim().take(60)
            require(cleanName.length >= 2) { "Please enter your full name (at least 2 characters)." }
            val cleanAge = profile.age.coerceIn(18, 90)
            val cleanHeight = profile.heightCm.coerceIn(120, 230)
            val cleanPrefMin = profile.prefMinAge.coerceIn(18, 90)
            val cleanPrefMax = profile.prefMaxAge.coerceIn(cleanPrefMin, 90)
            val cleanReligion = profile.religion.trim().ifBlank { "Other" }.take(40)
            val cleanTongue = profile.motherTongue.trim().ifBlank { "English" }.take(40)
            val cleanEducation = profile.education.trim().ifBlank { "Graduate" }.take(80)
            val cleanOccupation = profile.occupation.trim().ifBlank { "Professional" }.take(80)
            val cleanCity = profile.city.trim().ifBlank { "Not specified" }.take(60)
            val cleanState = profile.state.trim().ifBlank { "Not specified" }.take(60)
            val cleanCountry = profile.country.trim().ifBlank { "India" }.take(60)
            val cleanHobbies = profile.hobbies.map { it.trim().take(30) }.filter { it.isNotBlank() }.distinct().take(8)
            val cleanPhoto = if (profile.photoDataUri.length <= 45000 &&
                (profile.photoDataUri.isEmpty() || profile.photoDataUri.startsWith("data:image/jpeg;base64,"))
            ) profile.photoDataUri else ""

            val baseFields = mapOf<String, Any>(
                "fullName" to cleanName,
                "gender" to if (profile.gender in MatrimonyOptions.genders) profile.gender else "Other",
                "lookingFor" to if (profile.lookingFor in MatrimonyOptions.lookingFor) profile.lookingFor else "Any",
                "age" to cleanAge,
                "heightCm" to cleanHeight,
                "maritalStatus" to if (profile.maritalStatus in MatrimonyOptions.maritalStatuses) profile.maritalStatus else "Never Married",
                "religion" to cleanReligion,
                "motherTongue" to cleanTongue,
                "community" to profile.community.trim().take(60),
                "education" to cleanEducation,
                "occupation" to cleanOccupation,
                "annualIncome" to profile.annualIncome.trim().take(40),
                "city" to cleanCity,
                "state" to cleanState,
                "country" to cleanCountry,
                "diet" to if (profile.diet in MatrimonyOptions.diets) profile.diet else "Vegetarian",
                "about" to profile.about.trim().take(500),
                "familyDetails" to profile.familyDetails.trim().take(300),
                "hobbies" to cleanHobbies,
                "photoDataUri" to cleanPhoto,
                "prefMinAge" to cleanPrefMin,
                "prefMaxAge" to cleanPrefMax,
                "prefReligion" to profile.prefReligion.trim().ifBlank { "Any" }.take(40),
                "prefCity" to profile.prefCity.trim().take(60),
                "active" to profile.active,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (isExisting) {
                ref.update(baseFields).await()
            } else {
                val createPayload = baseFields + mapOf(
                    "userId" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                ref.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isExisting) OperationType.UPDATE else OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setProfileVisibility(active: Boolean): Result<Unit> {
        var docPath = "profiles/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("profiles").document(uid)
            docPath = ref.path
            ref.update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMyProfile(): Result<Unit> {
        var docPath = "profiles/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("profiles").document(uid)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun sendInterest(
        fromProfile: MatrimonyProfile,
        toProfile: MatrimonyProfile,
        note: String = ""
    ): Result<Unit> {
        var docPath = "interests"
        return try {
            val uid = requireUserId()
            check(uid == fromProfile.userId) { "Profile owner mismatch." }
            require(toProfile.userId.isNotBlank() && toProfile.userId != uid) { "Invalid recipient profile." }
            val interestId = buildInterestId(uid, toProfile.userId)
            val ref = db.collection("interests").document(interestId)
            docPath = ref.path

            val payload = mapOf(
                "fromUid" to uid,
                "toUid" to toProfile.userId,
                "participantUids" to listOf(uid, toProfile.userId),
                "fromName" to fromProfile.fullName.trim().take(60),
                "toName" to toProfile.fullName.trim().take(60),
                "fromMeta" to fromProfile.shortMeta().take(120),
                "toMeta" to toProfile.shortMeta().take(120),
                "status" to InterestStatus.PENDING.name,
                "note" to note.trim().take(200),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun respondToInterest(
        interest: InterestRequest,
        accept: Boolean
    ): Result<String?> {
        var docPath = "interests/${interest.id}"
        return try {
            val uid = requireUserId()
            require(interest.toUid == uid) { "Only the recipient can respond to this interest." }
            require(interest.id.isNotBlank()) { "Interest ID missing." }

            val interestRef = db.collection("interests").document(interest.id)
            if (!accept) {
                interestRef.update(
                    mapOf(
                        "status" to InterestStatus.DECLINED.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                return Result.success(null)
            }

            // Atomically accept interest AND create chat thread so rules verify getAfter()
            val chatId = buildChatId(interest.fromUid, interest.toUid)
            val chatRef = db.collection("chats").document(chatId)
            docPath = chatRef.path
            val existingChat = chatRef.get().await()

            val batch = db.batch()
            batch.update(
                interestRef,
                mapOf(
                    "status" to InterestStatus.ACCEPTED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (!existingChat.exists()) {
                val sortedPair = listOf(interest.fromUid, interest.toUid).sorted()
                val userA = sortedPair[0]
                val userB = sortedPair[1]
                val nameA = if (userA == interest.fromUid) interest.fromName else interest.toName
                val nameB = if (userB == interest.fromUid) interest.fromName else interest.toName
                val metaA = if (userA == interest.fromUid) interest.fromMeta else interest.toMeta
                val metaB = if (userB == interest.fromUid) interest.fromMeta else interest.toMeta
                batch.set(
                    chatRef,
                    mapOf(
                        "userA" to userA,
                        "userB" to userB,
                        "participantUids" to listOf(userA, userB),
                        "nameA" to nameA.take(60),
                        "nameB" to nameB.take(60),
                        "metaA" to metaA.take(120),
                        "metaB" to metaB.take(120),
                        "lastMessage" to "You matched! Say hello.",
                        "lastSenderUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(chatId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun withdrawInterest(interestId: String): Result<Unit> {
        val docPath = "interests/$interestId"
        return try {
            requireUserId()
            require(interestId.isNotBlank()) { "Interest ID missing." }
            db.collection("interests").document(interestId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        chat: ChatThread,
        text: String
    ): Result<Unit> {
        var docPath = "chats/${chat.id}/messages"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(1000)
            require(cleanText.isNotEmpty()) { "Message cannot be empty." }
            require(chat.id.isNotBlank()) { "Chat thread ID missing." }
            require(uid in chat.participantUids) { "Not a participant in this chat." }

            val chatRef = db.collection("chats").document(chat.id)
            val msgRef = chatRef.collection("messages").document()
            docPath = msgRef.path

            val batch = db.batch()
            batch.set(
                msgRef,
                mapOf(
                    "senderUid" to uid,
                    "participantUids" to chat.participantUids,
                    "text" to cleanText,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                chatRef,
                mapOf(
                    "lastMessage" to cleanText.take(500),
                    "lastSenderUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
