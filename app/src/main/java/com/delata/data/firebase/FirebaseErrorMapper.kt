package com.delata.data.firebase

import com.delata.domain.model.DelataError
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseException

object FirebaseErrorMapper {
    fun fromThrowable(throwable: Throwable): DelataError = when (throwable) {
        is FirebaseNetworkException -> DelataError.NoInternet
        is DatabaseException -> {
            val msg = throwable.message.orEmpty().lowercase()
            when {
                "permission denied" in msg || "permission_denied" in msg -> DelataError.PermissionDenied
                "quota" in msg || "over quota" in msg -> DelataError.QuotaExceeded
                "disconnected" in msg || "network" in msg -> DelataError.NoInternet
                else -> DelataError.Unexpected(throwable.message ?: "Error de base de datos.")
            }
        }
        is FirebaseAuthException -> {
            val code = throwable.errorCode.uppercase()
            when {
                "NETWORK" in code -> DelataError.NoInternet
                "TOO_MANY_REQUESTS" in code || "QUOTA" in code -> DelataError.QuotaExceeded
                "OPERATION_NOT_ALLOWED" in code -> DelataError.Unexpected("Habilita Authentication Anónimo en Firebase Console.")
                else -> DelataError.Unexpected("No se pudo iniciar sesión anónima.")
            }
        }
        else -> {
            val msg = throwable.message.orEmpty().lowercase()
            when {
                "unable to resolve host" in msg || "failed to connect" in msg || "network" in msg ->
                    DelataError.NoInternet
                "permission" in msg -> DelataError.PermissionDenied
                else -> DelataError.Unexpected(throwable.message ?: "Ocurrió un error inesperado.")
            }
        }
    }

    fun fromDatabaseError(error: DatabaseError): DelataError = when (error.code) {
        DatabaseError.PERMISSION_DENIED -> DelataError.PermissionDenied
        DatabaseError.DISCONNECTED, DatabaseError.NETWORK_ERROR -> DelataError.NoInternet
        DatabaseError.EXPIRED_TOKEN, DatabaseError.INVALID_TOKEN -> DelataError.PermissionDenied
        DatabaseError.MAX_RETRIES -> DelataError.Unexpected("Muchos intentos simultáneos. Reintenta.")
        else -> {
            if (error.message.lowercase().contains("quota")) DelataError.QuotaExceeded
            else DelataError.Unexpected(error.message.ifBlank { "Error de sincronización." })
        }
    }
}
