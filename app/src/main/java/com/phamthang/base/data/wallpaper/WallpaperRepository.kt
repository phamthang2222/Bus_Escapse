package com.phamthang.base.data.wallpaper

import com.phamthang.base.data.wallpaper.model.Wallpaper
import kotlinx.coroutines.flow.Flow

interface  WallpaperRepository{
    suspend fun getAllWallpaper(): Flow<List<Wallpaper>>
    suspend fun insert(wallpaper: Wallpaper)
}