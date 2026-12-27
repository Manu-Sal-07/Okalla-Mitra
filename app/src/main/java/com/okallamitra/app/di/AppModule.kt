package com.okallamitra.app.di

import com.okallamitra.app.features.auth.data.AuthRepositoryImpl
import com.okallamitra.app.features.auth.data.UserRepositoryImpl
import com.okallamitra.app.features.auth.domain.AuthRepository
import com.okallamitra.app.features.auth.domain.UserRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

import com.okallamitra.app.features.profile.data.FarmerRepositoryImpl
import com.okallamitra.app.features.profile.data.LabourerRepositoryImpl
import com.okallamitra.app.features.profile.domain.FarmerRepository
import com.okallamitra.app.features.profile.domain.LabourerRepository
import com.okallamitra.app.features.location.LocationService
import com.okallamitra.app.features.location.LocationServiceImpl
import com.okallamitra.app.features.jobs.domain.JobRepository
import com.okallamitra.app.features.jobs.data.JobRepositoryImpl
import com.okallamitra.app.features.applications.domain.ApplicationRepository
import com.okallamitra.app.features.applications.data.ApplicationRepositoryImpl
import com.okallamitra.app.features.notifications.domain.NotificationRepository
import com.okallamitra.app.features.notifications.data.NotificationRepositoryImpl
import com.okallamitra.app.features.contracts.domain.ContractRepository
import com.okallamitra.app.features.contracts.data.ContractRepositoryImpl
import com.okallamitra.app.features.payments.domain.PaymentRepository
import com.okallamitra.app.features.payments.data.PaymentRepositoryImpl
import com.okallamitra.app.features.blocks.data.BlockRepositoryImpl
import com.okallamitra.app.features.blocks.domain.BlockRepository
import com.okallamitra.app.features.reports.data.ReportRepositoryImpl
import com.okallamitra.app.features.reports.domain.ReportRepository
import com.okallamitra.app.features.reviews.data.ReviewRepositoryImpl
import com.okallamitra.app.features.reviews.domain.ReviewRepository

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAccountRepository(
        accountRepositoryImpl: com.okallamitra.app.features.account.data.AccountRepositoryImpl
    ): com.okallamitra.app.features.account.domain.AccountRepository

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

    @Binds
    @Singleton
    abstract fun bindReviewRepository(
        reviewRepositoryImpl: ReviewRepositoryImpl
    ): ReviewRepository

    @Binds
    @Singleton
    abstract fun bindBlockRepository(
        blockRepositoryImpl: BlockRepositoryImpl
    ): BlockRepository

    @Binds
    @Singleton
    abstract fun bindReportRepository(
        reportRepositoryImpl: ReportRepositoryImpl
    ): ReportRepository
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

    // Same region as functions/index.js.
    @Provides
    @Singleton
    fun provideFirebaseFunctions(): FirebaseFunctions = FirebaseFunctions.getInstance("asia-south1")
}
