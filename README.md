# AlbumShot

Android で撮影した写真を、Google Photos の専用アルバム `AlbumShot` に送信する MVP です。

## 前提

- Android 12 以上
- Kotlin + Jetpack Compose
- CameraX
- Google Photos Library API
- OAuth scope: `https://www.googleapis.com/auth/photoslibrary.appendonly`
- applicationId: `dev.albumshot.app`

## Google Cloud 設定

詳細は `docs/google-cloud-setup.md` を参照してください。

## 学習用ドキュメント

AlbumShot の構造を学ぶ入口は `docs/learning-map.md` を参照してください。

## 動作

1. Google アカウントに接続する。
2. カメラ権限を許可する。
3. 写真を撮影する。
4. プレビューで確認して送信する。
5. 初回送信時に Google Photos に `AlbumShot` アルバムを作成する。
6. 送信成功後、一時ファイルを削除する。
7. 送信失敗時は写真を保持し、再送できる。

## 検証状況

2026-05-04 時点で、実機から Google Photos の `AlbumShot` アルバム作成と撮影写真の保存まで確認済みです。

詳細は `docs/verification.md` を参照してください。

## 実装メモ

- 既存の任意アルバムへ直接追加する構成は、現行の公式 Google Photos API では実現不可。
- 根拠は `docs/google-photos-existing-album-feasibility.md` に記載。
- `albumId` は SharedPreferences に保存する。
- 自動バックグラウンド再送、動画、既存写真選択、日付別アルバムは MVP 対象外。
