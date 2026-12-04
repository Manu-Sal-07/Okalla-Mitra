package com.example.okalla_mitra.di

import com.example.okalla_mitra.features.auth.data.AuthRepositoryImpl
import com.example.okalla_mitra.features.auth.data.UserRepositoryImpl
import com.example.okalla_mitra.features.auth.domain.AuthRepository
import com.example.okalla_mitra.features.auth.domain.UserRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

import com.example.okalla_mitra.features.profile.data.FarmerRepositoryImpl
import com.example.okalla_mitra.features.profile.data.LabourerRepositoryImpl
import com.example.okalla_mitra.features.profile.domain.FarmerRepository
import com.example.okalla_mitra.features.profile.domain.LabourerRepository
import com.example.okalla_mitra.features.location.LocationService
import com.example.okalla_mitra.features.location.LocationServiceImpl
import com.example.okalla_mitra.features.jobs.domain.JobRepository
import com.example.okalla_mitra.features.jobs.data.JobRepositoryImpl
import com.example.okalla_mitra.features.applications.domain.ApplicationRepository
import com.example.okalla_mitra.features.applications.data.ApplicationRepositoryImpl
import com.example.okalla_mitra.features.notifications.domain.NotificationRepository
import com.example.okalla_mitra.features.notifications.data.NotificationRepositoryImpl
import com.example.okalla_mitra.features.contracts.domain.ContractRepository
import com.example.okalla_mitra.features.contracts.data.ContractRepositoryImpl
import com.example.okalla_mitra.features.payments.domain.PaymentRepository
import com.example.okalla_mitra.features.payments.data.PaymentRepositoryImpl

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(
        authRepositoryImpl: AuthRepositoryImpl
    ): AuthRepository

    @Binds
    @Singleton
    abstract fun bindUserRepository(
        userRepositoryImpl: UserRepositoryImpl
    ): UserRepository

    @Binds
    @Singleton
    abstract fun bindFarmerRepository(
        farmerRepositoryImpl: FarmerRepositoryImpl
    ): FarmerRepository

    @Binds
    @Singleton
    abstract fun bindLabourerRepository(
        labourerRepositoryImpl: LabourerRepositoryImpl
    ): LabourerRepository

    @Binds
    @Singleton
    abstract fun bindLocationService(
        locationServiceImpl: LocationServiceImpl
    ): LocationService

    @Binds
    @Singleton
    abstract fun bindJobRepository(
        jobRepositoryImpl: JobRepositoryImpl
    ): JobRepository

    @Binds
    @Singleton
    abstract fun bindApplicationRepository(
        applicationRepositoryImpl: ApplicationRepositoryImpl
    ): ApplicationRepository

    @Binds
    @Singleton
    abstract fun bindNotificationRepository(
        notificationRepositoryImpl: NotificationRepositoryImpl
    ): NotificationRepository

    @Binds
    @Singleton
    abstract fun bindContractRepository(
        contractRepositoryImpl: ContractRepositoryImpl
    ): ContractRepository

    @Binds
    @Singleton
    abstract fun bindPaymentRepository(
        paymentRepositoryImpl: PaymentRepositoryImpl
    ): PaymentRepository
}

@Module
@InstallIn(SingletonComponent::class)
object FirebaseModule {

    @Provides
    @Singleton
    fun provideFirebaseAuth(): FirebaseAuth = FirebaseAuth.getInstance()

    @Provides
    @Singleton
    fun provideFirebaseFirestore(): FirebaseFirestore = FirebaseFirestore.getInstance()
}
