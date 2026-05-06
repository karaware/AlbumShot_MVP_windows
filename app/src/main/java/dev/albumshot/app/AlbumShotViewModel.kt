package dev.albumshot.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import dev.albumshot.app.data.AlbumStore
import dev.albumshot.app.data.GooglePhotosClient
import dev.albumshot.app.data.PHOTOS_APPEND_ONLY_SCOPE
import dev.albumshot.app.data.PhotosApiException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class AlbumShotViewModel(application: Application) : AndroidViewModel(application) {
    private val albumStore = AlbumStore(application)
    private val photosClient = GooglePhotosClient()
    private val _uiState = MutableStateFlow(AlbumShotUiState())

    val uiState: StateFlow<AlbumShotUiState> = _uiState

    private var googleAccount: GoogleSignInAccount? = null

    fun restoreAccount(account: GoogleSignInAccount?) {
        if (account == null) return
        googleAccount = account
        _uiState.update {
            it.copy(
                signedInEmail = account.email,
                statusMessage = "Google アカウントに接続済みです",
            )
        }
    }

    fun onSignInSucceeded(account: GoogleSignInAccount) {
        googleAccount = account
        _uiState.update {
            it.copy(
                signedInEmail = account.email,
                statusMessage = "Google アカウントに接続しました",
                errorMessage = null,
            )
        }
    }

    fun onSignInFailed(message: String) {
        _uiState.update {
            it.copy(errorMessage = message, statusMessage = null)
        }
    }

    fun onPhotoCaptured(file: File) {
        _uiState.update {
            it.copy(
                pendingPhoto = file,
                uploadState = UploadState.Ready,
                statusMessage = "写真を確認してください",
                errorMessage = null,
            )
        }
    }

    fun retakePhoto() {
        _uiState.value.pendingPhoto?.delete()
        _uiState.update {
            it.copy(
                pendingPhoto = null,
                uploadState = UploadState.Idle,
                statusMessage = null,
                errorMessage = null,
            )
        }
    }

    fun uploadPendingPhoto() {
        val account = googleAccount
        val file = _uiState.value.pendingPhoto

        if (account?.account == null) {
            _uiState.update { it.copy(errorMessage = "先に Google アカウントへ接続してください") }
            return
        }
        if (file == null || !file.exists()) {
            _uiState.update { it.copy(errorMessage = "送信する写真がありません") }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    uploadState = UploadState.Uploading,
                    statusMessage = "Google Photos に送信しています",
                    errorMessage = null,
                )
            }

            runCatching {
                val accessToken = withContext(Dispatchers.IO) {
                    GoogleAuthUtil.getToken(
                        getApplication<Application>(),
                        account.account!!,
                        "oauth2:$PHOTOS_APPEND_ONLY_SCOPE",
                    )
                }
                val albumId = albumStore.getAlbumId() ?: photosClient
                    .createAlbum(accessToken, ALBUM_TITLE)
                    .also(albumStore::saveAlbumId)
                val uploadFile = withContext(Dispatchers.IO) {
                    createExifNormalizedJpeg(getApplication(), file)
                }
                try {
                    val uploadToken = photosClient.uploadMediaBytes(accessToken, uploadFile)
                    photosClient.createMediaItem(accessToken, albumId, uploadToken, file.name)
                } finally {
                    uploadFile.delete()
                }
            }.onSuccess {
                file.delete()
                _uiState.update {
                    it.copy(
                        pendingPhoto = null,
                        uploadState = UploadState.Success,
                        statusMessage = "AlbumShot アルバムに追加しました",
                        errorMessage = null,
                    )
                }
            }.onFailure { error ->
                if (error is PhotosApiException && error.httpCode in setOf(400, 404)) {
                    albumStore.clearAlbumId()
                }
                _uiState.update {
                    it.copy(
                        uploadState = UploadState.Failed,
                        statusMessage = null,
                        errorMessage = buildUploadErrorMessage(error),
                    )
                }
            }
        }
    }

    private fun buildUploadErrorMessage(error: Throwable): String {
        if (error is PhotosApiException && error.httpCode in setOf(400, 404)) {
            return "AlbumShot アルバム情報を更新します。もう一度送信してください。"
        }
        return error.message ?: "アップロードに失敗しました"
    }

    companion object {
        const val ALBUM_TITLE = "AlbumShot"
    }
}

data class AlbumShotUiState(
    val signedInEmail: String? = null,
    val pendingPhoto: File? = null,
    val uploadState: UploadState = UploadState.Idle,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
)

enum class UploadState {
    Idle,
    Ready,
    Uploading,
    Success,
    Failed,
}
