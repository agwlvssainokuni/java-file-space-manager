# Technology Stack — java-file-space-manager

| 分類 | 技術 | 版 | 用途 | 根拠 |
|------|------|----|------|------|
| 言語 | Java | 25（toolchain） | 本体・テスト・事例。`ScopedValue`、sealed、record、パターンマッチの switch を使う | `build.gradle.kts` L30-34 |
| ビルド | Gradle（Wrapper、Kotlin DSL） | 9.9.0 | 本体と事例（事例は自分の Wrapper を持つ） | `gradle/wrapper/gradle-wrapper.properties` L3 |
| null 注釈 | JSpecify | 1.0.0 | `@NullMarked` / `@Nullable`。`api` で利用側にも見せる | `build.gradle.kts` L47 |
| 静的検査 | Error Prone | 2.53.0（plugin `net.ltgt.errorprone` 5.2.0） | 標準チェックを全ソースセットで。`-Xlint:all -Werror` で警告も失敗 | L22、L49、L140-143 |
| 静的検査 | NullAway | 0.14.4 | `compileJava` だけ。`OnlyNullMarked`、`JSpecifyMode` | L50、L62-66、L202-211 |
| アーキテクチャ検査 | ArchUnit（archunit-junit5） | 1.5.1 | testFixtures の `api`。利用側に配るルール | L52 |
| テスト | JUnit Jupiter（BOM） | 5.13.4 | `@Test`、`@ParameterizedTest`、`@TempDir` | L54-56 |
| カバレッジ | JaCoCo | 0.8.16 | HTML / XML の報告。下限なし | L101-122 |
| 書式 | Spotless | 8.12.0 | ライセンスヘッダだけ（整形はしない） | L23、L172-196 |
| 事例のフレームワーク | Spring Boot（BOM、webmvc、test） | 4.2.0 | 事例アプリだけ | `examples/spring-boot-sample/build.gradle.kts` L23、L42-51 |

## 補足

- 本体（main）の実行時の依存は JSpecify だけである（NFR4。`build.gradle.kts` L41-45 のコメント）。共用領域の機能も JDK だけで書く必要がある。
- プロジェクトのバージョンは `0.0.0`（`build.gradle.kts` L28。プロジェクトのルール）。
- CI の設定ファイルはない。品質の検査は `./gradlew build`（`check` に `spotlessCheck` とテストを含む）に集まっている。
- 事例の `build.gradle.kts` は、本体と同じ Error Prone / NullAway / Spotless / JaCoCo の設定を複製している（L54-146）。
