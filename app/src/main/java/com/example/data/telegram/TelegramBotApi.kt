package com.example.data.telegram

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query
import retrofit2.http.Url

@JsonClass(generateAdapter = true)
data class TelegramApiResponse<T>(
    val ok: Boolean,
    val result: T? = null,
    val description: String? = null,
    @Json(name = "error_code") val errorCode: Int? = null
)

@JsonClass(generateAdapter = true)
data class TelegramUser(
    val id: Long,
    @Json(name = "is_bot") val isBot: Boolean = true,
    @Json(name = "first_name") val firstName: String = "",
    val username: String? = null
)

@JsonClass(generateAdapter = true)
data class TelegramChat(
    val id: Long,
    val type: String = "",
    val title: String? = null,
    val username: String? = null
)

@JsonClass(generateAdapter = true)
data class TelegramChatMember(
    val status: String = "",
    @Json(name = "can_post_messages") val canPostMessages: Boolean? = null,
    @Json(name = "can_send_messages") val canSendMessages: Boolean? = null
)

@JsonClass(generateAdapter = true)
data class TelegramMessage(
    @Json(name = "message_id") val messageId: Long,
    val date: Long = 0L
)

@JsonClass(generateAdapter = true)
data class SendMessageRequest(
    @Json(name = "chat_id") val chatId: String,
    val text: String,
    @Json(name = "parse_mode") val parseMode: String = "HTML",
    @Json(name = "disable_web_page_preview") val disableWebPagePreview: Boolean = true
)

interface TelegramBotApi {

    @GET
    suspend fun getMe(
        @Url fullUrl: String
    ): Response<TelegramApiResponse<TelegramUser>>

    @GET
    suspend fun getChat(
        @Url fullUrl: String,
        @Query("chat_id") chatId: String
    ): Response<TelegramApiResponse<TelegramChat>>

    @GET
    suspend fun getChatMember(
        @Url fullUrl: String,
        @Query("chat_id") chatId: String,
        @Query("user_id") userId: Long
    ): Response<TelegramApiResponse<TelegramChatMember>>

    @POST
    suspend fun sendMessage(
        @Url fullUrl: String,
        @Body request: SendMessageRequest
    ): Response<TelegramApiResponse<TelegramMessage>>
}
