package com.example.materialshortagemanagement

import retrofit2.http.Body
import retrofit2.http.POST

// === validateUser ===
data class UserRequest(
    val deviceid: String,
    val username: String,
    val password: String
)
data class UserResponse(val message: String?)

// === validateBarcode ===
data class ValidateBarcodeRequest(val deviceid: String, val barcode: String)
data class ValidateBarcodeResponse(
    val message: String?,
    val barcode: String?,
    val name: String?,
    val part_number: String?,
    val store_location: String?,
    val threshould: String?,
    val qty_available: String?
)

// === raiseRequest ===
data class RaiseRequestRequest(val key: String, val code: String, val priority: String, val remark: String)
data class RaiseRequestResponse(val message: String?)

// === requestList ===
data class RequestListRequest(val key: String)
data class RequestItem(val alertid: Int, val barcode: String, val acknowledgedby: String?)

// === acknowledged list ===
data class RequestAcknowledgedListRequest(val key: String)
data class AcknowledgedItem(
    val alertid: Int,
    val barcode: String,
    val acknowledgedby: String?,
    val remark: String? // new field returned by your API
)

// === closeRequest ===
data class CloseRequestRequest(val key: String, val alertid: Int, val status: String, val remark: String)
data class CloseRequestResponse(val message: String?)

interface ApiService {
    @POST("api/validateuser/")
    suspend fun validateUser(@Body request: UserRequest): UserResponse

    @POST("api/validatbarcode/")
    suspend fun validateBarcode(@Body request: ValidateBarcodeRequest): ValidateBarcodeResponse

    @POST("api/raiserequest/")
    suspend fun raiseRequest(@Body request: RaiseRequestRequest): RaiseRequestResponse

    @POST("api/requestlist/")
    suspend fun getRequestList(@Body request: RequestListRequest): List<RequestItem>

    @POST("api/request_acknowledged_list/")
    suspend fun getAcknowledgedList(@Body request: RequestAcknowledgedListRequest): List<AcknowledgedItem>

    @POST("api/closerequest/")
    suspend fun closeRequest(@Body request: CloseRequestRequest): CloseRequestResponse
}
