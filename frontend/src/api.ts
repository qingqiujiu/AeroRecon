export interface ApiResponse<T> {
  success: boolean
  data: T
  message?: string
}

export interface DashboardSummary {
  orders: number
  payments: number
  refunds: number
  settlements: number
  batches: number
  discrepancies: number
  openDiscrepancies: number
}

export interface DemoImportResult {
  orders: number
  payments: number
  refunds: number
  settlements: number
  rules: number
}

export interface BatchSummary {
  batchNo: string
  bizDate: string
  status: string
  totalOrders: number
  totalPayments: number
  totalRefunds: number
  totalSettlements: number
  discrepancyCount: number
}

export interface RunBatchResult {
  batchNo: string
  amountMismatchCount: number
  duplicatePaymentCount: number
  refundUnmatchedCount: number
  totalDiscrepancies: number
}

export interface DiscrepancySummary {
  discrepancyNo: string
  batchNo: string
  errorType: string
  severity: string
  orderNo: string
  diffAmount: number
  status: string
  createdAt: string
}

export interface DiscrepancyDetail extends DiscrepancySummary {
  paymentNo?: string
  refundNo?: string
  settlementNo?: string
  expectedAmount?: number
  actualAmount?: number
  evidenceSnapshot: string
  order: Record<string, unknown>
  payments: Record<string, unknown>[]
  refunds: Record<string, unknown>[]
  settlements: Record<string, unknown>[]
}

export interface AiAnalysisResult {
  id: number
  discrepancyNo: string
  modelName: string
  summary: string
  possibleReason: string
  matchedRuleIds: string[]
  suggestedAction: string
  requiresHumanReview: boolean
  evidenceSufficiency: string
}

async function request<T>(url: string, options?: RequestInit): Promise<T> {
  const response = await fetch(url, {
    headers: { 'Content-Type': 'application/json', ...(options?.headers ?? {}) },
    ...options,
  })
  const payload = (await response.json()) as ApiResponse<T>
  if (!response.ok || !payload.success) {
    throw new Error(payload.message || `Request failed: ${response.status}`)
  }
  return payload.data
}

export const api = {
  summary: () => request<DashboardSummary>('/api/dashboard/summary'),
  importDemoDataset: () => request<DemoImportResult>('/api/import/demo-dataset', { method: 'POST' }),
  createBatch: (bizDate: string) =>
    request<BatchSummary>('/api/reconcile/batches', {
      method: 'POST',
      body: JSON.stringify({ bizDate, createdBy: 'operator' }),
    }),
  runBatch: (batchNo: string) =>
    request<RunBatchResult>(`/api/reconcile/batches/${batchNo}/run`, { method: 'POST' }),
  listBatches: () => request<BatchSummary[]>('/api/reconcile/batches'),
  listDiscrepancies: () => request<DiscrepancySummary[]>('/api/discrepancies'),
  getDiscrepancy: (discrepancyNo: string) => request<DiscrepancyDetail>(`/api/discrepancies/${discrepancyNo}`),
  analyze: (discrepancyNo: string) =>
    request<AiAnalysisResult>(`/api/discrepancies/${discrepancyNo}/ai-analysis`, { method: 'POST' }),
  transition: (discrepancyNo: string, targetStatus: string, remark: string) =>
    request<DiscrepancyDetail>(`/api/discrepancies/${discrepancyNo}/actions`, {
      method: 'POST',
      body: JSON.stringify({ action: 'MANUAL_TRANSITION', targetStatus, operator: 'operator', remark }),
    }),
}

