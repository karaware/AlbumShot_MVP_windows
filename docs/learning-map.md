# AlbumShot 学習マップ

このドキュメントは、AlbumShot を題材に Android アプリ作成を学ぶための全体地図です。

「何が分からないか分からない」状態では、細かいコードより先に、アプリ全体がどの部品で動いているかを見るのが有効です。

## 1. AlbumShot は何をするアプリか

AlbumShot は、Android 端末で写真を撮影し、Google Photos の専用アルバム `AlbumShot` にアップロードするアプリです。

主な流れ:

1. アプリを起動する。
2. Google アカウントに接続する。
3. カメラ権限を許可する。
4. 写真を撮影する。
5. プレビューで確認する。
6. Google Photos に送信する。
7. 初回だけ `AlbumShot` アルバムを作成する。
8. 撮影した写真をそのアルバムに追加する。

## 2. まず見るファイル

最初はこの順番で読むとつながりやすいです。

1. `README.md`
2. `app/build.gradle.kts`
3. `app/src/main/AndroidManifest.xml`
4. `app/src/main/java/dev/albumshot/app/MainActivity.kt`
5. `app/src/main/java/dev/albumshot/app/ui/AlbumShotApp.kt`
6. `app/src/main/java/dev/albumshot/app/AlbumShotViewModel.kt`
7. `app/src/main/java/dev/albumshot/app/data/GooglePhotosClient.kt`
8. `app/src/main/java/dev/albumshot/app/data/AlbumStore.kt`

## 3. ファイル構成の意味

`settings.gradle.kts`

プロジェクト全体の入口です。`app` という Android アプリ module を含むことを Gradle に伝えています。

`build.gradle.kts`

プロジェクト全体で使う Gradle plugin のバージョンを定義しています。

`gradle.properties`

AndroidX を使う設定や Gradle の JVM オプションを置くファイルです。

`app/build.gradle.kts`

Android アプリ本体の設定です。`applicationId`、対応 Android バージョン、Compose、CameraX、Google Sign-In、OkHttp などの依存関係を定義しています。

`app/src/main/AndroidManifest.xml`

Android OS に対して、アプリ名、起動 Activity、必要な権限を宣言するファイルです。AlbumShot では `CAMERA` と `INTERNET` を使います。

`app/src/main/java/dev/albumshot/app/MainActivity.kt`

アプリ起動時に最初に動く Kotlin ファイルです。Google ログインの開始、ログイン結果の受け取り、Compose UI の表示を担当します。

`app/src/main/java/dev/albumshot/app/ui/AlbumShotApp.kt`

画面を作っているファイルです。ログイン画面、権限画面、カメラ画面、プレビュー画面を切り替えています。

`app/src/main/java/dev/albumshot/app/AlbumShotViewModel.kt`

アプリの状態と処理の中心です。ログイン状態、撮影した写真、アップロード状態、エラー表示を管理し、Google Photos へのアップロードも呼び出します。

`app/src/main/java/dev/albumshot/app/data/GooglePhotosClient.kt`

Google Photos API と HTTP 通信するファイルです。アルバム作成、画像アップロード、メディア追加を担当します。

`app/src/main/java/dev/albumshot/app/data/AlbumStore.kt`

作成済みの Google Photos アルバム ID を端末内に保存するファイルです。

## 4. 起動から画面表示まで

アプリは `MainActivity` から始まります。

流れ:

1. Android OS が `AndroidManifest.xml` を見て `MainActivity` を起動する。
2. `MainActivity.onCreate()` が呼ばれる。
3. `GoogleSignIn.getLastSignedInAccount(this)` でログイン済みアカウントを復元する。
4. `setContent { ... }` で Compose の画面表示を開始する。
5. `AlbumShotTheme` が見た目のテーマを適用する。
6. `AlbumShotApp` が現在の状態に応じて画面を選ぶ。

重要な対応:

- Android の入口: `MainActivity`
- Compose の入口: `setContent`
- AlbumShot の画面入口: `AlbumShotApp`

## 5. 画面切り替えの考え方

AlbumShot は画面遷移ライブラリを使わず、状態によって表示する画面を切り替えています。

`AlbumShotApp.kt` の中心はこの判断です。

```kotlin
when {
    uiState.signedInEmail == null -> SignInScreen(...)
    !hasCameraPermission -> PermissionScreen(...)
    uiState.pendingPhoto != null -> PhotoPreviewScreen(...)
    else -> CameraScreen(...)
}
```

意味:

- Google ログインしていなければログイン画面。
- カメラ権限がなければ権限画面。
- 撮影済み写真があればプレビュー画面。
- それ以外はカメラ画面。

この設計では、「今どの画面か」を別の変数で持たず、アプリの状態から画面を決めています。

## 6. 状態管理

AlbumShot の状態は `AlbumShotUiState` にまとまっています。

```kotlin
data class AlbumShotUiState(
    val signedInEmail: String? = null,
    val pendingPhoto: File? = null,
    val uploadState: UploadState = UploadState.Idle,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
)
```

見るポイント:

- `signedInEmail` が `null` なら未ログイン。
- `pendingPhoto` があるなら撮影済み写真がある。
- `uploadState` が `Uploading` なら送信中。
- `statusMessage` は通常メッセージ。
- `errorMessage` はエラーメッセージ。

`ViewModel` はこの状態を更新し、Compose UI は状態を読んで画面を再描画します。

## 7. 撮影の流れ

撮影は `AlbumShotApp.kt` の `CameraScreen`、`CameraPreview`、`takePhoto` で行います。

流れ:

1. `CameraPreview` が CameraX の preview を表示する。
2. 撮影ボタンを押す。
3. `takePhoto()` が一時ファイルを作る。
4. CameraX の `imageCapture.takePicture()` が JPEG を保存する。
5. 保存成功時に `viewModel.onPhotoCaptured(file)` を呼ぶ。
6. `pendingPhoto` にファイルが入る。
7. `AlbumShotApp` が `PhotoPreviewScreen` を表示する。

一時ファイルは `context.cacheDir/albumshot` に作られます。

## 8. プレビューと送信の流れ

撮影後は `PhotoPreviewScreen` が表示されます。

流れ:

1. `pendingPhoto` の JPEG を読み込む。
2. `BitmapFactory.decodeFile()` で画像にする。
3. Compose の `Image` で表示する。
4. `送信` ボタンを押す。
5. `viewModel.uploadPendingPhoto()` を呼ぶ。

`撮り直し` を押すと `viewModel.retakePhoto()` が呼ばれ、一時ファイルを削除してカメラ画面に戻ります。

## 9. Google Photos 送信の流れ

アップロード処理の中心は `AlbumShotViewModel.uploadPendingPhoto()` です。

流れ:

1. Google アカウントと撮影ファイルがあるか確認する。
2. `GoogleAuthUtil.getToken()` で access token を取得する。
3. `AlbumStore` から保存済み `albumId` を読む。
4. `albumId` がなければ `GooglePhotosClient.createAlbum()` で `AlbumShot` アルバムを作る。
5. 作成した `albumId` を `AlbumStore` に保存する。
6. `GooglePhotosClient.uploadMediaBytes()` で JPEG bytes をアップロードし、upload token を取得する。
7. `GooglePhotosClient.createMediaItem()` でアルバムに写真を追加する。
8. 成功したら一時ファイルを削除する。
9. 失敗したら一時ファイルを残し、再送できる状態にする。

Google Photos API は 2 段階です。

- 画像 bytes を送って upload token をもらう。
- upload token を使って media item を作る。

## 10. Google Photos API の役割分担

`GooglePhotosClient.kt` には 3 つの主要メソッドがあります。

`createAlbum`

`https://photoslibrary.googleapis.com/v1/albums` に POST して、`AlbumShot` アルバムを作ります。

`uploadMediaBytes`

`https://photoslibrary.googleapis.com/v1/uploads` に JPEG bytes を POST して、upload token を受け取ります。

`createMediaItem`

`https://photoslibrary.googleapis.com/v1/mediaItems:batchCreate` に POST して、upload token から Google Photos の写真アイテムを作ります。

## 11. なぜ AlbumStore が必要か

Google Photos に毎回 `AlbumShot` アルバムを作ると、同じ名前のアルバムが増えてしまいます。

そのため、初回作成時の `albumId` を端末内に保存します。

保存先:

```kotlin
context.getSharedPreferences("albumshot", Context.MODE_PRIVATE)
```

次回以降は保存済み `albumId` を使って同じアルバムに追加します。

## 12. 権限の考え方

AlbumShot で重要な権限は 2 つです。

`CAMERA`

カメラ撮影に必要です。`AndroidManifest.xml` に宣言し、実行時にもユーザーに許可してもらいます。

`INTERNET`

Google Photos API へ通信するために必要です。これはユーザー確認ダイアログなしで使われます。

Google Photos へのアクセスは Android 権限ではなく、Google OAuth の許可で管理されます。

## 13. ビルドの考え方

Android アプリは Gradle でビルドします。

よく使うコマンド:

```powershell
.\gradlew.bat assembleDebug
```

debug APK を作ります。

```powershell
.\gradlew.bat signingReport
```

Google Cloud の Android OAuth クライアントに登録する debug SHA-1 を確認します。

Windows では `gradle` ではなく、プロジェクト内の `.\gradlew.bat` を使うのが基本です。

## 14. Google Cloud が必要な理由

AlbumShot は Google Photos API を使うため、Google Cloud 側で以下が必要です。

- Photos Library API の有効化。
- OAuth 同意画面。
- Test users。
- Android OAuth クライアント。
- package name と SHA-1 の登録。

Google Cloud 側は「この Android アプリが、この Google アカウントに対して、この scope を要求してよいか」を管理しています。

## 15. 最初の学習テーマ

最初は `MainActivity.kt` と `AlbumShotApp.kt` だけを読むのがおすすめです。

目標:

- Android アプリの入口が分かる。
- Compose の `setContent` が分かる。
- `uiState` によって画面が切り替わることが分かる。

次に読む場所:

- 状態管理を知りたい: `AlbumShotViewModel.kt`
- カメラを知りたい: `CameraScreen`、`CameraPreview`、`takePhoto`
- Google Photos 連携を知りたい: `GooglePhotosClient.kt`
- 保存を知りたい: `AlbumStore.kt`
- ビルドを知りたい: `app/build.gradle.kts`

## 16. 分からなくなった時の対応表

画面がどこで作られているか分からない:

`AlbumShotApp.kt` を見る。

ボタンを押した時に何が起きるか分からない:

ボタンの `onClick` を見る。

画面が切り替わる理由が分からない:

`AlbumShotUiState` の値と `AlbumShotApp` の `when` を見る。

写真ファイルがどこで作られるか分からない:

`takePhoto()` と `createTempPhotoFile()` を見る。

Google Photos に送っている場所が分からない:

`AlbumShotViewModel.uploadPendingPhoto()` から `GooglePhotosClient.kt` を追う。

なぜ同じアルバムに入るのか分からない:

`AlbumStore.kt` を見る。

Google Cloud の設定が分からない:

`docs/google-cloud-setup.md` を見る。

Windows でビルドや実機接続が分からない:

`docs/windows-setup.md` を見る。

## 17. 次に作ると理解が深まる小さな変更

学習用に変更するなら、以下が取り組みやすいです。

- 成功メッセージの文言を変える。
- アルバム名 `AlbumShot` を別の名前に変える。
- 撮影ボタンの表示テキストを変える。
- 送信成功後に自動でカメラ画面へ戻るボタンを追加する。
- カメラ権限拒否後の案内文を改善する。

最初は Google Photos API の大きな変更ではなく、画面表示や文言変更から触ると、Android の構造を壊しにくいです。

