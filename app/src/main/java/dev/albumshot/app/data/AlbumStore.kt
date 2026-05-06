package dev.albumshot.app.data

import android.content.Context

class AlbumStore(context: Context) {
    private val prefs = context.getSharedPreferences("albumshot", Context.MODE_PRIVATE)

    fun getAlbumId(): String? = prefs.getString(KEY_ALBUM_ID, null)

    fun saveAlbumId(albumId: String) {
        prefs.edit().putString(KEY_ALBUM_ID, albumId).apply()
    }

    fun clearAlbumId() {
        prefs.edit().remove(KEY_ALBUM_ID).apply()
    }

    private companion object {
        const val KEY_ALBUM_ID = "album_id"
    }
}

