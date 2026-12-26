<template>
  <div class="list-page">
    <div class="container">
      <div class="page-hero list-hero">
        <div>
          <h1>找一台合适的电脑</h1>
          <p>按用途、预算和品牌自由筛选，所有机型明码标价，支持 1 天起租与中途续租。</p>
        </div>
        <router-link :to="{ path: '/service', query: { tab: 'tickets' } }" class="section-link hero-help">
          不知道选哪台？问问客服
          <svg viewBox="0 0 16 16" width="14" height="14" aria-hidden="true"><path d="M3 8h9M8.5 4l4 4-4 4" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" /></svg>
        </router-link>
      </div>

      <form class="search-band" role="search" @submit.prevent="onSearch">
        <el-icon :size="19" class="sb-ico"><Search /></el-icon>
        <input v-model="keywordInput" type="search" placeholder="输入机型、品牌、处理器或显卡，例如：ThinkPad、RTX 4060、MacBook" aria-label="搜索电脑" />
        <button type="submit" class="btn btn-primary">搜索</button>
      </form>

      <div class="list-layout">
        <!-- 筛选栏 -->
        <aside class="filter-panel">
          <div class="filter-head">
            <strong>筛选条件</strong>
            <button type="button" class="reset-btn" @click="resetFilters">清空</button>
          </div>

          <div class="filter-group">
            <h4>品类</h4>
            <div class="cat-list">
              <button type="button" :class="{ active: filters.categoryId === null }" @click="setCategory(null)">
                <span>全部品类</span><em class="num">{{ totalComputers }}</em>
              </button>
              <button
                v-for="c in categories"
                :key="c.id"
                type="button"
                :class="{ active: filters.categoryId === c.id }"
                @click="setCategory(c.id)"
              >
                <span>{{ c.icon }} {{ c.name }}</span><em class="num">{{ c.computerCount }}</em>
              </button>
            </div>
          </div>

          <div class="filter-group">
            <h4>品牌</h4>
            <div class="chip-wrap">
              <button type="button" class="f-chip" :class="{ active: !filters.brand }" @click="setBrand('')">不限</button>
              <button
                v-for="b in brands"
                :key="b"
                type="button"
                class="f-chip"
                :class="{ active: filters.brand === b }"
                @click="setBrand(b)"
              >{{ b }}</button>
            </div>
          </div>

          <div class="filter-group">
            <h4>日租金预算</h4>
            <div class="chip-wrap">
              <button
                v-for="p in pricePresets"
                :key="p.label"
                type="button"
                class="f-chip"
                :class="{ active: filters.minPrice === p.min && filters.maxPrice === p.max }"
                @click="setPrice(p)"
              >{{ p.label }}</button>
            </div>
          </div>

          <div class="filter-group filter-switch">
            <div>
              <h4>仅看有货</h4>
              <p>隐藏当前已租完的机型</p>
            </div>
            <el-switch :model-value="filters.availableOnly" @change="setAvailableOnly" />
          </div>

          <div class="filter-tip">
            <strong>小提示</strong>
            <p>押金在归还验收后扣除应付费用原路退回；租金按天计算，续租按日租金补差价。</p>
          </div>
        </aside>

        <!-- 结果 -->
        <section class="result-col">
          <div class="result-bar">
            <div class="result-count">
              共 <b class="num">{{ total }}</b> 款机型
              <button v-if="filters.keyword" type="button" class="kw-chip" @click="clearKeyword">
                “{{ filters.keyword }}” <span aria-hidden="true">×</span>
              </button>
              <button v-if="hasActiveFilter" type="button" class="clear-all" @click="resetFilters">清除全部筛选</button>
            </div>
            <div class="sort-box">
              <span>排序</span>
              <el-select :model-value="filters.sort" style="width: 150px" @change="setSort">
                <el-option v-for="o in SORT_OPTIONS" :key="o.value" :label="o.label" :value="o.value" />
              </el-select>
            </div>
          </div>

          <div v-if="loading" class="result-grid">
            <div v-for="i in 6" :key="i" class="pc-skeleton"></div>
          </div>
          <div v-else-if="records.length" class="result-grid">
            <ComputerCard v-for="pc in records" :key="pc.id" :computer="pc" />
          </div>
          <EmptyBlock
            v-else
            title="没有找到符合条件的电脑"
            desc="试试放宽价格区间、更换关键词，或者清除部分筛选条件。"
            action-text="清除全部筛选"
            @action="resetFilters"
          />

          <div v-if="total > size" class="pager">
            <el-pagination
              background
              layout="prev, pager, next"
              :total="total"
              :page-size="size"
              :current-page="page"
              @current-change="onPageChange"
            />
          </div>
        </section>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { computerApi } from '@/api'
import { SORT_OPTIONS } from '@/utils/constants'
import ComputerCard from '@/components/ComputerCard.vue'
import EmptyBlock from '@/components/EmptyBlock.vue'

const route = useRoute()
const router = useRouter()

const categories = ref([])
const brands = ref([])
const records = ref([])
const total = ref(0)
const page = ref(1)
const size = 12
const loading = ref(true)
const keywordInput = ref('')

const filters = reactive({
  keyword: '',
  categoryId: null,
  brand: '',
  minPrice: null,
  maxPrice: null,
  sort: 'default',
  availableOnly: false
})

const pricePresets = [
  { label: '不限', min: null, max: null },
  { label: '¥80 以下', min: null, max: 80 },
  { label: '¥80 - 119', min: 80, max: 119 },
  { label: '¥120 - 159', min: 120, max: 159 },
  { label: '¥160 以上', min: 160, max: null }
]

const totalComputers = computed(() => categories.value.reduce((sum, c) => sum + Number(c.computerCount || 0), 0))
const hasActiveFilter = computed(
  () => filters.categoryId !== null || !!filters.brand || filters.minPrice !== null || filters.maxPrice !== null || filters.availableOnly || !!filters.keyword
)

function readQuery(q) {
  filters.keyword = q.keyword || ''
  filters.categoryId = q.categoryId ? Number(q.categoryId) : null
  filters.brand = q.brand || ''
  filters.minPrice = q.minPrice !== undefined && q.minPrice !== '' ? Number(q.minPrice) : null
  filters.maxPrice = q.maxPrice !== undefined && q.maxPrice !== '' ? Number(q.maxPrice) : null
  filters.sort = q.sort || 'default'
  filters.availableOnly = q.availableOnly === '1' || q.availableOnly === 'true'
  keywordInput.value = filters.keyword
}

function buildQuery() {
  const q = {}
  if (filters.keyword) q.keyword = filters.keyword
  if (filters.categoryId !== null) q.categoryId = filters.categoryId
  if (filters.brand) q.brand = filters.brand
  if (filters.minPrice !== null) q.minPrice = filters.minPrice
  if (filters.maxPrice !== null) q.maxPrice = filters.maxPrice
  if (filters.sort && filters.sort !== 'default') q.sort = filters.sort
  if (filters.availableOnly) q.availableOnly = '1'
  return q
}

function pushQuery() {
  const q = buildQuery()
  const current = route.query
  const same = JSON.stringify(q) === JSON.stringify(Object.fromEntries(Object.entries(current).map(([k, v]) => [k, v])))
  if (same) {
    page.value = 1
    fetchList()
  } else {
    router.replace({ path: '/computers', query: q })
  }
}

async function fetchList() {
  loading.value = true
  try {
    const params = {
      page: page.value,
      size,
      keyword: filters.keyword || undefined,
      categoryId: filters.categoryId ?? undefined,
      brand: filters.brand || undefined,
      minPrice: filters.minPrice ?? undefined,
      maxPrice: filters.maxPrice ?? undefined,
      sort: filters.sort !== 'default' ? filters.sort : undefined,
      availableOnly: filters.availableOnly ? true : undefined
    }
    const data = await computerApi.list(params)
    records.value = data.records || []
    total.value = Number(data.total || 0)
  } catch (e) {
    records.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

watch(
  () => route.query,
  (q) => {
    readQuery(q)
    page.value = 1
    fetchList()
  },
  { immediate: true }
)

onMounted(async () => {
  try {
    const [cats, bs] = await Promise.all([computerApi.categories(), computerApi.brands()])
    categories.value = cats || []
    brands.value = bs || []
  } catch (e) {
    // 拦截器已提示
  }
})

function onSearch() {
  filters.keyword = keywordInput.value.trim()
  pushQuery()
}

function clearKeyword() {
  filters.keyword = ''
  keywordInput.value = ''
  pushQuery()
}

function setCategory(id) {
  filters.categoryId = id
  pushQuery()
}

function setBrand(brand) {
  filters.brand = brand
  pushQuery()
}

function setPrice(p) {
  filters.minPrice = p.min
  filters.maxPrice = p.max
  pushQuery()
}

function setAvailableOnly(val) {
  filters.availableOnly = !!val
  pushQuery()
}

function setSort(val) {
  filters.sort = val
  pushQuery()
}

function resetFilters() {
  keywordInput.value = ''
  Object.assign(filters, { keyword: '', categoryId: null, brand: '', minPrice: null, maxPrice: null, sort: 'default', availableOnly: false })
  router.replace({ path: '/computers' })
}

function onPageChange(p) {
  page.value = p
  fetchList()
  window.scrollTo({ top: 200, behavior: 'smooth' })
}
</script>

<style scoped>
.list-page {
  padding-bottom: 24px;
}
.list-hero {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 18px;
  flex-wrap: wrap;
}
.hero-help {
  padding-bottom: 6px;
}
.search-band {
  display: flex;
  align-items: center;
  gap: 8px;
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 16px;
  padding: 7px 7px 7px 16px;
  box-shadow: 0 18px 36px -30px rgba(18, 22, 28, 0.45);
  transition: border-color 0.15s ease;
}
.search-band:focus-within {
  border-color: var(--ink);
}
.sb-ico {
  color: var(--ink-3);
  flex-shrink: 0;
}
.search-band input {
  flex: 1;
  min-width: 0;
  height: 44px;
  border: none;
  outline: none;
  background: transparent;
  font-size: 14.5px;
  color: var(--ink);
}
.search-band input::placeholder {
  color: var(--ink-4);
}
.search-band .btn {
  height: 44px;
  padding: 0 26px;
  border-radius: 11px;
}
.list-layout {
  margin-top: 20px;
  display: grid;
  grid-template-columns: 248px minmax(0, 1fr);
  gap: 22px;
  align-items: start;
}
.filter-panel {
  position: sticky;
  top: 86px;
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 18px;
  padding: 16px 16px 18px;
}
.filter-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--line-soft);
}
.filter-head strong {
  font-size: 15px;
  font-weight: 800;
}
.reset-btn {
  border: none;
  background: transparent;
  color: var(--cobalt);
  font-size: 12.5px;
  font-weight: 600;
  cursor: pointer;
}
.reset-btn:hover {
  text-decoration: underline;
}
.filter-group {
  padding: 15px 0 4px;
  border-bottom: 1px dashed var(--line-soft);
}
.filter-group:last-of-type {
  border-bottom: none;
}
.filter-group h4 {
  margin: 0 0 9px;
  font-size: 12.5px;
  font-weight: 700;
  color: var(--ink-3);
  letter-spacing: 0.02em;
}
.cat-list {
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.cat-list button {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  width: 100%;
  padding: 8px 10px;
  border: none;
  background: transparent;
  border-radius: 9px;
  font-size: 13px;
  font-weight: 600;
  color: var(--ink-2);
  cursor: pointer;
  text-align: left;
  transition: background 0.14s ease, color 0.14s ease;
}
.cat-list button:hover {
  background: var(--paper-2);
}
.cat-list button.active {
  background: var(--ink);
  color: #fff;
}
.cat-list em {
  font-style: normal;
  font-size: 12px;
  color: var(--ink-4);
}
.cat-list button.active em {
  color: var(--yellow);
}
.chip-wrap {
  display: flex;
  flex-wrap: wrap;
  gap: 7px;
}
.f-chip {
  padding: 5px 10px;
  border-radius: 8px;
  border: 1px solid var(--line);
  background: #fff;
  font-size: 12.5px;
  font-weight: 500;
  color: var(--ink-2);
  cursor: pointer;
  transition: border-color 0.14s ease, background 0.14s ease, color 0.14s ease;
}
.f-chip:hover {
  border-color: var(--ink);
}
.f-chip.active {
  background: var(--ink);
  border-color: var(--ink);
  color: #fff;
  font-weight: 600;
}
.filter-switch {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}
.filter-switch h4 {
  margin-bottom: 2px;
}
.filter-switch p {
  font-size: 11.5px;
  color: var(--ink-4);
}
.filter-tip {
  margin-top: 16px;
  padding: 11px 12px;
  border-radius: 11px;
  background: var(--yellow-soft);
}
.filter-tip strong {
  font-size: 12px;
  font-weight: 800;
  color: #7a5200;
}
.filter-tip p {
  margin-top: 3px;
  font-size: 12px;
  line-height: 1.65;
  color: #7a5a18;
}
.result-col {
  min-width: 0;
}
.result-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  flex-wrap: wrap;
  margin-bottom: 14px;
  min-height: 36px;
}
.result-count {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 9px;
  font-size: 13.5px;
  color: var(--ink-3);
}
.result-count b {
  font-size: 18px;
  color: var(--ink);
  font-weight: 700;
}
.kw-chip {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 26px;
  padding: 0 9px;
  border: none;
  border-radius: 8px;
  background: var(--cobalt-soft);
  color: var(--cobalt);
  font-size: 12.5px;
  font-weight: 600;
  cursor: pointer;
}
.kw-chip span {
  font-size: 14px;
  line-height: 1;
}
.clear-all {
  border: none;
  background: transparent;
  color: var(--ink-3);
  font-size: 12.5px;
  text-decoration: underline;
  text-underline-offset: 3px;
  cursor: pointer;
}
.clear-all:hover {
  color: var(--ink);
}
.sort-box {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: var(--ink-3);
}
.result-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 18px;
}
.pc-skeleton {
  height: 372px;
  border-radius: 16px;
  background: linear-gradient(90deg, #e7ebef 25%, #f4f6f8 37%, #e7ebef 63%);
  background-size: 400% 100%;
  animation: shimmer 1.3s infinite linear;
}
@keyframes shimmer {
  0% { background-position: 100% 0; }
  100% { background-position: -100% 0; }
}
.pager {
  display: flex;
  justify-content: center;
  margin-top: 26px;
}
@media (max-width: 1180px) {
  .result-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (max-width: 900px) {
  .list-layout {
    grid-template-columns: 1fr;
  }
  .filter-panel {
    position: static;
  }
  .cat-list {
    flex-direction: row;
    flex-wrap: wrap;
  }
  .cat-list button {
    width: auto;
    gap: 10px;
    background: var(--paper-2);
  }
}
@media (max-width: 620px) {
  .result-grid {
    grid-template-columns: 1fr;
  }
  .search-band .btn {
    padding: 0 16px;
  }
  .sort-box span {
    display: none;
  }
}
</style>
