package com.example.lockedindungeon.utils.network

import android.util.Log
import com.example.lockedindungeon.data.model.ApiErrorKind
import com.example.lockedindungeon.data.model.ApiResult
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import retrofit2.Response
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

private const val TAG = "ApiCall"

/**
 * Runs a generated suspend endpoint and turns both failure layers into [ApiResult]:
 *
 * - HTTP level: non 2xx / empty body, mapped by [ApiResult.mapFromResponse].
 * - Transport level: no DNS, connection refused, timeout, TLS, unparsable body. Those are thrown by
 *   the suspend call instead of coming back as a `Response`, so they have to be caught here.
 *
 * [CancellationException] is rethrown on purpose, swallowing it would break coroutine cancellation.
 */
suspend fun <T> apiCall(call : suspend () -> Response<T>) : ApiResult<T> =
    try {
        ApiResult.mapFromResponse(call())
    } catch (e : CancellationException) {
        throw e
    } catch (e : UnknownHostException) {
        logFailure(e)
        ApiResult.Error(ApiErrorKind.NO_CONNECTION, "No internet connection", e)
    } catch (e : ConnectException) {
        logFailure(e)
        ApiResult.Error(ApiErrorKind.NO_CONNECTION, "Cannot reach the server", e)
    } catch (e : SocketTimeoutException) {
        logFailure(e)
        ApiResult.Error(ApiErrorKind.TIMEOUT, "The server took too long to answer", e)
    } catch (e : SSLException) {
        logFailure(e)
        ApiResult.Error(ApiErrorKind.NO_CONNECTION, "Secure connection failed: ${e.message}", e)
    } catch (e : IOException) {
        logFailure(e)
        ApiResult.Error(ApiErrorKind.NO_CONNECTION, "Network error: ${e.message}", e)
    } catch (e : SerializationException) {
        logFailure(e)
        ApiResult.Error(ApiErrorKind.BAD_RESPONSE, "Unexpected response from the server", e)
    } catch (e : Exception) {
        logFailure(e)
        ApiResult.Error(ApiErrorKind.UNKNOWN, "Failed to call API: ${e.message}", e)
    }

private fun logFailure(error : Throwable) {
    Log.e(TAG, "api call failed (${error.javaClass.simpleName})", error)
}
