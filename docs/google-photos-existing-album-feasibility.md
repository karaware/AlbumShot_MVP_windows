# Google Photos 既存アルバム連携 実現性調査

作成日: 2026-05-04

## 1. 調査目的

AlbumShot の中心要件である「撮影した写真を Google Photos の既存アルバムへワンタップでアップロード」が、公式 Google Photos API で実現可能か確認する。

## 2. 参照した公式情報

- Google Photos APIs Updates  
  https://developers.google.com/photos/support/updates
- Authorization scopes  
  https://developers.google.com/photos/overview/authorization
- Photos Library API REST reference  
  https://developers.google.com/photos/library/reference/rest
- Upload media guide  
  https://developers.google.com/photos/library/guides/upload-media
- `mediaItems.batchCreate` reference  
  https://developers.google.com/photos/library/reference/rest/v1/mediaItems/batchCreate
- `albums.create` reference  
  https://developers.google.com/photos/library/reference/rest/v1/albums/create

## 3. 現行 API の重要な制約

Google Photos API は 2025-03-31 以降、Library API の用途が「アプリが作成したデータの管理」に寄っている。

公式 Updates では、既存の広いスコープである以下が Library API から削除対象になっている。

- `photoslibrary`
- `photoslibrary.readonly`
- `photoslibrary.sharing`

一方で、残る主要スコープは以下。

- `photoslibrary.appendonly`
- `photoslibrary.readonly.appcreateddata`
- `photoslibrary.edit.appcreateddata`

`photoslibrary.appendonly` は、アップロード、メディアアイテム作成、アルバム作成を許可するが、公式説明では「新規メディアをユーザーのライブラリおよびアプリが作成したアルバムに作成する」用途に限定される。

## 4. 既存アルバムへの直接アップロード可否

結論: `not possible`

少なくとも現行の公式 Library API だけでは、ユーザーが Google Photos アプリなどで事前に作成した任意の既存アルバムを AlbumShot が選択し、そこへ撮影写真を直接追加する要件は満たせない。

理由:

- `albums.list` はアプリが作成したアルバムのみを一覧する仕様になっている。
- `albums.get` もアプリが作成したアルバムが対象。
- `mediaItems.batchCreate` は `albumId` を指定できるが、追加先として扱えるのはアプリが作成したアルバム。
- `albums.batchAddMediaItems` も、アプリが作成したメディアアイテムをアプリが作成したアルバムへ追加するメソッド。
- 既存の全ライブラリや全アルバムへ広くアクセスする旧スコープは、2025-03-31 以降の現行設計では使えない。

## 5. Google Photos Picker API について

Google Photos Picker API は、ユーザーが Google Photos 内の写真を安全に選択し、アプリへ読み取り許可を与えるための API。

AlbumShot の要件は「アプリで撮影した新規写真を Google Photos の既存アルバムへ追加する」ことなので、Picker API では中心要件を満たせない。

Picker API は、既存写真の選択アップロードや読み取り用途の代替にはなり得るが、既存アルバムへの自動追加手段ではない。

## 6. 公式 API で実装可能な近い構成

公式 API に沿って実装する場合、現実的な構成は以下。

1. AlbumShot が `albums.create` で専用アルバムを作成する。
2. CameraX で写真を撮影する。
3. Upload media endpoint に JPEG bytes をアップロードし、upload token を取得する。
4. `mediaItems.batchCreate` に `albumId` と upload token を渡す。
5. AlbumShot が作成したアルバムへ写真を追加する。

この構成なら `photoslibrary.appendonly` の範囲で実装できる。

## 7. 判断

現在の要件「既存アルバムへの直接アップロード」は、公式 Google Photos API では実現不可と判断する。

ユーザーの指定により、不可と確定した場合は代替実装に進まず一旦停止する。そのため、この調査時点では Android アプリ実装には進まない。

## 8. 次に判断が必要なこと

実装を継続する場合は、要件変更が必要。

候補:

- AlbumShot が作成した専用アルバムへアップロードする。
- 日付別に AlbumShot がアルバムを作成する。
- Google Photos アプリ側で既存アルバムへ手動移動する運用にする。

いずれも、当初要件である「既存アルバムへワンタップで直接アップロード」とは異なる。

