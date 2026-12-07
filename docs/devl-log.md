# FinTrack 開発ログ＆設計メモ 12月7日

## 1. プロジェクト概要と目的
- **テーマ**: 金融・データ解析（マルチ通貨・資産ポートフォリオ分析ダッシュボード）
- **目的**: 複数の通貨・資産を `BigDecimal` で誤差なく集計し、外貨比率や総資産額をリアルタイム可視化する。
- **開発方針**: PCへのインストールゼロ（GitHub Codespaces完結）、CI/CD完全自動化（GitHub Actions + Terraform + AWS）。

## 2. 確定した技術スタック
- **開発環境**: GitHub Codespaces (`ubuntu:22.04` + Java 21, Node.js 20, Terraform, AWS CLI)
- **バックエンド**: Kotlin + Ktor（Scala/sbt から、Java 21 だけで即動く Kotlin/Gradle 構成へ最適化）
- **フロントエンド**: Vue.js 3 + TypeScript
- **インフラ / CI/CD**: Terraform + AWS (S3, CloudFront, ECS Fargate) + GitHub Actions (OIDC認証)

## 3. 今日完了したこと（進捗）
1. GitHub リポジトリの作成と `.devcontainer/devcontainer.json` によるクラウド開発環境の構築（Java 21, Node, Terraform, AWS CLI の導入完了）。
2. バックエンド用フォルダと3つのコアファイルを作成完了：
   - `backend/build.gradle.kts`（Ktor サーバーと JSON シリアライズ設定）
   - `backend/settings.gradle.kts`
   - `backend/src/main/kotlin/com/fintrack/Application.kt`（`/api/portfolio/summary` で資産合計・USD比率を計算するAPI）

## 4. 今日のトラブルシュートと学び

### 教訓1：`.devcontainer.json` のイメージ指定とコミュニティ製 `features` の罠
- **現象**: `Failed to create container.` や `docker pull https://microsoft.com`、コンテナ起動後の `java: command not found`（リカバリモード起動）が発生した。
- **原因**:
  1. 廃止されたサードパーティ製機能（`devcontainers-contrib`）や非対応オプション（`"installSbt": true`）を指定すると、コンテナ構築が途中で失敗する。
  2. チャット画面などからJSONをコピー＆ペーストした際、ドメイン名（`https://microsoft.com`）に自動で `https://` が付与され、Dockerのpullコマンドがエラーになる。
- **解決策**: ベースイメージはシンプルに **`"image": "ubuntu:22.04"`** を指定し、機能（`features`）は公式の `ghcr.io/devcontainers/features/...`（`common-utils`, `java`, `node`, `terraform`, `aws-cli`）のみを使うことで100%安定起動する。

### 教訓2：Scala (`sbt`) から Kotlin (`Gradle`) への戦略的ピボット
- **現象**: `sbt` の導入において、`coursier` のパス未反映や `apt` リポジトリの鍵取得エラーにより `sbt: command not found` が解消しなかった。
- **原因**: 外部パッケージサーバーやGPG鍵の登録に依存するツールは、クラウドコンテナのネットワークやOS更新の影響を受けやすい。
- **解決策**: Java 21 さえあれば追加インストール不要で動く **Kotlin + Gradle Wrapper (`./gradlew`)** に切り替えた。これにより、開発環境でもGitHub Actions（CI/CD）でもまったく同じコマンド・同じバージョンでビルドできる「世界水準の再現性」を確保できた。

### 教訓3：長文コマンドのコピー＆ペースト欠けと `unzip` 不在への対処
- **現象**: 3ファイルを一気に `cat << 'EOF'` で作成しようとした際、最後の `Application.kt` の書き込み途中で貼り付けが途切れた。また、最小構成の `ubuntu:22.04` には `unzip` コマンドが初期導入されていなかった。
- **解決策**:
  1. 複数ファイルを作る際は1ファイルずつ実行するか、実行後に必ず `ls -l` でファイル一覧を確認する。
  2. `zip` ファイルの解凍に `unzip` が使えない場合は、すでに導入済みの Java 21 に標準付属している **`jar xf ファイル名.zip`** を使えば追加インストールなしで確実に解凍できる。

### 教訓4：ヒアドキュメント（`cat << 'EOF'`）は必ず最後の `EOF` までコピー＆ペーストする
- **現象**: 3ファイルをまとめて作成しようとした際、最後の `EOF` までコピー＆ペーストできていなかったため、ターミナルが入力待ちのままになり、`Application.kt` が作成されなかった。
- **原因**: `cat << 'EOF'` は単独行の `EOF` が入力されるまでファイルへの書き込みを完了しない仕組みのため、途中までしか貼り付けないとファイルが生成されない。
- **対策**:
  1. コピー＆ペーストする際は、**必ず最後の `EOF` まで含まれていること**を確認して実行する（途中で止まったら `Ctrl + C` でキャンセルする）。
  2. 実行後は必ず `ls -l` で目的のファイル（`.kt` など）が実際に作成されているか確認する。
  3. `zip` ファイルの解凍は `unzip` がないため、Java 標準の `jar xf ファイル名.zip` を使う。

## 5. 次回やること（Next Steps）
1. `backend` フォルダで Gradle Wrapper を生成し、`./gradlew run` で Kotlin API を起動確認する（`unzip` がない場合は `jar xf gradle.zip` で解凍する）。
2. `frontend` に Vue.js + TypeScript のダッシュボード画面を作成する。
3. `.github/workflows/deploy.yml` と `infra/main.tf` を作成し、GitHub Actions から AWS へ自動デプロイする。
