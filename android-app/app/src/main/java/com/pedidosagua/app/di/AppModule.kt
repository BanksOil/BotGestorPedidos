package com.pedidosagua.app.di

import com.pedidosagua.app.BuildConfig
import com.pedidosagua.app.data.remote.ApiService
import com.pedidosagua.app.data.repository.AuthRepository
import com.pedidosagua.app.data.repository.DevicesRepository
import com.pedidosagua.app.data.repository.FlavorsRepository
import com.pedidosagua.app.data.repository.OrdersRepository
import com.pedidosagua.app.data.repository.PricingRepository
import com.pedidosagua.app.data.repository.UsersRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit
import javax.inject.Singleton
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
        return OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .callTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideApiService(client: OkHttpClient): ApiService {
        return Retrofit.Builder()
            .baseUrl(BuildConfig.BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideAuthRepository(apiService: ApiService) = AuthRepository(apiService)

    @Provides
    @Singleton
    fun provideOrdersRepository(apiService: ApiService) = OrdersRepository(apiService)

    @Provides
    @Singleton
    fun provideFlavorsRepository(apiService: ApiService) = FlavorsRepository(apiService)

    @Provides
    @Singleton
    fun provideDevicesRepository(apiService: ApiService) = DevicesRepository(apiService)

    @Provides
    @Singleton
    fun provideUsersRepository(apiService: ApiService) = UsersRepository(apiService)

    @Provides
    @Singleton
    fun providePricingRepository(apiService: ApiService) = PricingRepository(apiService)
}
