<template>
  <div class="service-page">
    <div class="container">
      <div class="page-hero svc-hero">
        <div>
          <h1>服务中心</h1>
          <p>常见问题自助查询，复杂问题提交工单。从选机咨询到故障报修，客服都会跟进到底。</p>
        </div>
        <div class="svc-promise">
          <div><b class="num">10<small>分钟</small></b><span>平均响应</span></div>
          <div><b class="num">7×24</b><span>工单受理</span></div>
          <div><b class="num">400-800-2026</b><span>服务热线</span></div>
        </div>
      </div>

      <div class="svc-tabs" role="tablist">
        <button type="button" role="tab" :aria-selected="activeTab === 'faq'" :class="{ active: activeTab === 'faq' }" @click="switchTab('faq')">
          <span>帮助中心</span><em>常见问题解答</em>
        </button>
        <button type="button" role="tab" :aria-selected="activeTab === 'tickets'" :class="{ active: activeTab === 'tickets' }" @click="switchTab('tickets')">
          <span>我的工单</span><em>{{ auth.isLogin ? '在线咨询与报修' : '登录后使用' }}</em>
        </button>
      </div>

      <!-- ============ 帮助中心 ============ -->
      <div v-if="activeTab === 'faq'" class="faq-layout">
        <section class="faq-main">
          <div class="faq-search">
            <el-icon :size="17"><Search /></el-icon>
            <input v-model="faqKeyword" type="search" placeholder="搜索问题关键词，例如：押金、逾期、续租、发票" aria-label="搜索常见问题" />
            <button v-if="faqKeyword" type="button" @click="faqKeyword = ''">清空</button>
          </div>

          <div v-if="faqLoading" class="panel faq-panel"><el-skeleton :rows="6" animated /></div>
          <div v-else-if="filteredFaqs.length" class="panel faq-panel">
            <div v-for="(f, idx) in filteredFaqs" :key="f.id" class="faq-item" :class="{ open: openFaqId === f.id }">
              <button type="button" class="faq-q" :aria-expanded="openFaqId === f.id" @click="toggleFaq(f.id)">
                <span class="q-mark num">Q</span>
                <span class="q-text">{{ f.question }}</span>
                <el-icon class="q-arrow" :size="15"><ArrowDown /></el-icon>
              </button>
              <div v-show="openFaqId === f.id" class="faq-a">
                <span class="a-mark num">A</span>
                <p>{{ f.answer }}</p>
              </div>
            </div>
          </div>
          <EmptyBlock v-else title="没有找到相关的问题" desc="换个关键词试试，或者直接提交工单让客服来解答。">
            <button type="button" class="btn btn-primary" @click="goCreateTicket">提交工单</button>
          </EmptyBlock>
        </section>

        <aside class="faq-side">
          <div class="help-panel">
            <div class="hp-badge">?</div>
            <h3>没找到答案？</h3>
            <p>提交工单描述你的问题，可以关联对应订单，客服会结合订单信息给出准确答复。</p>
            <button type="button" class="btn btn-yellow btn-lg hp-btn" @click="goCreateTicket">提交工单</button>
            <div class="hp-contact">
              <div><label>服务热线</label><b class="num">400-800-2026</b></div>
              <div><label>服务时间</label><b>每天 9:00 - 21:00</b></div>
              <div><label>工单受理</label><b>7×24 小时</b></div>
            </div>
          </div>
          <div class="topic-panel">
            <h4>热门问题</h4>
            <div class="topic-chips">
              <button v-for="t in hotTopics" :key="t" type="button" @click="faqKeyword = t">{{ t }}</button>
            </div>
          </div>
        </aside>
      </div>

      <!-- ============ 我的工单 ============ -->
      <div v-else class="tickets-wrap">
        <div v-if="!auth.isLogin" class="panel login-prompt">
          <div class="lp-icon">🎧</div>
          <h3>登录后提交与管理工单</h3>
          <p>登录账号后，可以提交咨询、报修、投诉与建议工单，并与客服在线沟通处理进度。</p>
          <button type="button" class="btn btn-primary btn-lg" @click="router.push({ path: '/login', query: { redirect: '/service?tab=tickets' } })">立即登录</button>
        </div>

        <template v-else>
          <div class="ticket-toolbar">
            <div class="status-chips">
              <button v-for="s in ticketFilters" :key="String(s.value)" type="button" :class="{ active: ticketStatus === s.value }" @click="setTicketStatus(s.value)">{{ s.label }}</button>
            </div>
            <button type="button" class="btn btn-primary" @click="openCreateDialog">
              <el-icon :size="15"><Plus /></el-icon>新建工单
            </button>
          </div>

          <div v-if="ticketLoading" class="ticket-list">
            <div v-for="i in 2" :key="i" class="panel ticket-card sk"><el-skeleton :rows="2" animated /></div>
          </div>
          <div v-else-if="tickets.length" class="ticket-list">
            <button v-for="t in tickets" :key="t.id" type="button" class="panel ticket-card" @click="openChat(t.id)">
              <span class="tc-type" :class="'type-' + t.type">{{ TICKET_TYPES[t.type]?.icon || '💬' }}</span>
              <div class="tc-main">
                <div class="tc-top">
                  <span class="tc-no num">{{ t.ticketNo }}</span>
                  <span class="pill pill-muted">{{ t.typeText }}</span>
                  <span class="pill" :class="'pill-' + (TICKET_STATUS[t.status]?.tone || 'muted')">{{ t.statusText }}</span>
                  <span class="tc-time num">{{ fmtDateTime(t.lastTime || t.createTime) }}</span>
                </div>
                <strong class="tc-title">{{ t.title }}</strong>
                <p class="tc-last">{{ t.lastMessage || '暂无消息' }}</p>
              </div>
              <span class="tc-go">
                {{ t.status === 2 ? '查看记录' : '进入沟通' }}
                <svg viewBox="0 0 16 16" width="13" height="13" aria-hidden="true"><path d="M3 8h9M8.5 4l4 4-4 4" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" /></svg>
              </span>
            </button>
          </div>
          <EmptyBlock
            v-else
            :title="ticketStatus === null ? '还没有提交过工单' : '该状态下暂无工单'"
            desc="遇到选机疑问、电脑故障或服务问题，都可以提交工单，客服会尽快回复。"
            action-text="新建工单"
            @action="openCreateDialog"
          />
          <div v-if="ticketTotal > ticketSize" class="pager">
            <el-pagination background layout="prev, pager, next" :total="ticketTotal" :page-size="ticketSize" :current-page="ticketPage" @current-change="onTicketPage" />
          </div>
        </template>
      </div>
    </div>

    <!-- 新建工单 -->
    <el-dialog v-model="createVisible" title="新建工单" width="min(560px, 94vw)">
      <el-form ref="createFormRef" :model="createForm" :rules="createRules" label-position="top">
        <el-form-item label="问题类型" prop="type">
          <div class="type-picker">
            <button
              v-for="(cfg, key) in TICKET_TYPES"
              :key="key"
              type="button"
              class="type-opt"
              :class="{ active: createForm.type === Number(key) }"
              @click="createForm.type = Number(key)"
            >
              <span>{{ cfg.icon }}</span>{{ cfg.label }}
            </button>
          </div>
        </el-form-item>
        <el-form-item label="标题" prop="title">
          <el-input v-model="createForm.title" maxlength="80" show-word-limit placeholder="用一句话概括你的问题" />
        </el-form-item>
        <el-form-item label="问题描述" prop="content">
          <el-input v-model="createForm.content" type="textarea" :rows="4" maxlength="900" show-word-limit placeholder="请尽量描述清楚现象、发生时间和已尝试过的操作，便于客服快速定位问题" />
        </el-form-item>
        <el-form-item label="关联订单（选填）">
          <el-select v-model="createForm.orderId" clearable filterable placeholder="如果问题与某笔订单有关，请选择对应订单" style="width: 100%">
            <el-option v-for="o in myOrders" :key="o.id" :value="o.id" :label="`${o.orderNo} · ${o.computerName} · ${o.statusText}`" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="creating" @click="submitCreate">提交工单</el-button>
      </template>
    </el-dialog>

    <!-- 工单沟通 -->
    <el-drawer v-model="chatVisible" size="min(580px, 100vw)" :title="chatTicket ? `工单沟通 · ${chatTicket.ticketNo}` : '工单沟通'">
      <div v-loading="chatLoading" class="chat">
        <template v-if="chatTicket">
          <div class="chat-summary">
            <div class="cs-top">
              <span class="pill pill-muted">{{ chatTicket.typeText }}</span>
              <span class="pill" :class="'pill-' + (TICKET_STATUS[chatTicket.status]?.tone || 'muted')">{{ chatTicket.statusText }}</span>
              <span class="cs-time num">{{ fmtDateTimeFull(chatTicket.createTime) }}</span>
              <button v-if="chatTicket.status !== 2" type="button" class="cs-close" @click="closeCurrentTicket">关闭工单</button>
            </div>
            <strong>{{ chatTicket.title }}</strong>
            <span v-if="chatTicket.orderNo" class="cs-order">关联订单：<i class="num">{{ chatTicket.orderNo }}</i></span>
          </div>

          <div ref="chatBodyRef" class="chat-body">
            <div v-for="m in chatTicket.messages || []" :key="m.id" class="msg" :class="m.senderType === 2 ? 'other' : 'mine'">
              <UserAvatar v-if="m.senderType === 2" :avatar="m.senderAvatar || 'headset'" :size="32" />
              <div class="msg-main">
                <div class="msg-meta"><span>{{ m.senderName }}</span><em class="num">{{ fmtDateTime(m.createTime) }}</em></div>
                <div class="msg-bubble">{{ m.content }}</div>
              </div>
              <UserAvatar v-if="m.senderType !== 2" :avatar="m.senderAvatar || auth.user?.avatar" :size="32" />
            </div>
          </div>

          <div v-if="chatTicket.status === 2" class="chat-closed">
            <el-icon :size="15"><CircleCheck /></el-icon>该工单已关闭，如需继续咨询请新建工单。
          </div>
          <div v-else class="chat-input">
            <el-input
              v-model="chatInput"
              type="textarea"
              :rows="2"
              maxlength="900"
              resize="none"
              placeholder="输入消息，按 Ctrl + Enter 发送"
              @keydown.ctrl.enter.prevent="sendChat"
            />
            <button type="button" class="btn btn-primary chat-send" :disabled="chatSending || !chatInput.trim()" @click="sendChat">{{ chatSending ? '发送中…' : '发送' }}</button>
          </div>
        </template>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch, nextTick, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { computerApi, orderApi, serviceApi } from '@/api'
import { useAuthStore } from '@/stores/auth'
import { TICKET_TYPES, TICKET_STATUS } from '@/utils/constants'
import { fmtDateTime, fmtDateTimeFull } from '@/utils/format'
import UserAvatar from '@/components/UserAvatar.vue'
import EmptyBlock from '@/components/EmptyBlock.vue'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const activeTab = ref(route.query.tab === 'tickets' ? 'tickets' : 'faq')

// ---------- FAQ ----------
const faqs = ref([])
const faqLoading = ref(true)
const faqKeyword = ref('')
const openFaqId = ref(null)
const hotTopics = ['押金', '逾期', '续租', '提前归还', '故障']

const filteredFaqs = computed(() => {
  const kw = faqKeyword.value.trim().toLowerCase()
  if (!kw) return faqs.value
  return faqs.value.filter((f) => (f.question + f.answer).toLowerCase().includes(kw))
})

function toggleFaq(id) {
  openFaqId.value = openFaqId.value === id ? null : id
}

// ---------- 工单 ----------
const ticketFilters = [
  { label: '全部', value: null },
  { label: '待处理', value: 0 },
  { label: '已回复', value: 1 },
  { label: '已关闭', value: 2 }
]
const tickets = ref([])
const ticketTotal = ref(0)
const ticketPage = ref(1)
const ticketSize = 6
const ticketStatus = ref(null)
const ticketLoading = ref(false)

const createVisible = ref(false)
const creating = ref(false)
const createFormRef = ref(null)
const myOrders = ref([])
const createForm = reactive({ type: 1, title: '', content: '', orderId: null })
const createRules = {
  type: [{ required: true, message: '请选择问题类型', trigger: 'change' }],
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  content: [{ required: true, message: '请描述遇到的问题', trigger: 'blur' }]
}

const chatVisible = ref(false)
const chatLoading = ref(false)
const chatTicket = ref(null)
const chatInput = ref('')
const chatSending = ref(false)
const chatBodyRef = ref(null)

const faqById = computed(() => {
  const map = {}
  faqs.value.forEach((f) => { map[f.id] = f })
  return map
})

async function loadFaqs() {
  faqLoading.value = true
  try {
    faqs.value = (await computerApi.faqs()) || []
    if (faqs.value.length && openFaqId.value === null) openFaqId.value = faqs.value[0].id
  } catch (e) {
    faqs.value = []
  } finally {
    faqLoading.value = false
  }
}

async function loadTickets() {
  if (!auth.isLogin) return
  ticketLoading.value = true
  try {
    const data = await serviceApi.tickets({
      page: ticketPage.value,
      size: ticketSize,
      status: ticketStatus.value === null ? undefined : ticketStatus.value
    })
    tickets.value = data.records || []
    ticketTotal.value = Number(data.total || 0)
  } catch (e) {
    tickets.value = []
    ticketTotal.value = 0
  } finally {
    ticketLoading.value = false
  }
}

function switchTab(tab) {
  activeTab.value = tab
  router.replace({ path: '/service', query: tab === 'tickets' ? { tab: 'tickets' } : {} })
  if (tab === 'tickets' && auth.isLogin) loadTickets()
}

function setTicketStatus(val) {
  ticketStatus.value = val
  ticketPage.value = 1
  loadTickets()
}

function onTicketPage(p) {
  ticketPage.value = p
  loadTickets()
}

function goCreateTicket() {
  if (!auth.isLogin) {
    ElMessage.info('请先登录后再提交工单')
    router.push({ path: '/login', query: { redirect: '/service?tab=tickets' } })
    return
  }
  activeTab.value = 'tickets'
  openCreateDialog()
}

async function openCreateDialog() {
  createForm.type = 1
  createForm.title = ''
  createForm.content = ''
  createForm.orderId = null
  createVisible.value = true
  if (!myOrders.value.length) {
    try {
      const data = await orderApi.list({ page: 1, size: 50 })
      myOrders.value = data.records || []
    } catch (e) {
      myOrders.value = []
    }
  }
}

async function submitCreate() {
  try {
    await createFormRef.value.validate()
  } catch (e) {
    return
  }
  creating.value = true
  try {
    const res = await serviceApi.createTicket({
      type: createForm.type,
      title: createForm.title.trim(),
      content: createForm.content.trim(),
      orderId: createForm.orderId || undefined
    })
    createVisible.value = false
    ElMessage.success('工单已提交，客服会尽快回复')
    ticketStatus.value = null
    ticketPage.value = 1
    await loadTickets()
    await openChat(res.id)
  } finally {
    creating.value = false
  }
}

function scrollChatBottom() {
  nextTick(() => {
    const el = chatBodyRef.value
    if (el) el.scrollTop = el.scrollHeight
  })
}

async function openChat(id) {
  chatVisible.value = true
  chatLoading.value = true
  chatTicket.value = null
  chatInput.value = ''
  try {
    chatTicket.value = await serviceApi.ticketDetail(id)
    scrollChatBottom()
  } catch (e) {
    chatVisible.value = false
  } finally {
    chatLoading.value = false
  }
}

async function sendChat() {
  const content = chatInput.value.trim()
  if (!content || !chatTicket.value || chatSending.value) return
  chatSending.value = true
  try {
    chatTicket.value = await serviceApi.replyTicket(chatTicket.value.id, content)
    chatInput.value = ''
    scrollChatBottom()
    loadTickets()
  } finally {
    chatSending.value = false
  }
}

async function closeCurrentTicket() {
  if (!chatTicket.value) return
  try {
    await ElMessageBox.confirm('关闭后将无法继续在该工单中发送消息，确认关闭吗？', '关闭工单', {
      confirmButtonText: '确认关闭',
      cancelButtonText: '再等等',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  await serviceApi.closeTicket(chatTicket.value.id)
  ElMessage.success('工单已关闭')
  chatTicket.value = await serviceApi.ticketDetail(chatTicket.value.id)
  loadTickets()
}

watch(
  () => route.query.tab,
  (tab) => {
    activeTab.value = tab === 'tickets' ? 'tickets' : 'faq'
    if (tab === 'tickets' && auth.isLogin) loadTickets()
  }
)

onMounted(() => {
  loadFaqs()
  if (auth.isLogin) loadTickets()
})
</script>

<style scoped>
.service-page {
  padding-bottom: 24px;
}
.svc-hero {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 22px;
  flex-wrap: wrap;
}
.svc-promise {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
  padding-bottom: 4px;
}
.svc-promise div {
  display: flex;
  flex-direction: column;
  padding: 9px 14px;
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 12px;
  min-width: 104px;
}
.svc-promise b {
  font-size: 18px;
  font-weight: 700;
  color: var(--ink);
  line-height: 1.2;
}
.svc-promise b small {
  font-size: 11px;
  font-weight: 600;
  margin-left: 2px;
  color: var(--ink-3);
}
.svc-promise span {
  font-size: 11.5px;
  color: var(--ink-4);
  margin-top: 2px;
}
.svc-tabs {
  display: inline-flex;
  gap: 6px;
  padding: 5px;
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 15px;
  margin-bottom: 18px;
}
.svc-tabs button {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 1px;
  padding: 8px 18px;
  border: none;
  border-radius: 11px;
  background: transparent;
  cursor: pointer;
  text-align: left;
  transition: background 0.15s ease, color 0.15s ease;
}
.svc-tabs button span {
  font-size: 14px;
  font-weight: 800;
  color: var(--ink-2);
}
.svc-tabs button em {
  font-style: normal;
  font-size: 11.5px;
  color: var(--ink-4);
}
.svc-tabs button:hover {
  background: var(--paper-2);
}
.svc-tabs button.active {
  background: var(--ink);
}
.svc-tabs button.active span {
  color: #fff;
}
.svc-tabs button.active em {
  color: rgba(255, 255, 255, 0.55);
}

/* FAQ */
.faq-layout {
  display: grid;
  grid-template-columns: minmax(0, 1.32fr) minmax(0, 0.68fr);
  gap: 20px;
  align-items: start;
}
.faq-search {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 0 14px;
  height: 48px;
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 14px;
  margin-bottom: 12px;
  color: var(--ink-3);
}
.faq-search:focus-within {
  border-color: var(--ink);
}
.faq-search input {
  flex: 1;
  min-width: 0;
  height: 100%;
  border: none;
  outline: none;
  background: transparent;
  font-size: 14px;
  color: var(--ink);
}
.faq-search button {
  border: none;
  background: transparent;
  color: var(--cobalt);
  font-size: 12.5px;
  font-weight: 600;
  cursor: pointer;
}
.faq-panel {
  padding: 6px 22px;
}
.faq-item {
  border-bottom: 1px dashed var(--line-soft);
}
.faq-item:last-child {
  border-bottom: none;
}
.faq-q {
  display: flex;
  align-items: center;
  gap: 11px;
  width: 100%;
  padding: 15px 0;
  border: none;
  background: transparent;
  cursor: pointer;
  text-align: left;
  color: var(--ink);
}
.q-mark,
.a-mark {
  width: 26px;
  height: 26px;
  border-radius: 8px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  font-weight: 700;
  flex-shrink: 0;
}
.q-mark {
  background: var(--ink);
  color: var(--yellow);
}
.a-mark {
  background: var(--cobalt-soft);
  color: var(--cobalt);
}
.q-text {
  flex: 1;
  font-size: 14.5px;
  font-weight: 700;
  line-height: 1.5;
}
.faq-item.open .q-text {
  color: var(--cobalt);
}
.q-arrow {
  color: var(--ink-4);
  transition: transform 0.2s ease;
  flex-shrink: 0;
}
.faq-item.open .q-arrow {
  transform: rotate(180deg);
  color: var(--cobalt);
}
.faq-a {
  display: flex;
  gap: 11px;
  padding: 0 0 16px;
  animation: rise-in 0.22s ease both;
}
.faq-a p {
  flex: 1;
  font-size: 13.5px;
  line-height: 1.85;
  color: var(--ink-2);
  padding-top: 2px;
}
.faq-side {
  position: sticky;
  top: 86px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.help-panel {
  background: var(--ink);
  color: #fff;
  border-radius: 20px;
  padding: 24px 22px 20px;
  position: relative;
  overflow: hidden;
}
.help-panel::after {
  content: '';
  position: absolute;
  right: -50px;
  bottom: -60px;
  width: 170px;
  height: 170px;
  border-radius: 50%;
  border: 26px solid rgba(255, 210, 63, 0.14);
  pointer-events: none;
}
.hp-badge {
  width: 40px;
  height: 40px;
  border-radius: 12px;
  background: var(--yellow);
  color: var(--ink);
  font-family: var(--font-display);
  font-weight: 700;
  font-size: 21px;
  display: flex;
  align-items: center;
  justify-content: center;
  transform: rotate(-6deg);
}
.help-panel h3 {
  margin-top: 14px;
  font-size: 20px;
  font-weight: 900;
}
.help-panel p {
  margin-top: 8px;
  font-size: 13px;
  line-height: 1.8;
  color: rgba(255, 255, 255, 0.68);
  position: relative;
  z-index: 1;
}
.hp-btn {
  margin-top: 16px;
  width: 100%;
  position: relative;
  z-index: 1;
}
.hp-contact {
  margin-top: 18px;
  padding-top: 14px;
  border-top: 1px solid rgba(255, 255, 255, 0.12);
  display: flex;
  flex-direction: column;
  gap: 8px;
  position: relative;
  z-index: 1;
}
.hp-contact div {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  font-size: 12.5px;
}
.hp-contact label {
  color: rgba(255, 255, 255, 0.48);
}
.hp-contact b {
  font-weight: 600;
  color: rgba(255, 255, 255, 0.9);
}
.topic-panel {
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 18px;
  padding: 16px 18px;
}
.topic-panel h4 {
  font-size: 13.5px;
  font-weight: 800;
  margin-bottom: 10px;
}
.topic-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 7px;
}
.topic-chips button {
  padding: 5px 11px;
  border-radius: 8px;
  border: 1px solid var(--line);
  background: #fff;
  font-size: 12.5px;
  font-weight: 500;
  color: var(--ink-2);
  cursor: pointer;
}
.topic-chips button:hover {
  border-color: var(--cobalt);
  color: var(--cobalt);
}

/* 工单 */
.login-prompt {
  max-width: 560px;
  margin: 30px auto 0;
  padding: 38px 30px;
  text-align: center;
}
.lp-icon {
  width: 64px;
  height: 64px;
  margin: 0 auto;
  border-radius: 18px;
  background: var(--cobalt-soft);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 30px;
}
.login-prompt h3 {
  margin-top: 16px;
  font-size: 20px;
  font-weight: 900;
}
.login-prompt p {
  margin: 8px auto 20px;
  max-width: 400px;
  font-size: 13.5px;
  line-height: 1.75;
  color: var(--ink-3);
}
.ticket-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 14px;
}
.status-chips {
  display: flex;
  gap: 7px;
  flex-wrap: wrap;
}
.status-chips button {
  height: 34px;
  padding: 0 14px;
  border-radius: 999px;
  border: 1px solid var(--line);
  background: #fff;
  font-size: 13px;
  font-weight: 600;
  color: var(--ink-2);
  cursor: pointer;
}
.status-chips button.active {
  background: var(--ink);
  border-color: var(--ink);
  color: #fff;
}
.ticket-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.ticket-card {
  display: flex;
  align-items: center;
  gap: 14px;
  width: 100%;
  padding: 16px 18px;
  text-align: left;
  cursor: pointer;
  color: var(--ink);
  transition: border-color 0.15s ease, transform 0.15s ease;
}
.ticket-card:hover {
  border-color: var(--ink);
  transform: translateY(-2px);
}
.ticket-card.sk {
  cursor: default;
  padding: 20px;
}
.ticket-card.sk:hover {
  border-color: var(--line);
  transform: none;
}
.tc-type {
  width: 48px;
  height: 48px;
  border-radius: 14px;
  background: var(--paper-2);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 22px;
  flex-shrink: 0;
}
.tc-type.type-2 { background: var(--red-soft); }
.tc-type.type-1 { background: var(--cobalt-soft); }
.tc-type.type-3 { background: var(--amber-soft); }
.tc-type.type-4 { background: var(--green-soft); }
.tc-main {
  flex: 1;
  min-width: 0;
}
.tc-top {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px 8px;
}
.tc-no {
  font-size: 12px;
  color: var(--ink-4);
  font-weight: 600;
}
.tc-time {
  margin-left: auto;
  font-size: 12px;
  color: var(--ink-4);
}
.tc-title {
  display: block;
  margin-top: 6px;
  font-size: 15px;
  font-weight: 800;
  line-height: 1.4;
}
.tc-last {
  margin-top: 3px;
  font-size: 12.5px;
  color: var(--ink-3);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.tc-go {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  flex-shrink: 0;
  font-size: 12.5px;
  font-weight: 700;
  color: var(--cobalt);
}
.pager {
  display: flex;
  justify-content: center;
  margin-top: 20px;
}

/* 新建弹窗 */
.type-picker {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 8px;
  width: 100%;
}
.type-opt {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  padding: 10px 4px;
  border-radius: 11px;
  border: 1.5px solid var(--line);
  background: #fff;
  font-size: 12.5px;
  font-weight: 600;
  color: var(--ink-2);
  cursor: pointer;
}
.type-opt span {
  font-size: 20px;
}
.type-opt.active {
  border-color: var(--cobalt);
  background: #f4f7ff;
  color: var(--cobalt);
}

/* 聊天 */
.chat {
  display: flex;
  flex-direction: column;
  min-height: 320px;
}
.chat-summary {
  padding: 12px 14px;
  background: var(--paper-2);
  border-radius: 13px;
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.cs-top {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
}
.cs-time {
  margin-left: auto;
  font-size: 12px;
  color: var(--ink-4);
}
.cs-close {
  border: 1px solid var(--line);
  background: #fff;
  border-radius: 7px;
  padding: 3px 9px;
  font-size: 12px;
  font-weight: 600;
  color: var(--ink-3);
  cursor: pointer;
}
.cs-close:hover {
  border-color: var(--red);
  color: var(--red);
}
.chat-summary strong {
  font-size: 14.5px;
  font-weight: 800;
  line-height: 1.45;
}
.cs-order {
  font-size: 12px;
  color: var(--ink-3);
}
.cs-order i {
  font-style: normal;
  font-weight: 600;
  color: var(--ink-2);
}
.chat-body {
  margin-top: 14px;
  padding: 14px 12px;
  background: var(--paper-2);
  border-radius: 14px;
  height: 380px;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.msg {
  display: flex;
  gap: 8px;
  align-items: flex-start;
}
.msg.mine {
  justify-content: flex-end;
}
.msg-main {
  max-width: 78%;
  display: flex;
  flex-direction: column;
}
.msg.mine .msg-main {
  align-items: flex-end;
}
.msg-meta {
  display: flex;
  gap: 7px;
  align-items: center;
  font-size: 11.5px;
  color: var(--ink-4);
  margin-bottom: 3px;
  padding: 0 2px;
}
.msg-meta em {
  font-style: normal;
}
.msg-bubble {
  padding: 9px 12px;
  border-radius: 4px 13px 13px 13px;
  background: #fff;
  border: 1px solid var(--line-soft);
  font-size: 13.5px;
  line-height: 1.7;
  color: var(--ink-2);
  white-space: pre-wrap;
  word-break: break-word;
}
.msg.mine .msg-bubble {
  background: var(--cobalt);
  border-color: var(--cobalt);
  color: #fff;
  border-radius: 13px 4px 13px 13px;
}
.chat-closed {
  margin-top: 14px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  padding: 12px;
  border-radius: 12px;
  background: #eef1f4;
  color: var(--ink-3);
  font-size: 13px;
}
.chat-input {
  margin-top: 14px;
  display: flex;
  gap: 10px;
  align-items: flex-end;
}
.chat-send {
  height: 42px;
  padding: 0 20px;
  flex-shrink: 0;
}
@media (max-width: 900px) {
  .faq-layout {
    grid-template-columns: 1fr;
  }
  .faq-side {
    position: static;
  }
}
@media (max-width: 600px) {
  .svc-tabs {
    display: flex;
  }
  .svc-tabs button {
    flex: 1;
  }
  .tc-go {
    display: none;
  }
  .type-picker {
    grid-template-columns: repeat(2, 1fr);
  }
  .chat-body {
    height: 320px;
  }
}
</style>
