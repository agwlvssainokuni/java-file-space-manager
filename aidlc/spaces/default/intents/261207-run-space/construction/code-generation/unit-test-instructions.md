# テストの実行方法：実行識別名と実行領域

## テストの枠組み

- ライブラリ：JUnit 5（BOM 6.1.3）。Gradle Wrapper の `test` タスクで走る。設定は `build.gradle.kts` にあり、変えない。
- 事例：Spring Boot のテスト（MockMvc と JUnit 5）。事例は独立した Gradle ビルドで、自分の Wrapper を持つ。
- 新しい依存は足さない。

## この作業のテストだけを走らせるコマンド

ワークスペースのルートから、書いたとおりに走らせる。

ライブラリ（設定・初期化・ハンドルと直接操作・転送・並行の分離）：

```bash
./gradlew test --tests 'cherry.filespace.config.RunSpaceConfigTest' --tests 'cherry.filespace.RunSpaceInitTest' --tests 'cherry.filespace.RunSpaceAccessTest' --tests 'cherry.filespace.RunSpaceTransferTest' --tests 'cherry.filespace.RunSpaceIsolationTest'
```

事例（送る・受け取る API と起動時の検査）：

```bash
examples/spring-boot-sample/gradlew -p examples/spring-boot-sample test --tests 'cherry.filespace.example.RunSpaceApiIntegrationTest' --tests 'cherry.filespace.example.StartupValidationTest'
```

計画の Step 1 で、テストクラスがまだないうちは、既存のクラス（例：`--tests 'cherry.filespace.AccessControlTest'`）を指定して、コマンドが走ることを確かめる。

## 期待するカバレッジ

- refactor の計画で、Minimal のテスト戦略：要件ごとに少なくとも 1 つの確かめ、コンポーネントごとに正常系を 1 つ以上。この作業の要件は権限の判定が中心なので、機能設計の WF6 の結果表は全行をテストにする。
- 行カバレッジの下限は、プロジェクトに定めていない（JaCoCo の報告は作るが、下限で失敗させない）。Build and Test が全体のテストで報告を確かめる。下限を足したり変えたりしない。
- 既存のテスト（ライブラリ 320 件、事例のテスト）は、すべて変えずに通す（NFR1）。

## モックと差し替え

- ファイルシステムはモックにしない。既存のテストと同じく `@TempDir` の一時ディレクトリに基底ディレクトリを作り、実際のファイル操作で確かめる。
- 共用領域のテストの `SharedSpaceTestConfigs` と同じく、実行領域のテスト用の構成（機能ID 2 つ以上、同じ機能ID の実行領域 2 つ以上、許可ルール）をテストの補助クラスにまとめる。
- 機能ID と実行識別名は `ScopedValue.where(...)` で束縛して呼ぶ。並行のテストでは、各スレッドの中で束縛する（束縛は別のスレッドへ伝わらない）。
- 事例のテストは、既存の結合テストと同じく、`@SpringBootTest` と MockMvc で、一時ディレクトリを基底ディレクトリにして動かす。

## テストデータ

- テストのファイルは、各テストの中で作る（短い文字列の内容）。テストの間で共有しない。
- 領域外の置き場（`outside`）を作り、拒否の後に領域外と相手の実行領域が変わらないことを確かめる。
