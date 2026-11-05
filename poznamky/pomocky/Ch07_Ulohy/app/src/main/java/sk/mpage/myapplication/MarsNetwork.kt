package sk.mpage.myapplication

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.GET

@Serializable
data class MarsPropertyDto(
    val id: String,
    val price: Long,
    val type: String,
    @SerialName("img_src")
    val imgSrc: String
)

interface MarsApiService {
    @GET("realestate")
    suspend fun getProperties(): List<MarsPropertyDto>
}

private const val BASE_URL = "https://android-kotlin-fun-mars-server.appspot.com/"

private val json = Json { 
    ignoreUnknownKeys = true
    coerceInputValues = true
}

private val retrofit = Retrofit.Builder()
    .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
    .baseUrl(BASE_URL)
    .build()

object MarsApi {
    val retrofitService: MarsApiService by lazy {
        retrofit.create(MarsApiService::class.java)
    }
}
