package com.example.data.firestore

import android.content.Context
import com.example.R
import com.example.data.model.BankAccount
import com.example.data.model.InterestEvent
import com.example.data.model.PaymentCard
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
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

private val VALID_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{1,128}$")
private val LAST_FOUR_REGEX = Regex("^[0-9]{4}$")

class LedgerRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(expectedUserId: String? = null): String {
    val uid = auth.currentUser?.uid
      ?: throw IllegalStateException("Please sign in with Google to access your ledger.")
    if (expectedUserId != null) {
      check(uid == expectedUserId) { "Signed-in account changed; action cancelled." }
    }
    return uid
  }

  private fun accountsRef(uid: String) =
    db.collection("users").document(uid).collection("accounts")

  private fun cardsRef(uid: String) =
    db.collection("users").document(uid).collection("cards")

  private fun eventsRef(uid: String) =
    db.collection("users").document(uid).collection("interest_events")

  // --- Real-Time Observations ---

  fun observeAccounts(userId: String): Flow<List<BankAccount>> = flow {
    val uid = requireUserId(userId)
    val path = "users/$uid/accounts"
    emitAll(
      accountsRef(uid)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            BankAccount::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
          ).sortedByDescending { it.balance }
        }
        .catch { error ->
          logStreamErrorIfStillActive(error, uid, OperationType.LIST, path)
          throw error
        }
    )
  }

  fun observeCards(userId: String): Flow<List<PaymentCard>> = flow {
    val uid = requireUserId(userId)
    val path = "users/$uid/cards"
    emitAll(
      cardsRef(uid)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            PaymentCard::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
          ).sortedWith(compareBy<PaymentCard> { it.cardType }.thenByDescending { it.balance })
        }
        .catch { error ->
          logStreamErrorIfStillActive(error, uid, OperationType.LIST, path)
          throw error
        }
    )
  }

  fun observeInterestEvents(userId: String): Flow<List<InterestEvent>> = flow {
    val uid = requireUserId(userId)
    val path = "users/$uid/interest_events"
    emitAll(
      eventsRef(uid)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            InterestEvent::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
          ).sortedByDescending { it.eventDateMillis }
        }
        .catch { error ->
          logStreamErrorIfStillActive(error, uid, OperationType.LIST, path)
          throw error
        }
    )
  }

  private fun logStreamErrorIfStillActive(
    error: Throwable,
    uid: String,
    op: OperationType,
    path: String,
  ) {
    val firestoreError = generateSequence(error) { it.cause }
      .filterIsInstance<FirebaseFirestoreException>()
      .firstOrNull()
    if (firestoreError == null && error is CancellationException) return
    val toLog = firestoreError ?: error
    if (auth.currentUser?.uid == uid) {
      handleFirestoreError(toLog, op, path)
    }
  }

  // --- Bank Account CRUD ---

  suspend fun saveAccount(account: BankAccount): Result<String> {
    val isNew = account.id.isBlank()
    var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/accounts"
    return try {
      val uid = requireUserId()
      val cleanName = account.name.trim().take(80)
      val cleanInstitution = account.institution.trim().take(80)
      val cleanLastFour = account.lastFour.trim()
      val cleanNotes = account.notes.trim().take(300)

      require(cleanName.isNotEmpty()) { "Account name is required." }
      require(cleanInstitution.isNotEmpty()) { "Institution name is required." }
      require(account.balance >= 0.0 && account.balance <= 100_000_000.0) {
        "Balance must be between 0 and 100,000,000."
      }
      require(account.apyRate in 0.0..100.0) { "APY rate must be between 0% and 100%." }
      require(cleanLastFour.isEmpty() || LAST_FOUR_REGEX.matches(cleanLastFour)) {
        "Last 4 digits must be exactly 4 numbers or blank."
      }

      val docRef = if (isNew) {
        accountsRef(uid).document()
      } else {
        require(VALID_ID_REGEX.matches(account.id)) { "Invalid account ID." }
        accountsRef(uid).document(account.id)
      }
      path = docRef.path

      if (isNew) {
        val createPayload = mapOf(
          "userId" to uid,
          "name" to cleanName,
          "institution" to cleanInstitution,
          "accountType" to account.parsedType.name,
          "balance" to account.balance,
          "apyRate" to account.apyRate,
          "interestDirection" to account.parsedDirection.name,
          "compoundingFrequency" to account.parsedCompounding.name,
          "colorTheme" to account.parsedTheme.name,
          "lastFour" to cleanLastFour,
          "notes" to cleanNotes,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        docRef.set(createPayload).await()
      } else {
        val updatePayload = mapOf(
          "name" to cleanName,
          "institution" to cleanInstitution,
          "accountType" to account.parsedType.name,
          "balance" to account.balance,
          "apyRate" to account.apyRate,
          "interestDirection" to account.parsedDirection.name,
          "compoundingFrequency" to account.parsedCompounding.name,
          "colorTheme" to account.parsedTheme.name,
          "lastFour" to cleanLastFour,
          "notes" to cleanNotes,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        docRef.update(updatePayload).await()
      }
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteAccountAndUnlinkCards(
    accountId: String,
    linkedCards: List<PaymentCard>,
  ): Result<Unit> {
    var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/accounts/$accountId"
    return try {
      val uid = requireUserId()
      require(VALID_ID_REGEX.matches(accountId)) { "Invalid account ID." }
      val accountDoc = accountsRef(uid).document(accountId)
      path = accountDoc.path

      val batch = db.batch()
      linkedCards
        .filter { it.linkedAccountId == accountId && VALID_ID_REGEX.matches(it.id) }
        .forEach { card ->
          batch.update(
            cardsRef(uid).document(card.id),
            mapOf(
              "linkedAccountId" to "",
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
        }
      batch.delete(accountDoc)
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  // --- Payment Card CRUD ---

  suspend fun saveCard(card: PaymentCard): Result<String> {
    val isNew = card.id.isBlank()
    var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/cards"
    return try {
      val uid = requireUserId()
      val cleanNickname = card.nickname.trim().take(80)
      val cleanIssuer = card.issuer.trim().take(80)
      val cleanLastFour = card.lastFour.trim()
      val cleanLinkedId = card.linkedAccountId.trim()
      val cleanNotes = card.notes.trim().take(300)

      require(cleanNickname.isNotEmpty()) { "Card nickname is required." }
      require(cleanIssuer.isNotEmpty()) { "Card issuer is required." }
      require(cleanLastFour.isEmpty() || LAST_FOUR_REGEX.matches(cleanLastFour)) {
        "Last 4 digits must be exactly 4 numbers or blank."
      }
      require(cleanLinkedId.isEmpty() || VALID_ID_REGEX.matches(cleanLinkedId)) {
        "Invalid linked account reference."
      }
      require(card.balance in 0.0..100_000_000.0) { "Balance must be non-negative." }
      require(card.creditLimit in 0.0..10_000_000.0) { "Credit limit must be between 0 and 10,000,000." }
      require(card.aprRate in 0.0..100.0) { "APR rate must be between 0% and 100%." }
      require(card.statementCloseDay in 1L..31L) { "Statement close day must be 1–31." }
      require(card.dueDay in 1L..31L) { "Due day must be 1–31." }

      val docRef = if (isNew) {
        cardsRef(uid).document()
      } else {
        require(VALID_ID_REGEX.matches(card.id)) { "Invalid card ID." }
        cardsRef(uid).document(card.id)
      }
      path = docRef.path

      if (isNew) {
        val createPayload = mapOf(
          "userId" to uid,
          "nickname" to cleanNickname,
          "issuer" to cleanIssuer,
          "cardType" to card.parsedCardType.name,
          "network" to card.parsedNetwork.name,
          "lastFour" to cleanLastFour,
          "linkedAccountId" to cleanLinkedId,
          "balance" to card.balance,
          "creditLimit" to card.creditLimit,
          "aprRate" to card.aprRate,
          "interestDirection" to card.parsedDirection.name,
          "statementCloseDay" to card.statementCloseDay,
          "dueDay" to card.dueDay,
          "autopayEnabled" to card.autopayEnabled,
          "colorTheme" to card.parsedTheme.name,
          "notes" to cleanNotes,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        docRef.set(createPayload).await()
      } else {
        val updatePayload = mapOf(
          "nickname" to cleanNickname,
          "issuer" to cleanIssuer,
          "cardType" to card.parsedCardType.name,
          "network" to card.parsedNetwork.name,
          "lastFour" to cleanLastFour,
          "linkedAccountId" to cleanLinkedId,
          "balance" to card.balance,
          "creditLimit" to card.creditLimit,
          "aprRate" to card.aprRate,
          "interestDirection" to card.parsedDirection.name,
          "statementCloseDay" to card.statementCloseDay,
          "dueDay" to card.dueDay,
          "autopayEnabled" to card.autopayEnabled,
          "colorTheme" to card.parsedTheme.name,
          "notes" to cleanNotes,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        docRef.update(updatePayload).await()
      }
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteCard(cardId: String): Result<Unit> {
    var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/cards/$cardId"
    return try {
      val uid = requireUserId()
      require(VALID_ID_REGEX.matches(cardId)) { "Invalid card ID." }
      val docRef = cardsRef(uid).document(cardId)
      path = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  // --- Interest Event CRUD ---

  suspend fun logInterestEvent(event: InterestEvent): Result<String> {
    var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/interest_events"
    return try {
      val uid = requireUserId()
      val cleanTitle = event.title.trim().take(100)
      val cleanTargetId = event.targetId.trim()
      val cleanTargetName = event.targetName.trim().take(80)
      val cleanNotes = event.notes.trim().take(250)

      require(cleanTitle.isNotEmpty()) { "Title is required." }
      require(event.amount > 0.0 && event.amount <= 10_000_000.0) {
        "Amount must be greater than zero."
      }
      require(VALID_ID_REGEX.matches(cleanTargetId)) { "Please select a linked account or card." }
      require(cleanTargetName.isNotEmpty()) { "Target account or card name is required." }
      require(event.rateApplied in 0.0..100.0) { "Rate must be between 0% and 100%." }
      require(event.eventDateMillis > 0L) { "Please pick a valid date." }

      val docRef = eventsRef(uid).document()
      path = docRef.path
      val payload = mapOf(
        "userId" to uid,
        "title" to cleanTitle,
        "amount" to event.amount,
        "direction" to event.parsedDirection.name,
        "targetType" to event.parsedTargetType.name,
        "targetId" to cleanTargetId,
        "targetName" to cleanTargetName,
        "rateApplied" to event.rateApplied,
        "eventDateMillis" to event.eventDateMillis,
        "notes" to cleanNotes,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      docRef.set(payload).await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteInterestEvent(eventId: String): Result<Unit> {
    var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/interest_events/$eventId"
    return try {
      val uid = requireUserId()
      require(VALID_ID_REGEX.matches(eventId)) { "Invalid event ID." }
      val docRef = eventsRef(uid).document(eventId)
      path = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }
}
