# 結合テストの手順

この作業の主な境界は 2 つある。どちらも、自動のテストとして既存のビルドの中で動く。手で準備するものはない。

## 境界 1：基盤の公開 API と、実際のファイルシステム

- 対象：`FileSpaces.initialize` から `FileSpaceManager` の操作までを通して確かめる。モックは使わず、JUnit の `@TempDir` に本物のディレクトリを作る。
- テストのクラス：
  - `SharedSpaceInitTest`：初期化、シンボリックリンクによる実パスの重なりの拒否、ハンドルの取得。
  - `SharedSpaceAccessTest`：functional-spec.md の WF3 の表の各行。
  - `SharedSpaceTransferTest`：WF4 の表の各行。2 つの基底ディレクトリをまたぐ転送を含む。
- 動かし方：

```bash
./gradlew test --offline --tests 'cherry.filespace.SharedSpace*'
```

## 境界 2：事例の HTTP と基盤

- 対象：Spring Boot の `@SpringBootTest` と MockMvc で、Filter での機能ID の束縛から、コントローラ、基盤、例外の変換までを通して確かめる。
- テストのクラス：`SharedSpaceApiIntegrationTest`。確かめることは次のとおり。
  - 許可された側（`/ingest/...`）の読み書きと一覧
  - 許可されていない側（`/report/...`）が 403 になること
  - 未定義の共用領域が 404 になること
  - 本文に実際のパスが出ないこと
- 動かし方：

```bash
examples/spring-boot-sample/gradlew -p examples/spring-boot-sample test --tests 'cherry.filespace.example.SharedSpaceApiIntegrationTest'
```

## 手で確かめる場合（任意）

事例を起動し、事例の README の `curl` の例を実行する。`/ingest/shared/exchange/files/...` は読み書きでき、`/report/shared/exchange/files/...` は 403、`/ingest/shared/unknown/files/...` は 404 になる。
