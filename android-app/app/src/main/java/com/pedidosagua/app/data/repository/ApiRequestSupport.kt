package com.pedidosagua.app.data.repository

import com.google.gson.Gson
import com.pedidosagua.app.data.model.ApiErrorResponse
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import retrofit2.HttpException

private val gson = Gson()
private const val NETWORK_ERROR_MESSAGE =
    "Tu conexion a internet es inestable o no esta disponible. Intenta otra vez o busca una conexion mas estable."

suspend fun <T> executeApiCall(block: suspend () -> T): T {
    return try {
        block()
    } catch (exception: HttpException) {
        throw IllegalStateException(parseHttpError(exception))
    } catch (exception: Exception) {
        throw IllegalStateException(parseUnexpectedError(exception))
    }
}

private fun parseHttpError(exception: HttpException): String {
    val statusCode = exception.code()
    val rawBody = exception.response()?.errorBody()?.string().orEmpty()
    val parsed = runCatching {
        gson.fromJson(rawBody, ApiErrorResponse::class.java)
    }.getOrNull()

    val message = parsed?.message?.takeIf { it.isNotBlank() }
        ?: exception.message()
        ?: "Error del servidor"

    val detail = parsed?.debugMessage?.takeIf { it.isNotBlank() }
    val path = parsed?.path?.takeIf { it.isNotBlank() }
    val timestamp = parsed?.timestamp?.takeIf { it.isNotBlank() }

    return buildString {
        appendLine("Error HTTP $statusCode")
        appendLine("Mensaje: $message")
        if (detail != null) {
            appendLine("Detalle: $detail")
        }
        if (path != null) {
            appendLine("Ruta: $path")
        }
        if (timestamp != null) {
            append("Hora: $timestamp")
        }
    }.trim()
}

private fun parseUnexpectedError(exception: Exception): String {
    return when (exception) {
        is UnknownHostException,
        is ConnectException,
        is SocketTimeoutException -> NETWORK_ERROR_MESSAGE
        is IOException -> NETWORK_ERROR_MESSAGE
        else -> exception.message?.takeIf { it.isNotBlank() }
            ?: "Ocurrio un problema inesperado en la app"
    }
}
