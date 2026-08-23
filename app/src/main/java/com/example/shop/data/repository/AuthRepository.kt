package com.example.shop.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest

data class AuthResult(val userType: String, val mobile: String)

class AuthRepository : BaseRepository() {
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()

    fun authEmail(mobile: String): String = "${mobile.trim()}@shop.app"

    private fun getFirebaseAuthPassword(mobile: String): String {
        val salt = "Shop9RefactoredSecureSalt123!"
        return "${mobile.trim()}_$salt"
    }

    private fun hashPassword(password: String): String {
        val bytes = password.trim().toByteArray()
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest(bytes)
        return digest.fold("") { str, it -> str + "%02x".format(it) }
    }

    suspend fun signIn(mobile: String, password: String): Result<AuthResult> {
        val cleanMobile = mobile.trim()
        val cleanPass = password.trim()
        val email = authEmail(cleanMobile)
        val hashedInput = hashPassword(cleanPass)

        return try {
            val doc = db.collection("users").document(cleanMobile).get().await()
            if (!doc.exists()) {
                return Result.failure(Exception("User not found"))
            }

            val legacyPassword = doc.getString("password")
            if (legacyPassword != null) {
                // Legacy user migration check
                if (legacyPassword != cleanPass) {
                    return Result.failure(Exception("Incorrect password"))
                }
                
                val firebaseAuthPass = getFirebaseAuthPassword(cleanMobile)
                try {
                    auth.createUserWithEmailAndPassword(email, firebaseAuthPass).await()
                } catch (e: FirebaseAuthUserCollisionException) {
                    // Auth account already exists, try to sign in
                    auth.signInWithEmailAndPassword(email, firebaseAuthPass).await()
                }
                
                // Migrate Firestore record
                db.collection("users").document(cleanMobile).update(
                    mapOf(
                        "passwordHash" to hashedInput,
                        "password" to FieldValue.delete()
                    )
                ).await()
            } else {
                // Hashed password check
                val storedHash = doc.getString("passwordHash")
                if (storedHash != hashedInput) {
                    return Result.failure(Exception("Incorrect password"))
                }
            }

            // Perform Auth Sign In
            val firebaseAuthPass = getFirebaseAuthPassword(cleanMobile)
            auth.signInWithEmailAndPassword(email, firebaseAuthPass).await()
            
            val userType = doc.getString("userType") ?: "Customer"
            Result.success(AuthResult(userType, cleanMobile))
        } catch (e: Exception) {
            handleAuthException(e)
        }
    }

    suspend fun signUp(
        mobile: String,
        password: String,
        dateOfBirth: String,
        userType: String
    ): Result<AuthResult> {
        val cleanMobile = mobile.trim()
        val cleanPass = password.trim()
        val email = authEmail(cleanMobile)
        val hashedPassword = hashPassword(cleanPass)

        if (cleanMobile.length != 10 || !cleanMobile.all { it.isDigit() }) {
            return Result.failure(Exception("Invalid mobile number format. Must be 10 digits."))
        }
        if (cleanPass.length < 6) {
            return Result.failure(Exception("Password must be at least 6 characters."))
        }
        if (dateOfBirth.isBlank()) {
            return Result.failure(Exception("Date of birth is required."))
        }

        return try {
            val existing = db.collection("users").document(cleanMobile).get().await()
            if (existing.exists()) {
                return Result.failure(Exception("Number already registered"))
            }

            val firebaseAuthPass = getFirebaseAuthPassword(cleanMobile)
            auth.createUserWithEmailAndPassword(email, firebaseAuthPass).await()

            db.collection("users").document(cleanMobile).set(
                mapOf(
                    "mobile" to cleanMobile,
                    "dob" to dateOfBirth,
                    "userType" to userType,
                    "passwordHash" to hashedPassword
                )
            ).await()

            Result.success(AuthResult(userType, cleanMobile))
        } catch (e: Exception) {
            // Rollback Auth user if DB setup fails
            try {
                auth.currentUser?.delete()?.await()
            } catch (_: Exception) {}
            auth.signOut()
            handleAuthException(e)
        }
    }

    suspend fun verifyIdentity(mobile: String, dateOfBirth: String): Result<Unit> {
        val cleanMobile = mobile.trim()
        return try {
            val doc = db.collection("users").document(cleanMobile).get().await()
            if (doc.exists() && doc.getString("dob") == dateOfBirth) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Mobile or DOB mismatch"))
            }
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "Verification failed"))
        }
    }

    suspend fun resetPassword(mobile: String, newPassword: String): Result<Unit> {
        val cleanMobile = mobile.trim()
        val cleanNewPass = newPassword.trim()
        val hashedNew = hashPassword(cleanNewPass)

        if (cleanNewPass.length < 6) {
            return Result.failure(Exception("Password must be at least 6 characters."))
        }

        return try {
            val doc = db.collection("users").document(cleanMobile).get().await()
            if (!doc.exists()) {
                return Result.failure(Exception("User not found"))
            }

            val email = authEmail(cleanMobile)
            val firebaseAuthPass = getFirebaseAuthPassword(cleanMobile)

            var authUserExists = false
            try {
                auth.signInWithEmailAndPassword(email, firebaseAuthPass).await()
                authUserExists = true
            } catch (_: Exception) {}

            if (!authUserExists) {
                try {
                    auth.createUserWithEmailAndPassword(email, firebaseAuthPass).await()
                } catch (_: Exception) {}
            }

            db.collection("users").document(cleanMobile).update(
                mapOf(
                    "passwordHash" to hashedNew,
                    "password" to FieldValue.delete()
                )
            ).await()

            auth.signOut()
            Result.success(Unit)
        } catch (e: Exception) {
            val msg = e.localizedMessage ?: "Password reset failed"
            if (e is FirebaseAuthException && e.errorCode == "ERROR_OPERATION_NOT_ALLOWED") {
                Result.failure(Exception("Email/Password provider is disabled in Firebase Console. Please enable Email/Password provider in the Firebase Console."))
            } else {
                Result.failure(Exception(msg))
            }
        }
    }

    suspend fun signOut() {
        auth.signOut()
    }

    private fun <T> handleAuthException(e: Exception): Result<T> {
        val message = e.localizedMessage ?: "Authentication failed"
        if (e is FirebaseAuthException) {
            val mapped = when (e.errorCode) {
                "ERROR_OPERATION_NOT_ALLOWED" -> "Email/Password provider is disabled in Firebase Console. Please enable Email/Password provider in the Firebase Console."
                "ERROR_USER_DISABLED" -> "This account has been disabled."
                "ERROR_USER_NOT_FOUND" -> "User not found"
                "ERROR_WRONG_PASSWORD" -> "Incorrect password"
                "ERROR_EMAIL_ALREADY_IN_USE", "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL" -> "Number already registered"
                else -> message
            }
            return Result.failure(Exception(mapped))
        }
        return Result.failure(Exception(message))
    }
}
