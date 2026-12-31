package com.phamthang.base.data.wallpaper.remote

import com.phamthang.base.data.wallpaper.model.Wallpaper
import retrofit2.http.GET

interface ApiService {
    @GET("api/APP7_WallpaperLauncher/all")
    suspend fun getAllWallpaper(): List<Wallpaper>
}