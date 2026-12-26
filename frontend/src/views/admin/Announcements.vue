<template>
  <div class="adm-page">
    <div class="adm-page-title">
      <div>
        <h2>公告管理</h2>
        <p>发布新机上架、规则调整与服务通知。发布中的公告会展示在首页，并在 Redis 中缓存 10 分钟。</p>
      </div>
      <el-button type="primary" @click="openCreate">
        <el-icon style="margin-right: 4px"><Plus /></el-icon>发布公告
      </el-button>
    </div>

    <div class="notice-admin-list" v-loading="loading">
      <article v-for="a in records" :key="a.id" class="notice-card" :class="{ draft: a.status === 0 }">
        <div class="nc-main">
          <div class="nc-tags">
            <span v-if="a.pinned === 1" class="pill pill-yellow">置顶</span>
            <span class="pill" :class="a.status === 1 ? 'pill-success' : 'pill-muted'">{{ a.status === 1 ? '已发布' : '草稿' }}</span>
          </div>
          <h3>{{ a.title }}</h3>
          <p>{{ a.content }}</p>
          <div class="nc-meta">
            <span class="num">创建于 {{ fmtDateTimeFull(a.createTime) }}</span>
            <span>浏览 {{ a.viewCount }} 次</span>
          </div>
        </div>
        <div class="nc-actions">
          <el-button size="small" @click="openEdit(a)">编辑</el-button>
          <el-button size="small" type="danger" plain @click="onDelete(a)">删除</el-button>
        </div>
      </article>
      <EmptyBlock v-if="!loading && !records.length" title="还没有公告" desc="发布第一条公告，让用户了解最新动态。" action-text="发布公告" @action="openCreate" />
    </div>

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑公告' : '发布公告'" width="min(600px, 94vw)">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="公告标题" prop="title">
          <el-input v-model="form.title" maxlength="80" show-word-limit placeholder="例如：新机到库，库存充足" />
        </el-form-item>
        <el-form-item label="公告内容" prop="content">
          <el-input v-model="form.content" type="textarea" :rows="8" maxlength="5000" show-word-limit placeholder="支持换行，将按原文展示在首页公告弹窗中" />
        </el-form-item>
        <div class="switch-row">
          <div>
            <strong>置顶公告</strong>
            <span>置顶后展示在首页公告列表最前面</span>
          </div>
          <el-switch v-model="form.pinned" :active-value="1" :inactive-value="0" />
        </div>
        <div class="switch-row">
          <div>
            <strong>立即发布</strong>
            <span>关闭后保存为草稿，不会对用户展示</span>
          </div>
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" />
        </div>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">{{ editingId ? '保存修改' : (form.status === 1 ? '发布公告' : '保存草稿') }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi } from '@/api'
import { fmtDateTimeFull } from '@/utils/format'
import EmptyBlock from '@/components/EmptyBlock.vue'

const loading = ref(false)
const records = ref([])
const dialogVisible = ref(false)
const saving = ref(false)
const editingId = ref(null)
const formRef = ref(null)
const form = reactive({ title: '', content: '', pinned: 0, status: 1 })
const rules = {
  title: [{ required: true, message: '请输入公告标题', trigger: 'blur' }],
  content: [{ required: true, message: '请输入公告内容', trigger: 'blur' }]
}

async function load() {
  loading.value = true
  try {
    records.value = (await adminApi.announcements()) || []
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingId.value = null
  Object.assign(form, { title: '', content: '', pinned: 0, status: 1 })
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  Object.assign(form, { title: row.title, content: row.content, pinned: row.pinned ?? 0, status: row.status ?? 1 })
  dialogVisible.value = true
}

async function submit() {
  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }
  saving.value = true
  try {
    const payload = { title: form.title.trim(), content: form.content.trim(), pinned: form.pinned, status: form.status }
    if (editingId.value) {
      await adminApi.updateAnnouncement(editingId.value, payload)
      ElMessage.success('公告已更新')
    } else {
      await adminApi.createAnnouncement(payload)
      ElMessage.success(payload.status === 1 ? '公告已发布' : '草稿已保存')
    }
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function onDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除公告「${row.title}」吗？`, '删除公告', {
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  await adminApi.deleteAnnouncement(row.id)
  ElMessage.success('公告已删除')
  load()
}

onMounted(load)
</script>

<style scoped>
.notice-admin-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-height: 120px;
}
.notice-card {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 18px;
  padding: 18px 20px;
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 16px;
}
.notice-card.draft {
  background: #fafbfc;
}
.nc-main {
  min-width: 0;
  flex: 1;
}
.nc-tags {
  display: flex;
  gap: 6px;
  margin-bottom: 7px;
}
.nc-main h3 {
  font-size: 16px;
  font-weight: 800;
  line-height: 1.45;
}
.nc-main p {
  margin-top: 6px;
  font-size: 13.5px;
  line-height: 1.75;
  color: var(--ink-3);
  white-space: pre-line;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.nc-meta {
  margin-top: 9px;
  display: flex;
  flex-wrap: wrap;
  gap: 6px 16px;
  font-size: 12px;
  color: var(--ink-4);
}
.nc-actions {
  display: flex;
  flex-direction: column;
  gap: 8px;
  flex-shrink: 0;
}
.nc-actions .el-button + .el-button {
  margin-left: 0;
}
.switch-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  padding: 11px 13px;
  border-radius: 11px;
  background: var(--paper-2);
  margin-bottom: 10px;
}
.switch-row strong {
  display: block;
  font-size: 13.5px;
  font-weight: 700;
}
.switch-row span {
  font-size: 12px;
  color: var(--ink-4);
}
@media (max-width: 640px) {
  .notice-card {
    flex-direction: column;
  }
  .nc-actions {
    flex-direction: row;
  }
}
</style>
