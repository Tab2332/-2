<template>
  <div class="adm-page">
    <div class="adm-page-title">
      <div>
        <h2>服务中心</h2>
        <p>处理用户提交的咨询与报修工单，维护帮助中心的常见问题。</p>
      </div>
    </div>

    <el-tabs v-model="activeTab" class="svc-tabs">
      <!-- ==================== 客服工单 ==================== -->
      <el-tab-pane name="tickets">
        <template #label>
          <span class="tab-label">客服工单<span v-if="pendingCount > 0" class="tab-badge num">{{ pendingCount }}</span></span>
        </template>

        <div class="adm-toolbar">
          <el-input v-model="tQuery.keyword" placeholder="搜索工单号 / 标题 / 消息" clearable style="width: 240px" @keyup.enter="searchTickets" @clear="searchTickets" />
          <el-select v-model="tQuery.status" placeholder="全部状态" clearable style="width: 130px" @change="searchTickets">
            <el-option v-for="(v, k) in TICKET_STATUS" :key="k" :value="Number(k)" :label="v.label" />
          </el-select>
          <el-select v-model="tQuery.type" placeholder="全部类型" clearable style="width: 130px" @change="searchTickets">
            <el-option v-for="(v, k) in TICKET_TYPES" :key="k" :value="Number(k)" :label="v.icon + ' ' + v.label" />
          </el-select>
          <el-button @click="searchTickets">查询</el-button>
          <el-button link @click="resetTickets">重置</el-button>
          <span class="grow"></span>
          <span class="toolbar-count">共 <b class="num">{{ tTotal }}</b> 个工单</span>
        </div>

        <div class="adm-table-card">
          <el-table v-loading="tLoading" :data="tickets" style="width: 100%" row-class-name="ticket-row" @row-click="openTicket">
            <el-table-column label="工单" min-width="280">
              <template #default="{ row }">
                <div class="tk-title">
                  <span class="tk-ico">{{ TICKET_TYPES[row.type]?.icon || '💬' }}</span>
                  <strong>{{ row.title }}</strong>
                </div>
                <div class="tk-no num">{{ row.ticketNo }}<span v-if="row.orderNo"> · 关联订单 {{ row.orderNo }}</span></div>
              </template>
            </el-table-column>
            <el-table-column label="提交用户" min-width="140">
              <template #default="{ row }">
                <div class="tk-user">
                  <UserAvatar :avatar="row.avatar" :size="30" />
                  <div>
                    <div class="tu-name">{{ row.nickname || row.username }}</div>
                    <div class="tk-no num">@{{ row.username }}</div>
                  </div>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="类型" width="110" align="center">
              <template #default="{ row }"><span class="type-text">{{ TICKET_TYPES[row.type]?.label || row.typeText }}</span></template>
            </el-table-column>
            <el-table-column label="最近消息" min-width="220">
              <template #default="{ row }">
                <div class="last-msg">{{ row.lastMessage || '—' }}</div>
                <div class="tk-no num">{{ fmtDateTime(row.lastTime || row.createTime) }}</div>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="96" align="center">
              <template #default="{ row }">
                <span class="pill" :class="'pill-' + (TICKET_STATUS[row.status]?.tone || 'muted')">{{ TICKET_STATUS[row.status]?.label || row.statusText }}</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="110" align="center" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click.stop="openTicket(row)">{{ row.status === 2 ? '查看' : '处理' }}</el-button>
              </template>
            </el-table-column>
            <template #empty>
              <EmptyBlock compact title="没有符合条件的工单" desc="用户提交咨询或报修后会出现在这里。" />
            </template>
          </el-table>
          <div v-if="tTotal > tSize" class="adm-pager">
            <el-pagination background layout="total, prev, pager, next" :total="tTotal" :page-size="tSize" :current-page="tPage" @current-change="onTicketPage" />
          </div>
        </div>
      </el-tab-pane>

      <!-- ==================== 常见问题 ==================== -->
      <el-tab-pane label="常见问题 FAQ" name="faq">
        <div class="adm-toolbar">
          <span class="faq-hint">帮助中心展示的常见问题，排序值越小越靠前，停用后用户端不再展示。</span>
          <span class="grow"></span>
          <el-button type="primary" @click="openFaqCreate">
            <el-icon style="margin-right: 4px"><Plus /></el-icon>新增问题
          </el-button>
        </div>
        <div class="adm-table-card">
          <el-table v-loading="fLoading" :data="faqs" style="width: 100%">
            <el-table-column label="排序" width="74" align="center">
              <template #default="{ row }"><span class="sort-badge num">{{ row.sort }}</span></template>
            </el-table-column>
            <el-table-column label="问题" min-width="220">
              <template #default="{ row }"><strong class="faq-q">{{ row.question }}</strong></template>
            </el-table-column>
            <el-table-column label="回答" min-width="360">
              <template #default="{ row }"><div class="faq-a">{{ row.answer }}</div></template>
            </el-table-column>
            <el-table-column label="状态" width="90" align="center">
              <template #default="{ row }">
                <el-switch :model-value="row.status === 1" @change="(val) => toggleFaq(row, val)" />
              </template>
            </el-table-column>
            <el-table-column label="操作" width="130" align="center" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="openFaqEdit(row)">编辑</el-button>
                <el-button link type="danger" @click="deleteFaq(row)">删除</el-button>
              </template>
            </el-table-column>
            <template #empty>
              <EmptyBlock compact title="还没有常见问题" desc="添加用户最常问到的问题，减轻客服压力。" />
            </template>
          </el-table>
        </div>
      </el-tab-pane>
    </el-tabs>

    <!-- 工单对话抽屉 -->
    <el-drawer v-model="chatVisible" :size="'min(640px, 100vw)'" :with-header="false" class="chat-drawer">
      <div class="chat-wrap">
        <header class="chat-head">
          <div class="ch-left">
            <span class="ch-ico">{{ TICKET_TYPES[current?.type]?.icon || '💬' }}</span>
            <div class="ch-info">
              <div class="ch-title">{{ current?.title || '工单详情' }}</div>
              <div class="ch-sub num">{{ current?.ticketNo }} · {{ current?.nickname || current?.username }} · {{ TICKET_TYPES[current?.type]?.label }}</div>
            </div>
          </div>
          <div class="ch-actions">
            <span v-if="current" class="pill" :class="'pill-' + (TICKET_STATUS[current.status]?.tone || 'muted')">{{ TICKET_STATUS[current.status]?.label }}</span>
            <el-button v-if="current && current.status !== 2" size="small" @click="closeTicket">关闭工单</el-button>
            <el-button circle text aria-label="关闭工单详情" @click="chatVisible = false"><el-icon><Close /></el-icon></el-button>
          </div>
        </header>

        <div v-if="current?.orderNo" class="chat-order">
          <el-icon><Link /></el-icon>
          <span>关联订单</span>
          <b class="num">{{ current.orderNo }}</b>
        </div>

        <div ref="msgBox" class="chat-body">
          <div v-if="chatLoading" class="chat-loading">正在加载对话…</div>
          <template v-else-if="current">
            <div class="chat-day">工单创建于 {{ fmtDateTimeFull(current.createTime) }}</div>
            <div v-for="m in current.messages || []" :key="m.id" class="msg-row" :class="m.senderType === 2 ? 'mine' : 'theirs'">
              <UserAvatar :avatar="m.senderAvatar || (m.senderType === 2 ? 'headset' : 'robot')" :size="32" />
              <div class="msg-main">
                <div class="msg-meta">
                  <span class="msg-name">{{ m.senderName }}<template v-if="m.senderType === 2">（客服）</template></span>
                  <span class="msg-time num">{{ fmtDateTime(m.createTime) }}</span>
                </div>
                <div class="msg-bubble">{{ m.content }}</div>
              </div>
            </div>
            <div v-if="current.status === 2" class="chat-closed">该工单已关闭，如需继续沟通请用户创建新工单。</div>
          </template>
        </div>

        <footer class="chat-foot">
          <el-input
            v-model="replyText"
            type="textarea"
            :rows="3"
            resize="none"
            maxlength="900"
            show-word-limit
            :disabled="!current || current.status === 2"
            :placeholder="current?.status === 2 ? '工单已关闭，无法回复' : '输入回复内容，Enter 发送，Shift + Enter 换行'"
            @keydown="onKeydown"
          />
          <div class="cf-bar">
            <span class="cf-tip">回复后工单状态变为「已回复」，用户会在「我的工单」中看到。</span>
            <el-button type="primary" :loading="sending" :disabled="!current || current.status === 2 || !replyText.trim()" @click="sendReply">
              <el-icon style="margin-right: 4px"><Promotion /></el-icon>发送回复
            </el-button>
          </div>
        </footer>
      </div>
    </el-drawer>

    <!-- FAQ 编辑弹窗 -->
    <el-dialog v-model="faqVisible" :title="faqId ? '编辑常见问题' : '新增常见问题'" width="min(560px, 94vw)">
      <el-form ref="faqFormRef" :model="faqForm" :rules="faqRules" label-position="top">
        <el-form-item label="问题" prop="question">
          <el-input v-model="faqForm.question" maxlength="120" show-word-limit placeholder="例如：租金是如何计算的？" />
        </el-form-item>
        <el-form-item label="回答" prop="answer">
          <el-input v-model="faqForm.answer" type="textarea" :rows="6" maxlength="2000" show-word-limit placeholder="用简洁清晰的语言解答用户疑问" />
        </el-form-item>
        <div class="form-grid">
          <el-form-item label="排序值">
            <el-input-number v-model="faqForm.sort" :min="0" :max="999" controls-position="right" style="width: 150px" />
          </el-form-item>
          <el-form-item label="是否启用">
            <div class="faq-switch">
              <el-switch v-model="faqForm.status" :active-value="1" :inactive-value="0" />
              <span>{{ faqForm.status === 1 ? '启用，用户端可见' : '停用，仅后台可见' }}</span>
            </div>
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="faqVisible = false">取消</el-button>
        <el-button type="primary" :loading="faqSaving" @click="submitFaq">{{ faqId ? '保存修改' : '确认新增' }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, nextTick, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi } from '@/api'
import { TICKET_TYPES, TICKET_STATUS } from '@/utils/constants'
import { fmtDateTime, fmtDateTimeFull } from '@/utils/format'
import UserAvatar from '@/components/UserAvatar.vue'
import EmptyBlock from '@/components/EmptyBlock.vue'

const route = useRoute()
const router = useRouter()
const activeTab = ref(route.query.tab === 'faq' ? 'faq' : 'tickets')
watch(activeTab, (tab) => {
  router.replace({ query: { ...route.query, tab: tab === 'faq' ? 'faq' : undefined } })
})

// ==================== 工单 ====================
const tLoading = ref(false)
const tickets = ref([])
const tTotal = ref(0)
const tPage = ref(1)
const tSize = 10
const pendingCount = ref(0)
const tQuery = reactive({ keyword: '', status: null, type: null })

async function loadTickets() {
  tLoading.value = true
  try {
    const data = await adminApi.tickets({
      page: tPage.value,
      size: tSize,
      keyword: tQuery.keyword.trim() || undefined,
      status: tQuery.status ?? undefined,
      type: tQuery.type ?? undefined
    })
    tickets.value = data.records || []
    tTotal.value = Number(data.total || 0)
    refreshPending()
  } finally {
    tLoading.value = false
  }
}

async function refreshPending() {
  try {
    const data = await adminApi.tickets({ page: 1, size: 1, status: 0 })
    pendingCount.value = Number(data.total || 0)
  } catch (e) {
    // 忽略角标统计失败
  }
}

function searchTickets() {
  tPage.value = 1
  loadTickets()
}

function resetTickets() {
  tQuery.keyword = ''
  tQuery.status = null
  tQuery.type = null
  searchTickets()
}

function onTicketPage(p) {
  tPage.value = p
  loadTickets()
}

// 对话抽屉
const chatVisible = ref(false)
const chatLoading = ref(false)
const sending = ref(false)
const current = ref(null)
const replyText = ref('')
const msgBox = ref(null)

function scrollToBottom() {
  nextTick(() => {
    if (msgBox.value) msgBox.value.scrollTop = msgBox.value.scrollHeight
  })
}

async function openTicket(row) {
  current.value = { ...row, messages: [] }
  replyText.value = ''
  chatVisible.value = true
  chatLoading.value = true
  try {
    const detail = await adminApi.ticketDetail(row.id)
    if (current.value && current.value.id === row.id) {
      current.value = detail
    }
    scrollToBottom()
  } finally {
    chatLoading.value = false
  }
}

async function sendReply() {
  const content = replyText.value.trim()
  if (!content || !current.value || sending.value) return
  sending.value = true
  try {
    const detail = await adminApi.replyTicket(current.value.id, content)
    current.value = detail
    replyText.value = ''
    scrollToBottom()
    ElMessage.success('回复已发送')
    loadTickets()
  } finally {
    sending.value = false
  }
}

function onKeydown(e) {
  if (e.key === 'Enter' && !e.shiftKey && !e.isComposing) {
    e.preventDefault()
    sendReply()
  }
}

async function closeTicket() {
  try {
    await ElMessageBox.confirm('关闭后用户将无法继续在该工单中回复，确认关闭吗？', '关闭工单', {
      confirmButtonText: '确认关闭',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  await adminApi.closeTicket(current.value.id)
  current.value = { ...current.value, status: 2 }
  ElMessage.success('工单已关闭')
  loadTickets()
}

// ==================== FAQ ====================
const fLoading = ref(false)
const faqs = ref([])
const faqVisible = ref(false)
const faqSaving = ref(false)
const faqId = ref(null)
const faqFormRef = ref(null)
const faqForm = reactive({ question: '', answer: '', sort: 0, status: 1 })
const faqRules = {
  question: [{ required: true, message: '请输入问题', trigger: 'blur' }],
  answer: [{ required: true, message: '请输入回答', trigger: 'blur' }]
}

async function loadFaqs() {
  fLoading.value = true
  try {
    faqs.value = (await adminApi.faqs()) || []
  } finally {
    fLoading.value = false
  }
}

function openFaqCreate() {
  faqId.value = null
  Object.assign(faqForm, { question: '', answer: '', sort: faqs.value.length + 1, status: 1 })
  faqVisible.value = true
}

function openFaqEdit(row) {
  faqId.value = row.id
  Object.assign(faqForm, { question: row.question, answer: row.answer, sort: row.sort ?? 0, status: row.status ?? 1 })
  faqVisible.value = true
}

async function submitFaq() {
  try {
    await faqFormRef.value.validate()
  } catch (e) {
    return
  }
  faqSaving.value = true
  try {
    const payload = { question: faqForm.question.trim(), answer: faqForm.answer.trim(), sort: faqForm.sort, status: faqForm.status }
    if (faqId.value) {
      await adminApi.updateFaq(faqId.value, payload)
      ElMessage.success('问题已更新')
    } else {
      await adminApi.createFaq(payload)
      ElMessage.success('问题已新增')
    }
    faqVisible.value = false
    loadFaqs()
  } finally {
    faqSaving.value = false
  }
}

async function toggleFaq(row, val) {
  await adminApi.updateFaq(row.id, { question: row.question, answer: row.answer, sort: row.sort ?? 0, status: val ? 1 : 0 })
  row.status = val ? 1 : 0
  ElMessage.success(val ? '已启用，用户端可见' : '已停用，用户端不再展示')
}

async function deleteFaq(row) {
  try {
    await ElMessageBox.confirm(`确定删除问题「${row.question}」吗？`, '删除常见问题', {
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  await adminApi.deleteFaq(row.id)
  ElMessage.success('问题已删除')
  loadFaqs()
}

onMounted(() => {
  loadTickets()
  loadFaqs()
})
</script>

<style scoped>
.svc-tabs :deep(.el-tabs__header) {
  margin-bottom: 16px;
}
.tab-label {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-weight: 600;
}
.tab-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 18px;
  height: 18px;
  padding: 0 5px;
  border-radius: 9px;
  background: var(--red);
  color: #fff;
  font-size: 11px;
  font-weight: 700;
  line-height: 1;
}
.toolbar-count {
  font-size: 13px;
  color: var(--ink-3);
}
.toolbar-count b {
  color: var(--ink);
  font-size: 15px;
}
.ticket-row {
  cursor: pointer;
}
.tk-title {
  display: flex;
  align-items: center;
  gap: 7px;
  font-size: 14px;
  line-height: 1.5;
}
.tk-title strong {
  font-weight: 700;
  color: var(--ink);
}
.tk-ico {
  flex-shrink: 0;
}
.tk-no {
  margin-top: 2px;
  font-size: 12px;
  color: var(--ink-4);
  line-height: 1.5;
}
.tk-user {
  display: flex;
  align-items: center;
  gap: 8px;
}
.tu-name {
  font-size: 13px;
  font-weight: 600;
  color: var(--ink);
  line-height: 1.4;
}
.type-text {
  font-size: 13px;
  color: var(--ink-2);
}
.last-msg {
  font-size: 13px;
  color: var(--ink-2);
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 1;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.faq-hint {
  font-size: 13px;
  color: var(--ink-3);
}
.sort-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 26px;
  height: 24px;
  padding: 0 6px;
  border-radius: 7px;
  background: var(--paper-2);
  font-size: 12.5px;
  font-weight: 600;
}
.faq-q {
  font-size: 13.5px;
  font-weight: 700;
  color: var(--ink);
  line-height: 1.55;
}
.faq-a {
  font-size: 13px;
  line-height: 1.65;
  color: var(--ink-3);
  white-space: pre-line;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 16px;
}
.faq-switch {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 32px;
  font-size: 13px;
  color: var(--ink-3);
}

/* ===== 对话抽屉 ===== */
.chat-wrap {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #fff;
}
.chat-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 16px 20px;
  border-bottom: 1px solid var(--line);
  flex-shrink: 0;
}
.ch-left {
  display: flex;
  align-items: center;
  gap: 11px;
  min-width: 0;
}
.ch-ico {
  width: 40px;
  height: 40px;
  border-radius: 12px;
  background: var(--cobalt-soft);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 19px;
  flex-shrink: 0;
}
.ch-info {
  min-width: 0;
}
.ch-title {
  font-size: 15px;
  font-weight: 800;
  color: var(--ink);
  line-height: 1.4;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.ch-sub {
  font-size: 12px;
  color: var(--ink-4);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  margin-top: 2px;
}
.ch-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
}
.chat-order {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 20px;
  background: var(--paper-2);
  font-size: 12.5px;
  color: var(--ink-3);
  flex-shrink: 0;
}
.chat-order b {
  color: var(--ink);
  font-weight: 600;
}
.chat-body {
  flex: 1;
  overflow-y: auto;
  padding: 18px 20px 8px;
  background: #f7f8fa;
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.chat-loading {
  text-align: center;
  color: var(--ink-4);
  font-size: 13px;
  padding: 30px 0;
}
.chat-day {
  align-self: center;
  font-size: 11.5px;
  color: var(--ink-4);
  background: #e9ecf0;
  padding: 3px 10px;
  border-radius: 10px;
}
.chat-closed {
  align-self: center;
  font-size: 12.5px;
  color: var(--ink-3);
  background: #eceef1;
  padding: 6px 14px;
  border-radius: 10px;
  margin-bottom: 6px;
}
.msg-row {
  display: flex;
  gap: 9px;
  align-items: flex-start;
  max-width: 86%;
}
.msg-row.theirs {
  align-self: flex-start;
}
.msg-row.mine {
  align-self: flex-end;
  flex-direction: row-reverse;
}
.msg-main {
  min-width: 0;
}
.msg-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 4px;
  font-size: 12px;
  color: var(--ink-4);
}
.msg-row.mine .msg-meta {
  justify-content: flex-end;
}
.msg-name {
  color: var(--ink-3);
  font-weight: 600;
}
.msg-bubble {
  padding: 9px 13px;
  border-radius: 4px 14px 14px 14px;
  background: #fff;
  border: 1px solid var(--line);
  font-size: 13.5px;
  line-height: 1.7;
  color: var(--ink);
  white-space: pre-wrap;
  word-break: break-word;
}
.msg-row.mine .msg-bubble {
  border-radius: 14px 4px 14px 14px;
  background: var(--cobalt);
  border-color: var(--cobalt);
  color: #fff;
}
.chat-foot {
  padding: 12px 20px 16px;
  border-top: 1px solid var(--line);
  background: #fff;
  flex-shrink: 0;
}
.cf-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 10px;
}
.cf-tip {
  font-size: 12px;
  color: var(--ink-4);
  line-height: 1.5;
}
@media (max-width: 560px) {
  .cf-tip {
    display: none;
  }
  .cf-bar {
    justify-content: flex-end;
  }
  .form-grid {
    grid-template-columns: 1fr;
  }
}
</style>
