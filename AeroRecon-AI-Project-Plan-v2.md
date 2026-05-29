# AeroRecon AI 项目设计文档 v2

版本：v2  
日期：2026-05-26  
定位：求职展示型个人项目，可运行、可演示、可讲清楚业务价值与技术边界。

## 1. 项目定位

### 1.1 项目名称

AeroRecon AI

### 1.2 一句话目标

构建一个航旅支付差错归因助手：先用确定性对账规则发现订单、支付、退款、渠道结算之间的差错，再用 AI 结合业务规则和单据证据生成归因解释与处理建议，最后由人工确认处理并留下审计记录。

### 1.3 项目价值

这个项目不是复刻完整企业级航旅支付、清分、结算或财资平台，而是做一个边界清晰的高价值业务切片。

它重点证明三件事：

- 理解航旅支付对账业务中的多单据、多状态、多时间点差异。
- 知道 AI 在资金相关系统里应该做解释、归因和辅助建议，而不是直接替代确定性判断。
- 能把规则引擎、证据链、AI 分析、人工确认和审计留痕组合成一个安全可控的业务流程。

## 2. 范围边界

### 2.1 核心闭环

```text
模拟数据导入
-> 规则对账
-> 生成差错单
-> AI 归因解释
-> 人工确认处理
-> 审计留痕
```

### 2.2 P0 首版必须完成

- CSV 模拟数据导入。
- 订单、支付、退款、结算数据查询。
- 对账批次创建与执行。
- 3 类确定性差错规则：
  - 金额不一致
  - 重复支付
  - 退款未匹配
- 差错列表与差错详情。
- 单条差错 AI 结构化分析。
- 人工确认、关闭、升级。
- 审计日志。
- README 与 Docker Compose 一键启动。

### 2.3 P1 增强能力

- 渠道延迟结算。
- 手续费口径差异。
- 出票与支付状态不一致。
- RAG 规则知识库。
- 差错统计看板。
- Testcontainers 集成测试。

### 2.4 P2 展示增强

- 30 条差错评测样本。
- AI 建议采纳率统计。
- 规则引用命中率统计。
- 演示视频。
- 面试讲解稿。

### 2.5 暂不做

- 真实支付网关接入。
- 真实航司或公司数据。
- 完整出票、退票、改签链路。
- 完整财务凭证生成。
- 完整多币种清分。
- 企业级复杂权限矩阵。
- 大规模分布式批处理。

## 3. 技术选型

### 3.1 后端

```text
Java 21
Spring Boot 3
Spring Web
Spring Validation
Spring Security
PostgreSQL
pgvector
Flyway
MyBatis Plus
JUnit 5
Testcontainers
```

选择 MyBatis Plus 的原因：对账系统里会有较多按业务口径编写的查询、聚合和匹配 SQL，MyBatis Plus 比 JPA 更适合控制 SQL 细节。

### 3.2 前端

```text
Vue 3
TypeScript
Vite
Element Plus
ECharts
```

选择 Vue 3 + Element Plus 的原因：项目更像业务后台、运营处理台和对账控制台，Element Plus 的表格、表单、抽屉、弹窗、标签、步骤条适合快速做出稳定的后台体验。

### 3.3 AI

```text
LLM API
Structured Output
Embedding
RAG
pgvector
```

AI 能力通过 `LlmClient` 抽象封装，具体模型供应商不写死。首版允许通过环境变量配置 API Key、Base URL、Model Name。

## 4. 业务对象

### 4.1 航旅订单 travel_order

表示用户在航旅平台产生的一笔订单。

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | bigint | 主键 |
| order_no | varchar | 平台订单号，唯一 |
| pnr | varchar | 航旅 PNR |
| passenger_name | varchar | 乘机人姓名，模拟数据即可 |
| flight_no | varchar | 航班号 |
| depart_date | date | 出发日期 |
| channel | varchar | 销售渠道，如 APP、OTA、AGENT |
| order_amount | numeric | 订单应付金额 |
| paid_amount | numeric | 订单已支付金额 |
| currency | varchar | 币种，首版固定 CNY |
| ticket_status | varchar | NOT_TICKETED、TICKETED、CANCELED |
| order_status | varchar | CREATED、PAID、REFUNDED、CLOSED |
| created_at | timestamp | 创建时间 |
| updated_at | timestamp | 更新时间 |

### 4.2 支付流水 payment_txn

表示支付渠道返回的一笔支付交易。

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | bigint | 主键 |
| payment_no | varchar | 平台支付流水号，唯一 |
| order_no | varchar | 关联订单号 |
| channel_trade_no | varchar | 渠道交易号 |
| pay_channel | varchar | ALIPAY、WECHAT、CARD、OTA |
| amount | numeric | 支付金额 |
| currency | varchar | 币种 |
| payment_status | varchar | SUCCESS、FAILED、CLOSED |
| paid_at | timestamp | 支付完成时间 |
| raw_payload | jsonb | 模拟渠道原始报文 |
| created_at | timestamp | 创建时间 |

### 4.3 退款流水 refund_txn

表示退款交易。

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | bigint | 主键 |
| refund_no | varchar | 平台退款流水号，唯一 |
| order_no | varchar | 关联订单号 |
| payment_no | varchar | 关联原支付流水号 |
| channel_refund_no | varchar | 渠道退款号 |
| refund_amount | numeric | 退款金额 |
| refund_status | varchar | SUCCESS、FAILED、PROCESSING |
| refunded_at | timestamp | 退款完成时间 |
| reason | varchar | 退款原因 |
| raw_payload | jsonb | 模拟渠道原始报文 |
| created_at | timestamp | 创建时间 |

### 4.4 渠道结算记录 settlement_record

表示渠道或支付机构给出的结算明细。

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | bigint | 主键 |
| settlement_no | varchar | 结算记录号 |
| channel | varchar | 结算渠道 |
| channel_trade_no | varchar | 渠道交易号 |
| order_no | varchar | 关联订单号，可为空 |
| gross_amount | numeric | 交易金额 |
| fee_amount | numeric | 手续费 |
| net_amount | numeric | 实际结算金额 |
| settlement_date | date | 结算日期 |
| settlement_status | varchar | SETTLED、PENDING、FAILED |
| created_at | timestamp | 创建时间 |

### 4.5 对账批次 reconcile_batch

表示一次对账任务。

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | bigint | 主键 |
| batch_no | varchar | 批次号，唯一 |
| biz_date | date | 对账业务日期 |
| status | varchar | CREATED、RUNNING、COMPLETED、FAILED |
| total_orders | int | 订单数量 |
| total_payments | int | 支付数量 |
| total_refunds | int | 退款数量 |
| total_settlements | int | 结算数量 |
| discrepancy_count | int | 差错数量 |
| started_at | timestamp | 开始时间 |
| finished_at | timestamp | 完成时间 |
| created_by | varchar | 创建人 |

### 4.6 对账差错单 reconcile_discrepancy

表示规则识别出的一条差错。

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | bigint | 主键 |
| discrepancy_no | varchar | 差错单号，唯一 |
| batch_no | varchar | 所属批次 |
| error_type | varchar | 差错类型 |
| severity | varchar | LOW、MEDIUM、HIGH |
| order_no | varchar | 关联订单号 |
| payment_no | varchar | 关联支付流水号，可为空 |
| refund_no | varchar | 关联退款流水号，可为空 |
| settlement_no | varchar | 关联结算号，可为空 |
| expected_amount | numeric | 规则期望金额 |
| actual_amount | numeric | 实际金额 |
| diff_amount | numeric | 差异金额 |
| status | varchar | 差错处理状态 |
| evidence_snapshot | jsonb | 生成差错时的证据快照 |
| created_at | timestamp | 创建时间 |
| updated_at | timestamp | 更新时间 |

### 4.7 规则文档 rule_document

表示给 AI 检索使用的业务规则。

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | bigint | 主键 |
| rule_code | varchar | 规则编号 |
| title | varchar | 规则标题 |
| content | text | 规则正文 |
| category | varchar | FEE、REFUND、SETTLEMENT、TICKET |
| version | varchar | 规则版本 |
| enabled | boolean | 是否启用 |
| created_at | timestamp | 创建时间 |

### 4.8 规则切片 rule_chunk

表示规则文档切片和向量。

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | bigint | 主键 |
| rule_id | bigint | 规则文档 ID |
| chunk_index | int | 切片序号 |
| content | text | 切片内容 |
| embedding | vector | 向量 |
| created_at | timestamp | 创建时间 |

### 4.9 AI 分析记录 ai_analysis_record

表示一次 AI 分析结果。

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | bigint | 主键 |
| discrepancy_no | varchar | 差错单号 |
| request_id | varchar | 请求 ID |
| model_name | varchar | 模型名称 |
| prompt_version | varchar | Prompt 版本 |
| input_snapshot | jsonb | 输入给 AI 的差错和证据 |
| retrieved_rules | jsonb | 召回的规则 |
| output_json | jsonb | AI 结构化输出 |
| status | varchar | SUCCESS、FAILED |
| error_message | text | 失败原因 |
| created_at | timestamp | 创建时间 |

### 4.10 审计日志 audit_log

表示关键操作留痕。

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | bigint | 主键 |
| entity_type | varchar | DISCREPANCY、BATCH、RULE |
| entity_id | varchar | 业务对象 ID 或编号 |
| action | varchar | 操作类型 |
| operator | varchar | 操作人 |
| before_state | jsonb | 变更前 |
| after_state | jsonb | 变更后 |
| remark | varchar | 备注 |
| created_at | timestamp | 创建时间 |

## 5. 差错类型与规则口径

### 5.1 AMOUNT_MISMATCH 金额不一致

判断目标：订单应付金额和成功支付金额不一致。

匹配口径：

- 以 `order_no` 关联 `travel_order` 与 `payment_txn`。
- 只统计 `payment_status = SUCCESS` 的支付流水。
- 首版币种固定 CNY，不做汇率换算。

触发条件：

```text
travel_order.order_amount != sum(payment_txn.amount where status = SUCCESS)
```

输出证据：

- 订单号。
- 订单应付金额。
- 成功支付流水列表。
- 成功支付总金额。
- 差异金额。

### 5.2 DUPLICATE_PAYMENT 重复支付

判断目标：同一订单出现多笔成功支付，且支付总额超过订单应付金额。

匹配口径：

- 以 `order_no` 聚合支付流水。
- 只统计 `payment_status = SUCCESS`。
- 如果同一个 `channel_trade_no` 出现多次，也标记为高风险重复支付。

触发条件：

```text
count(success payments by order_no) > 1
and sum(success payment amount) > order_amount
```

输出证据：

- 订单号。
- 成功支付笔数。
- 每笔支付流水号、渠道交易号、金额、支付时间。
- 超付金额。

### 5.3 REFUND_UNMATCHED 退款未匹配

判断目标：存在成功退款，但找不到对应成功支付，或退款金额超过原支付金额。

匹配口径：

- 优先用 `payment_no` 匹配原支付。
- 其次用 `order_no` 匹配该订单下成功支付。

触发条件：

```text
refund_status = SUCCESS
and (
  payment_no not exists
  or original payment status != SUCCESS
  or refund_amount > original payment amount
)
```

输出证据：

- 退款流水号。
- 订单号。
- 关联支付流水号。
- 退款金额。
- 原支付状态和金额。

### 5.4 SETTLEMENT_DELAYED 渠道延迟结算

判断目标：支付成功后超过约定 T+1 仍未结算。

匹配口径：

- 以 `channel_trade_no` 优先匹配支付和结算记录。
- 如果渠道交易号为空，再用 `order_no` 辅助匹配。

触发条件：

```text
payment_status = SUCCESS
and paid_at + 1 business day < current biz date
and no settlement_record with settlement_status = SETTLED
```

输出证据：

- 支付流水号。
- 支付时间。
- 约定结算日。
- 实际结算状态。

### 5.5 FEE_MISMATCH 手续费口径差异

判断目标：渠道结算手续费与规则计算手续费不一致。

匹配口径：

- 首版设置模拟费率表，例如 APP 0.6%、OTA 1.0%、AGENT 1.5%。
- 以 `gross_amount * fee_rate` 计算期望手续费。
- 允许 0.01 元以内的小数误差。

触发条件：

```text
abs(expected_fee_amount - settlement_record.fee_amount) > 0.01
```

输出证据：

- 渠道。
- 交易金额。
- 适用费率。
- 期望手续费。
- 实际手续费。
- 差异金额。

### 5.6 TICKET_PAYMENT_GAP 出票与支付状态不一致

判断目标：出票状态与支付状态不符合业务预期。

触发条件示例：

```text
ticket_status = TICKETED and no successful payment
or
ticket_status = NOT_TICKETED and successful payment exists for more than 30 minutes
```

输出证据：

- 订单号。
- 出票状态。
- 支付状态。
- 支付完成时间。
- 订单创建时间。

## 6. 差错状态流转

### 6.1 状态定义

```text
NEW                    规则刚生成，尚未分析
AI_ANALYZED            已生成 AI 分析
WAIT_CHANNEL_CONFIRM   等待渠道确认
WAIT_FINANCE_ADJUST    等待财务调整
CONFIRMED              人工已确认原因
CLOSED                 已关闭
ESCALATED              已升级处理
```

### 6.2 状态流转

```text
NEW
-> AI_ANALYZED
-> CONFIRMED
-> CLOSED

AI_ANALYZED
-> WAIT_CHANNEL_CONFIRM
-> CONFIRMED
-> CLOSED

AI_ANALYZED
-> WAIT_FINANCE_ADJUST
-> CONFIRMED
-> CLOSED

NEW or AI_ANALYZED
-> ESCALATED
```

### 6.3 角色权限

| 角色 | 能力 |
| --- | --- |
| 运营 | 查看数据、执行对账、触发 AI 分析、提交处理备注 |
| 财务 | 确认金额类差错、标记财务调整、关闭差错 |
| 管理员 | 管理规则、管理用户、查看全部审计日志 |

首版权限可以用简单角色判断，不做复杂组织架构和数据权限。

## 7. AI 设计

### 7.1 AI 边界

AI 只做：

- 总结差错原因。
- 基于证据解释可能归因。
- 引用相关规则。
- 给出处理建议。
- 标记是否需要人工确认。

AI 不做：

- 不直接修改差错状态。
- 不直接发起退款、补扣、调账。
- 不覆盖确定性规则结果。
- 不生成财务凭证。

### 7.2 AI 输入

输入包含四类信息：

- 差错基本信息：差错类型、金额差异、状态。
- 关联单据证据：订单、支付、退款、结算。
- 命中的确定性规则：规则编号、触发条件。
- RAG 召回规则：规则标题、规则内容片段、版本。

### 7.3 AI 结构化输出

建议首版不要让模型输出一个抽象 `confidence`，而是输出证据充分性和缺失证据。

```json
{
  "errorType": "FEE_MISMATCH",
  "summary": "渠道结算手续费与平台规则计算结果不一致。",
  "possibleReason": "该渠道结算记录使用了 1.0% 费率，但平台规则中 OTA 渠道应使用 0.8% 费率。",
  "evidenceRefs": [
    {
      "type": "settlement_record",
      "id": "SETTLE202605260001",
      "field": "fee_amount",
      "value": "10.00"
    },
    {
      "type": "rule_document",
      "id": "RULE_FEE_OTA_001",
      "field": "fee_rate",
      "value": "0.8%"
    }
  ],
  "matchedRuleIds": ["RULE_FEE_OTA_001"],
  "missingEvidence": [],
  "suggestedAction": "建议运营向渠道确认手续费费率版本，并由财务复核差异金额。",
  "requiresHumanReview": true,
  "evidenceSufficiency": "HIGH"
}
```

### 7.4 RAG 流程

```text
差错单
-> 构造检索查询
-> 从 rule_chunk 召回 Top 3 规则片段
-> 组装 Prompt
-> 调用 LLM Structured Output
-> 校验 JSON Schema
-> 保存 ai_analysis_record
-> 前端展示结论、证据、引用规则
```

### 7.5 失败处理

- LLM 调用失败：记录失败原因，允许手动重试。
- JSON 解析失败：标记分析失败，并保存原始响应。
- 没有召回规则：仍可生成基础解释，但必须 `requiresHumanReview = true`。
- AI 输出引用了不存在的证据 ID：后端校验失败，不保存为有效分析。

## 8. 后端模块设计

```text
com.aerorecon
├── common              通用返回、异常、分页、审计工具
├── order               订单查询
├── payment             支付流水查询
├── refund              退款流水查询
├── settlement          结算记录查询
├── importdata          CSV 导入
├── reconcile           对账批次、规则执行、差错生成
├── ai                  LLM、Embedding、RAG、结构化输出
├── workflow            差错处理流转
├── audit               审计日志
└── security            登录、角色、权限
```

核心服务：

| 服务 | 职责 |
| --- | --- |
| CsvImportService | 导入模拟订单、支付、退款、结算数据 |
| ReconcileBatchService | 创建和执行对账批次 |
| ReconcileRuleEngine | 调度差错规则 |
| DiscrepancyService | 查询差错、查看证据、更新状态 |
| LlmClient | 封装模型调用 |
| RuleRetrievalService | 规则向量检索 |
| AiAnalysisService | 生成和保存 AI 分析 |
| AuditLogService | 写入审计日志 |

## 9. API 设计

### 9.1 数据导入

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/import/orders` | 导入订单 CSV |
| POST | `/api/import/payments` | 导入支付 CSV |
| POST | `/api/import/refunds` | 导入退款 CSV |
| POST | `/api/import/settlements` | 导入结算 CSV |
| POST | `/api/import/demo-dataset` | 导入内置演示数据 |

### 9.2 基础查询

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/orders` | 订单分页查询 |
| GET | `/api/orders/{orderNo}` | 订单详情 |
| GET | `/api/payments` | 支付流水分页查询 |
| GET | `/api/refunds` | 退款流水分页查询 |
| GET | `/api/settlements` | 结算记录分页查询 |

### 9.3 对账

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/reconcile/batches` | 创建对账批次 |
| POST | `/api/reconcile/batches/{batchNo}/run` | 执行对账 |
| GET | `/api/reconcile/batches` | 批次列表 |
| GET | `/api/reconcile/batches/{batchNo}` | 批次详情 |

### 9.4 差错

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/discrepancies` | 差错分页查询 |
| GET | `/api/discrepancies/{discrepancyNo}` | 差错详情 |
| GET | `/api/discrepancies/{discrepancyNo}/evidence` | 差错证据链 |
| POST | `/api/discrepancies/{discrepancyNo}/actions` | 人工处理动作 |

人工处理动作请求示例：

```json
{
  "action": "CONFIRM",
  "targetStatus": "CONFIRMED",
  "remark": "已确认是 OTA 手续费费率配置不一致。"
}
```

### 9.5 AI

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/discrepancies/{discrepancyNo}/ai-analysis` | 生成 AI 分析 |
| GET | `/api/discrepancies/{discrepancyNo}/ai-analysis/latest` | 查询最新 AI 分析 |
| GET | `/api/ai-analysis/{id}` | 查询指定 AI 分析 |

### 9.6 规则

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/rules` | 规则列表 |
| POST | `/api/rules` | 新增规则 |
| POST | `/api/rules/{id}/chunks/rebuild` | 重建规则切片和向量 |

### 9.7 看板

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/dashboard/summary` | 差错总览 |
| GET | `/api/dashboard/error-types` | 差错类型分布 |
| GET | `/api/dashboard/channels` | 渠道异常排行 |
| GET | `/api/dashboard/ai-adoption` | AI 建议采纳率 |

## 10. 前端页面设计

### 10.1 页面结构

```text
登录页
首页看板
数据导入页
订单列表页
支付流水页
退款流水页
结算记录页
对账批次页
差错列表页
差错详情页
规则库页
审计日志页
```

### 10.2 差错详情页重点区域

差错详情页是演示核心页面。

建议布局：

- 顶部：差错编号、差错类型、状态、严重级别、差异金额。
- 左侧：关联订单、支付、退款、结算证据。
- 中间：规则命中结果和金额对比。
- 右侧：AI 分析侧栏。
- 底部：人工处理时间线和审计日志。

关键操作：

- 生成 AI 分析。
- 重新生成 AI 分析。
- 标记为等待渠道确认。
- 标记为等待财务调整。
- 确认差错原因。
- 关闭差错。
- 升级处理。

## 11. 演示数据设计

首版内置一批可重复导入的演示数据。

### 11.1 数据规模

```text
200 条航旅订单
220 条支付流水
60 条退款流水
180 条结算记录
30 条预期差错
20 条模拟业务规则
```

### 11.2 差错样本分布

| 差错类型 | 数量 |
| --- | ---: |
| AMOUNT_MISMATCH | 8 |
| DUPLICATE_PAYMENT | 5 |
| REFUND_UNMATCHED | 5 |
| SETTLEMENT_DELAYED | 4 |
| FEE_MISMATCH | 5 |
| TICKET_PAYMENT_GAP | 3 |

### 11.3 数据生成原则

- 每条差错都要有明确、可解释的证据。
- 正常数据和异常数据混合，避免一眼全是错误。
- 金额差异要覆盖小额误差、明显超付、退款超额。
- 渠道至少覆盖 APP、OTA、AGENT。
- 日期要覆盖 T+1 结算延迟场景。

## 12. 测试设计

### 12.1 单元测试

重点覆盖规则判断：

- 金额一致时不生成差错。
- 金额不一致时生成 `AMOUNT_MISMATCH`。
- 多笔成功支付且超付时生成 `DUPLICATE_PAYMENT`。
- 退款找不到原支付时生成 `REFUND_UNMATCHED`。
- 手续费误差小于等于 0.01 时不生成差错。
- 出票已完成但无成功支付时生成 `TICKET_PAYMENT_GAP`。

### 12.2 集成测试

使用 Testcontainers 启动 PostgreSQL。

覆盖流程：

```text
导入演示数据
-> 创建对账批次
-> 执行对账
-> 查询差错列表
-> 查询差错详情
-> 生成人工处理动作
-> 校验审计日志
```

### 12.3 AI 测试

AI 不追求完全确定性，但要测试边界：

- Mock `LlmClient` 返回合法 JSON，系统能保存。
- Mock `LlmClient` 返回非法 JSON，系统能标记失败。
- 没有召回规则时，结果必须需要人工确认。
- AI 引用了不存在的证据 ID 时，结果不能作为有效分析保存。

## 13. 12 周执行计划

### 第 1-2 周：业务底座

目标：跑通基础数据和查询。

交付：

- Spring Boot 项目。
- PostgreSQL + Flyway。
- 核心表结构。
- 内置演示数据导入。
- 订单、支付、退款、结算列表和详情接口。
- 前端基础列表页。

验收：

```text
可以一键导入演示数据。
可以按订单号、PNR、渠道查询业务数据。
```

### 第 3-4 周：规则对账

目标：用确定性规则生成差错单。

交付：

- 对账批次。
- 规则引擎。
- 前 3 类差错规则。
- 差错列表和详情页。
- 证据快照。

验收：

```text
点击执行对账后生成差错单。
每条差错都能看到关联证据和规则触发原因。
```

### 第 5-6 周：AI 归因

目标：AI 辅助解释差错。

交付：

- `LlmClient`。
- Prompt 模板。
- JSON Schema 校验。
- AI 分析记录表。
- 差错详情页 AI 分析侧栏。

验收：

```text
单条差错可以生成结构化归因。
AI 结果包含证据引用、处理建议和人工确认标记。
```

### 第 7-8 周：RAG 规则库

目标：让 AI 基于规则解释。

交付：

- 20 条模拟规则文档。
- 规则切片。
- pgvector 检索。
- AI 输出展示规则来源。

验收：

```text
AI 分析能展示引用的规则。
没有相关规则时自动标记需要人工确认。
```

### 第 9-10 周：人工处理与审计

目标：形成完整业务处理闭环。

交付：

- 差错状态流转。
- 处理动作。
- 审计日志。
- 简单角色权限。

验收：

```text
一条差错可以从 NEW 流转到 CLOSED。
每次状态变化都有操作人、时间、备注、前后状态。
```

### 第 11-12 周：展示增强

目标：让项目容易运行、容易理解、容易演示。

交付：

- Docker Compose。
- README。
- 架构图。
- 数据看板。
- 单元测试和集成测试。
- 5 分钟演示脚本。

验收：

```text
其他人可以按照 README 跑起项目。
5 分钟内能演示完整闭环。
可以讲清楚 AI 的边界、业务价值和风险控制。
```

## 14. 5 分钟演示路径

### 第 1 分钟：介绍项目定位

说明：

```text
这是一个航旅支付对账差错归因助手。
确定性规则负责发现差错，AI 负责解释和建议，最终由人工确认。
```

### 第 2 分钟：导入数据并执行对账

操作：

- 打开数据导入页。
- 导入演示数据。
- 打开对账批次页。
- 创建并执行对账批次。

讲解重点：

```text
我没有接真实支付网关，而是用模拟订单、支付、退款、结算数据还原对账场景。
```

### 第 3 分钟：查看差错详情

操作：

- 打开差错列表。
- 筛选 `DUPLICATE_PAYMENT` 或 `FEE_MISMATCH`。
- 进入差错详情。

讲解重点：

```text
差错不是 AI 判断出来的，而是确定性规则生成的。
每条差错都有证据快照，方便复核和审计。
```

### 第 4 分钟：生成 AI 分析

操作：

- 点击生成 AI 分析。
- 展示归因、证据引用、规则来源、处理建议。

讲解重点：

```text
AI 只做辅助解释，不直接改状态、不直接调账、不直接退款。
如果证据不足或没有规则来源，系统会要求人工确认。
```

### 第 5 分钟：人工处理和审计

操作：

- 将差错标记为确认。
- 填写处理备注。
- 关闭差错。
- 展示审计日志。

讲解重点：

```text
资金相关系统最重要的是可控和可追溯。
所以这里保留了人工确认、状态流转和审计日志。
```

## 15. 简历表达

建议写法：

> 独立设计并实现 AeroRecon AI 航旅支付差错归因助手，模拟订单、支付流水、退款流水与渠道结算记录的对账流程，通过确定性规则识别金额不一致、重复支付、退款未匹配等差错，并结合 RAG 与大模型结构化输出生成带证据来源的差错归因和处理建议，支持人工确认、状态流转、审计日志、自动化测试与差错看板。

## 16. 面试叙事

面试时建议重点讲：

- 为什么不用 AI 直接判账：资金场景需要确定性、可审计、可复核。
- 为什么要保留证据快照：差错生成后，即使原始数据变化，也能复盘当时判断依据。
- 为什么要做 RAG：让 AI 的解释基于业务规则，而不是凭空生成。
- 为什么要做人工确认：AI 只是辅助，最终处理动作需要人负责。
- 为什么这是高价值切片：对账、归因、审计、风控边界都能体现真实业务复杂度。

## 17. 待决策事项

以下事项可以在实现前再定，不影响当前设计：

| 事项 | 默认建议 | 说明 |
| --- | --- | --- |
| LLM 供应商 | 通过配置切换 | 不在代码里绑定单一供应商 |
| 前端权限 | 简单角色判断 | 首版不做复杂菜单权限 |
| 登录方式 | 本地账号密码 | 求职演示足够 |
| Embedding 模型 | 通过配置切换 | 便于本地 mock 或接真实 API |
| 是否做异步批处理 | P1 再做 | P0 同步执行更简单可演示 |

