package com.example.plantpal.data.remote

import com.google.gson.annotations.SerializedName
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

/** Wikipedia REST API: a short summary of one article, and a search for article titles. */
interface WikipediaApi {
    @GET("api/rest_v1/page/summary/{title}")
    suspend fun getSummary(@Path("title") title: String): WikiSummaryDto

    @GET("w/rest.php/v1/search/page")
    suspend fun searchPages(
        @Query("q") query: String,
        @Query("limit") limit: Int
    ): WikiSearchDto
}

// All fields are nullable with defaults, so a missing field never crashes the parser.
data class WikiSummaryDto(
    @SerializedName("title") val title: String? = null,
    @SerializedName("type") val type: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("extract") val extract: String? = null,
    @SerializedName("content_urls") val contentUrls: ContentUrlsDto? = null
)

data class ContentUrlsDto(
    @SerializedName("desktop") val desktop: PageUrlDto? = null
)

data class PageUrlDto(
    @SerializedName("page") val page: String? = null
)

data class WikiSearchDto(
    @SerializedName("pages") val pages: List<WikiSearchPageDto>? = null
)

data class WikiSearchPageDto(
    @SerializedName("key") val key: String? = null,
    @SerializedName("title") val title: String? = null
)

object WikipediaClient {
    private const val BASE_URL = "https://en.wikipedia.org/"

    val api: WikipediaApi by lazy {
        // Wikipedia asks every client to send a descriptive User-Agent.
        val userAgent = Interceptor { chain ->
            chain.proceed(
                chain.request().newBuilder()
                    .header("User-Agent", "PlantPal/1.0 (Metropolia student project)")
                    .build()
            )
        }
        val client = OkHttpClient.Builder()
            .addInterceptor(userAgent)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()

        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(WikipediaApi::class.java)
    }
}