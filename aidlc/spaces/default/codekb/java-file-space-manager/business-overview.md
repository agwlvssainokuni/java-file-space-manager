# ビジネス概要

## 目的

`java-file-space-manager` は、Web アプリとバッチアプリの両方から使える、**ディレクトリトラバーサル耐性を持ったファイル操作基盤**（Java ライブラリ、パッケージ `cherry.filespace`）である。GitHub Release でプレリリース（`0.x`、現在 `0.2.0`）として jar を配布している。

アプリには生の `java.nio.file.Path` を扱わせず、「領域（`Space`）」と「領域内の検証済み相対パス」の組である `SpacePath` を通して操作させる。すべての操作で、対象の実パスが領域ルートの実パス配下にあることを検証する。

## 業務上の用語

| 用語 | 意味 |
|---|---|
| 機能ID | アプリの処理（取り込み、帳票、バッチなど）を識別する ID。`ExecutionContext.FUNCTION_ID`（`ScopedValue`）に束縛して渡す。権限の単位 |
| 実行識別名 | 同じ機能ID の実行を区別する名前。`ExecutionContext.RUN_NAME` に束縛する（任意） |
| 基底ディレクトリ | 実在するディレクトリに付けた名前。`app` は必須、SFTP ルートなど連携用は任意個 |
| 機能ID領域（`FunctionSpace`） | 機能ID ごとの永続の領域。同じ機能ID の処理どうしで共用する |
| 一時領域（`TempSpace`） | `FileSpaceManager` が処理ごとに払い出し、`close()` で消す作業場。設定の `@temp` の下に作る |
| 共用領域（`SharedSpace`） | 設定で許可した複数の機能ID が、自分の機能ID領域と同じように使える永続の領域 |
| 実行領域（`RunSpace`） | 機能ID と実行識別名の組ごとの永続の領域。同じ機能ID のバッチを並行に動かすときに実行ごとに分ける |
| 許可ルール（`TransferRule`） | 機能ID どうしの copy / move の許可。向きと操作（COPY / MOVE）を持つ |
| 自領域 | 現在の機能ID の機能ID領域、そのマネージャが払い出した一時領域、現在の機能ID に許可された共用領域、現在の実行の実行領域（実行識別名を束縛していればその実行領域だけ、していなければ機能ID のすべての実行領域） |

## 主な機能

- 自領域での読み書き・一覧・ディレクトリ作成・削除（ストリームとバイト列の両方）
- 領域間の copy / move（自領域どうしは暗黙に許可、他の機能ID の領域とは許可ルールで判定）
- 他の機能ID領域とその実行領域の一覧（許可ルールがある相手だけ）
- 書きかけを見せない確定（copy・`write`・別ファイルシステムの move は一時名 `.filespace-tmp-` を経由）
- 利用側アプリがファイル API を直接使っていないかを検査する ArchUnit ルールの配布（testFixtures）
- Spring Boot（MVC）への組み込みの事例（`examples/spring-boot-sample`）

## 業務の流れ（典型）

- **Web**：リクエストの入口（事例では `FunctionIdFilter`）で URL の接頭辞から機能ID を決めて束縛し、リクエストごとに `FileSpaceManager` を開閉する。
- **バッチ**：処理ごとに機能ID（並行実行なら実行識別名も）を束縛し、`FileSpaceManager` を開閉する。実行識別名を束縛しない振り分け・後処理は、その機能ID のすべての実行領域を扱える。
- **連携**：Web の処理が別の機能ID の実行領域へ入力を送り、結果を受け取る（事例の `/runs/...`）。

## 対象外（現状）

- 認証・認可（機能ID を誰に与えるかは利用側が決める）
- 設定ファイルの読み込み（設定は Java の record で組み立てる。YAML からの組み立ては事例が示す）
- 残骸の掃除、ロック、TOCTOU 対策、`fsync`（既知の限界。code-quality-assessment.md）
- **領域の中身の退避・片付け**：仕様 11 章と `docs/guide/operations.md` は、実行領域の中身の削除・退避を利用側の責務としている。今回の意図（space-backup）は、機能ID領域・実行領域・共用領域の中のファイルを `backup/yyyy-MM-dd_HHmmssSSS/` へ同じ相対パスで移す機能を基盤に足すもので、この線引きを変える。

内部構成は architecture.md、公開 API は api-documentation.md を参照。
