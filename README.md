# FinTrack — マルチカレンシー資産ポートフォリオ分析アプリ

複数通貨（USD / JPY など）の保有資産をリアルタイムに円換算し、総資産評価額や通貨配分比率を可視化するフルスタック Web アプリケーションです。

## アーキテクチャ構成図

```mermaid
flowchart LR
    subgraph Client [フロントエンド]
        Vue[Vue 3 + TypeScript<br/>Vite]
    end

    subgraph Server [バックエンド]
        Ktor[Kotlin + Ktor<br/>BigDecimal 演算]
    end

    subgraph DevOps [インフラ / CI・CD]
        GHA[GitHub Actions<br/>自動ビルド・検証]
        TF[Terraform<br/>IaC 定義]
        AWS[(AWS S3<br/>静的ホスティング)]
    end

    Vue -- "/api (Vite Proxy)" --> Ktor
    GHA -. "Build & Validate" .-> Vue
    GHA -. "Build & Test" .-> Ktor
    GHA -. "fmt & validate" .-> TF
    TF -. "Provisioning" .-> AWS
```

## 技術スタックと選定理由

| レイヤー | 採用技術 | 選定理由・工夫した点 |
| :--- | :--- | :--- |
| **Frontend** | Vue 3 / TypeScript / Vite | 型安全なコンポーネント設計と高速な開発体験を実現。Vite のプロキシ機能により CORS 問題を解消しスムーズに API 連携。 |
| **Backend** | Kotlin / Ktor (Java 21) | 金融計算における浮動小数点誤差を防ぐため `BigDecimal` を採用。軽量な Ktor で高速な JSON REST API を構築。 |
| **Infra (IaC)** | Terraform / AWS S3 | インフラ構成をコード化し再現性を担保。パブリックアクセスブロックを有効化したセキュアなバケット設計。 |
| **CI/CD** | GitHub Actions | `push` / `PR` ごとに Backend・Frontend・Terraform の3つのジョブを並列実行し、品質を自動担保。 |

## ディレクトリ構成

```text
fintrack/
├── backend/                 # Kotlin + Ktor API サーバー
│   └── src/main/kotlin/com/fintrack/Application.kt
├── frontend/                # Vue 3 + TypeScript ダッシュボード
│   ├── src/App.vue
│   └── vite.config.ts
├── infra/                   # Terraform AWS インフラ定義
│   ├── main.tf
│   ├── variables.tf
│   ├── outputs.tf
│   └── versions.tf
└── .github/workflows/ci.yml # CI パイプライン定義
```

## ローカル環境での起動手順

### 1. バックエンド（Kotlin API）の起動
```bash
cd backend
./gradlew run
```
* 起動後、`http://localhost:8080/api/portfolio/summary` で資産サマリー JSON を取得できます。

### 2. フロントエンド（Vue.js）の起動
別のターミナルを開き、以下を実行します。
```bash
cd frontend
npm install
npm run dev
```
* ブラウザで `http://localhost:5173` にアクセスするとダッシュボードが表示されます。

### 3. インフラコード（Terraform）の構文検証
```bash
cd infra
terraform init -backend=false
terraform validate
```
