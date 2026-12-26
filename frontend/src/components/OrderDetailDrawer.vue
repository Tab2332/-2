<template>
  <el-drawer
    :model-value="modelValue"
    size="min(680px, 100vw)"
    :title="admin ? '订单详情 · 管理视图' : '订单详情'"
    @update:model-value="$emit('update:modelValue', $event)"
  >
    <div v-loading="loading" class="od">
      <template v-if="detail">
        <div class="od-head">
          <div>
            <div class="od-no num">{{ detail.orderNo }}</div>
            <div class="od-sub">下单时间 {{ fmtDateTimeFull(detail.createTime) }}</div>
          </div>
          <OrderStatusPill :status="detail.status" dot />
        </div>

        <div v-if="detail.status === 6" class="od-alert danger">
          <strong>审核未通过</strong>
          <span>{{ detail.rejectReason || '未通过平台审核' }}</span>
        </div>
        <div v-else-if="detail.status === 5" class="od-alert">
          <strong>订单已取消</strong>
          <span>{{ detail.cancelReason || '用户主动取消订单' }}（支付的款项已按规则退回）</span>
        </div>
        <div v-else-if="detail.overdueDays > 0 && (detail.status === 2 || detail.status === 3)" class="od-alert danger">
          <strong>已逾期 {{ detail.overdueDays }} 天</strong>
          <span>应还日期 {{ detail.endDate }}，逾期将按日租金的 1.5 倍/天从押金中扣除。</span>
        </div>

        <!-- 进度 -->
        <section class="od-section">
          <h4>订单进度</h4>
          <ol class="steps">
            <li v-for="(s, i) in steps" :key="i" :class="{ done: s.done, danger: s.danger }">
              <span class="step-dot"></span>
              <div class="step-main">
                <div class="step-title">{{ s.title }}<span v-if="s.time" class="step-time num">{{ fmtDateTime(s.time) }}</span></div>
                <div class="step-desc">{{ s.desc }}</div>
              </div>
            </li>
          </ol>
        </section>

        <!-- 电脑信息 -->
        <section class="od-section">
          <h4>租赁电脑</h4>
          <div class="prod">
            <img :src="detail.computerImage" :alt="detail.computerName" />
            <div class="prod-info">
              <div class="prod-name">{{ detail.computerName }}</div>
              <div class="prod-meta">日租金 ¥{{ money(detail.dailyRent) }} · 押金 ¥{{ money(detail.deposit) }} · 已续租 {{ detail.renewCount || 0 }} 次</div>
              <div class="prod-period num">
                {{ detail.startDate }} → {{ detail.endDate }}
                <span class="days">共 {{ detail.days }} 天</span>
              </div>
            </div>
          </div>
        </section>

        <!-- 费用明细 -->
        <section class="od-section">
          <h4>费用明细</h4>
          <div class="fee-grid">
            <div class="fee-row"><span>租金（¥{{ money(detail.dailyRent) }} × {{ detail.days }} 天）</span><b class="num">¥{{ money2(detail.rentAmount) }}</b></div>
            <div class="fee-row"><span>押金</span><b class="num">¥{{ money2(detail.depositAmount) }}</b></div>
            <div v-if="Number(detail.renewAmount) > 0" class="fee-row"><span>续租追加租金</span><b class="num">¥{{ money2(detail.renewAmount) }}</b></div>
            <div class="fee-row total"><span>首付合计（已支付）</span><b class="num">¥{{ money2(detail.totalAmount) }}</b></div>
            <div v-if="totalRefund > 0" class="fee-row refund"><span>已退款合计</span><b class="num">-¥{{ money2(totalRefund) }}</b></div>
          </div>
        </section>

        <!-- 归还验收 -->
        <section v-if="detail.returnRecord" class="od-section">
          <h4>归还验收</h4>
          <div class="fee-grid">
            <div class="fee-row"><span>申请归还时间</span><b class="num">{{ fmtDateTimeFull(detail.returnRecord.applyTime) }}</b></div>
            <div class="fee-row"><span>验收状态</span><b>{{ detail.returnRecord.status === 1 ? '已完成验收' : '待工作人员验收' }}</b></div>
            <template v-if="detail.returnRecord.status === 1">
              <div class="fee-row"><span>实际归还日期 · 逾期 {{ detail.returnRecord.overdueDays }} 天</span><b class="num">{{ detail.returnRecord.actualReturnDate || '—' }}</b></div>
              <div class="fee-row"><span>逾期费用</span><b class="num">¥{{ money2(detail.returnRecord.overdueFee) }}</b></div>
              <div class="fee-row"><span>损坏赔偿</span><b class="num">¥{{ money2(detail.returnRecord.damageFee) }}</b></div>
              <div class="fee-row"><span>押金扣减合计</span><b class="num">¥{{ money2(detail.returnRecord.deductAmount) }}</b></div>
              <div class="fee-row refund"><span>实际退还押金</span><b class="num">¥{{ money2(detail.returnRecord.refundAmount) }}</b></div>
              <div v-if="Number(detail.returnRecord.extraFee) > 0" class="fee-row danger"><span>押金不足需补缴</span><b class="num">¥{{ money2(detail.returnRecord.extraFee) }}</b></div>
              <div class="fee-note">
                验收说明：{{ detail.returnRecord.inspectNote || '无' }}
                <span v-if="detail.returnRecord.inspector"> · 验收人：{{ detail.returnRecord.inspector }}</span>
              </div>
            </template>
          </div>
        </section>

        <!-- 评价 -->
        <section v-if="detail.review" class="od-section">
          <h4>用户评价</h4>
          <div class="review-box">
            <div class="review-top">
              <el-rate :model-value="detail.review.rating" disabled />
              <span class="num faint">{{ fmtDateTime(detail.review.createTime) }}</span>
            </div>
            <p class="review-content">{{ detail.review.content }}</p>
            <div v-if="detail.review.reply" class="review-reply">
              <strong>平台回复</strong>
              <span>{{ detail.review.reply }}</span>
            </div>
          </div>
        </section>

        <!-- 收货信息 -->
        <section class="od-section">
          <h4>{{ admin ? '下单用户与收货信息' : '收货信息' }}</h4>
          <div class="info-grid">
            <div v-if="admin" class="info-item"><label>下单用户</label><span>{{ detail.nickname || detail.username }}（{{ detail.username }}）</span></div>
            <div class="info-item"><label>收货人</label><span>{{ detail.receiverName }}</span></div>
            <div class="info-item"><label>联系电话</label><span class="num">{{ detail.receiverPhone }}</span></div>
            <div class="info-item wide"><label>收货地址</label><span>{{ detail.receiverAddress }}</span></div>
            <div v-if="detail.remark" class="info-item wide"><label>备注</label><span>{{ detail.remark }}</span></div>
          </div>
        </section>

        <!-- 支付记录 -->
        <section class="od-section">
          <h4>支付记录</h4>
          <div class="pay-list">
            <div v-for="p in detail.payments" :key="p.id" class="pay-item">
              <div class="pay-left">
                <span class="pill" :class="'pill-' + (PAY_BIZ_TYPES[p.bizType]?.tone || 'muted')">{{ PAY_BIZ_TYPES[p.bizType]?.label || '支付' }}</span>
                <div>
                  <div class="pay-no num">{{ p.paymentNo }}</div>
                  <div class="pay-sub">{{ p.remark || '—' }} · {{ PAY_TYPES[p.payType] || p.payType || '未选择' }} · {{ fmtDateTimeFull(p.payTime || p.createTime) }}</div>
                </div>
              </div>
              <div class="pay-right">
                <b class="num" :class="{ 'is-refund': p.bizType === 3 }">{{ p.bizType === 3 ? '-' : '' }}¥{{ money2(p.amount) }}</b>
                <span class="pay-status" :class="'is-' + p.status">{{ PAY_STATUS[p.status]?.label }}</span>
              </div>
            </div>
            <div v-if="!detail.payments || !detail.payments.length" class="faint">暂无支付记录</div>
          </div>
        </section>
      </template>
    </div>
  </el-drawer>
</template>

<script setup>
import { ref, watch, computed } from 'vue'
import { orderApi, adminApi } from '@/api'
import { money, money2, fmtDateTime, fmtDateTimeFull } from '@/utils/format'
import { PAY_BIZ_TYPES, PAY_STATUS, PAY_TYPES } from '@/utils/constants'
import OrderStatusPill from './OrderStatusPill.vue'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  orderId: { type: [Number, String], default: null },
  admin: { type: Boolean, default: false }
})
defineEmits(['update:modelValue'])

const loading = ref(false)
const detail = ref(null)

watch(
  () => [props.modelValue, props.orderId],
  async ([visible, id]) => {
    if (visible && id) {
      loading.value = true
      detail.value = null
      try {
        detail.value = props.admin ? await adminApi.orderDetail(id) : await orderApi.detail(id)
      } finally {
        loading.value = false
      }
    }
  }
)

const totalRefund = computed(() => {
  if (!detail.value || !detail.value.payments) return 0
  return detail.value.payments
    .filter((p) => p.bizType === 3 && p.status === 1)
    .reduce((sum, p) => sum + Number(p.amount || 0), 0)
})

const steps = computed(() => {
  const d = detail.value
  if (!d) return []
  const list = [
    { title: '提交订单', time: d.createTime, desc: '订单已创建，库存已锁定' },
    { title: '支付完成', time: d.payTime, desc: d.payTime ? '租金与押金已支付成功' : '等待用户完成支付' }
  ]
  if (d.status === 5) {
    list.push({ title: '订单取消', time: d.cancelTime, desc: d.cancelReason || '用户主动取消订单' })
  } else if (d.status === 6) {
    list.push({ title: '审核未通过', time: d.cancelTime, desc: d.rejectReason || '未通过平台审核', danger: true })
  } else {
    list.push({ title: '审核通过', time: d.approveTime, desc: d.approveTime ? '平台已确认订单，电脑进入租赁期' : '等待平台审核，通常 1 个工作日内完成' })
    list.push({ title: '申请归还', time: d.returnApplyTime, desc: d.returnApplyTime ? '用户已提交归还申请，等待验机' : '租赁期满后申请归还，支持中途提前归还' })
    list.push({ title: '验收完成', time: d.finishTime, desc: d.finishTime ? '验收完成，押金已按规则结算' : '工作人员验机后结算押金' })
  }
  return list.map((s) => ({ ...s, done: !!s.time }))
})
</script>

<style scoped>
.od {
  min-height: 320px;
}
.od-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  padding: 16px 18px;
  background: var(--paper-2);
  border: 1px solid var(--line-soft);
  border-radius: 14px;
}
.od-no {
  font-size: 18px;
  font-weight: 700;
  letter-spacing: 0.01em;
}
.od-sub {
  margin-top: 3px;
  font-size: 12.5px;
  color: var(--ink-3);
}
.od-alert {
  display: flex;
  flex-direction: column;
  gap: 2px;
  margin-top: 12px;
  padding: 11px 14px;
  border-radius: 12px;
  background: var(--amber-soft);
  color: #8a4b00;
  font-size: 13px;
}
.od-alert.danger {
  background: var(--red-soft);
  color: #a52a2e;
}
.od-alert strong {
  font-weight: 800;
}
.od-section {
  margin-top: 22px;
}
.od-section h4 {
  margin-bottom: 10px;
  font-size: 14px;
  font-weight: 800;
  letter-spacing: 0.01em;
}
.steps {
  padding: 4px 0 0 4px;
}
.steps li {
  position: relative;
  display: flex;
  gap: 12px;
  padding-bottom: 16px;
}
.steps li:last-child {
  padding-bottom: 0;
}
.steps li::before {
  content: '';
  position: absolute;
  left: 5px;
  top: 15px;
  bottom: -2px;
  width: 1.5px;
  background: var(--line);
}
.steps li:last-child::before {
  display: none;
}
.step-dot {
  position: relative;
  z-index: 1;
  width: 12px;
  height: 12px;
  margin-top: 4px;
  border-radius: 50%;
  border: 2px solid #c5ccd6;
  background: #fff;
  flex-shrink: 0;
}
.steps li.done .step-dot {
  border-color: var(--cobalt);
  background: var(--cobalt);
  box-shadow: 0 0 0 3px var(--cobalt-soft);
}
.steps li.done.danger .step-dot {
  border-color: var(--red);
  background: var(--red);
  box-shadow: 0 0 0 3px var(--red-soft);
}
.step-title {
  font-size: 13.5px;
  font-weight: 700;
  color: var(--ink-3);
  display: flex;
  align-items: center;
  gap: 8px;
}
.steps li.done .step-title {
  color: var(--ink);
}
.step-time {
  font-size: 12px;
  font-weight: 500;
  color: var(--ink-4);
}
.step-desc {
  margin-top: 1px;
  font-size: 12.5px;
  color: var(--ink-3);
}
.prod {
  display: flex;
  gap: 14px;
  align-items: center;
  padding: 12px;
  border: 1px solid var(--line);
  border-radius: 14px;
}
.prod img {
  width: 104px;
  height: 78px;
  object-fit: cover;
  border-radius: 10px;
  background: var(--paper-2);
  flex-shrink: 0;
}
.prod-name {
  font-weight: 800;
  font-size: 14.5px;
  line-height: 1.4;
}
.prod-meta {
  margin-top: 3px;
  font-size: 12.5px;
  color: var(--ink-3);
}
.prod-period {
  margin-top: 6px;
  font-size: 13px;
  font-weight: 600;
  color: var(--ink-2);
}
.prod-period .days {
  margin-left: 8px;
  padding: 2px 7px;
  border-radius: 6px;
  background: var(--cobalt-soft);
  color: var(--cobalt);
  font-family: var(--font-body);
  font-size: 11.5px;
  font-weight: 700;
}
.fee-grid {
  padding: 4px 14px;
  border: 1px solid var(--line);
  border-radius: 14px;
}
.fee-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  padding: 9px 0;
  border-bottom: 1px dashed var(--line-soft);
  font-size: 13px;
  color: var(--ink-2);
}
.fee-row:last-child {
  border-bottom: none;
}
.fee-row b {
  font-weight: 600;
}
.fee-row.total b {
  font-size: 16px;
  font-weight: 700;
  color: var(--ink);
}
.fee-row.refund b {
  color: var(--green);
}
.fee-row.danger b {
  color: var(--red);
}
.fee-note {
  padding: 9px 0 11px;
  font-size: 12.5px;
  color: var(--ink-3);
  border-top: 1px dashed var(--line-soft);
}
.review-box {
  padding: 12px 14px;
  border: 1px solid var(--line);
  border-radius: 14px;
}
.review-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.review-content {
  margin-top: 6px;
  font-size: 13.5px;
  color: var(--ink-2);
  line-height: 1.7;
}
.review-reply {
  margin-top: 10px;
  padding: 9px 12px;
  border-radius: 10px;
  background: var(--paper-2);
  font-size: 12.5px;
  color: var(--ink-3);
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.review-reply strong {
  color: var(--cobalt);
  font-size: 12px;
}
.info-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px 18px;
  padding: 13px 14px;
  border: 1px solid var(--line);
  border-radius: 14px;
}
.info-item {
  display: flex;
  flex-direction: column;
  gap: 1px;
  font-size: 13px;
}
.info-item.wide {
  grid-column: 1 / -1;
}
.info-item label {
  font-size: 11.5px;
  color: var(--ink-4);
}
.pay-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.pay-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 10px 12px;
  border: 1px solid var(--line);
  border-radius: 12px;
}
.pay-left {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}
.pay-no {
  font-size: 12.5px;
  font-weight: 600;
}
.pay-sub {
  margin-top: 1px;
  font-size: 11.5px;
  color: var(--ink-4);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 360px;
}
.pay-right {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  flex-shrink: 0;
}
.pay-right b {
  font-size: 14px;
  font-weight: 700;
}
.pay-right b.is-refund {
  color: var(--green);
}
.pay-status {
  font-size: 11.5px;
  color: var(--ink-4);
}
.pay-status.is-1 {
  color: var(--green);
}
.pay-status.is-0 {
  color: var(--amber);
}
@media (max-width: 640px) {
  .info-grid {
    grid-template-columns: 1fr;
  }
}
</style>
