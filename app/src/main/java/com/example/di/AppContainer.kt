package com.example.di

import android.content.Context
import com.example.data.drive.GoogleDriveApi
import com.example.data.drive.GoogleDriveSyncRepository
import com.example.data.llm.LlmStudioRepository
import com.example.data.local.NodeMindDatabase
import com.example.data.local.PdfStorageHelper
import com.example.data.preferences.SettingsRepository
import com.example.data.repository.KnowledgeRepository
import com.example.data.telegram.TelegramBotApi
import com.example.data.telegram.TelegramSyncRepository
import com.example.notifications.ReminderScheduler
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val database: NodeMindDatabase by lazy {
        NodeMindDatabase.getInstance(appContext)
    }

    val pdfStorageHelper: PdfStorageHelper by lazy {
        PdfStorageHelper(appContext)
    }

    val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(appContext)
    }

    val knowledgeRepository: KnowledgeRepository by lazy {
        KnowledgeRepository(
            dao = database.nodeMindDao(),
            pdfStorageHelper = pdfStorageHelper
        )
    }

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    // No credential-bearing HTTP logging to protect user API keys & OAuth tokens
    val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    val telegramBotApi: TelegramBotApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.telegram.org/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(TelegramBotApi::class.java)
    }

    val telegramSyncRepository: TelegramSyncRepository by lazy {
        TelegramSyncRepository(
            api = telegramBotApi,
            dao = database.nodeMindDao(),
            settingsRepository = settingsRepository,
            moshi = moshi
        )
    }

    val googleDriveApi: GoogleDriveApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://www.googleapis.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GoogleDriveApi::class.java)
    }

    val googleDriveSyncRepository: GoogleDriveSyncRepository by lazy {
        GoogleDriveSyncRepository(
            context = appContext,
            api = googleDriveApi,
            dao = database.nodeMindDao(),
            settingsRepository = settingsRepository
        )
    }

    val llmStudioRepository: LlmStudioRepository by lazy {
        LlmStudioRepository(
            context = appContext,
            okHttpClient = okHttpClient,
            dao = database.nodeMindDao(),
            settingsRepository = settingsRepository
        )
    }

    val reminderScheduler: ReminderScheduler by lazy {
        ReminderScheduler(appContext)
    }
}
