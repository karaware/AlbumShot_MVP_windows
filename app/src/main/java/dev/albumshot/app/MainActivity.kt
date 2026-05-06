package dev.albumshot.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import dev.albumshot.app.data.PHOTOS_APPEND_ONLY_SCOPE
import dev.albumshot.app.ui.AlbumShotApp
import dev.albumshot.app.ui.AlbumShotTheme

class MainActivity : ComponentActivity() {
    private val viewModel: AlbumShotViewModel by viewModels()

    private val googleSignInClient by lazy {
        val options = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(Scope(PHOTOS_APPEND_ONLY_SCOPE))
            .build()
        GoogleSignIn.getClient(this, options)
    }

    private val signInLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        runCatching {
            task.getResult(ApiException::class.java)
        }.onSuccess(viewModel::onSignInSucceeded)
            .onFailure { error ->
                viewModel.onSignInFailed(error.message ?: "Google アカウント接続に失敗しました")
            }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel.restoreAccount(GoogleSignIn.getLastSignedInAccount(this))

        setContent {
            AlbumShotTheme {
                AlbumShotApp(
                    viewModel = viewModel,
                    onStartSignIn = { signInLauncher.launch(googleSignInClient.signInIntent) },
                )
            }
        }
    }
}

