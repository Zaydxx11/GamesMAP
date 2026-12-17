package com.example.data.network

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

object NetworkClient {

  private val moshi: Moshi by lazy {
    Moshi.Builder()
      .addLast(KotlinJsonAdapterFactory())
      .build()
  }

  private val okHttpClient: OkHttpClient by lazy {
    val logging = HttpLoggingInterceptor().apply {
      level = HttpLoggingInterceptor.Level.BASIC
    }
    OkHttpClient.Builder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(20, TimeUnit.SECONDS)
      .addInterceptor { chain ->
        val req = chain.request().newBuilder()
          .header("User-Agent", "GameverseMapsAndroid/1.0")
          .build()
        chain.proceed(req)
      }
      .addInterceptor(logging)
      .build()
  }

  val photonApi: PhotonApi by lazy {
    Retrofit.Builder()
      .baseUrl("https://photon.komoot.io/")
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(PhotonApi::class.java)
  }

  val nominatimApi: NominatimApi by lazy {
    Retrofit.Builder()
      .baseUrl("https://nominatim.openstreetmap.org/")
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(NominatimApi::class.java)
  }

  val osrmApi: OsrmApi by lazy {
    Retrofit.Builder()
      .baseUrl("https://router.project-osrm.org/")
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(OsrmApi::class.java)
  }
}
