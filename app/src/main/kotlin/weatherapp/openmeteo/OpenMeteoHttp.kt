package weatherapp.openmeteo

import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.coroutines.executeAsync

internal val openMeteoJson = Json { ignoreUnknownKeys = true }

/** @throws IOException if Open-Meteo can't be reached or reports an error. */
internal suspend fun OkHttpClient.getText(url: HttpUrl): String =
    newCall(Request(url)).executeAsync().use { response ->
        if (!response.isSuccessful) throw IOException("Open-Meteo answered ${response.code}")
        withContext(Dispatchers.IO) { response.body.string() }
    }
