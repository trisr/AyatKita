package com.ayatkita.data.api

import com.google.gson.annotations.SerializedName
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface QuranApiService {
    @GET("surat")
    suspend fun getSurahs(): ApiResponse<List<SurahDto>>

    @GET("surat/{surahNumber}")
    suspend fun getSurah(
        @Path("surahNumber") surahNumber: Int
    ): ApiResponse<SurahDetailDto>

    @POST("https://equran.id/api/vector")
    suspend fun searchVector(
        @Body request: VectorSearchRequest
    ): VectorSearchResponse
}

data class VectorSearchRequest(
    val cari: String,
    val batas: Int = 5,
    val tipe: List<String> = listOf("surat"),
    val skorMin: Double = 0.275
)

data class VectorSearchResponse(
    val status: String,
    val cari: String,
    val jumlah: Int,
    val hasil: List<VectorSearchResultDto>
)

data class VectorSearchResultDto(
    val tipe: String,
    val skor: Double,
    val relevansi: String,
    val data: VectorSurahDto
)

data class VectorSurahDto(
    @SerializedName("id_surat") val idSurat: Int,
    val nama: String,
    @SerializedName("nama_arab") val namaArab: String,
    val arti: String,
    @SerializedName("jumlah_ayat") val jumlahAyat: Int,
    @SerializedName("tempat_turun") val tempatTurun: String
)
