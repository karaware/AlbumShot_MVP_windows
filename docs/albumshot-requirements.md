# AlbumShot 要件定義メモ

作成日: 2026-05-04

## 1. アプリ概要

AlbumShot は、Android 端末で写真を撮影し、撮影後のプレビュー確認を経て、ワンタップで Google Photos の専用アルバム `AlbumShot` へアップロードするカメラアプリ。

既存アルバムへの直接アップロードは公式 API 制約により不可と判断したため、AlbumShot が作成した専用アルバムへアップロードする構成に変更する。

## 2. 対象ユーザー

- 初期対象は開発者本人のみ。
- Google Play 公開や一般ユーザー向け配布は初期スコープ外。
- Google OAuth はテスト公開運用とし、自分の Google アカウントのみをテストユーザーに登録する。

## 3. MVP ユーザー導線

1. ユーザーが AlbumShot を起動する。
2. 初回のみ Google アカウントで認可する。
3. カメラ画面で写真を撮影する。
4. 撮影後、プレビュー画面を表示する。
5. ユーザーが送信ボタンを押す。
6. アプリが Google Photos の専用アルバム `AlbumShot` へ原寸 JPEG をアップロードする。
7. 成功時は一時ファイルを削除し、成功状態を表示する。
8. 失敗時は失敗状態を表示し、ユーザーが手動で再送する。

## 4. Android 実装前提

- アプリ名: AlbumShot
- 対応 OS: Android 12 以上
- 言語: Kotlin
- UI: Jetpack Compose
- カメラ: CameraX
- 表示言語: 日本語のみ
- アップロード画像: CameraX で撮影した原寸 JPEG
- 端末保存: アプリ内一時領域のみ
- 成功後処理: アップロード成功後、一時ファイルを削除
- 再送: 自動再送なし。失敗画面から手動再送
- Google Photos アルバム: 固定名 `AlbumShot`
- Android package name / applicationId: `dev.albumshot.app`

## 5. Google Cloud / OAuth 前提

- Google Cloud プロジェクトを作成する。
- Photos Library API を有効化する。
- OAuth 同意画面は External で作成する。
- Publishing status は Testing のまま運用する。
- Test users に自分の Google アカウントを登録する。
- Android OAuth クライアントを作成し、アプリの package name と SHA-1 を登録する。
- サービスアカウントは使用しない。Google Photos API はユーザー OAuth 前提で扱う。

## 6. 必要 OAuth スコープ候補

Google Photos Library API のアップロードには、以下を使用する。

- `https://www.googleapis.com/auth/photoslibrary.appendonly`

MVP ではアプリ作成メディアの一覧取得や編集は行わないため、以下は使用しない。

- `https://www.googleapis.com/auth/photoslibrary.readonly.appcreateddata`
- `https://www.googleapis.com/auth/photoslibrary.edit.appcreateddata`

アップロード処理は `uploads` endpoint で upload token を取得し、`mediaItems.batchCreate` で `AlbumShot` アルバムへ追加する。

## 7. スコープ外

- Google Play 公開
- 一般ユーザー向け OAuth 検証
- 複数ユーザー運用
- 動画アップロード
- 撮影済み写真の選択アップロード
- 自動バックグラウンド再送
- 画像圧縮・リサイズ設定
- 多言語対応
- 既存 Google Photos アルバムへの直接アップロード

## 8. 実装方針

公式 API で実装可能な構成として、以下を採用する。

1. 初回アップロード時に `albums.create` で `AlbumShot` アルバムを作成する。
2. 作成した `albumId` をローカルに保存する。
3. CameraX で写真を撮影し、アプリ内一時領域に JPEG を保存する。
4. `uploads` endpoint へ JPEG bytes を送って upload token を取得する。
5. `mediaItems.batchCreate` に `albumId` と upload token を渡して Google Photos に追加する。
6. 成功時は一時 JPEG を削除する。
7. 失敗時は一時 JPEG を保持し、手動再送できるようにする。
