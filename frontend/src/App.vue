<script setup lang="ts">
import { ref, onMounted } from 'vue'

interface Asset {
  symbol: string
  currency: string
  amount: string
  rateToJpy: string
}

interface PortfolioSummary {
  totalJpy: string
  usdRatioPercent: string
  assets: Asset[]
}

const summary = ref<PortfolioSummary | null>(null)
const loading = ref(true)
const error = ref<string | null>(null)

const fetchPortfolio = async () => {
  loading.value = true
  error.value = null
  try {
    const res = await fetch('/api/portfolio/summary')
    if (!res.ok) {
      throw new Error(`HTTP error! status: ${res.status}`)
    }
    summary.value = await res.json()
  } catch (e: any) {
    error.value = e.message || 'データの取得に失敗しました'
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  fetchPortfolio()
})
</script>

<template>
  <div class="container">
    <header class="header">
      <h1>FinTrack</h1>
      <p class="subtitle">マルチカレンシー資産ポートフォリオ分析</p>
    </header>

    <div v-if="loading" class="status">データを読み込み中...</div>

    <div v-else-if="error" class="status error">
      <p>エラー: {{ error }}</p>
      <p class="hint">※ バックエンド（./gradlew run）が起動しているか確認してください。</p>
      <button @click="fetchPortfolio">再読み込み</button>
    </div>

    <main v-else-if="summary">
      <section class="cards">
        <div class="card">
          <span class="label">総資産評価額（円換算）</span>
          <strong class="value">¥{{ Number(summary.totalJpy).toLocaleString() }}</strong>
        </div>
        <div class="card">
          <span class="label">米ドル（USD）資産比率</span>
          <strong class="value">{{ summary.usdRatioPercent }}%</strong>
        </div>
      </section>

      <section class="table-section">
        <h2>保有アセット一覧</h2>
        <table>
          <thead>
            <tr>
              <th>銘柄 / 資産</th>
              <th>通貨</th>
              <th class="num">保有数量 / 金額</th>
              <th class="num">適用レート (JPY)</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="asset in summary.assets" :key="asset.symbol">
              <td><strong>{{ asset.symbol }}</strong></td>
              <td><span class="badge">{{ asset.currency }}</span></td>
              <td class="num">{{ Number(asset.amount).toLocaleString() }}</td>
              <td class="num">¥{{ Number(asset.rateToJpy).toLocaleString() }}</td>
            </tr>
          </tbody>
        </table>
      </section>
    </main>
  </div>
</template>

<style scoped>
.container {
  max-width: 800px;
  margin: 0 auto;
  padding: 2rem 1rem;
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
  color: #1e293b;
}
.header {
  border-bottom: 2px solid #e2e8f0;
  padding-bottom: 1rem;
  margin-bottom: 2rem;
}
.header h1 {
  margin: 0;
  font-size: 1.8rem;
  color: #0f172a;
}
.subtitle {
  margin: 0.25rem 0 0;
  color: #64748b;
  font-size: 0.95rem;
}
.cards {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(240px, 1fr));
  gap: 1rem;
  margin-bottom: 2rem;
}
.card {
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  padding: 1.25rem;
}
.label {
  display: block;
  font-size: 0.85rem;
  color: #64748b;
  margin-bottom: 0.5rem;
}
.value {
  font-size: 1.75rem;
  color: #0284c7;
}
.table-section h2 {
  font-size: 1.2rem;
  margin-bottom: 1rem;
}
table {
  width: 100%;
  border-collapse: collapse;
  background: #fff;
  border: 1px solid #e2e8f0;
}
th, td {
  padding: 0.75rem 1rem;
  border-bottom: 1px solid #e2e8f0;
  text-align: left;
}
th {
  background: #f1f5f9;
  font-weight: 600;
  font-size: 0.9rem;
}
.num {
  text-align: right;
  font-variant-numeric: tabular-nums;
}
.badge {
  background: #e0f2fe;
  color: #0369a1;
  padding: 0.2rem 0.5rem;
  border-radius: 4px;
  font-size: 0.8rem;
  font-weight: 600;
}
.status {
  padding: 2rem;
  text-align: center;
  background: #f8fafc;
  border-radius: 8px;
}
.error {
  color: #dc2626;
  background: #fef2f2;
}
.hint {
  font-size: 0.85rem;
  color: #64748b;
}
button {
  margin-top: 0.5rem;
  padding: 0.5rem 1rem;
  background: #0284c7;
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
}
</style>
