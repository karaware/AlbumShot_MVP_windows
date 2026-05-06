# Google Cloud セットアップ手順

AlbumShot から Google Photos にアップロードするための Google Cloud 設定手順です。

この手順では、本人だけが使う MVP として、OAuth 同意画面を `Testing` のまま運用します。

## 1. 前提

- Google アカウントを持っている。
- AlbumShot の Android package name は `dev.albumshot.app`。
- AlbumShot が使う OAuth scope は以下。

```text
https://www.googleapis.com/auth/photoslibrary.appendonly
```

- Windows 側で debug SHA-1 を確認できる状態になっている。

```powershell
.\gradlew.bat signingReport
```

## 2. Google Cloud Console を開く

ブラウザで Google Cloud Console を開きます。

```text
https://console.cloud.google.com/
```

AlbumShot で使う Google アカウントでログインします。

## 3. Google Cloud プロジェクトを作成

1. 画面上部のプロジェクト選択プルダウンを開く。
2. `NEW PROJECT` または `新しいプロジェクト` を選ぶ。
3. Project name に以下を入力する。

```text
AlbumShot
```

4. Organization は個人アカウントなら `No organization` のままでよい。
5. `Create` を押す。
6. 作成後、画面上部のプロジェクト選択で `AlbumShot` を選ぶ。

## 4. Photos Library API を有効化

1. 左上メニューを開く。
2. `APIs & Services` > `Library` を開く。
3. 検索欄で以下を検索する。

```text
Photos Library API
```

4. `Photos Library API` を開く。
5. `Enable` を押す。

有効化後、`APIs & Services` > `Enabled APIs & services` に `Photos Library API` が表示されれば OK です。

## 5. OAuth 同意画面を作成

1. `APIs & Services` > `OAuth consent screen` を開く。
2. User Type で `External` を選ぶ。
3. `Create` を押す。

### App information

以下を入力します。

```text
App name: AlbumShot
User support email: 自分の Google メールアドレス
```

### App domain

MVP では空欄で進めます。

Google Play 公開や本番 OAuth 検証を行う場合は、後でプライバシーポリシー URL などが必要になります。

### Developer contact information

自分の Google メールアドレスを入力します。

保存して次へ進みます。

## 6. OAuth scope を追加

Scopes の画面で `Add or Remove Scopes` を押します。

一覧に目的の scope が表示されない場合は、手動で以下を追加します。

```text
https://www.googleapis.com/auth/photoslibrary.appendonly
```

追加後、保存して次へ進みます。

この scope は Google Photos へのメディア追加と、アプリ作成アルバムへの追加に使います。

## 7. Test users を追加

Testing 運用では、Test users に登録した Google アカウントだけが AlbumShot を使えます。

1. `Test users` の画面を開く。
2. `Add users` を押す。
3. 自分の Google アカウントを追加する。
4. 保存する。

例:

```text
your-name@gmail.com
```

ここに登録していないアカウントでログインすると、OAuth の途中で失敗します。

## 8. Publishing status を確認

`OAuth consent screen` のトップに戻り、Publishing status を確認します。

MVP では以下の状態で問題ありません。

```text
Publishing status: Testing
```

`Publish app` は押さないでください。

一般公開する場合は、OAuth 検証、プライバシーポリシー、アプリ審査が必要になります。

## 9. Debug SHA-1 を確認

Windows の PowerShell でプロジェクト root に移動します。

```powershell
cd C:\Users\<user>\Projects\02.AlbumShot\20260504_01_AlbumShot
```

以下を実行します。

```powershell
.\gradlew.bat signingReport
```

出力から `Variant: debug` を探します。

以下のような行を控えます。

```text
Variant: debug
Config: debug
Store: C:\Users\<user>\.android\debug.keystore
SHA1: XX:XX:XX:XX:XX:XX:XX:XX:XX:XX:XX:XX:XX:XX:XX:XX:XX:XX:XX:XX
```

Google Cloud に登録するのは `SHA1` の値です。

## 10. Android OAuth クライアントを作成

1. Google Cloud Console で `APIs & Services` > `Credentials` を開く。
2. `Create credentials` を押す。
3. `OAuth client ID` を選ぶ。
4. Application type で `Android` を選ぶ。
5. Name に以下を入力する。

```text
AlbumShot Android Debug
```

6. Package name に以下を入力する。

```text
dev.albumshot.app
```

7. SHA-1 certificate fingerprint に、`signingReport` で確認した debug SHA1 を入力する。
8. `Create` を押す。

作成後、Credentials 一覧に Android OAuth クライアントが表示されれば OK です。

## 11. アプリを実機で確認

Android Studio で実機に Run します。

アプリ起動後、以下を確認します。

1. `Google アカウントに接続` を押す。
2. Test users に登録した Google アカウントを選ぶ。
3. OAuth 同意画面で許可する。
4. カメラ権限を許可する。
5. 写真を撮影する。
6. プレビューで `送信` を押す。
7. Google Photos に `AlbumShot` アルバムが作成される。
8. 撮影した写真が `AlbumShot` アルバムに追加される。

## 12. よくある問題

### `Access blocked` と表示される

以下を確認します。

- OAuth consent screen の Publishing status が `Testing` か。
- Test users にログイン中の Google アカウントを追加したか。
- OAuth 同意画面の設定を保存したか。

### Google ログイン後にアプリへ戻るが、アップロードに失敗する

以下を確認します。

- Photos Library API を有効化したか。
- OAuth scope に `photoslibrary.appendonly` を追加したか。
- Android OAuth クライアントの package name が `dev.albumshot.app` か。
- Android OAuth クライアントの SHA-1 が debug SHA1 と一致しているか。

### SHA-1 を間違えた

Credentials で Android OAuth クライアントを開き、SHA-1 を修正します。

修正後、少し待ってからアプリを再起動します。

### release ビルドでログインできない

debug keystore と release keystore では SHA-1 が違います。

release ビルドを使う場合は、release keystore の SHA-1 を使った Android OAuth クライアントを別途作成します。

MVP では debug ビルドのみを対象にします。

## 13. MVP でやらないこと

- OAuth app の本番公開
- Google Play 公開
- OAuth verification
- プライバシーポリシー URL の用意
- release keystore 用 OAuth クライアント作成
- 既存 Google Photos アルバムへの直接アップロード
