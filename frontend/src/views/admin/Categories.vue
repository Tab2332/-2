<template>
  <div class="adm-page">
    <div class="adm-page-title">
      <div>
        <h2>分类管理</h2>
        <p>维护电脑的品类与展示顺序，排序值越小越靠前。分类下存在电脑时不可删除。</p>
      </div>
      <el-button type="primary" @click="openCreate">
        <el-icon style="margin-right: 4px"><Plus /></el-icon>新增分类
      </el-button>
    </div>

    <div class="adm-table-card">
      <el-table v-loading="loading" :data="records" style="width: 100%">
        <el-table-column label="排序" width="80" align="center">
          <template #default="{ row }"><span class="num sort-badge">{{ row.sort }}</span></template>
        </el-table-column>
        <el-table-column label="分类" min-width="180">
          <template #default="{ row }">
            <div class="cat-cell"><span class="cat-ico">{{ row.icon }}</span><strong>{{ row.name }}</strong></div>
          </template>
        </el-table-column>
        <el-table-column label="分类描述" min-width="240" prop="description" show-overflow-tooltip />
        <el-table-column label="电脑数量" width="110" align="center">
          <template #default="{ row }"><span class="num">{{ row.computerCount }} 款</span></template>
        </el-table-column>
        <el-table-column label="创建时间" width="160">
          <template #default="{ row }"><span class="num faint">{{ fmtDateTimeFull(row.createTime) }}</span></template>
        </el-table-column>
        <el-table-column label="操作" width="140" align="center">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="onDelete(row)">删除</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <EmptyBlock compact title="还没有分类" desc="先新增一个分类，再为分类添加电脑。" />
        </template>
      </el-table>
    </div>

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑分类' : '新增分类'" width="min(480px, 92vw)">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="分类名称" prop="name">
          <el-input v-model="form.name" maxlength="30" placeholder="例如：轻薄便携" />
        </el-form-item>
        <el-form-item label="分类图标">
          <div class="icon-row">
            <el-input v-model="form.icon" maxlength="4" style="width: 90px" />
            <button v-for="e in emojis" :key="e" type="button" class="emoji-opt" :class="{ active: form.icon === e }" @click="form.icon = e">{{ e }}</button>
          </div>
        </el-form-item>
        <el-form-item label="排序值">
          <el-input-number v-model="form.sort" :min="0" :max="999" controls-position="right" style="width: 140px" />
          <span class="hint">数字越小越靠前</span>
        </el-form-item>
        <el-form-item label="分类描述">
          <el-input v-model="form.description" type="textarea" :rows="3" maxlength="200" show-word-limit placeholder="一句话说明该分类适合的人群与场景" />
        </el-form-item>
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
import { fmtDateTimeFull } from '@/utils/format'
import EmptyBlock from '@/components/EmptyBlock.vue'

const loading = ref(false)
const records = ref([])
const dialogVisible = ref(false)
const saving = ref(false)
const editingId = ref(null)
const formRef = ref(null)
const emojis = ['💻', '🎮', '💼', '🎨', '🖥️', '📱', '⌨️', '🖱️']
const form = reactive({ name: '', icon: '💻', description: '', sort: 0 })
const rules = { name: [{ required: true, message: '请输入分类名称', trigger: 'blur' }] }

async function load() {
  loading.value = true
  try {
    records.value = (await adminApi.categories()) || []
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingId.value = null
  Object.assign(form, { name: '', icon: '💻', description: '', sort: records.value.length + 1 })
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  Object.assign(form, { name: row.name, icon: row.icon, description: row.description || '', sort: row.sort ?? 0 })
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
    const payload = { name: form.name.trim(), icon: form.icon || '💻', description: form.description, sort: form.sort }
    if (editingId.value) {
      await adminApi.updateCategory(editingId.value, payload)
      ElMessage.success('分类已更新')
    } else {
      await adminApi.createCategory(payload)
      ElMessage.success('分类已创建')
    }
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function onDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除分类「${row.name}」吗？`, '删除分类', {
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  await adminApi.deleteCategory(row.id)
  ElMessage.success('分类已删除')
  load()
}

onMounted(load)
</script>

<style scoped>
.sort-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 28px;
  height: 26px;
  padding: 0 7px;
  border-radius: 8px;
  background: var(--paper-2);
  font-size: 13px;
  font-weight: 600;
}
.cat-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}
.cat-ico {
  width: 36px;
  height: 36px;
  border-radius: 10px;
  background: var(--paper-2);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  flex-shrink: 0;
}
.cat-cell strong {
  font-size: 14px;
  font-weight: 700;
}
.icon-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 7px;
}
.emoji-opt {
  width: 34px;
  height: 34px;
  border-radius: 9px;
  border: 1.5px solid var(--line);
  background: #fff;
  font-size: 17px;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  padding: 0;
}
.emoji-opt.active {
  border-color: var(--cobalt);
  background: var(--cobalt-soft);
}
.hint {
  margin-left: 10px;
  font-size: 12px;
  color: var(--ink-4);
}
</style>
