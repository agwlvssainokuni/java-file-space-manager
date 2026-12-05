Web アプリとバッチアプリの両方から使える、**ディレクトリトラバーサル耐性を持ったファイル操作基盤**です。アプリには生の `Path` を扱わせず、「領域」と「領域内の相対パス」の組（`SpacePath`）を通してファイルを操作させます。すべての操作で、対象の実パスが領域の配下にあることを検証します。

- 使い方：[ユーザーガイド](https://github.com/agwlvssainokuni/java-file-space-manager/blob/@TAG@/docs/guide/README.md)
- 仕様：[仕様書](https://github.com/agwlvssainokuni/java-file-space-manager/blob/@TAG@/docs/specification.md)
- 設計判断とその理由：[設計メモ](https://github.com/agwlvssainokuni/java-file-space-manager/blob/@TAG@/docs/design-notes.md)

## 添付ファイル

| ファイル | 中身 | 実行時に必要なもの |
|---|---|---|
| `java-file-space-manager-@VERSION@.jar` | 本体 | Java 25、`org.jspecify:jspecify:1.0.0` |
| `java-file-space-manager-@VERSION@-sources.jar` | 本体のソース（IDE で参照する） | ― |
| `java-file-space-manager-@VERSION@-javadoc.jar` | 本体の Javadoc（IDE で参照する） | ― |
| `java-file-space-manager-@VERSION@-test-fixtures.jar` | 利用側のアプリのテストに入れる ArchUnit のルール（`FileSpaceArchRules`） | 本体、`com.tngtech.archunit:archunit-junit5:1.5.1` |
| `SHA256SUMS` | 上の jar の SHA-256 | ― |

Maven リポジトリには公開していません。jar を直接使うときは、上の「実行時に必要なもの」も依存関係に加えてください。ソースから複合ビルド（`includeBuild`）で取り込む方法は [README](https://github.com/agwlvssainokuni/java-file-space-manager/blob/@TAG@/README.md) にあります。

ダウンロードした jar は、次のように確かめられます。

```bash
sha256sum -c SHA256SUMS
```

このリリースは、Ubuntu・macOS・Windows でビルドとテストを通しています。バージョンが `0.` で始まる間は、公開 API が変わることがあります。
