package com.example.lockedindungeon.utils.nfc

import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.nfc.tech.NdefFormatable
import android.util.Log
import java.io.IOException

sealed interface WriteTagResult {
    data object Success : WriteTagResult
    data object NotWritable : WriteTagResult
    data class TooLarge(val requiredBytes: Int, val maxBytes: Int) : WriteTagResult
    data object Error : WriteTagResult
}

fun writeToTag(tag: Tag, text: String): WriteTagResult {
    val logTag : String = "writeToTag"
    val message = NdefMessage(arrayOf(NdefRecord.createTextRecord("en", text)))
    val messageSize = message.toByteArray().size
    val ndef = Ndef.get(tag)

    return if (ndef != null) {
        try {
            ndef.connect()
            if (!ndef.isWritable) return WriteTagResult.NotWritable
            if (ndef.maxSize < messageSize) {
                return WriteTagResult.TooLarge(requiredBytes = messageSize, maxBytes = ndef.maxSize)
            }
            ndef.writeNdefMessage(message)
            WriteTagResult.Success
        } catch (e: IOException) {
            Log.e(logTag, "IOException : ${e.message}")
            WriteTagResult.Error
        } catch(e : Exception){
            Log.e(logTag, "Exception : ${e.message}")
            WriteTagResult.Error
        }finally {
            runCatching { ndef.close() }
        }
    } else {
        val formatable = NdefFormatable.get(tag)
        if (formatable != null) {
            try {
                formatable.connect()
                formatable.format(message)
                WriteTagResult.Success
            } catch (e: IOException) {
                Log.e(logTag, "IOException : ${e.message}")
                WriteTagResult.Error
            } catch(e : Exception){
                Log.e(logTag, "Exception : ${e.message}")
                WriteTagResult.Error
            } finally {
                runCatching { formatable.close() }
            }
        } else WriteTagResult.Error
    }
}