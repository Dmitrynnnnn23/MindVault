package com.example.data.drive

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class DriveFileItem(
    val id: String,
    val name: String,
    val mimeType: String? = null,
    val description: String? = null,
    val modifiedTime: String? = null
)

@JsonClass(generateAdapter = true)
data class DriveFileListResponse(
    val files: List<DriveFileItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class DriveCreateFolderRequest(
    val name: String,
    val mimeType: String = "application/vnd.google-apps.folder",
    val parents: List<String>? = null
)

interface GoogleDriveApi {

    @GET("drive/v3/files")
    suspend fun listFiles(
        @Header("Authorization") authHeader: String,
        @Query("q") query: String,
        @Query("fields") fields: String = "files(id,name,mimeType,description,modifiedTime)",
        @Query("spaces") spaces: String = "drive"
    ): Response<DriveFileListResponse>

    @POST("drive/v3/files")
    suspend fun createFolder(
        @Header("Authorization") authHeader: String,
        @Body request: DriveCreateFolderRequest
    ): Response<DriveFileItem>

    @Multipart
    @POST("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart")
    suspend fun uploadMultipart(
        @Header("Authorization") authHeader: String,
        @Part metadata: MultipartBody.Part,
        @Part media: MultipartBody.Part
    ): Response<DriveFileItem>

    @PATCH("https://www.googleapis.com/upload/drive/v3/files/{fileId}?uploadType=media")
    suspend fun updateMedia(
        @Header("Authorization") authHeader: String,
        @Path("fileId") fileId: String,
        @Body body: RequestBody
    ): Response<DriveFileItem>

    @GET("drive/v3/files/{fileId}?alt=media")
    suspend fun downloadFile(
        @Header("Authorization") authHeader: String,
        @Path("fileId") fileId: String
    ): Response<ResponseBody>
}
