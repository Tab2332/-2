<template>
  <div class="adm-page">
    <div class="adm-page-title">
      <div>
        <h2>评价管理</h2>
        <p>查看用户对电脑与服务的评价，回复评价（会展示在电脑详情页）或删除不当内容。</p>
      </div>
    </div>

    <div class="adm-toolbar">
      <el-input v-model="query.keyword" placeholder="搜索评价内容" clearable style="width: 260px" @keyup.enter="onSearch" @clear="onSearch" />
      <el-button @click="onSearch">查询</el-button>
      <el-button link @click="resetQuery">重置</el-button>
      <span class="grow"></span>
      <span class="toolbar-count">共 <b class="num">{{ total }}</b> 条评价</span>
    </div>

    <div class="adm-table-card">
      <el-table v-loading="loading" :data="records" style="width: 100%">
        <el-table-column label="电脑与用户" min-width="210">
          <template #default="{ row }">
            <div class="review-who">
              <UserAvatar :avatar="row.avatar" :size="34" />
              <div>
                <div class="rw-name">{{ row.nickname || row.username || '匿名用户' }}</div>
                <div class="rw-sub">{{ row.computerName || '电脑 #' + row.computerId }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="评分" width="150">
          <template #default="{ row }">
            <el-rate :model-value="row.rating" disabled size="small" />
            <div class="sub-cell num">{{ row.rating }}.0 分</div>
          </template>
        </el-table-column>
        <el-table-column label="评价内容" min-width="320">
          <template #default="{ row }">
            <div class="review-content">{{ row.content }}</div>
            <div v-if="row.reply" class="review-reply"><b>平台回复：</b>{{ row.reply }}</div>
          </template>
        </el-table-column>
        <el-table-column label="评价时间" width="150">
          <template #default="{ row }"><span class="num faint">{{ fmtDateTime(row.createTime) }}</span></template>
        </el-table-column>
        <el-table-column label="操作" width="140" align="center" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openReply(row)">{{ row.reply ? '修改回复' : '回复' }}</el-button>
            <el-button link type="danger" @click="onDelete(row)">删除</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <EmptyBlock compact title="还没有评价" desc="用户完成订单并发布评价后会显示在这里。" />
        </template>
      </el-table>
      <div v-if="total > size" class="adm-pager">
        <el-pagination background layout="total, prev, pager, next" :total="total" :page-size="size" :current-page="page" @current-change="onPage" />
      </div>
    </div>

    <el-dialog v-model="replyVisible" title="回复评价" width="min(520px, 92vw)">
      <div v-if="current" class="reply-quote">
        <div class="rq-head"><UserAvatar :avatar="current.avatar" :size="28" /><strong>{{ current.nickname || current.username }}</strong><el-rate :model-value="current.rating" disabled size="small" /></div>
        <p>{{ current.content }}</p>
      </div>
      <el-form label-position="top">
        <el-form-item label="回复内容">
          <el-input v-model="replyText" type="textarea" :rows="4" maxlength="400" show-word-limit placeholder="用真诚、具体的回复回应客户，回复会公开展示在电脑详情页" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="replyVisible = false">取消</el-button>
        <el-button type="primary" :loading="replying" @click="submitReply">发布回复</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi } from '@/api'
import { fmtDateTime } from '@/utils/format'
import UserAvatar from '@/components/UserAvatar.vue'
import EmptyBlock from '@/components/EmptyBlock.vue'

const loading = ref(false)
const records = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const query = reactive({ keyword: '' })

const replyVisible = ref(false)
const replying = ref(false)
const current = ref(null)
const replyText = ref('')

async function load() {
  loading.value = true
  try {
    const data = await adminApi.reviews({ page: page.value, size, keyword: query.keyword.trim() || undefined })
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
  query.keyword = ''
  onSearch()
}

function onPage(p) {
  page.value = p
  load()
}

function openReply(row) {
  current.value = row
  replyText.value = row.reply || ''
  replyVisible.value = true
}

async function submitReply() {
  if (!replyText.value.trim()) {
    ElMessage.warning('请输入回复内容')
    return
  }
  replying.value = true
  try {
    await adminApi.replyReview(current.value.id, replyText.value.trim())
    ElMessage.success('回复已发布')
    replyVisible.value = false
    load()
  } finally {
    replying.value = false
  }
}

async function onDelete(row) {
  try {
    await ElMessageBox.confirm('删除评价后，电脑的评分与评价数量会重新计算，且无法恢复。确认删除吗？', '删除评价', {
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  await adminApi.deleteReview(row.id)
  ElMessage.success('评价已删除')
  load()
}

onMounted(load)
</script>

<style scoped>
.toolbar-count {
  font-size: 13px;
  color: var(--ink-3);
}
.toolbar-count b {
  color: var(--ink);
  font-size: 15px;
}
.review-who {
  display: flex;
  align-items: center;
  gap: 9px;
}
.rw-name {
  font-weight: 700;
  font-size: 13.5px;
  color: var(--ink);
  line-height: 1.4;
}
.rw-sub {
  font-size: 12px;
  color: var(--ink-4);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  max-width: 180px;
}
.sub-cell {
  font-size: 12px;
  color: var(--ink-4);
  margin-top: 1px;
}
.review-content {
  font-size: 13.5px;
  line-height: 1.65;
  color: var(--ink-2);
}
.review-reply {
  margin-top: 6px;
  padding: 6px 9px;
  border-radius: 8px;
  background: var(--cobalt-soft);
  font-size: 12.5px;
  line-height: 1.6;
  color: #33448f;
}
.review-reply b {
  font-weight: 700;
}
.reply-quote {
  padding: 12px 14px;
  border-radius: 12px;
  background: var(--paper-2);
  margin-bottom: 14px;
}
.rq-head {
  display: flex;
  align-items: center;
  gap: 8px;
}
.rq-head strong {
  font-size: 13.5px;
  font-weight: 700;
}
.reply-quote p {
  margin-top: 8px;
  font-size: 13.5px;
  line-height: 1.7;
  color: var(--ink-2);
}
</style>
