package com.example.data

import android.content.Context
import com.example.R
import com.example.model.CompoundingFrequency
import com.example.model.CurrencyConfig
import com.example.model.InvestmentCategory
import com.example.model.InvestmentPlan
import com.example.model.MonthlyContribution
import com.example.model.UserPreferences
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

class InvestmentRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(expectedUserId: String): String {
    val uid =
      auth.currentUser?.uid
        ?: throw IllegalStateException("Please sign in with Google before saving data.")
    check(uid == expectedUserId) { "Signed-in account changed; refusing cross-user access." }
    return uid
  }

  fun observeInvestments(userId: String): Flow<List<InvestmentPlan>> = flow {
    if (userId.isBlank()) throw IllegalStateException("Invalid user session")
    val path = "users/$userId/investments"
    emitAll(
      db.collection("users")
        .document(userId)
        .collection("investments")
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(
              InvestmentPlan::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            .sortedBy { it.name.lowercase() }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observeContributions(userId: String): Flow<List<MonthlyContribution>> = flow {
    if (userId.isBlank()) throw IllegalStateException("Invalid user session")
    val path = "users/$userId/contributions"
    emitAll(
      db.collection("users")
        .document(userId)
        .collection("contributions")
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(
              MonthlyContribution::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            .sortedWith(
              compareByDescending<MonthlyContribution> { it.yearMonth }
                .thenByDescending { it.contributionDateMillis }
            )
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observePreferences(userId: String): Flow<UserPreferences?> = flow {
    if (userId.isBlank()) throw IllegalStateException("Invalid user session")
    val path = "users/$userId/preferences/settings"
    emitAll(
      db.collection("users")
        .document(userId)
        .collection("preferences")
        .document("settings")
        .snapshots()
        .map { snapshot ->
          if (snapshot.exists()) {
            snapshot.toObject(
              UserPreferences::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
          } else {
            null
          }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, OperationType.GET, path)
          }
          throw error
        }
    )
  }

  suspend fun addInvestment(
    userId: String,
    name: String,
    category: InvestmentCategory,
    monthlyTarget: Double,
    initialPrincipal: Double,
    annualReturnRate: Double,
    dividendYieldRate: Double,
    compoundingFrequency: CompoundingFrequency,
    notes: String,
  ): Result<String> {
    var docPath = "users/$userId/investments"
    return try {
      val uid = requireUserId(userId)
      val cleanName = name.trim()
      require(cleanName.length in 1..60) { "Investment name must be 1 to 60 characters." }
      require(monthlyTarget in 0.0..100_000_000.0) { "Monthly target must be between 0 and 100M." }
      require(initialPrincipal in 0.0..1_000_000_000.0) {
        "Opening balance must be between 0 and 1B."
      }
      require(annualReturnRate in 0.0..100.0) { "Expected return must be between 0% and 100%." }
      require(dividendYieldRate in 0.0..50.0) { "Dividend yield must be between 0% and 50%." }
      val cleanNotes = notes.trim().take(200)

      val docRef = db.collection("users").document(uid).collection("investments").document()
      docPath = docRef.path

      val payload =
        buildMap<String, Any> {
          put("userId", uid)
          put("name", cleanName)
          put("category", category.name)
          put("monthlyTarget", monthlyTarget)
          put("initialPrincipal", initialPrincipal)
          put("annualReturnRate", annualReturnRate)
          put("dividendYieldRate", dividendYieldRate)
          put("compoundingFrequency", compoundingFrequency.name)
          put("archived", false)
          if (cleanNotes.isNotEmpty()) put("notes", cleanNotes)
          put("createdAt", FieldValue.serverTimestamp())
          put("updatedAt", FieldValue.serverTimestamp())
        }

      docRef.set(payload).await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateInvestment(
    userId: String,
    investmentId: String,
    name: String,
    category: InvestmentCategory,
    monthlyTarget: Double,
    initialPrincipal: Double,
    annualReturnRate: Double,
    dividendYieldRate: Double,
    compoundingFrequency: CompoundingFrequency,
    notes: String,
    archived: Boolean = false,
  ): Result<Unit> {
    var docPath = "users/$userId/investments/$investmentId"
    return try {
      val uid = requireUserId(userId)
      require(investmentId.isNotBlank()) { "Investment ID cannot be blank." }
      val cleanName = name.trim()
      require(cleanName.length in 1..60) { "Investment name must be 1 to 60 characters." }
      require(monthlyTarget in 0.0..100_000_000.0) { "Monthly target must be between 0 and 100M." }
      require(initialPrincipal in 0.0..1_000_000_000.0) {
        "Opening balance must be between 0 and 1B."
      }
      require(annualReturnRate in 0.0..100.0) { "Expected return must be between 0% and 100%." }
      require(dividendYieldRate in 0.0..50.0) { "Dividend yield must be between 0% and 50%." }
      val cleanNotes = notes.trim().take(200)

      val docRef =
        db.collection("users").document(uid).collection("investments").document(investmentId)
      docPath = docRef.path

      val updates =
        mapOf(
          "name" to cleanName,
          "category" to category.name,
          "monthlyTarget" to monthlyTarget,
          "initialPrincipal" to initialPrincipal,
          "annualReturnRate" to annualReturnRate,
          "dividendYieldRate" to dividendYieldRate,
          "compoundingFrequency" to compoundingFrequency.name,
          "archived" to archived,
          "notes" to cleanNotes,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      docRef.update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteInvestment(userId: String, investmentId: String): Result<Unit> {
    val docPath = "users/$userId/investments/$investmentId"
    return try {
      val uid = requireUserId(userId)
      require(investmentId.isNotBlank()) { "Investment ID cannot be blank." }
      db.collection("users")
        .document(uid)
        .collection("investments")
        .document(investmentId)
        .delete()
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun addContribution(
    userId: String,
    investment: InvestmentPlan,
    amount: Double,
    yearMonth: String,
    contributionDateMillis: Long = System.currentTimeMillis(),
    notes: String,
  ): Result<String> {
    var docPath = "users/$userId/contributions"
    return try {
      val uid = requireUserId(userId)
      require(investment.id.isNotBlank()) { "Please select an investment plan." }
      require(amount > 0.0 && amount <= 100_000_000.0) {
        "Contribution amount must be greater than 0."
      }
      require(YEAR_MONTH_REGEX.matches(yearMonth)) { "Month must be in YYYY-MM format." }
      require(contributionDateMillis > 0L) { "Please select a valid invested date." }
      val cleanNotes = notes.trim().take(200)

      val docRef = db.collection("users").document(uid).collection("contributions").document()
      docPath = docRef.path

      val payload =
        buildMap<String, Any> {
          put("userId", uid)
          put("investmentId", investment.id)
          put("investmentName", investment.name.take(60))
          put("category", investment.category)
          put("amount", amount)
          put("yearMonth", yearMonth)
          put("contributionDateMillis", contributionDateMillis)
          if (cleanNotes.isNotEmpty()) put("notes", cleanNotes)
          put("createdAt", FieldValue.serverTimestamp())
          put("updatedAt", FieldValue.serverTimestamp())
        }

      docRef.set(payload).await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteContribution(userId: String, contributionId: String): Result<Unit> {
    val docPath = "users/$userId/contributions/$contributionId"
    return try {
      val uid = requireUserId(userId)
      require(contributionId.isNotBlank()) { "Contribution ID cannot be blank." }
      db.collection("users")
        .document(uid)
        .collection("contributions")
        .document(contributionId)
        .delete()
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun savePreferences(
    userId: String,
    currency: CurrencyConfig,
    defaultHorizonYears: Int,
  ): Result<Unit> {
    val docPath = "users/$userId/preferences/settings"
    return try {
      val uid = requireUserId(userId)
      val clampedYears = defaultHorizonYears.coerceIn(1, 50).toLong()
      val docRef =
        db.collection("users")
          .document(uid)
          .collection("preferences")
          .document("settings")

      val snapshot = docRef.get().await()
      if (snapshot.exists()) {
        docRef
          .update(
            mapOf(
              "currencyCode" to currency.code,
              "defaultHorizonYears" to clampedYears,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        docRef
          .set(
            mapOf(
              "userId" to uid,
              "currencyCode" to currency.code,
              "defaultHorizonYears" to clampedYears,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  private companion object {
    val YEAR_MONTH_REGEX = Regex("^[0-9]{4}-(0[1-9]|1[0-2])$")
  }
}
