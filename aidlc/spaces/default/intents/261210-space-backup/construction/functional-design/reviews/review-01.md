## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-10T15:19:58Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Minor | aidlc/spaces/default/intents/261210-space-backup/construction/functional-design/functional-spec.md > WF7 の表（拒否と失敗の列）と rules.md > BR8.5 | 表は「途中の失敗は 500」と書くが、事例の ApiExceptionHandler.handleIo は SpaceIoException の原因の型で状態コードを決める（NoSuchFileException は 404、FileAlreadyExistsException は 409、NotDirectoryException は 400）。BR6.3 は原因に失敗した操作の IOException をそのまま付けるので、移している最中に別の主体が項目を消した場合は 404、コピー先に同名があった場合は 409 になり、「途中の失敗は 500」とは限らない。BR6.1・BR6.2 の 409・400 との区別も付かなくなる。 | WF7 の表と BR8.5 に「途中の失敗の状態コードは原因の型で決まる」と書く。または BR6.3 の原因を、IOException の型によらず一定の FileSystemException に包むと決める。結合テストで確かめる状態コードの範囲も合わせる。 | New |
| R-02 | Minor | aidlc/spaces/default/intents/261210-space-backup/construction/functional-design/rules.md > BR3.2 / entities.md > BackupItem.excluded | 「名前が .filespace-tmp- で始まる」の大文字小文字が書かれていない。既存コードの SpacePathSupport.isReservedName は大文字小文字を区別せず、listFiles・copy・move の検査はすべてそれを使う。区別する実装にすると、大文字小文字を区別しないファイルシステム（macOS・Windows。CI の対象）で .FILESPACE-TMP-x が退避されてしまう。 | BR3.2 と BackupItem.excluded に、isReservedName と同じ判定（大文字小文字を区別しない）を使うと明記する。 | New |
| R-03 | Minor | aidlc/spaces/default/intents/261210-space-backup/construction/functional-design/functional-spec.md > WF3 / rules.md > BR2.6 | 通常のファイルのコピーのフォールバックが、コピー後に元を消せず失敗した場合に、退避先と元の両方に同じファイルが残る。BR6.3 は「移した分は戻さない」とだけあり、この半端な状態が失敗の文や運用の説明に出てこない。 | BR2.6 か BR6.3 に、この場合に起こる状態（退避先に写せたが元が残る）を 1 行で書き、運用のガイド（FR9.2）の記述に回す。 | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| sensor-traceability | pass: true（gaps・orphans・invalid なし） | FR1〜FR9 は BR1〜BR8 に対応している。FR9 は後の段階に回す扱いで、記録は整合している。 |
| コードとの突き合わせ | 一致 | isOwn・rootOf・ensureOpen・AtomicMover・copyAtomically・isReservedName・ApiExceptionHandler の対応は実在し、設計が引く形と合う。領域の設定は重ならない前提で、機能ID領域の配下に別の領域が入る構造はない。 |

### Summary

設計は要件 FR1〜FR8 を欠けなく規則にし、既存のコード（自領域の判定、アトミックな移動、予約名、例外の対応）との接続も実物と合う。指摘は、途中の失敗の状態コード、予約名の大文字小文字、コピー後に元を消せない場合の 3 つの Minor で、いずれも実装を妨げない。
