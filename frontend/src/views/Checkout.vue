<template>
  <div class="checkout-page">
    <div class="container">
      <div class="page-hero co-hero">
        <div>
          <h1>确认订单</h1>
          <p>核对租赁期限与收货信息，提交后请在 30 分钟内完成支付。</p>
        </div>
        <ol class="mini-steps">
          <li class="active"><span class="num">1</span>确认订单</li>
          <li><span class="num">2</span>在线支付</li>
          <li><span class="num">3</span>平台审核</li>
          <li><span class="num">4</span>签收使用</li>
        </ol>
      </div>

      <div v-if="loading" class="panel co-loading"><el-skeleton :rows="8" animated /></div>

      <EmptyBlock
        v-else-if="!pc"
        title="未找到要预约的电脑"
        desc="该电脑可能已下架，去列表重新选择一台吧。"
        action-text="去挑电脑"
        @action="router.push('/computers')"
      />

      <div v-else class="checkout-grid">
        <div class="co-left">
          <!-- 租赁信息 -->
          <section class="panel co-block">
            <div class="block-head">
              <h2><span class="step-dot num">1</span>租赁信息</h2>
              <router-link :to="`/computers/${pc.id}`" class="change-link">更换机型</router-link>
            </div>
            <div class="co-prod">
              <img :src="pc.image" :alt="pc.name" />
              <div class="co-prod-info">
                <strong>{{ pc.name }}</strong>
                <span>{{ pc.categoryName }} · 日租金 ¥{{ money(pc.dailyRent) }} · 押金 ¥{{ money(pc.deposit) }}</span>
                <span>资产编号 <i class="num">{{ assetTag(pc.id) }}</i> · 当前可租 {{ pc.availableStock }} 台</span>
              </div>
            </div>

            <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="co-form">
              <div class="form-row two">
                <el-form-item label="起租日期" prop="startDate">
                  <el-date-picker
                    v-model="form.startDate"
                    type="date"
                    value-format="YYYY-MM-DD"
                    placeholder="选择起租日期"
                    :disabled-date="disabledDate"
                    :clearable="false"
                    style="width: 100%"
                  />
                </el-form-item>
                <el-form-item label="租赁天数" prop="days">
                  <div class="days-row">
                    <el-input-number v-model="form.days" :min="1" :max="365" controls-position="right" style="width: 130px" />
                    <div class="day-quick">
                      <button v-for="d in [3, 7, 15, 30]" :key="d" type="button" :class="{ active: form.days === d }" @click="form.days = d">{{ d }} 天</button>
                    </div>
                  </div>
                </el-form-item>
              </div>
              <div class="period-tip">
                <span>应还日期</span>
                <b class="num">{{ endDate }}</b>
                <span class="sep">·</span>
                <span>共 {{ form.days }} 天</span>
                <span class="sep">·</span>
                <span>到期前可在订单页申请续租或归还</span>
              </div>

              <div class="block-divider"></div>

              <div class="block-head sub-head">
                <h2><span class="step-dot num">2</span>收货信息</h2>
                <button type="button" class="change-link plain" @click="fillFromProfile">填入我的昵称与手机号</button>
              </div>
              <div class="form-row two">
                <el-form-item label="收货人姓名" prop="receiverName">
                  <el-input v-model="form.receiverName" placeholder="请输入收货人姓名" maxlength="30" />
                </el-form-item>
                <el-form-item label="收货人手机号" prop="receiverPhone">
                  <el-input v-model="form.receiverPhone" placeholder="11 位手机号" maxlength="11" />
                </el-form-item>
              </div>
              <el-form-item label="收货地址" prop="receiverAddress">
                <el-input v-model="form.receiverAddress" placeholder="省 / 市 / 区 / 街道 / 门牌号，例如：北京市海淀区中关村大街 27 号 3 号楼 502" maxlength="200" />
              </el-form-item>
              <el-form-item label="订单备注（选填）">
                <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="200" show-word-limit placeholder="如希望送达的时间段、是否需要预装软件等" />
              </el-form-item>
            </el-form>
          </section>

          <div class="co-notice">
            <strong>下单须知</strong>
            <ul>
              <li>提交订单后库存将为你锁定 30 分钟，请在时限内完成支付，超时订单自动取消。</li>
              <li>支付完成后平台会进行订单审核，审核通过后电脑进入租赁期并安排发货。</li>
              <li>归还时工作人员会进行验机，逾期按日租金的 1.5 倍/天计费，损坏按实际情况协商赔偿。</li>
            </ul>
          </div>
        </div>

        <!-- 费用汇总 -->
        <aside class="panel co-summary">
          <h3>费用明细</h3>
          <div class="sum-prod">
            <img :src="pc.image" :alt="pc.name" />
            <div>
              <strong>{{ pc.name }}</strong>
              <span>{{ pc.brand }} · {{ pc.categoryName }}</span>
            </div>
          </div>
          <div class="sum-rows">
            <div class="sum-row"><span>租期</span><b class="num">{{ form.startDate }} → {{ endDate }}</b></div>
            <div class="sum-row"><span>租金（¥{{ money(pc.dailyRent) }} × {{ form.days }} 天）</span><b class="num">¥{{ money2(rentAmount) }}</b></div>
            <div class="sum-row"><span>押金（归还验收后退还）</span><b class="num">¥{{ money2(Number(pc.deposit || 0)) }}</b></div>
          </div>
          <div class="sum-total">
            <span>应付合计</span>
            <b class="num"><small>¥</small>{{ money2(totalAmount) }}</b>
          </div>
          <button type="button" class="btn btn-primary btn-lg submit-btn" :disabled="submitting || Number(pc.availableStock) <= 0" @click="submit">
            {{ submitting ? '正在提交…' : (Number(pc.availableStock) > 0 ? '提交订单，去支付' : '当前库存不足') }}
          </button>
          <p v-if="Number(pc.availableStock) <= 0" class="stock-warn">该机型库存刚刚被租完，请返回列表选择其他机型。</p>
          <p class="sum-note">点击提交即表示同意平台的租赁与押金结算规则，支付为模拟流程，不会产生真实扣款。</p>
        </aside>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { computerApi, orderApi } from '@/api'
import { useAuthStore } from '@/stores/auth'
import { money, money2, todayStr, addDays, assetTag } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const loading = ref(true)
const submitting = ref(false)
const pc = ref(null)
const formRef = ref(null)
const submitToken = ref('')

const form = reactive({
  startDate: todayStr(),
  days: 3,
  receiverName: '',
  receiverPhone: '',
  receiverAddress: '',
  remark: ''
})

const rules = {
  startDate: [{ required: true, message: '请选择起租日期', trigger: 'change' }],
  days: [{ required: true, type: 'number', min: 1, max: 365, message: '租赁天数需在 1-365 天之间', trigger: 'change' }],
  receiverName: [{ required: true, message: '请填写收货人姓名', trigger: 'blur' }],
  receiverPhone: [
    { required: true, message: '请填写收货人手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }
  ],
  receiverAddress: [
    { required: true, message: '请填写收货地址', trigger: 'blur' },
    { min: 5, message: '请填写更详细的收货地址', trigger: 'blur' }
  ]
}

function disabledDate(date) {
  const today = new Date()
  today.setHours(0, 0, 0, 0)
  const min = today.getTime()
  const max = min + 90 * 86400000
  const t = date.getTime()
  return t < min || t > max
}

const endDate = computed(() => addDays(form.startDate || todayStr(), Number(form.days || 1)))
const rentAmount = computed(() => Number(pc.value?.dailyRent || 0) * Number(form.days || 0))
const totalAmount = computed(() => rentAmount.value + Number(pc.value?.deposit || 0))

function fillFromProfile() {
  const u = auth.user
  if (!u) return
  if (!form.receiverName) form.receiverName = u.nickname || u.username || ''
  if (!form.receiverPhone && u.phone) form.receiverPhone = u.phone
  if (!u.phone) ElMessage.info('个人资料中还没有手机号，可手动填写')
}

async function ensureToken() {
  if (!submitToken.value) {
    const res = await orderApi.submitToken()
    submitToken.value = res.token
  }
  return submitToken.value
}

async function submit() {
  if (submitting.value || !pc.value) return
  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }
  submitting.value = true
  try {
    // submitToken 是后端一次性防重令牌：进入确认订单页时预先获取，提交时随请求带给后端，
    // 后端用 Lua 原子“校验并删除”，重复点击或重放会被拒绝；提交失败后前端会重新取新令牌，方便用户重试
    const token = await ensureToken()
    const res = await orderApi.create({
      computerId: pc.value.id,
      days: Number(form.days),
      startDate: form.startDate,
      receiverName: form.receiverName.trim(),
      receiverPhone: form.receiverPhone.trim(),
      receiverAddress: form.receiverAddress.trim(),
      remark: form.remark.trim(),
      submitToken: token
    })
    // 令牌已消费，重新获取以备返回后再次提交
    submitToken.value = ''
    ElMessage.success('订单创建成功，请在 30 分钟内完成支付')
    router.replace({ path: `/pay/${res.orderId}`, query: { paymentNo: res.paymentNo } })
  } catch (e) {
    // 下单失败（库存不足、防重令牌失效等）后刷新令牌，便于重试
    submitToken.value = ''
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  try {
    const qDays = Number(route.query.days)
    if (qDays >= 1 && qDays <= 365) form.days = qDays
    if (route.query.startDate && /^\d{4}-\d{2}-\d{2}$/.test(route.query.startDate)) {
      form.startDate = route.query.startDate
    }
    const [detail] = await Promise.all([computerApi.detail(route.params.id)])
    pc.value = detail
    if (auth.user) {
      form.receiverName = auth.user.nickname || auth.user.username || ''
      form.receiverPhone = auth.user.phone || ''
    }
    ensureToken().catch(() => {})
  } catch (e) {
    pc.value = null
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.checkout-page {
  padding-bottom: 20px;
}
.co-hero {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 18px;
  flex-wrap: wrap;
}
.mini-steps {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
  padding-bottom: 6px;
}
.mini-steps li {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 12.5px;
  font-weight: 600;
  color: var(--ink-4);
  padding: 5px 10px;
  border-radius: 999px;
  background: #fff;
  border: 1px solid var(--line);
}
.mini-steps li span {
  width: 18px;
  height: 18px;
  border-radius: 50%;
  background: var(--paper);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 11px;
  font-weight: 700;
}
.mini-steps li.active {
  color: var(--ink);
  border-color: var(--ink);
}
.mini-steps li.active span {
  background: var(--cobalt);
  color: #fff;
}
.co-loading {
  padding: 28px;
}
.checkout-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 370px;
  gap: 22px;
  align-items: start;
}
.co-block {
  padding: 22px 24px 20px;
}
.block-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
}
.block-head h2 {
  display: flex;
  align-items: center;
  gap: 9px;
  font-size: 17px;
  font-weight: 800;
}
.step-dot {
  width: 26px;
  height: 26px;
  border-radius: 8px;
  background: var(--ink);
  color: var(--yellow);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 12.5px;
  font-weight: 700;
}
.change-link {
  border: none;
  background: transparent;
  color: var(--cobalt);
  font-size: 12.5px;
  font-weight: 600;
  cursor: pointer;
  padding: 0;
}
.change-link:hover {
  text-decoration: underline;
}
.change-link.plain {
  font-weight: 500;
}
.co-prod {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 12px;
  border-radius: 14px;
  background: var(--paper-2);
  margin-bottom: 18px;
}
.co-prod img {
  width: 110px;
  height: 82px;
  object-fit: cover;
  border-radius: 10px;
  flex-shrink: 0;
  background: #fff;
}
.co-prod-info {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}
.co-prod-info strong {
  font-size: 15px;
  font-weight: 800;
  line-height: 1.4;
}
.co-prod-info span {
  font-size: 12.5px;
  color: var(--ink-3);
}
.co-prod-info i {
  font-style: normal;
  font-weight: 600;
  color: var(--ink-2);
}
.form-row.two {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 18px;
}
.co-form :deep(.el-form-item) {
  margin-bottom: 16px;
}
.co-form :deep(.el-form-item__label) {
  padding-bottom: 4px;
  font-size: 13px;
}
.days-row {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
.day-quick {
  display: flex;
  gap: 5px;
}
.day-quick button {
  height: 32px;
  padding: 0 9px;
  border-radius: 8px;
  border: 1px solid var(--line);
  background: #fff;
  font-size: 12.5px;
  font-weight: 600;
  color: var(--ink-2);
  cursor: pointer;
}
.day-quick button.active {
  background: var(--ink);
  border-color: var(--ink);
  color: #fff;
}
.period-tip {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
  padding: 9px 12px;
  border-radius: 11px;
  background: var(--cobalt-soft);
  font-size: 12.5px;
  color: #33448f;
}
.period-tip b {
  color: var(--cobalt);
  font-weight: 700;
}
.period-tip .sep {
  opacity: 0.45;
}
.block-divider {
  height: 1px;
  background: var(--line-soft);
  margin: 18px 0;
}
.sub-head {
  margin-bottom: 12px;
}
.co-notice {
  margin-top: 16px;
  padding: 15px 18px;
  border-radius: 14px;
  background: var(--yellow-soft);
  color: #6f4d06;
}
.co-notice strong {
  font-size: 13px;
  font-weight: 800;
}
.co-notice ul {
  margin-top: 6px;
  padding-left: 18px;
  list-style: disc;
  font-size: 12.5px;
  line-height: 1.8;
}
.co-summary {
  position: sticky;
  top: 86px;
  padding: 20px 20px 18px;
}
.co-summary h3 {
  font-size: 16px;
  font-weight: 800;
}
.sum-prod {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 14px;
  padding-bottom: 14px;
  border-bottom: 1px dashed var(--line);
}
.sum-prod img {
  width: 68px;
  height: 52px;
  object-fit: cover;
  border-radius: 9px;
  background: var(--paper-2);
  flex-shrink: 0;
}
.sum-prod div {
  display: flex;
  flex-direction: column;
  min-width: 0;
}
.sum-prod strong {
  font-size: 13.5px;
  font-weight: 700;
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.sum-prod span {
  font-size: 12px;
  color: var(--ink-4);
  margin-top: 2px;
}
.sum-rows {
  padding: 10px 0 6px;
}
.sum-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
  padding: 5px 0;
  font-size: 13px;
  color: var(--ink-3);
}
.sum-row b {
  color: var(--ink-2);
  font-weight: 600;
  text-align: right;
}
.sum-total {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-top: 6px;
  padding-top: 13px;
  border-top: 1px solid var(--line-soft);
}
.sum-total span {
  font-size: 14px;
  font-weight: 700;
}
.sum-total b {
  font-size: 30px;
  font-weight: 700;
  line-height: 1;
  color: var(--ink);
}
.sum-total small {
  font-size: 16px;
  margin-right: 2px;
}
.submit-btn {
  width: 100%;
  margin-top: 16px;
  height: 48px;
}
.stock-warn {
  margin-top: 8px;
  font-size: 12px;
  color: var(--red);
}
.sum-note {
  margin-top: 11px;
  font-size: 11.5px;
  line-height: 1.65;
  color: var(--ink-4);
}
@media (max-width: 960px) {
  .checkout-grid {
    grid-template-columns: 1fr;
  }
  .co-summary {
    position: static;
  }
}
@media (max-width: 620px) {
  .form-row.two {
    grid-template-columns: 1fr;
  }
  .co-block {
    padding: 18px 16px;
  }
}
</style>
