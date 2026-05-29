<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import {
  Cpu,
  DataBoard,
  DocumentChecked,
  Odometer,
  Refresh,
  MagicStick,
  Upload,
  VideoPlay,
} from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import type {
  AiAnalysisResult,
  BatchSummary,
  DashboardSummary,
  DiscrepancyDetail,
  DiscrepancySummary,
  RunBatchResult,
} from './api'
import { api } from './api'

const loading = ref(false)
const summary = ref<DashboardSummary | null>(null)
const batches = ref<BatchSummary[]>([])
const discrepancies = ref<DiscrepancySummary[]>([])
const selected = ref<DiscrepancyDetail | null>(null)
const aiResult = ref<AiAnalysisResult | null>(null)
const lastRun = ref<RunBatchResult | null>(null)
const activePanel = ref<'dashboard' | 'batches' | 'discrepancies'>('dashboard')

const today = new Date().toISOString().slice(0, 10)

const severityType = (severity: string) => {
  if (severity === 'HIGH') return 'danger'
  if (severity === 'MEDIUM') return 'warning'
  return 'info'
}

const openAmount = computed(() => {
  return discrepancies.value.reduce((sum, item) => sum + Number(item.diffAmount || 0), 0)
})

async function refreshAll() {
  loading.value = true
  try {
    const [nextSummary, nextBatches, nextDiscrepancies] = await Promise.all([
      api.summary(),
      api.listBatches(),
      api.listDiscrepancies(),
    ])
    summary.value = nextSummary
    batches.value = nextBatches
    discrepancies.value = nextDiscrepancies
    if (!selected.value && nextDiscrepancies.length > 0) {
      await openDiscrepancy(nextDiscrepancies[0].discrepancyNo)
    }
  } catch (error) {
    ElMessage.error((error as Error).message)
  } finally {
    loading.value = false
  }
}

async function importDemo() {
  loading.value = true
  try {
    const result = await api.importDemoDataset()
    ElMessage.success(`已导入 ${result.orders} 个订单、${result.payments} 条支付流水`)
    selected.value = null
    aiResult.value = null
    await refreshAll()
  } catch (error) {
    ElMessage.error((error as Error).message)
  } finally {
    loading.value = false
  }
}

async function createAndRunBatch() {
  loading.value = true
  try {
    const batch = await api.createBatch(today)
    lastRun.value = await api.runBatch(batch.batchNo)
    ElMessage.success(`对账完成，生成 ${lastRun.value.totalDiscrepancies} 条差错`)
    activePanel.value = 'discrepancies'
    selected.value = null
    aiResult.value = null
    await refreshAll()
  } catch (error) {
    ElMessage.error((error as Error).message)
  } finally {
    loading.value = false
  }
}

async function openDiscrepancy(discrepancyNo: string) {
  selected.value = await api.getDiscrepancy(discrepancyNo)
  aiResult.value = null
}

async function generateAi() {
  if (!selected.value) return
  loading.value = true
  try {
    aiResult.value = await api.analyze(selected.value.discrepancyNo)
    selected.value = await api.getDiscrepancy(selected.value.discrepancyNo)
    await refreshAll()
    ElMessage.success('AI 分析已生成')
  } catch (error) {
    ElMessage.error((error as Error).message)
  } finally {
    loading.value = false
  }
}

async function transition(targetStatus: string) {
  if (!selected.value) return
  loading.value = true
  try {
    selected.value = await api.transition(selected.value.discrepancyNo, targetStatus, `演示流转到 ${targetStatus}`)
    await refreshAll()
    ElMessage.success(`状态已更新为 ${targetStatus}`)
  } catch (error) {
    ElMessage.error((error as Error).message)
  } finally {
    loading.value = false
  }
}

onMounted(refreshAll)
</script>

<template>
  <main class="app-shell" v-loading="loading">
    <aside class="rail">
      <div class="brand-mark">AR</div>
      <el-tooltip content="工作台" placement="right">
        <button :class="{ active: activePanel === 'dashboard' }" @click="activePanel = 'dashboard'">
          <el-icon><Odometer /></el-icon>
        </button>
      </el-tooltip>
      <el-tooltip content="对账批次" placement="right">
        <button :class="{ active: activePanel === 'batches' }" @click="activePanel = 'batches'">
          <el-icon><DataBoard /></el-icon>
        </button>
      </el-tooltip>
      <el-tooltip content="差错单" placement="right">
        <button :class="{ active: activePanel === 'discrepancies' }" @click="activePanel = 'discrepancies'">
          <el-icon><DocumentChecked /></el-icon>
        </button>
      </el-tooltip>
    </aside>

    <section class="workspace">
      <header class="topbar">
        <div>
          <p class="eyebrow">AeroRecon AI</p>
          <h1>航旅支付差错归因工作台</h1>
        </div>
        <div class="actions">
          <el-button :icon="Refresh" @click="refreshAll">刷新</el-button>
          <el-button :icon="Upload" type="primary" @click="importDemo">导入演示数据</el-button>
          <el-button :icon="VideoPlay" type="success" @click="createAndRunBatch">执行对账</el-button>
        </div>
      </header>

      <section class="metrics-grid">
        <div class="metric">
          <span>订单</span>
          <strong>{{ summary?.orders ?? 0 }}</strong>
        </div>
        <div class="metric">
          <span>支付流水</span>
          <strong>{{ summary?.payments ?? 0 }}</strong>
        </div>
        <div class="metric">
          <span>差错单</span>
          <strong>{{ summary?.discrepancies ?? 0 }}</strong>
        </div>
        <div class="metric warn">
          <span>开放差额</span>
          <strong>{{ openAmount.toFixed(2) }}</strong>
        </div>
      </section>

      <section v-if="activePanel === 'dashboard'" class="dashboard-grid">
        <div class="panel">
          <div class="panel-title">
            <el-icon><Cpu /></el-icon>
            <span>首版闭环</span>
          </div>
          <ol class="flow">
            <li>导入模拟订单、支付、退款、结算数据</li>
            <li>执行确定性规则对账</li>
            <li>生成差错单和证据快照</li>
            <li>生成结构化 AI 归因</li>
            <li>人工确认并记录审计日志</li>
          </ol>
        </div>
        <div class="panel run-card">
          <div class="panel-title">
            <el-icon><VideoPlay /></el-icon>
            <span>最近执行</span>
          </div>
          <template v-if="lastRun">
            <strong>{{ lastRun.batchNo }}</strong>
            <p>共生成 {{ lastRun.totalDiscrepancies }} 条差错</p>
            <div class="chips">
              <el-tag>金额 {{ lastRun.amountMismatchCount }}</el-tag>
              <el-tag type="danger">重复 {{ lastRun.duplicatePaymentCount }}</el-tag>
              <el-tag type="warning">退款 {{ lastRun.refundUnmatchedCount }}</el-tag>
            </div>
          </template>
          <p v-else class="muted">导入演示数据后执行一次对账，就能看到完整链路。</p>
        </div>
      </section>

      <section v-if="activePanel === 'batches'" class="panel">
        <div class="panel-title">
          <el-icon><DataBoard /></el-icon>
          <span>对账批次</span>
        </div>
        <el-table :data="batches" height="360">
          <el-table-column prop="batchNo" label="批次号" min-width="190" />
          <el-table-column prop="bizDate" label="业务日期" width="130" />
          <el-table-column prop="status" label="状态" width="120" />
          <el-table-column prop="totalOrders" label="订单" width="90" />
          <el-table-column prop="totalPayments" label="支付" width="90" />
          <el-table-column prop="totalRefunds" label="退款" width="90" />
          <el-table-column prop="discrepancyCount" label="差错" width="90" />
        </el-table>
      </section>

      <section v-if="activePanel === 'discrepancies'" class="split-view">
        <div class="panel">
          <div class="panel-title">
            <el-icon><DocumentChecked /></el-icon>
            <span>差错列表</span>
          </div>
          <el-table :data="discrepancies" height="540" highlight-current-row @row-click="(row: DiscrepancySummary) => openDiscrepancy(row.discrepancyNo)">
            <el-table-column prop="discrepancyNo" label="差错单" min-width="210" />
            <el-table-column prop="errorType" label="类型" min-width="190" />
            <el-table-column label="等级" width="90">
              <template #default="{ row }">
                <el-tag :type="severityType(row.severity)">{{ row.severity }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="diffAmount" label="差额" width="120" />
            <el-table-column prop="status" label="状态" width="180" />
          </el-table>
        </div>

        <div class="detail-stack">
          <div class="panel detail-panel" v-if="selected">
            <div class="panel-title">
              <span>{{ selected.discrepancyNo }}</span>
              <el-tag>{{ selected.status }}</el-tag>
            </div>
            <div class="detail-kpis">
              <div>
                <span>类型</span>
                <strong>{{ selected.errorType }}</strong>
              </div>
              <div>
                <span>订单</span>
                <strong>{{ selected.orderNo }}</strong>
              </div>
              <div>
                <span>期望/实际</span>
                <strong>{{ selected.expectedAmount }} / {{ selected.actualAmount }}</strong>
              </div>
            </div>
            <el-tabs>
              <el-tab-pane label="支付证据">
                <el-table :data="selected.payments" height="180">
                  <el-table-column prop="payment_no" label="支付流水" min-width="160" />
                  <el-table-column prop="channel_trade_no" label="渠道流水" min-width="150" />
                  <el-table-column prop="amount" label="金额" width="90" />
                  <el-table-column prop="payment_status" label="状态" width="110" />
                </el-table>
              </el-tab-pane>
              <el-tab-pane label="退款证据">
                <el-table :data="selected.refunds" height="180">
                  <el-table-column prop="refund_no" label="退款流水" min-width="160" />
                  <el-table-column prop="payment_no" label="原支付" min-width="160" />
                  <el-table-column prop="refund_amount" label="金额" width="90" />
                  <el-table-column prop="refund_status" label="状态" width="110" />
                </el-table>
              </el-tab-pane>
            </el-tabs>
            <div class="detail-actions">
              <el-button :icon="MagicStick" type="primary" @click="generateAi">生成 AI 分析</el-button>
              <el-button @click="transition('CONFIRMED')">确认</el-button>
              <el-button @click="transition('CLOSED')">关闭</el-button>
              <el-button @click="transition('ESCALATED')">升级</el-button>
            </div>
          </div>
          <div class="panel ai-panel">
            <div class="panel-title">
              <el-icon><MagicStick /></el-icon>
              <span>AI 归因</span>
            </div>
            <template v-if="aiResult">
              <h3>{{ aiResult.summary }}</h3>
              <p>{{ aiResult.possibleReason }}</p>
              <div class="chips">
                <el-tag v-for="rule in aiResult.matchedRuleIds" :key="rule" type="success">{{ rule }}</el-tag>
                <el-tag type="warning">人工确认 {{ aiResult.requiresHumanReview ? '需要' : '可选' }}</el-tag>
                <el-tag>{{ aiResult.evidenceSufficiency }}</el-tag>
              </div>
              <p class="suggestion">{{ aiResult.suggestedAction }}</p>
            </template>
            <p v-else class="muted">选择一条差错后生成结构化归因。首版使用 mock LLM，接口形状已经按真实 AI 接入预留。</p>
          </div>
        </div>
      </section>
    </section>
  </main>
</template>
