# 開発ログ #03: AWS 本番環境へのデプロイ（S3 静的ホスティング）と開発環境の最適化

- **日付:** 2026-12-10
- **フェーズ:** インフラ構築・フロントエンド本番公開
- **ステータス:** 完了

---

## 1. 今回の目的（Objective）
ローカル開発環境（GitHub Codespaces）で動作していた Vue 3 + TypeScript のフロントエンドアプリケーションを **AWS S3** 上の本番環境へ移行し、IaC（Infrastructure as Code）と継続的デリバリー（CD）の基盤を構築する。

---

## 2. 主な達成事項（Key Achievements）
* **AWS IAM と CLI 認証の構築:** セキュリティのベストプラクティスに従い、ルートアカウントではなくデプロイ専用の IAM ユーザー（`fintrack-deployer`）を作成し、東京リージョン（`ap-northeast-1`）で CLI 認証を設定した。
* **Terraform によるインフラ構築:** `terraform init` / `plan` / `apply` を実行し、本番用 S3 バケットを構築した。また、機密性の高い状態ファイル（`*.tfstate`）や重いバイナリ（`.terraform/`）が `.gitignore` で確実に除外され、プロバイダーのバージョン固定ファイル（`.terraform.lock.hcl`）のみが管理されていることを検証した。
* **フロントエンドの本番ビルドとデプロイ:** `npm run build` で本番用の静的アセット（`dist/`）を生成し、`aws s3 sync dist/ s3://<バケット名> --delete` にて S3 へアップロードした。
* **静的ウェブサイトホスティングの公開確認:** S3 の静的ウェブサイトホスティング設定（`index.html`）および読み取り専用のバケットポリシー（`s3:GetObject`）を適用し、インターネット経由で FinTrack の画面が正常に表示されることを確認した。
* **開発環境のパフォーマンス最適化:** フロントエンド・インフラ作業中にバックエンド（Gradle/Kotlin）の自動インデックス処理がメモリを圧迫する課題を特定し、`.vscode/settings.json` で自動ビルドと不要なファイル監視を無効化して起動速度を改善した。

---

## 3. トラブルシューティングと技術的な学び（Troubleshooting & Learnings）

| 発生した事象・エラー | 根本原因 | 解決策と設計上の学び |
| :--- | :--- | :--- |
| **`sh: 1: vue-tsc: not found`**（ビルド時エラー） | 新規コンテナ起動直後で `node_modules` が未インストールだったため。 | ビルド前に `npm install` を実行して解決。CI/CD パイプライン構築時にも再現性を担保するため必須のステップであることを確認した。 |
| **`This site doesn't support a secure connection`**（ブラウザ警告） | ブラウザが自動的に `https://` で接続を試みるのに対し、S3 静的ウェブサイトホスティングは仕様上 `http://` のみ対応しているため。 | `http://` に切り替えてアクセスし表示を確認。実運用レベルの HTTPS 化と OAC（Origin Access Control）による S3 直接公開の遮断は、次フェーズで **Amazon CloudFront** を導入して解決する方針とした。 |
| **`403 Forbidden (AccessDenied)`**（公開 URL アクセス時） | AWS S3 はセキュリティ上、デフォルトで外部からのパブリックアクセスをすべてブロックしているため。 | パブリックアクセスブロックを解除し、最小権限の原則に基づき `s3:GetObject`（閲覧のみ）を許可するバケットポリシーを設定して解決。 |
| **`HTTP error! status: 404`**（画面表示後の API 通信） | S3 は静的ファイル専用であり、Kotlin/Ktor のバックエンドサーバーはまだインターネット上に公開されていないため。 | 正常な挙動であることを切り分け確認。バックエンド未接続時でもフロントエンドのエラーハンドリングが適切に機能していることを実証した。 |
| **Codespaces の起動遅延とメモリ不足** | 非バックエンド作業中にも Java/Gradle デーモンが裏側で起動し、2-core マシンのメモリを消費していたため。 | `.vscode/settings.json` で `java.import.gradle.enabled: false` および `files.watcherExclude` を設定し、作業領域ごとの負荷分離と無料枠（コア時間）の節約を実現した。 |

---

## 4. セキュリティ・コスト管理の意思決定（Governance & FinOps）
* **最小権限と機密情報の保護:** `.env` や `terraform.tfstate` を Git 管理外に徹底し、ルートアカウントの認証情報を使わない運用を確立した。
* **コスト最適化（FinOps）:** AWS 無料利用枠（S3 静的ホスティング）の活用および GitHub Codespaces の明示的な停止（`Stop Current Codespace`）を徹底し、開発期間中のランニングコスト **$0（完全無料）** を維持している。

---

## 5. 次回のステップ（Next Steps）
1. **IaC 状態の一致（ドリフト解消）:** AWS マネジメントコンソールで手動設定した S3 静的ウェブサイトホスティングおよびバケットポリシーを `infra/*.tf` の Terraform コードへ反映する。
2. **CD パイプラインの自動化:** GitHub Actions にワークフローを追加し、`main` ブランチへのプッシュをトリガーに `npm run build` と `aws s3 sync` を自動実行させる。
3. **バックエンドの本番公開とフルスタック連携:** Kotlin + Ktor バックエンドをクラウド（Render または AWS App Runner 等）へデプロイして `404` 状態を解消し、資産削除 API（`DELETE`）およびデータベースによる永続化を実装する。
