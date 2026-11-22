//package com.example.lockedindungeon.utils.network
//
//import com.example.lockedindungeon.data.model.ApiResult
//import kotlinx.coroutines.CancellationException
//
//suspend fun <T> safecall(method : suspend ()-> T) : ApiResult<T>{
//    try{
//        method()
//    }catch (e : CancellationException){
//        throw  e
//    }catch (e : Exception){
//        return ApiResult.Error("Failed to call API : ${e.message}")
//    }
//}