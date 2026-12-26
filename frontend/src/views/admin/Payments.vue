<template>
  <div class="adm-page">
    <div class="adm-page-title">
      <div>
        <h2>支付流水</h2>
        <p>记录所有订单支付、续租支付与退款流水。净收入 = 支付与续租入账 − 退款。</p>
      </div>
      <el-button @click="load">
        <el-icon style="margin-right: 4px"><Refresh /></el-icon>刷新
      </el-button>
    </div>

    <div class="adm-toolbar">
      <el-input v-model="query.paymentNo" placeholder="支付单号" clearable style="width: 230px" @keyup.enter="onSearch" @clear="onSearch" />
      <el-input v-model="query.orderNo" placeholder="关联订单号" clearable style="width: 230px" @keyup.enter="onSearch" @clear="onSearch" />
      <el-select v-model="query.bizType" placeholder="业务类型" clearable style="width: 130px" @change="onSearch">
        <el-option v-for="(v, k) in PAY_BIZ_TYPES" :key="k" :value="Number(k)" :label="v.label" />
      </el-select>
      <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 120px" @change="onSearch">
        <el-option v-for="(v, k) in PAY_STATUS" :key="k" :value="Number(k)" :label="v.label" />
      </el-select>
      <el-button type="primary" plain @click="onSearch">查询</el-button>
      <el-button link @click="resetQuery">重置</el-button>
    </div>

    <div class="adm-table-card">
      <el-table v-loading="loading" :data="records" style="width: 100%">
        <el-table-column label="支付单号" min-width="200">
          <template #default="{ row }">
            <button type="button" class="copy-no num" title="点击复制支付单号" @click="copy(row.paymentNo)">{{ row.paymentNo }}</button>
            <div v-if="row.tradeNo" class="sub-line num">流水 {{ row.tradeNo }}</div>
          </template>
        </el-table-column>
        <el-table-column label="关联订单" min-width="190">
          <template #default="{ row }">
            <span class="num">{{ row.orderNo || '—' }}</span>
            <div v-if="row.extendDays" class="sub-line">续租 {{ row.extendDays }} 天</div>
          </template>
        </el-table-column>
        <el-table-column label="用户" min-width="130">
          <template #default="{ row }">
            <div class="u-main">{{ row.nickname || row.username || '—' }}</div>
            <div class="sub-line num">@{{ row.username }}</div>
          </template>
        </el-table-column>
        <el-table-column label="业务类型" width="110" align="center">
          <template #default="{ row }">
            <span class="pill" :class="'pill-' + (PAY_BIZ_TYPES[row.bizType]?.tone || 'muted')">{{ PAY_BIZ_TYPES[row.bizType]?.label || row.bizTypeText }}</span>
          </template>
        </el-table-column>
        <el-table-column label="金额" width="120" align="right">
          <template #default="{ row }">
            <b class="num amount" :class="row.bizType === 3 ? 'out' : 'in'">{{ row.bizType === 3 ? '−' : '+' }}¥{{ money2(row.amount) }}</b>
          </template>
        </el-table-column>
        <el-table-column label="支付方式" width="120" align="center">
          <template #default="{ row }">
            <span class="pay-type" :class="row.payType === 'ALIPAY' ? 'ali' : 'wx'">{{ PAY_TYPES[row.payType] || row.payTypeText || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <span class="pill" :class="'pill-' + (PAY_STATUS[row.status]?.tone || 'muted')">{{ PAY_STATUS[row.status]?.label || row.statusText }}</span>
          </template>
        </el-table-column>
        <el-table-column label="时间" width="150">
          <template #default="{ row }">
            <div class="num time-main">{{ fmtDateTime(row.payTime || row.createTime) }}</div>
            <div class="sub-line">{{ row.payTime ? '支付时间' : '创建时间' }}</div>
          </template>
        </el-table-column>
        <template #empty>
          <EmptyBlock compact title="没有匹配的流水记录" desc="调整单号、业务类型或状态筛选后再试试。" />
        </template>
      </el-table>
      <div v-if="total > size" class="adm-pager">
        <el-pagination background layout="total, prev, pager, next" :total="total" :page-size="size" :current-page="page" @current-change="onPage" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { adminApi } from '@/api'
import { PAY_BIZ_TYPES, PAY_STATUS, PAY_TYPES } from '@/utils/constants'
import { money2, fmtDateTime } from '@/utils/format'
import EmptyBlock from '@/components/EmptyBlock.vue'

const loading = ref(false)
const records = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const query = reactive({ paymentNo: '', orderNo: '', bizType: null, status: null })

async function load() {
  loading.value = true
  try {
    const data = await adminApi.payments({
      page: page.value,
      size,
      paymentNo: query.paymentNo.trim() || undefined,
      orderNo: query.orderNo.trim() || undefined,
      bizType: query.bizType ?? undefined,
      status: query.status ?? undefined
    })
    records.value = data.records || []
    total.value = Number(data.total || 0)
  } finally {
    loading.value = false
  }
}

function onSearch() {
  page.value = 1
  load()
}

function resetQuery() {
  query.paymentNo = ''
  query.orderNo = ''
  query.bizType = null
  query.status = null
  onSearch()
}

function onPage(p) {
  page.value = p
  load()
}

async function copy(text) {
  try {
    await navigator.clipboard.writeText(text)
    ElMessage.success('支付单号已复制')
  } catch (e) {
    ElMessage.info(text)
  }
}

onMounted(load)
</script>

<style scoped>
.copy-no {
  background: none;
  border: none;
  padding: 0;
  font-size: 13px;
  font-weight: 600;
  color: var(--ink);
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
  line-height: 1.5;
}
.u-main {
  font-size: 13.5px;
  font-weight: 600;
  color: var(--ink);
  line-height: 1.5;
}
.amount {
  font-size: 14px;
  white-space: nowrap;
}
.amount.in {
  color: var(--green);
}
.amount.out {
  color: var(--red);
}
.pay-type {
  display: inline-flex;
  align-items: center;
  height: 24px;
  padding: 0 9px;
  border-radius: 7px;
  font-size: 12px;
  font-weight: 600;
}
.pay-type.ali {
  background: #e8f1ff;
  color: #1a6fe0;
}
.pay-type.wx {
  background: #e6f7ec;
  color: #12954b;
}
.time-main {
  font-size: 13px;
  color: var(--ink-2);
  line-height: 1.5;
}
</style>
