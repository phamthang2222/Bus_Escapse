package com.phamthang.base.data.wallpaper

import com.phamthang.base.data.wallpaper.local.WallpaperDao
import com.phamthang.base.data.wallpaper.model.Wallpaper
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class WallpaperRepositoryImpl @Inject constructor(
    private val wallpaperDao: WallpaperDao
) : WallpaperRepository {

    override suspend fun getAllWallpaper(): Flow<List<Wallpaper>> {
       return  wallpaperDao.getAllWallpaper()
    }

    override suspend fun insert(wallpaper: Wallpaper) {
        wallpaperDao.insert(wallpaper)
    }

}