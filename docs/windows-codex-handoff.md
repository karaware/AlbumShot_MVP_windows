# Windows Codex 引き継ぎ書

作成日: 2026-05-06

## 目的

WSL 上の Codex から、Windows PowerShell 上の Codex に開発環境を移すための引き継ぎメモ。

今後は Android Studio、Gradle、Codex、GitHub 操作を Windows 側に寄せる想定。

## 現在の状態

AlbumShot は、Android で撮影した写真を Google Photos の専用アルバム `AlbumShot` にアップロードする MVP。

実機で以下まで確認済み。

- Debug build 成功。
- Android Studio から実機にインストール成功。
- Google アカウント接続成功。
- CameraX で撮影成功。
- 撮影後プレビュー表示成功。
- Google Photos に `AlbumShot` アルバムが自動作成される。
- 撮影写真が `AlbumShot` アルバムに保存される。
- 機内モードで送信失敗表示になる。
- 通信復帰後、同じ写真を再送できる。
- Google ログインをキャンセルしてもクラッシュしない。
- Google Photos 側で `AlbumShot` アルバムを削除後、再送時に復旧できる。
- 連続で複数枚撮影し、同じ `AlbumShot` アルバムに追加できる。

## 重要な設計判断

- 既存の任意 Google Photos アルバムへの直接アップロードは、現行の公式 Google Photos API では不可。
- MVP では AlbumShot が作成した専用アルバム `AlbumShot` にアップロードする。
- OAuth scope は `https://www.googleapis.com/auth/photoslibrary.appendonly`。
- `applicationId` は `dev.albumshot.app`。
- Android 12 以上を対象にする。
- Kotlin + Jetpack Compose + CameraX 構成。
- Google Play 公開、本番 OAuth 検証、release keystore 対応は未実施。

## Windows 側で使うプロジェクト

Windows 側では、以下のような C ドライブ上のプロジェクトを使う。

```text
C:\Users\<user>\Projects\02.AlbumShot\20260504_01_AlbumShot
```

WSL の `\\wsl$...` 配下を Windows 版 Android Studio で直接開かないこと。権限、ファイル監視、Gradle cache 周りで問題が出やすい。

## WSL 側の公開用コピー

この WSL ワークスペースでは、GitHub アップロード用に `AlbumShot_MVP_windows/` にコードと docs を集約済み。

```text
AlbumShot_MVP_windows/
├─ .gitignore
├─ README.md
├─ app/
├─ build.gradle.kts
├─ docs/
├─ gradle.properties
└─ settings.gradle.kts
```

`docs/` は GitHub 公開対象に含める方針。

注意:

- WSL 側の `AlbumShot_MVP_windows/` には `gradlew.bat` と `gradle/wrapper/` が含まれていない可能性がある。
- Windows 側で生成済みの `gradlew.bat`、`gradlew`、`gradle/wrapper/gradle-wrapper.jar`、`gradle/wrapper/gradle-wrapper.properties` は GitHub に含めるのが通常。
- Windows 側 Codex は、実際に GitHub へ上げる直前に Windows 側プロジェクトのファイル構成を再確認すること。

## Windows 側で最初に確認すること

PowerShell でプロジェクト root に移動する。

```powershell
cd C:\Users\<user>\Projects\02.AlbumShot\20260504_01_AlbumShot
```

Gradle Wrapper があるか確認する。

```powershell
dir .\gradlew.bat
dir .\gradle\wrapper
```

ビルド確認する。

```powershell
.\gradlew.bat assembleDebug
```

SHA-1 が必要な場合は以下。

```powershell
.\gradlew.bat signingReport
```

## GitHub アップロード前のチェック

GitHub に上げる前に、Windows 側プロジェクト root で以下を確認する。

```powershell
git status
dir .\docs
dir .\local.properties
dir .\google-services.json
dir .\*.jks
dir .\*.keystore
```

`docs` は含める方針。`local.properties`、`google-services.json`、keystore 類がある場合は Git に含めない。

`.gitignore` に最低限含めるもの:

```gitignore
.gradle/
build/
**/build/
.idea/
*.iml
local.properties
*.apk
*.aab
*.jks
*.keystore
google-services.json
secrets.properties
credentials.json
service-account*.json
*.log
```

機密情報チェックでは、WSL 側 `AlbumShot_MVP_windows/` 配下に API key、token、client secret、private key、keystore、`google-services.json`、`local.properties` は見つかっていない。

## GitHub 初回 push 手順

GitHub で空の repository を作成してから、Windows 側プロジェクト root で実行する。

```powershell
git init
git add .
git commit -m "Initial AlbumShot MVP"
git branch -M main
git remote add origin https://github.com/<your-user>/<repo-name>.git
git push -u origin main
```

`<your-user>` と `<repo-name>` は実際の GitHub repository に合わせる。

## 既知の軽微な不具合

カメラ権限を拒否した後、アプリ内の権限付与ボタンを再度押しても Android の許可ダイアログが出ない場合がある。

現時点では軽微な不具合として放置方針。

回避策:

1. Android の設定アプリを開く。
2. `アプリ` > `AlbumShot` > `権限` > `カメラ` を開く。
3. `許可` を選ぶ。
4. AlbumShot を起動し直す。

## 既知の警告

ビルド時に `GoogleSignIn` deprecated 警告が出る。

MVP では許容。将来的には Credential Manager または Google Identity Services 系へ移行を検討する。

`LocalLifecycleOwner` deprecated 警告が出る場合がある。

MVP では許容。依存関係更新時に import を `androidx.lifecycle.compose.LocalLifecycleOwner` へ寄せる。

## 関連 docs

- `docs/albumshot-requirements.md`: 要件定義。
- `docs/google-photos-existing-album-feasibility.md`: 既存アルバム連携不可の調査。
- `docs/google-cloud-setup.md`: Google Cloud 設定手順。
- `docs/windows-setup.md`: Windows + Android Studio セットアップ手順。
- `docs/verification.md`: 実機検証結果。
- `docs/learning-map.md`: コード理解用の学習マップ。

## 次にやる可能性が高い作業

- Windows 側に Codex をインストールして、PowerShell からプロジェクト root で起動する。
- Windows 側プロジェクトを GitHub に push する。
- GitHub push 後、改修作業を Windows 側 Codex で継続する。
- 余裕があればカメラ権限拒否後の再試行 UX を直す。
