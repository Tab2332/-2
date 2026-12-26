<template>
  <div class="adm-page">
    <div class="adm-page-title">
      <div>
        <h2>电脑管理</h2>
        <p>维护在租电脑的配置、价格、押金与库存，支持上架与下架。</p>
      </div>
      <el-button type="primary" @click="openCreate">
        <el-icon style="margin-right: 4px"><Plus /></el-icon>新增电脑
      </el-button>
    </div>

    <div class="adm-toolbar">
      <el-input v-model="query.keyword" placeholder="搜索名称 / 品牌 / 型号" clearable style="width: 230px" @keyup.enter="onSearch" @clear="onSearch" />
      <el-select v-model="query.categoryId" placeholder="全部分类" clearable style="width: 150px" @change="onSearch">
        <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
      </el-select>
      <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 130px" @change="onSearch">
        <el-option :value="1" label="已上架" />
        <el-option :value="0" label="已下架" />
      </el-select>
      <el-button @click="onSearch">查询</el-button>
      <el-button link @click="resetQuery">重置</el-button>
      <span class="grow"></span>
      <span class="toolbar-count">共 <b class="num">{{ total }}</b> 款电脑</span>
    </div>

    <div class="adm-table-card">
      <el-table v-loading="loading" :data="records" style="width: 100%">
        <el-table-column label="电脑" min-width="250">
          <template #default="{ row }">
            <div class="prod-cell">
              <img :src="row.image" :alt="row.name" />
              <div>
                <div class="name">{{ row.name }}</div>
                <div class="meta">{{ row.brand }} · {{ row.model || '—' }} · <span class="num">{{ assetTag(row.id) }}</span></div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="分类" width="110">
          <template #default="{ row }"><span class="pill pill-muted">{{ row.categoryIcon }} {{ row.categoryName }}</span></template>
        </el-table-column>
        <el-table-column label="核心配置" min-width="190">
          <template #default="{ row }">
            <div class="cfg">
              <span>{{ row.cpu || '—' }}</span>
              <em>{{ [row.gpu, row.ram].filter(Boolean).join(' · ') || '—' }}</em>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="日租金 / 押金" width="130" align="right">
          <template #default="{ row }">
            <div class="price"><b class="num">¥{{ money(row.dailyRent) }}</b><span>/天</span></div>
            <div class="sub-cell">押金 ¥{{ money(row.deposit) }}</div>
          </template>
        </el-table-column>
        <el-table-column label="库存（可租/总）" width="140" align="center">
          <template #default="{ row }">
            <span class="stock-num num" :class="{ low: row.availableStock <= 0 }">{{ row.availableStock }}</span>
            <span class="stock-total num"> / {{ row.totalStock }}</span>
            <div class="sub-cell">已租 {{ row.rentedStock }} 台</div>
          </template>
        </el-table-column>
        <el-table-column label="累计租赁" width="96" align="center">
          <template #default="{ row }"><span class="num">{{ row.rentCount }} 次</span></template>
        </el-table-column>
        <el-table-column label="上架状态" width="100" align="center">
          <template #default="{ row }">
            <el-switch :model-value="row.status === 1" @change="(val) => toggleStatus(row, val)" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="140" fixed="right" align="center">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="onDelete(row)">删除</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <EmptyBlock compact title="没有符合条件的电脑" desc="调整筛选条件，或者新增一款电脑。" />
        </template>
      </el-table>
      <div v-if="total > size" class="adm-pager">
        <el-pagination background layout="total, prev, pager, next" :total="total" :page-size="size" :current-page="page" @current-change="onPage" />
      </div>
    </div>

    <!-- 新增 / 编辑 -->
    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑电脑' : '新增电脑'" width="min(820px, 95vw)" top="4vh" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="pc-form">
        <div class="form-section-title">基本信息</div>
        <div class="fgrid g3">
          <el-form-item label="电脑名称" prop="name">
            <el-input v-model="form.name" maxlength="90" placeholder="例如：联想 拯救者 Y9000P 2024" />
          </el-form-item>
          <el-form-item label="品牌" prop="brand">
            <el-input v-model="form.brand" maxlength="40" placeholder="例如：联想" />
          </el-form-item>
          <el-form-item label="型号">
            <el-input v-model="form.model" maxlength="90" placeholder="选填" />
          </el-form-item>
        </div>
        <div class="fgrid g3">
          <el-form-item label="分类" prop="categoryId">
            <el-select v-model="form.categoryId" placeholder="请选择分类" style="width: 100%">
              <el-option v-for="c in categories" :key="c.id" :label="`${c.icon} ${c.name}`" :value="c.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="上架状态">
            <el-radio-group v-model="form.status">
              <el-radio-button :value="1">上架</el-radio-button>
              <el-radio-button :value="0">下架</el-radio-button>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="标签（英文逗号分隔）">
            <el-input v-model="form.tags" maxlength="200" placeholder="例如：满血 4060,240Hz 高刷" />
          </el-form-item>
        </div>

        <div class="form-section-title">规格配置</div>
        <div class="fgrid g3">
          <el-form-item label="处理器"><el-input v-model="form.cpu" maxlength="90" placeholder="例如：i9-14900HX" /></el-form-item>
          <el-form-item label="显卡"><el-input v-model="form.gpu" maxlength="90" placeholder="例如：RTX 4060 8GB" /></el-form-item>
          <el-form-item label="内存"><el-input v-model="form.ram" maxlength="40" placeholder="例如：32GB DDR5" /></el-form-item>
          <el-form-item label="存储"><el-input v-model="form.storage" maxlength="90" placeholder="例如：1TB NVMe SSD" /></el-form-item>
          <el-form-item label="屏幕"><el-input v-model="form.screen" maxlength="90" placeholder="例如：16 英寸 2.5K 240Hz" /></el-form-item>
          <el-form-item label="操作系统"><el-input v-model="form.os" maxlength="40" placeholder="例如：Windows 11" /></el-form-item>
        </div>

        <div class="form-section-title">价格与库存</div>
        <div class="fgrid g4">
          <el-form-item label="日租金（元/天）" prop="dailyRent">
            <el-input-number v-model="form.dailyRent" :min="0.01" :max="99999" :precision="2" :step="10" controls-position="right" style="width: 100%" />
          </el-form-item>
          <el-form-item label="押金（元）" prop="deposit">
            <el-input-number v-model="form.deposit" :min="0" :max="999999" :precision="2" :step="100" controls-position="right" style="width: 100%" />
          </el-form-item>
          <el-form-item label="市场参考价（元）">
            <el-input-number v-model="form.originalPrice" :min="0" :max="999999" :precision="2" :step="500" controls-position="right" style="width: 100%" placeholder="选填" />
          </el-form-item>
          <el-form-item label="总库存（台）" prop="totalStock">
            <el-input-number v-model="form.totalStock" :min="editingRented + editingReserved" :max="9999" :step="1" controls-position="right" style="width: 100%" />
            <div v-if="editingId" class="field-hint">当前已租出 {{ editingRented }} 台{{ editingReserved > 0 ? `，待支付/待审核订单占用 ${editingReserved} 台` : '' }}，总库存不能小于 {{ editingRented + editingReserved }} 台</div>
          </el-form-item>
        </div>

        <div class="form-section-title">展示图片</div>
        <div class="img-picker">
          <button
            v-for="img in IMAGE_PRESETS"
            :key="img"
            type="button"
            class="img-opt"
            :class="{ active: form.image === img }"
            @click="form.image = img"
          >
            <img :src="img" alt="预设展示图" />
          </button>
        </div>

        <div class="form-section-title">详细介绍</div>
        <el-form-item>
          <el-input v-model="form.description" type="textarea" :rows="3" maxlength="2000" show-word-limit placeholder="介绍这台电脑的定位、适用人群与使用场景" />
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
import { money, assetTag } from '@/utils/format'
import { IMAGE_PRESETS } from '@/utils/constants'
import EmptyBlock from '@/components/EmptyBlock.vue'

const loading = ref(false)
const records = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const categories = ref([])
const query = reactive({ keyword: '', categoryId: null, status: null })

const dialogVisible = ref(false)
const saving = ref(false)
const editingId = ref(null)
const editingRented = ref(0)
const editingReserved = ref(0)
const formRef = ref(null)

const emptyForm = () => ({
  name: '', brand: '', model: '', categoryId: null, cpu: '', gpu: '', ram: '', storage: '', screen: '', os: '',
  description: '', image: IMAGE_PRESETS[0], dailyRent: 99, deposit: 2000, originalPrice: null, tags: '', status: 1, totalStock: 5
})
const form = reactive(emptyForm())

const rules = {
  name: [{ required: true, message: '请输入电脑名称', trigger: 'blur' }],
  brand: [{ required: true, message: '请输入品牌', trigger: 'blur' }],
  categoryId: [{ required: true, message: '请选择分类', trigger: 'change' }],
  dailyRent: [{ required: true, message: '请输入日租金', trigger: 'change' }],
  deposit: [{ required: true, message: '请输入押金', trigger: 'change' }],
  totalStock: [{ required: true, message: '请输入总库存', trigger: 'change' }]
}

async function load() {
  loading.value = true
  try {
    const data = await adminApi.computers({
      page: page.value,
      size,
      keyword: query.keyword.trim() || undefined,
      categoryId: query.categoryId ?? undefined,
      status: query.status ?? undefined
    })
    records.value = data.records || []
    total.value = Number(data.total || 0)
  } finally {
    loading.value = false
  }
}

async function loadCategories() {
  try {
    categories.value = (await adminApi.categories()) || []
  } catch (e) {
    categories.value = []
  }
}

function onSearch() {
  page.value = 1
  load()
}

function resetQuery() {
  query.keyword = ''
  query.categoryId = null
  query.status = null
  onSearch()
}

function onPage(p) {
  page.value = p
  load()
}

function openCreate() {
  editingId.value = null
  editingRented.value = 0
  editingReserved.value = 0
  Object.assign(form, emptyForm())
  if (categories.value.length) form.categoryId = categories.value[0].id
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  editingRented.value = Number(row.rentedStock || 0)
  // 既未租出也不可用的部分即待支付/待审核订单占用的预留库存
  editingReserved.value = Math.max(0, Number(row.totalStock || 0) - editingRented.value - Number(row.availableStock || 0))
  Object.assign(form, {
    name: row.name,
    brand: row.brand,
    model: row.model || '',
    categoryId: row.categoryId,
    cpu: row.cpu || '',
    gpu: row.gpu || '',
    ram: row.ram || '',
    storage: row.storage || '',
    screen: row.screen || '',
    os: row.os || '',
    description: row.description || '',
    image: row.image || IMAGE_PRESETS[0],
    dailyRent: Number(row.dailyRent),
    deposit: Number(row.deposit),
    originalPrice: row.originalPrice === null || row.originalPrice === undefined ? null : Number(row.originalPrice),
    tags: row.tags || '',
    status: row.status === 0 ? 0 : 1,
    totalStock: Number(row.totalStock ?? 0)
  })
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
    const payload = { ...form }
    if (!payload.originalPrice) payload.originalPrice = null
    if (editingId.value) {
      await adminApi.updateComputer(editingId.value, payload)
      ElMessage.success('电脑信息已更新')
    } else {
      await adminApi.createComputer(payload)
      ElMessage.success('电脑已新增')
      page.value = 1
    }
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function toggleStatus(row, val) {
  if (!val) {
    try {
      await ElMessageBox.confirm(`下架后「${row.name}」将不再对用户展示，已有订单不受影响。确认下架吗？`, '下架电脑', {
        confirmButtonText: '确认下架',
        cancelButtonText: '取消',
        type: 'warning'
      })
    } catch (e) {
      return
    }
  }
  await adminApi.updateComputerStatus(row.id, val ? 1 : 0)
  row.status = val ? 1 : 0
  ElMessage.success(val ? '已上架' : '已下架')
}

async function onDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除「${row.name}」吗？删除后无法恢复；如果存在历史订单，系统会阻止删除，可改为下架。`, '删除电脑', {
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  await adminApi.deleteComputer(row.id)
  ElMessage.success('电脑已删除')
  load()
}

onMounted(async () => {
  await loadCategories()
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
.cfg {
  display: flex;
  flex-direction: column;
  line-height: 1.45;
}
.cfg span {
  font-weight: 600;
  color: var(--ink-2);
  font-size: 13px;
}
.cfg em {
  font-style: normal;
  font-size: 12px;
  color: var(--ink-4);
}
.price b {
  font-size: 14.5px;
  font-weight: 700;
}
.price span {
  font-size: 11.5px;
  color: var(--ink-4);
}
.sub-cell {
  font-size: 12px;
  color: var(--ink-4);
  margin-top: 1px;
}
.stock-num {
  font-size: 16px;
  font-weight: 700;
  color: var(--green);
}
.stock-num.low {
  color: var(--red);
}
.stock-total {
  font-size: 13px;
  color: var(--ink-3);
}
.pc-form {
  max-height: 66vh;
  overflow-y: auto;
  padding-right: 6px;
}
.form-section-title {
  margin: 4px 0 10px;
  padding-left: 9px;
  border-left: 3px solid var(--cobalt);
  font-size: 13.5px;
  font-weight: 800;
  color: var(--ink);
  line-height: 1.3;
}
.fgrid {
  display: grid;
  gap: 0 14px;
}
.fgrid.g3 {
  grid-template-columns: repeat(3, 1fr);
}
.fgrid.g4 {
  grid-template-columns: repeat(4, 1fr);
}
.pc-form :deep(.el-form-item) {
  margin-bottom: 14px;
}
.pc-form :deep(.el-form-item__label) {
  padding-bottom: 3px;
  font-size: 12.5px;
}
.field-hint {
  font-size: 11.5px;
  color: var(--amber);
  line-height: 1.4;
  margin-top: 3px;
}
.img-picker {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 8px;
  margin-bottom: 14px;
}
.img-opt {
  padding: 0;
  border: 2px solid transparent;
  border-radius: 10px;
  overflow: hidden;
  background: var(--paper-2);
  cursor: pointer;
  aspect-ratio: 4 / 3;
  transition: border-color 0.15s ease, transform 0.15s ease;
}
.img-opt:hover {
  transform: translateY(-2px);
}
.img-opt.active {
  border-color: var(--cobalt);
  box-shadow: 0 0 0 3px rgba(31, 73, 242, 0.14);
}
.img-opt img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
@media (max-width: 760px) {
  .fgrid.g3,
  .fgrid.g4 {
    grid-template-columns: repeat(2, 1fr);
  }
  .img-picker {
    grid-template-columns: repeat(4, 1fr);
  }
}
</style>
