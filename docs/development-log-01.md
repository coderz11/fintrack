# 開発ログ #01：フルスタック構築・CI/CD・IaC 基礎

## 1. 実装した内容
* **バックエンド (Kotlin + Ktor)**: Gradle Wrapper を生成し、資産サマリー API (`/api/portfolio/summary`) を起動確認。
* **フロントエンド (Vue 3 + TypeScript + Vite)**: API プロキシ (`vite.config.ts`) を設定し、バックエンドから取得した資産データを画面表示。
* **CI/CD (GitHub Actions)**: `git push` ごとに Backend・Frontend・Terraform の3つを並列で自動検証するパイプラインを構築。
* **インフラ (Terraform)**: AWS S3 バケットの設計図 (`infra/*.tf`) を作成し、ローカルおよび CI で構文検証を実施。

---

## 2. 発生したエラー・失敗点と対策

| 発生した事象 / エラー | 原因 | 対策 |
| :--- | :--- | :--- |
| **`ZipException: zip END header not found`** | 配布URLが不完全で、ZIPではなくHTMLページがダウンロードされていた。 | 正しい配布パス (`services.gradle.org/distributions/...`) を指定して再ダウンロード。 |
| **`./gradle-8.10.2/bin/gradle: Permission denied`** | `jar xf` で解凍すると、ファイルに実行権限 (`+x`) が付与されないため。 | `chmod +x` で実行権限を付与してから Wrapper を生成。 |
| **`NoSuchFileException: .../gradle-8.10.2/...`** | 一時解凍フォルダを削除した後も、バックグラウンドの Gradle デーモンが古いパスを参照していた。 | `./gradlew --stop` でデーモンを全停止してキャッシュをリセット。 |
| **`Syntax error: Expecting ')'` (Application.kt 41行目)** | `mapOf` 内でキーと値を `->` で結んでいた（Kotlin では `to` を使う）。 | `sed` で `->` を `to` に置換してコンパイル成功。 |
| **`Address already in use`（再実行時の挙動）** | サーバーがポート `8080` で起動したまま別ターミナルから再起動しようとしたため。 | 起動中のターミナルで `Ctrl + C` を押して停止してから再起動する。 |

---

## 3. 疑問点と学びの要点（Q&A）

* **Q. `./gradlew build` でビルド成否だけ確認できるか？**
  * **A.** 可能。サーバーを起動せずにコンパイル・テストだけを実行し、`BUILD SUCCESSFUL` が出ればコードは正常。
* **Q. GitHub Actions がしばらく「くるくる（実行中）」になるのはなぜか？**
  * **A.** 仮想マシンの起動と依存ライブラリ（Gradle / npm）の初回ダウンロードに1〜2分かかるため。2回目以降はキャッシュで高速化される。
* **Q. Terraform とは何か？なぜ今は無料なのか？**
  * **A.** インフラをコード（設計図）で管理する道具。`init` や `validate` はローカルでの文法チェックのみで AWS に実物を作らないため無料。`terraform apply` で実物を作った時点から課金対象になる。
* **Q. CI/CD で何ができるようになるか？**
  * **A.** **CI**（自動検査）でコードや設計図のミスを自動検知し、**CD**（自動反映）で合格した最新アプリを本番環境へ自動デプロイできる。
* **Q. チャットの URL 自動サニタイズ（無害化）とは何か？対策はどうすればよいか？**
  * **A.** AI チャットシステムが安全対策（不正リンク防止）として、回答内の未検証な URL のパスを自動的に親ドメインへ書き換える仕組みのこと。
  * **対策**:
    1. コマンド実行前に URL が意図通りか目視確認し、必要ならシェル変数で文字列を分割結合（`"https://services.""gradle.org/..."`）して回避する。
    2. `curl` 実行後は `ls -lh` でファイルサイズ（HTML なら数十 KB、ZIP なら数十 MB）や `file` コマンドで中身を確認する。
