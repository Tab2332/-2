<template>
  <div class="adm-page">
    <div class="adm-page-title">
      <div>
        <h2>维护记录</h2>
        <p>记录在库电脑的定期保养、故障维修与清洁消毒，保障每台设备以良好状态交付到下一位租客手中。</p>
      </div>
      <el-button type="primary" @click="openCreate">
        <el-icon style="margin-right: 4px"><Plus /></el-icon>新增维护记录
      </el-button>
    </div>

    <div class="adm-toolbar">
      <el-input v-model="query.keyword" placeholder="搜索主题 / 电脑 / 处理人" clearable style="width: 230px" @keyup.enter="onSearch" @clear="onSearch" />
      <el-select v-model="query.computerId" placeholder="全部电脑" clearable filterable style="width: 200px" @change="onSearch">
        <el-option v-for="c in computers" :key="c.id" :value="c.id" :label="c.name" />
      </el-select>
      <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 130px" @change="onSearch">
        <el-option :value="0" label="处理中" />
        <el-option :value="1" label="已完成" />
      </el-select>
      <el-button @click="onSearch">查询</el-button>
      <el-button link @click="resetQuery">重置</el-button>
      <span class="grow"></span>
      <span class="toolbar-count">共 <b class="num">{{ total }}</b> 条记录</span>
    </div>

    <div class="adm-table-card">
      <el-table v-loading="loading" :data="records" style="width: 100%">
        <el-table-column label="维护主题" min-width="260">
          <template #default="{ row }">
            <div class="m-title">{{ row.title }}</div>
            <div v-if="row.description" class="m-desc">{{ row.description }}</div>
          </template>
        </el-table-column>
        <el-table-column label="电脑" min-width="170">
          <template #default="{ row }">
            <div class="m-pc">{{ row.computerName || '电脑 #' + row.computerId }}</div>
            <div class="sub-line num">{{ assetTag(row.computerId) }}</div>
          </template>
        </el-table-column>
        <el-table-column label="类型" width="110" align="center">
          <template #default="{ row }">
            <span class="pill" :class="'pill-' + (MAINTENANCE_TYPES[row.type]?.tone || 'muted')">{{ MAINTENANCE_TYPES[row.type]?.label || row.type }}</span>
          </template>
        </el-table-column>
        <el-table-column label="费用" width="100" align="right">
          <template #default="{ row }"><span class="num">{{ Number(row.cost) > 0 ? '¥' + money2(row.cost) : '—' }}</span></template>
        </el-table-column>
        <el-table-column label="处理人" width="100">
          <template #default="{ row }"><span class="faint">{{ row.handler || '—' }}</span></template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <span class="pill" :class="row.status === 1 ? 'pill-success' : 'pill-warn'">{{ row.status === 1 ? '已完成' : '处理中' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="开始 / 完成" width="150">
          <template #default="{ row }">
            <div class="num sub-line">{{ fmtDateTime(row.startTime) }} 开始</div>
            <div class="num sub-line">{{ row.finishTime ? fmtDateTime(row.finishTime) + ' 完成' : '尚未完成' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="170" align="center" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status !== 1" link type="success" @click="finish(row)">标记完成</el-button>
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="onDelete(row)">删除</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <EmptyBlock compact title="还没有维护记录" desc="新增一条保养或维修记录，开始追踪设备健康状况。" />
        </template>
      </el-table>
      <div v-if="total > size" class="adm-pager">
        <el-pagination background layout="total, prev, pager, next" :total="total" :page-size="size" :current-page="page" @current-change="onPage" />
      </div>
    </div>

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑维护记录' : '新增维护记录'" width="min(620px, 94vw)">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <div class="form-grid">
          <el-form-item label="维护电脑" prop="computerId">
            <el-select v-model="form.computerId" filterable placeholder="搜索并选择电脑" style="width: 100%">
              <el-option v-for="c in computers" :key="c.id" :value="c.id" :label="c.name">
                <span>{{ c.name }}</span>
                <span class="opt-tag num">{{ assetTag(c.id) }}</span>
              </el-option>
            </el-select>
          </el-form-item>
          <el-form-item label="维护类型" prop="type">
            <el-select v-model="form.type" style="width: 100%">
              <el-option v-for="(v, k) in MAINTENANCE_TYPES" :key="k" :value="Number(k)" :label="v.label" />
            </el-select>
          </el-form-item>
        </div>
        <el-form-item label="维护主题" prop="title">
          <el-input v-model="form.title" maxlength="80" show-word-limit placeholder="例如：季度散热清灰与硅脂更换" />
        </el-form-item>
        <el-form-item label="维护说明">
          <el-input v-model="form.description" type="textarea" :rows="3" maxlength="400" show-word-limit placeholder="记录故障现象、处理过程或更换的配件" />
        </el-form-item>
        <div class="form-grid three">
          <el-form-item label="维护费用（元）">
            <el-input-number v-model="form.cost" :min="0" :max="99999" :precision="2" :step="10" controls-position="right" style="width: 100%" />
          </el-form-item>
          <el-form-item label="处理人">
            <el-input v-model="form.handler" maxlength="30" placeholder="例如：林致远" />
          </el-form-item>
          <el-form-item label="处理状态">
            <el-select v-model="form.status" style="width: 100%">
              <el-option :value="0" label="处理中" />
              <el-option :value="1" label="已完成" />
            </el-select>
          </el-form-item>
        </div>
        <div class="form-grid">
          <el-form-item label="开始时间">
            <el-date-picker v-model="form.startTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="留空则默认为当前时间" style="width: 100%" />
          </el-form-item>
          <el-form-item label="完成时间">
            <el-date-picker v-model="form.finishTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" :disabled="form.status !== 1" :placeholder="form.status === 1 ? '留空则默认为当前时间' : '完成后自动记录'" style="width: 100%" />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">{{ editingId ? '保存修改' : '确认新增' }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi } from '@/api'
import { MAINTENANCE_TYPES } from '@/utils/constants'
import { money2, fmtDateTime, assetTag } from '@/utils/format'
import EmptyBlock from '@/components/EmptyBlock.vue'

const loading = ref(false)
const records = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const query = reactive({ keyword: '', computerId: null, status: null })
const computers = ref([])

const dialogVisible = ref(false)
const saving = ref(false)
const editingId = ref(null)
const formRef = ref(null)
const emptyForm = () => ({ computerId: null, type: 1, title: '', description: '', cost: 0, status: 0, handler: '', startTime: '', finishTime: '' })
const form = reactive(emptyForm())
const rules = {
  computerId: [{ required: true, message: '请选择要维护的电脑', trigger: 'change' }],
  type: [{ required: true, message: '请选择维护类型', trigger: 'change' }],
  title: [{ required: true, message: '请输入维护主题', trigger: 'blur' }]
}

async function loadComputers() {
  try {
    const data = await adminApi.computers({ page: 1, size: 100 })
    computers.value = data.records || []
  } catch (e) {
    computers.value = []
  }
}

async function load() {
  loading.value = true
  try {
    const data = await adminApi.maintenances({
      page: page.value,
      size,
      keyword: query.keyword.trim() || undefined,
      computerId: query.computerId ?? undefined,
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
  query.keyword = ''
  query.computerId = null
  query.status = null
  onSearch()
}

function onPage(p) {
  page.value = p
  load()
}

function openCreate() {
  editingId.value = null
  Object.assign(form, emptyForm())
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  Object.assign(form, {
    computerId: row.computerId,
    type: row.type,
    title: row.title,
    description: row.description || '',
    cost: Number(row.cost || 0),
    status: row.status ?? 0,
    handler: row.handler || '',
    startTime: row.startTime || '',
    finishTime: row.finishTime || ''
  })
  dialogVisible.value = true
}

function payloadOf() {
  return {
    computerId: form.computerId,
    type: form.type,
    title: form.title.trim(),
    description: form.description?.trim() || '',
    cost: form.cost || 0,
    status: form.status,
    handler: form.handler?.trim() || '',
    startTime: form.startTime || null,
    finishTime: form.status === 1 ? (form.finishTime || null) : null
  }
}

async function submit() {
  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }
  saving.value = true
  try {
    if (editingId.value) {
      await adminApi.updateMaintenance(editingId.value, payloadOf())
      ElMessage.success('维护记录已更新')
    } else {
      await adminApi.createMaintenance(payloadOf())
      ElMessage.success('维护记录已新增')
    }
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function finish(row) {
  try {
    await ElMessageBox.confirm(`确认「${row.title}」已完成吗？完成时间将记录为当前时间。`, '标记完成', {
      confirmButtonText: '确认完成',
      cancelButtonText: '取消',
      type: 'info'
    })
  } catch (e) {
    return
  }
  await adminApi.updateMaintenance(row.id, {
    computerId: row.computerId,
    type: row.type,
    title: row.title,
    description: row.description || '',
    cost: row.cost || 0,
    status: 1,
    handler: row.handler || '',
    startTime: row.startTime || null,
    finishTime: row.finishTime || null
  })
  ElMessage.success('已标记为完成')
  load()
}

async function onDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除维护记录「${row.title}」吗？`, '删除记录', {
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  await adminApi.deleteMaintenance(row.id)
  ElMessage.success('维护记录已删除')
  load()
}

onMounted(() => {
  loadComputers()
  load()
})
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
.m-title {
  font-size: 14px;
  font-weight: 700;
  color: var(--ink);
  line-height: 1.5;
}
.m-desc {
  margin-top: 3px;
  font-size: 12.5px;
  line-height: 1.6;
  color: var(--ink-3);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.m-pc {
  font-size: 13.5px;
  font-weight: 600;
  color: var(--ink-2);
  line-height: 1.5;
}
.sub-line {
  font-size: 12px;
  color: var(--ink-4);
  line-height: 1.55;
}
.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 16px;
}
.form-grid.three {
  grid-template-columns: 1fr 1fr 1fr;
}
.opt-tag {
  float: right;
  margin-left: 12px;
  font-size: 12px;
  color: var(--ink-4);
}
@media (max-width: 640px) {
  .form-grid,
  .form-grid.three {
    grid-template-columns: 1fr;
  }
}
</style>
