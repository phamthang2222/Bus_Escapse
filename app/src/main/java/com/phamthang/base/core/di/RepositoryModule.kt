package com.phamthang.base.core.di

import com.phamthang.base.data.game.GameRepositoryImpl
import com.phamthang.base.data.profile.ProfileRepositoryImpl
import com.phamthang.base.data.skin.MapSkinRepositoryImpl
import com.phamthang.base.data.skin.SkinRepositoryImpl
import com.phamthang.base.data.wallpaper.WallpaperRepository
import com.phamthang.base.data.wallpaper.WallpaperRepositoryImpl
import com.phamthang.base.domain.game.GameRepository
import com.phamthang.base.domain.profile.ProfileRepository
import com.phamthang.base.domain.skin.MapSkinRepository
import com.phamthang.base.domain.skin.SkinRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindWallpaperRepository(
        wallpaperRepositoryImpl: WallpaperRepositoryImpl
    ): WallpaperRepository

    @Binds
    @Singleton
    abstract fun bindGameRepository(
        gameRepositoryImpl: GameRepositoryImpl
    ): GameRepository

    @Binds
    @Singleton
    abstract fun bindSkinRepository(
        skinRepositoryImpl: SkinRepositoryImpl
    ): SkinRepository

    @Binds
    @Singleton
    abstract fun bindMapSkinRepository(
        mapSkinRepositoryImpl: MapSkinRepositoryImpl
    ): MapSkinRepository

    @Binds
    @Singleton
    abstract fun bindProfileRepository(
        profileRepositoryImpl: ProfileRepositoryImpl
    ): ProfileRepository

}