# Windows セットアップ手順

この手順は、Windows 端末で AlbumShot を Android Studio からビルドし、実機で動かすためのものです。

## 1. 必要なもの

- Windows PC
- Android Studio
- Android 12 以上の実機
- Google アカウント
- Google Cloud プロジェクト

## 2. Android Studio をインストール

Android Studio をインストールし、初回起動時のセットアップで Android SDK を入れます。

SDK Manager で以下を確認します。

- Android SDK Platform 35
- Android SDK Build-Tools
- Android SDK Platform-Tools
- Android SDK Command-line Tools

## 3. プロジェクトを開く

Android Studio で、このリポジトリのルートフォルダを開きます。

開く場所は `settings.gradle.kts` があるフォルダです。

Android Studio が Gradle Sync を始めるので、完了まで待ちます。

## 4. Gradle Wrapper が無い場合

このリポジトリには `gradlew.bat` がまだ無い場合があります。

Android Studio の Terminal で以下を実行します。

```powershell
gradle wrapper
```

`gradle` コマンドが見つからない場合は、PowerShell で Gradle をインストールします。

```powershell
winget install Gradle.Gradle
```

`winget` でパッケージが見つからない場合は、まず source を更新します。

```powershell
winget source update
winget search gradle
```

それでも見つからない場合は、Gradle を手動インストールします。

1. Gradle 8.10.2 をダウンロードする。
   - https://gradle.org/releases/
   - `binary-only` の `gradle-8.10.2-bin.zip` を選ぶ。
2. ZIP を展開する。
   - 例: `C:\Gradle\gradle-8.10.2`
3. PowerShell で一時的に PATH を通す。

```powershell
$env:Path = "C:\Gradle\gradle-8.10.2\bin;$env:Path"
```

4. Gradle が使えるか確認する。

```powershell
gradle --version
```

この PATH 設定は現在の PowerShell だけに効きます。`gradlew.bat` を作るためだけなら、この一時設定で十分です。

インストール後、Android Studio の Terminal を開き直してから再実行します。

```powershell
gradle wrapper
```

Wrapper 作成後、ビルド確認します。

```powershell
.\gradlew.bat assembleDebug
```

## 5. Debug SHA-1 を確認

Google Cloud の Android OAuth クライアント作成に SHA-1 が必要です。

Android Studio の Terminal で以下を実行します。

```powershell
.\gradlew.bat signingReport
```

出力の `Variant: debug` にある `SHA1` を控えます。

## 6. Google Cloud を設定

Google Cloud Console で以下を設定します。

1. Google Cloud プロジェクトを作成する。
2. Photos Library API を有効化する。
3. OAuth 同意画面を作成する。
4. User type は `External` を選ぶ。
5. Publishing status は `Testing` のままにする。
6. Test users に自分の Google アカウントを追加する。
7. Android OAuth クライアントを作成する。

Android OAuth クライアントには以下を設定します。

- Package name: `dev.albumshot.app`
- SHA-1: `.\gradlew.bat signingReport` で確認した debug SHA1

AlbumShot が使う OAuth scope は以下です。

```text
https://www.googleapis.com/auth/photoslibrary.appendonly
```

## 7. 実機を接続

Android 端末で以下を有効化します。

1. 設定アプリを開く。
2. ビルド番号を複数回タップして開発者向けオプションを有効化する。
3. 開発者向けオプションで USB デバッグを有効化する。
4. USB で PC に接続する。
5. 端末側に表示される USB デバッグ許可を承認する。

端末の通知や設定に `USB の使用` が表示される場合は、`ファイルを転送 / Android Auto` を選ぶと認識が安定しやすいです。

これは USB デバッグ許可そのものではありません。USB デバッグ許可は、別途表示される `USB デバッグを許可しますか？` のダイアログで承認します。

許可ダイアログが出ない場合は、開発者向けオプションで `USB デバッグ認証を取り消す` を実行し、USB ケーブルを抜き差しします。

Android Studio のデバイス一覧に端末が表示されれば準備完了です。

## 8. アプリを起動

Android Studio で Run を押します。

起動後の流れは以下です。

1. Google アカウントに接続する。
2. カメラ権限を許可する。
3. 写真を撮影する。
4. プレビューで確認する。
5. 送信する。
6. Google Photos に `AlbumShot` アルバムが作成され、写真が追加される。

## 9. よくある問題

### Google ログインで失敗する

以下を確認します。

- Google Cloud の Test users に使う Google アカウントを追加したか。
- Android OAuth クライアントの package name が `dev.albumshot.app` か。
- SHA-1 が debug keystore の SHA-1 と一致しているか。
- Photos Library API を有効化したか。

### Gradle Sync に失敗する

以下を確認します。

- Android Studio が最新に近いバージョンか。
- Android SDK Platform 35 が入っているか。
- ネットワーク制限で Gradle dependencies を取得できていない可能性がないか。

### `android.useAndroidX` が有効ではないと言われる

以下のようなエラーが出る場合があります。

```text
Configuration `:app:debugRuntimeClasspath` contains AndroidX dependencies,
but the `android.useAndroidX` property is not enabled
```

プロジェクト root に `gradle.properties` を作成し、以下を入れます。

```properties
android.useAndroidX=true
android.nonTransitiveRClass=true
org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
```

その後、再度ビルドします。

```powershell
.\gradlew.bat assembleDebug
```

### `Inconsistent JVM-target compatibility` が出る

以下のようなエラーが出る場合があります。

```text
Inconsistent JVM-target compatibility detected for tasks
'compileDebugJavaWithJavac' (1.8) and 'compileDebugKotlin' (17)
```

`app/build.gradle.kts` の `android { ... }` 内に Java 17 の設定を追加します。

```kotlin
compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlinOptions {
    jvmTarget = "17"
}
```

このリポジトリ側では修正済みです。Windows 側のプロジェクトにも同じ変更を入れた後、再度ビルドします。

```powershell
.\gradlew.bat assembleDebug
```

### `Could not move temporary workspace` が出る

以下のようなエラーが出る場合があります。

```text
Could not move temporary workspace
C:\Users\<user>\.gradle\caches\9.0.0\transforms\...
to immutable location
```

原因は、Gradle 9 系の cache が壊れている、または Android Gradle Plugin と Gradle 9 系の相性が悪いことです。

このプロジェクトでは Gradle 8.10.2 を使います。

まず Android Studio を完全に閉じます。

PowerShell で Gradle daemon を止めます。

```powershell
gradle --stop
```

Gradle 9 の壊れた cache を削除します。

```powershell
Remove-Item -Recurse -Force "$env:USERPROFILE\.gradle\caches\9.0.0"
```

プロジェクトフォルダへ移動します。

```powershell
cd C:\Users\<user>\Projects\AlbumShot
```

Gradle Wrapper を 8.10.2 指定で作成します。

```powershell
gradle wrapper --gradle-version 8.10.2 --distribution-type bin
```

以後、このプロジェクトでは `gradle` ではなく `.\gradlew.bat` を使います。

Gradle バージョンを確認します。

```powershell
.\gradlew.bat --version
```

`Gradle 8.10.2` と表示されれば OK です。

ビルド確認します。

```powershell
.\gradlew.bat assembleDebug
```

それでも同じエラーが出る場合は、Android Studio を閉じた状態で追加の cache を削除します。

```powershell
Remove-Item -Recurse -Force "$env:USERPROFILE\.gradle\caches\transforms-*"
Remove-Item -Recurse -Force "$env:USERPROFILE\.gradle\caches\modules-2"
```

その後、再度ビルドします。

```powershell
.\gradlew.bat assembleDebug
```

### アップロードに失敗する

以下を確認します。

- 端末がインターネットに接続されているか。
- Google Photos API の OAuth scope が許可されているか。
- Google Photos の空き容量に問題がないか。
