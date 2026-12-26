<template>
  <div class="adm-page">
    <div class="adm-page-title">
      <div>
        <h2>订单管理</h2>
        <p>审核用户订单、处理归还验收结算。订单状态流转：待支付 → 待审核 → 租赁中 → 待归还 → 已完成。</p>
      </div>
      <el-button @click="load">
        <el-icon style="margin-right: 4px"><Refresh /></el-icon>刷新
      </el-button>
    </div>

    <div class="status-tabs" role="tablist">
      <button
        v-for="t in statusTabs"
        :key="t.value"
        type="button"
        role="tab"
        class="status-tab"
        :class="{ active: query.status === t.value }"
        :aria-selected="query.status === t.value"
        @click="pickStatus(t.value)"
      >
        <i v-if="t.tone" class="st-dot" :class="'dot-' + t.tone"></i>{{ t.label }}
      </button>
    </div>

    <div class="adm-toolbar">
      <el-input v-model="query.orderNo" placeholder="订单号" clearable style="width: 220px" @keyup.enter="onSearch" @clear="onSearch" />
      <el-input v-model="query.keyword" placeholder="收件人 / 手机号 / 电脑名称" clearable style="width: 240px" @keyup.enter="onSearch" @clear="onSearch" />
      <el-button type="primary" plain @click="onSearch">查询</el-button>
      <el-button link @click="resetQuery">重置</el-button>
      <span class="grow"></span>
      <span class="toolbar-count">共 <b class="num">{{ total }}</b> 笔订单</span>
    </div>

    <div class="adm-table-card">
      <el-table v-loading="loading" :data="records" style="width: 100%">
        <el-table-column label="订单信息" min-width="250">
          <template #default="{ row }">
            <div class="ord-head">
              <img :src="row.computerImage || '/images/pc-01.svg'" :alt="row.computerName" class="ord-thumb" />
              <div class="ord-main">
                <div class="ord-pc">{{ row.computerName }}</div>
                <button type="button" class="copy-no num" title="点击复制订单号" @click="copy(row.orderNo)">{{ row.orderNo }}</button>
              </div>
            </div>
            <div class="sub-line num">下单于 {{ fmtDateTimeFull(row.createTime) }}</div>
          </template>
        </el-table-column>
        <el-table-column label="用户 / 收件人" min-width="170">
          <template #default="{ row }">
            <div class="u-main">{{ row.nickname || row.username || '—' }} <span class="faint num">@{{ row.username }}</span></div>
            <div class="sub-line">{{ row.receiverName }} · <span class="num">{{ row.receiverPhone }}</span></div>
            <div class="sub-line clamp">{{ row.receiverAddress }}</div>
          </template>
        </el-table-column>
        <el-table-column label="租期" width="170">
          <template #default="{ row }">
            <div class="num date-range">{{ fmtDate(row.startDate) }} → {{ fmtDate(row.endDate) }}</div>
            <div class="sub-line">{{ row.days }} 天<template v-if="row.renewCount > 0"> · 已续租 {{ row.renewCount }} 次</template></div>
          </template>
        </el-table-column>
        <el-table-column label="订单金额" width="130" align="right">
          <template #default="{ row }">
            <b class="num price">¥{{ money2(row.totalAmount) }}</b>
            <div v-if="Number(row.renewAmount) > 0" class="sub-line num">含续租 ¥{{ money2(row.renewAmount) }}</div>
            <div class="sub-line num">押金 ¥{{ money2(row.depositAmount) }}</div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="130">
          <template #default="{ row }">
            <OrderStatusPill :status="row.status" dot />
            <div v-if="row.status === 2 && row.overdueDays > 0" class="overdue num">已逾期 {{ row.overdueDays }} 天</div>
            <div v-else-if="row.status === 3 && row.overdueDays > 0" class="overdue num">逾期归还 {{ row.overdueDays }} 天</div>
            <div v-else-if="row.status === 3" class="sub-line">等待验收</div>
            <div v-else-if="row.status === 1" class="sub-line">等待审核</div>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" align="center" fixed="right">
          <template #default="{ row }">
            <template v-if="row.status === 1">
              <el-button size="small" type="primary" :loading="actingId === row.id" @click="onApprove(row)">通过</el-button>
              <el-button size="small" type="danger" plain @click="openReject(row)">拒绝</el-button>
            </template>
            <el-button v-else-if="row.status === 3" size="small" type="warning" @click="openSettle(row)">验收结算</el-button>
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <EmptyBlock compact title="没有符合条件的订单" desc="切换状态筛选或调整关键词后再试试。" />
        </template>
      </el-table>
      <div v-if="total > size" class="adm-pager">
        <el-pagination background layout="total, prev, pager, next" :total="total" :page-size="size" :current-page="page" @current-change="onPage" />
      </div>
    </div>

    <!-- 详情抽屉 -->
    <OrderDetailDrawer v-model="detailVisible" :order-id="detailId" admin />

    <!-- 拒绝订单 -->
    <el-dialog v-model="rejectVisible" title="拒绝订单" width="min(480px, 92vw)">
      <div v-if="rejectOrder" class="dlg-order">
        <img :src="rejectOrder.computerImage || '/images/pc-01.svg'" alt="" class="dlg-thumb" />
        <div>
          <div class="dlg-pc">{{ rejectOrder.computerName }}</div>
          <div class="sub-line num">{{ rejectOrder.orderNo }} · {{ rejectOrder.nickname || rejectOrder.username }} · ¥{{ money2(rejectOrder.totalAmount) }}</div>
        </div>
      </div>
      <el-alert type="warning" :closable="false" show-icon title="拒绝后系统将自动全额退款（¥{{ money2(rejectOrder?.totalAmount) }}）并释放已占用的库存，操作不可撤销。" class="dlg-alert" />
      <el-form label-position="top">
        <el-form-item label="拒绝原因" required>
          <el-input v-model="rejectReason" type="textarea" :rows="3" maxlength="200" show-word-limit placeholder="请填写拒绝原因，用户将在订单详情中看到" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="rejectVisible = false">取消</el-button>
        <el-button type="danger" :loading="rejecting" @click="submitReject">确认拒绝并退款</el-button>
      </template>
    </el-dialog>

    <!-- 归还验收结算 -->
    <el-dialog v-model="settleVisible" title="归还验收结算" width="min(600px, 94vw)" :close-on-click-modal="false">
      <div v-if="settleLoading" class="settle-loading">正在加载订单信息…</div>
      <template v-else-if="settleOrder">
        <div class="dlg-order">
          <img :src="settleOrder.computerImage || '/images/pc-01.svg'" alt="" class="dlg-thumb" />
          <div class="dlg-order-main">
            <div class="dlg-pc">{{ settleOrder.computerName }}</div>
            <div class="sub-line num">{{ settleOrder.orderNo }} · {{ settleOrder.receiverName }} · 租期 {{ fmtDate(settleOrder.startDate) }} 至 {{ fmtDate(settleOrder.endDate) }}（{{ settleOrder.days }} 天）</div>
          </div>
        </div>

        <div class="settle-cols">
          <el-form label-position="top" class="settle-form">
            <el-form-item label="实际归还日期">
              <el-date-picker
                v-model="settleForm.actualReturnDate"
                type="date"
                value-format="YYYY-MM-DD"
                :clearable="false"
                :disabled-date="(d) => beforeStart(d, settleOrder)"
                style="width: 100%"
              />
              <div class="field-tip">应还日期 {{ fmtDate(settleOrder.endDate) }}，超期按日租金 1.5 倍计收逾期费；实际归还日期不能晚于今天</div>
            </el-form-item>
            <el-form-item label="损坏赔偿费用（元）">
              <el-input-number v-model="settleForm.damageFee" :min="0" :max="99999" :precision="2" :step="50" controls-position="right" style="width: 100%" />
              <div class="field-tip">外观完好、功能正常请填 0</div>
            </el-form-item>
            <el-form-item label="验收说明">
              <el-input v-model="settleForm.inspectNote" type="textarea" :rows="3" maxlength="400" show-word-limit placeholder="记录外观、屏幕、配件与功能检查情况" />
            </el-form-item>
          </el-form>

          <div class="settle-preview">
            <div class="sp-title">结算预览</div>
            <div class="sp-row"><span>日租金</span><b class="num">¥{{ money2(settleOrder.dailyRent) }}</b></div>
            <div class="sp-row"><span>已收押金</span><b class="num">¥{{ money2(settleOrder.depositAmount) }}</b></div>
            <div class="sp-sep"></div>
            <div class="sp-row" :class="{ hot: preview.overdueDays > 0 }">
              <span>逾期 {{ preview.overdueDays }} 天 × 1.5 倍</span><b class="num">¥{{ money2(preview.overdueFee) }}</b>
            </div>
            <div class="sp-row"><span>损坏赔偿</span><b class="num">¥{{ money2(preview.damageFee) }}</b></div>
            <div class="sp-row"><span>扣减合计</span><b class="num">¥{{ money2(preview.deduct) }}</b></div>
            <div class="sp-sep"></div>
            <div class="sp-total refund">
              <span>应退押金</span>
              <strong class="num">¥{{ money2(preview.refund) }}</strong>
            </div>
            <div v-if="preview.extra > 0" class="sp-total extra">
              <span>押金不足，需补缴</span>
              <strong class="num">¥{{ money2(preview.extra) }}</strong>
            </div>
            <p class="sp-note">结算后订单状态变为「已完成」，电脑库存自动 +1；应退押金将生成一笔原路退回的退款流水。</p>
          </div>
        </div>
      </template>
      <template #footer>
        <el-button @click="settleVisible = false">取消</el-button>
        <el-button type="primary" :loading="settling" :disabled="settleLoading || !settleOrder" @click="submitSettle">确认验收并结算</el-button>
      </template>
    </el-dialog>

    <!-- 结算结果 -->
    <el-dialog v-model="resultVisible" title="验收结算完成" width="min(440px, 92vw)">
      <div v-if="result" class="result-box">
        <div class="rb-hero" :class="result.extraFee > 0 ? 'warn' : 'ok'">
          <span>{{ result.extraFee > 0 ? '需向用户追缴' : '应退还用户押金' }}</span>
          <strong class="num">¥{{ money2(result.extraFee > 0 ? result.extraFee : result.refundAmount) }}</strong>
          <em class="num">订单 {{ result.orderNo }}</em>
        </div>
        <div class="rb-rows">
          <div class="rb-row"><span>逾期天数</span><b class="num">{{ result.overdueDays }} 天</b></div>
          <div class="rb-row"><span>逾期费用</span><b class="num">¥{{ money2(result.overdueFee) }}</b></div>
          <div class="rb-row"><span>损坏赔偿</span><b class="num">¥{{ money2(result.damageFee) }}</b></div>
          <div class="rb-row"><span>扣减合计</span><b class="num">¥{{ money2(result.deductAmount) }}</b></div>
          <div class="rb-row"><span>实退押金</span><b class="num">¥{{ money2(result.refundAmount) }}</b></div>
          <div class="rb-row"><span>需补缴金额</span><b class="num">¥{{ money2(result.extraFee) }}</b></div>
        </div>
      </div>
      <template #footer>
        <el-button type="primary" @click="resultVisible = false">完成</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi } from '@/api'
import { ORDER_STATUS } from '@/utils/constants'
import { money2, fmtDate, fmtDateTimeFull, todayStr, daysBetween } from '@/utils/format'
import OrderStatusPill from '@/components/OrderStatusPill.vue'
import OrderDetailDrawer from '@/components/OrderDetailDrawer.vue'
import EmptyBlock from '@/components/EmptyBlock.vue'

const route = useRoute()
const router = useRouter()

const statusTabs = [
  { value: null, label: '全部' },
  ...[0, 1, 2, 3, 4, 5, 6].map((s) => ({ value: s, label: ORDER_STATUS[s].label, tone: ORDER_STATUS[s].tone }))
]

const loading = ref(false)
const records = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const actingId = ref(null)
const query = reactive({ orderNo: '', keyword: '', status: null })

function statusFromRoute() {
  const raw = route.query.status
  if (raw === undefined || raw === null || raw === '') return null
  const n = Number(raw)
  return Number.isInteger(n) && ORDER_STATUS[n] ? n : null
}

async function load() {
  loading.value = true
  try {
    const data = await adminApi.orders({
      page: page.value,
      size,
      orderNo: query.orderNo.trim() || undefined,
      keyword: query.keyword.trim() || undefined,
      status: query.status ?? undefined
    })
    records.value = data.records || []
    total.value = Number(data.total || 0)
  } finally {
    loading.value = false
  }
}

function pickStatus(val) {
  query.status = val
  page.value = 1
  const q = { ...route.query }
  if (val === null) delete q.status
  else q.status = String(val)
  router.replace({ query: q })
  load()
}

// 看板等页面通过 /admin/orders?status=1 跳转进来时同步筛选条件
watch(
  () => route.query.status,
  () => {
    const s = statusFromRoute()
    if (s !== query.status) {
      query.status = s
      page.value = 1
      load()
    }
  }
)

function onSearch() {
  page.value = 1
  load()
}

function resetQuery() {
  query.orderNo = ''
  query.keyword = ''
  query.status = null
  page.value = 1
  router.replace({ query: {} })
  load()
}

function onPage(p) {
  page.value = p
  load()
}

async function copy(text) {
  try {
    await navigator.clipboard.writeText(text)
    ElMessage.success('订单号已复制')
  } catch (e) {
    ElMessage.info(text)
  }
}

// ==================== 详情 ====================
const detailVisible = ref(false)
const detailId = ref(null)
function openDetail(row) {
  detailId.value = row.id
  detailVisible.value = true
}

// ==================== 审核通过 ====================
async function onApprove(row) {
  try {
    await ElMessageBox.confirm(
      `确认通过「${row.nickname || row.username}」的订单吗？通过后订单进入租赁中，库存转为已租出并计入热门排行榜。`,
      '审核通过',
      { confirmButtonText: '确认通过', cancelButtonText: '取消', type: 'info' }
    )
  } catch (e) {
    return
  }
  actingId.value = row.id
  try {
    await adminApi.approveOrder(row.id)
    ElMessage.success('审核已通过，订单进入租赁中')
    load()
  } finally {
    actingId.value = null
  }
}

// ==================== 审核拒绝 ====================
const rejectVisible = ref(false)
const rejecting = ref(false)
const rejectOrder = ref(null)
const rejectReason = ref('')

function openReject(row) {
  rejectOrder.value = row
  rejectReason.value = ''
  rejectVisible.value = true
}

async function submitReject() {
  if (!rejectReason.value.trim()) {
    ElMessage.warning('请填写拒绝原因')
    return
  }
  rejecting.value = true
  try {
    await adminApi.rejectOrder(rejectOrder.value.id, rejectReason.value.trim())
    ElMessage.success('订单已拒绝，款项已原路退回，库存已释放')
    rejectVisible.value = false
    load()
  } finally {
    rejecting.value = false
  }
}

// ==================== 归还验收结算 ====================
const settleVisible = ref(false)
const settleLoading = ref(false)
const settling = ref(false)
const settleOrder = ref(null)
const settleForm = reactive({ actualReturnDate: '', damageFee: 0, inspectNote: '' })

function round2(n) {
  return Math.round((Number(n) + Number.EPSILON) * 100) / 100
}

// 结算弹窗的日期选择器与后端校验口径一致：只能选“起租日期 ～ 今天”之间的日期，
// 不能早于起租日，也不能晚于今天（未来日期没有意义，后端同样会拒绝）
function beforeStart(date, order) {
  const d = fmtDateOf(date)
  if (order?.startDate && daysBetween(order.startDate, d) < 0) return true
  // 实际归还日期不能晚于今天（后端同样校验）
  return daysBetween(todayStr(), d) > 0
}

function fmtDateOf(d) {
  const p = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`
}

const preview = computed(() => {
  const o = settleOrder.value
  if (!o) return { overdueDays: 0, overdueFee: 0, damageFee: 0, deduct: 0, refund: 0, extra: 0 }
  const date = settleForm.actualReturnDate || todayStr()
  const overdueDays = Math.max(0, daysBetween(o.endDate, date))
  const overdueFee = round2(Number(o.dailyRent || 0) * 1.5 * overdueDays)
  const damageFee = round2(Number(settleForm.damageFee || 0))
  const deduct = round2(overdueFee + damageFee)
  const deposit = Number(o.depositAmount || 0)
  const diff = round2(deposit - deduct)
  return {
    overdueDays,
    overdueFee,
    damageFee,
    deduct,
    refund: Math.max(0, diff),
    extra: diff < 0 ? round2(-diff) : 0
  }
})

async function openSettle(row) {
  settleOrder.value = null
  Object.assign(settleForm, { actualReturnDate: todayStr(), damageFee: 0, inspectNote: '' })
  settleVisible.value = true
  settleLoading.value = true
  try {
    settleOrder.value = await adminApi.orderDetail(row.id)
    // 如果用户提交归还申请时已逾期，默认按今天验收
    settleForm.actualReturnDate = todayStr()
  } finally {
    settleLoading.value = false
  }
}

async function submitSettle() {
  if (!settleForm.actualReturnDate) {
    ElMessage.warning('请选择实际归还日期')
    return
  }
  const p = preview.value
  try {
    await ElMessageBox.confirm(
      p.extra > 0
        ? `结算后将扣完押金，并向用户追缴 ¥${money2(p.extra)}，确认继续吗？`
        : `结算后将向用户退还押金 ¥${money2(p.refund)}，确认继续吗？`,
      '确认结算',
      { confirmButtonText: '确认结算', cancelButtonText: '再检查一下', type: 'warning' }
    )
  } catch (e) {
    return
  }
  settling.value = true
  try {
    const res = await adminApi.settleReturn(settleOrder.value.id, {
      actualReturnDate: settleForm.actualReturnDate,
      damageFee: Number(settleForm.damageFee || 0),
      inspectNote: settleForm.inspectNote.trim()
    })
    settleVisible.value = false
    result.value = res
    resultVisible.value = true
    load()
  } finally {
    settling.value = false
  }
}

const resultVisible = ref(false)
const result = ref(null)

onMounted(() => {
  query.status = statusFromRoute()
  load()
})
</script>

<style scoped>
.status-tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 14px;
}
.status-tab {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 34px;
  padding: 0 14px;
  border-radius: 999px;
  border: 1.5px solid var(--line);
  background: #fff;
  font-size: 13px;
  font-weight: 600;
  color: var(--ink-2);
  cursor: pointer;
  transition: border-color 0.15s, background 0.15s, color 0.15s;
}
.status-tab:hover {
  border-color: #c6cedb;
}
.status-tab.active {
  background: var(--ink);
  border-color: var(--ink);
  color: #fff;
}
.st-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  display: inline-block;
}
.dot-warn { background: #f5a524; }
.dot-violet { background: var(--violet); }
.dot-info { background: var(--cobalt); }
.dot-success { background: var(--green); }
.dot-muted { background: #9aa3b0; }
.dot-danger { background: var(--red); }
.toolbar-count {
  font-size: 13px;
  color: var(--ink-3);
}
.toolbar-count b {
  color: var(--ink);
  font-size: 15px;
}
.ord-head {
  display: flex;
  align-items: center;
  gap: 10px;
}
.ord-thumb {
  width: 52px;
  height: 38px;
  object-fit: cover;
  border-radius: 8px;
  background: var(--paper-2);
  flex-shrink: 0;
}
.ord-main {
  min-width: 0;
}
.ord-pc {
  font-size: 13.5px;
  font-weight: 700;
  color: var(--ink);
  line-height: 1.45;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  max-width: 220px;
}
.copy-no {
  background: none;
  border: none;
  padding: 0;
  margin-top: 1px;
  font-size: 12px;
  font-weight: 500;
  color: var(--ink-3);
  cursor: pointer;
  text-align: left;
  border-bottom: 1px dashed transparent;
}
.copy-no:hover {
  color: var(--cobalt);
  border-bottom-color: var(--cobalt);
}
.sub-line {
  font-size: 12px;
  color: var(--ink-4);
  line-height: 1.55;
  margin-top: 3px;
}
.sub-line.clamp {
  display: -webkit-box;
  -webkit-line-clamp: 1;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.u-main {
  font-size: 13.5px;
  font-weight: 600;
  color: var(--ink);
  line-height: 1.5;
}
.u-main .faint {
  font-weight: 400;
  font-size: 12px;
}
.date-range {
  font-size: 13px;
  color: var(--ink-2);
  line-height: 1.5;
  white-space: nowrap;
}
.price {
  font-size: 14.5px;
  color: var(--ink);
}
.overdue {
  margin-top: 4px;
  font-size: 12px;
  font-weight: 600;
  color: var(--red);
}
.dlg-order {
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 11px 13px;
  border-radius: 12px;
  background: var(--paper-2);
  margin-bottom: 14px;
}
.dlg-thumb {
  width: 64px;
  height: 46px;
  object-fit: cover;
  border-radius: 8px;
  background: #fff;
  flex-shrink: 0;
}
.dlg-order-main {
  min-width: 0;
}
.dlg-pc {
  font-size: 14px;
  font-weight: 700;
  color: var(--ink);
  line-height: 1.5;
}
.dlg-order .sub-line {
  margin-top: 1px;
}
.dlg-alert {
  margin-bottom: 14px;
  border-radius: 10px;
}
.settle-loading {
  padding: 30px 0;
  text-align: center;
  color: var(--ink-4);
  font-size: 13px;
}
.settle-cols {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 230px;
  gap: 18px;
  align-items: start;
}
.field-tip {
  font-size: 12px;
  color: var(--ink-4);
  line-height: 1.5;
  margin-top: 4px;
}
.settle-preview {
  padding: 14px 15px;
  border-radius: 14px;
  background: var(--ink);
  color: #fff;
}
.sp-title {
  font-size: 12px;
  font-weight: 600;
  color: rgba(255, 255, 255, 0.55);
  margin-bottom: 10px;
}
.sp-row {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  gap: 8px;
  font-size: 12.5px;
  line-height: 1.6;
  padding: 3px 0;
  color: rgba(255, 255, 255, 0.72);
}
.sp-row b {
  font-weight: 600;
  color: #fff;
  white-space: nowrap;
}
.sp-row.hot b {
  color: var(--yellow);
}
.sp-sep {
  height: 1px;
  background: rgba(255, 255, 255, 0.12);
  margin: 8px 0;
}
.sp-total {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: 4px 0;
  font-size: 12.5px;
  color: rgba(255, 255, 255, 0.72);
}
.sp-total strong {
  font-size: 23px;
  font-weight: 700;
  letter-spacing: -0.01em;
}
.sp-total.refund strong {
  color: #6ee7b7;
}
.sp-total.extra {
  margin-top: 6px;
  padding-top: 8px;
  border-top: 1px dashed rgba(255, 255, 255, 0.16);
}
.sp-total.extra strong {
  color: #ff8d8d;
  font-size: 18px;
}
.sp-note {
  margin-top: 10px;
  font-size: 11.5px;
  line-height: 1.65;
  color: rgba(255, 255, 255, 0.5);
}
.result-box {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.rb-hero {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: 16px 18px;
  border-radius: 14px;
  background: var(--paper-2);
}
.rb-hero span {
  font-size: 12.5px;
  color: var(--ink-3);
}
.rb-hero strong {
  font-size: 32px;
  font-weight: 700;
  letter-spacing: -0.02em;
  line-height: 1.2;
}
.rb-hero.ok strong {
  color: var(--green);
}
.rb-hero.warn strong {
  color: var(--red);
}
.rb-hero em {
  font-style: normal;
  font-size: 12px;
  color: var(--ink-4);
  margin-top: 2px;
}
.rb-rows {
  display: flex;
  flex-direction: column;
}
.rb-row {
  display: flex;
  justify-content: space-between;
  padding: 8px 2px;
  font-size: 13.5px;
  color: var(--ink-2);
  border-bottom: 1px dashed var(--line);
}
.rb-row:last-child {
  border-bottom: none;
}
.rb-row b {
  font-weight: 600;
  color: var(--ink);
}
@media (max-width: 720px) {
  .settle-cols {
    grid-template-columns: 1fr;
  }
}
</style>
