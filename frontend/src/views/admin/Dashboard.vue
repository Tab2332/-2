<template>
  <div class="adm-page">
    <div class="adm-page-title">
      <div>
        <h2>数据看板</h2>
        <p>掌握用户、订单、营收与库存的整体运行情况。统计数据在 Redis 中缓存 2 分钟；点击「刷新数据」可强制重新统计。</p>
      </div>
      <div class="dash-actions">
        <span v-if="data" class="gen-time">数据生成于 {{ data.generatedAt }}</span>
        <el-button :loading="loading" @click="refresh">
          <el-icon style="margin-right: 4px"><Refresh /></el-icon>刷新数据
        </el-button>
      </div>
    </div>

    <template v-if="data">
      <!-- 核心指标 -->
      <div class="kpi-grid">
        <router-link to="/admin/payments" class="kpi">
          <div class="kpi-top">
            <span class="kpi-label">累计净营收</span>
            <span class="kpi-ico" style="background: var(--cobalt-soft); color: var(--cobalt)">¥</span>
          </div>
          <div class="kpi-val num"><small>¥</small>{{ money2(data.overview.totalRevenue) }}</div>
          <div class="kpi-foot">
            <span>今日 <b class="num">¥{{ money2(data.overview.todayRevenue) }}</b></span>
            <span>本月 <b class="num">¥{{ money2(data.overview.monthRevenue) }}</b></span>
          </div>
        </router-link>

        <router-link to="/admin/orders" class="kpi">
          <div class="kpi-top">
            <span class="kpi-label">订单总数</span>
            <span class="kpi-ico" style="background: var(--yellow-soft); color: #9a6b00">📦</span>
          </div>
          <div class="kpi-val num">{{ data.overview.orderCount }}</div>
          <div class="kpi-foot">
            <span>今日新增 <b class="num">{{ data.overview.todayOrders }}</b> 单</span>
            <span>已完成 <b class="num">{{ data.overview.completedCount }}</b> 单</span>
          </div>
        </router-link>

        <router-link to="/admin/orders?status=2" class="kpi">
          <div class="kpi-top">
            <span class="kpi-label">租赁中</span>
            <span class="kpi-ico" style="background: var(--green-soft); color: var(--green)">💻</span>
          </div>
          <div class="kpi-val num">{{ data.overview.rentingCount }}</div>
          <div class="kpi-foot">
            <span>待归还验收 <b class="num">{{ data.overview.pendingReturnCount }}</b> 单</span>
            <span>已租出库存 <b class="num">{{ data.overview.rentedStock }}</b> 台</span>
          </div>
        </router-link>

        <router-link to="/admin/orders?status=1" class="kpi">
          <div class="kpi-top">
            <span class="kpi-label">待办事项</span>
            <span class="kpi-ico" style="background: var(--amber-soft); color: var(--amber)">⚡</span>
          </div>
          <div class="kpi-val num">{{ todoCount }}</div>
          <div class="kpi-foot">
            <span>待审核 <b class="num">{{ data.overview.pendingReviewCount }}</b></span>
            <span>待验收 <b class="num">{{ data.overview.pendingReturnCount }}</b></span>
            <span>工单 <b class="num">{{ data.overview.openTickets }}</b></span>
          </div>
        </router-link>
      </div>

      <!-- 辅助指标 -->
      <div class="mini-grid">
        <div class="mini">
          <span>注册用户</span>
          <b class="num">{{ data.overview.userCount }}</b>
          <em>今日新增 {{ data.overview.todayNewUsers }} 人</em>
        </div>
        <div class="mini">
          <span>在架机型</span>
          <b class="num">{{ data.overview.onShelfCount }}<small> / {{ data.overview.computerCount }}</small></b>
          <em>共 {{ data.overview.computerCount }} 款电脑</em>
        </div>
        <div class="mini">
          <span>库存总数</span>
          <b class="num">{{ data.overview.totalStock }}</b>
          <em>可租 {{ data.overview.availableStock }} · 已租 {{ data.overview.rentedStock }}</em>
        </div>
        <div class="mini">
          <span>待支付订单</span>
          <b class="num">{{ data.overview.pendingPayCount }}</b>
          <em>30 分钟未付自动取消</em>
        </div>
        <div class="mini">
          <span>进行中工单</span>
          <b class="num">{{ data.overview.openTickets }}</b>
          <em>待处理与已回复合计</em>
        </div>
        <div class="mini">
          <span>维护中设备</span>
          <b class="num">{{ data.overview.maintenanceCount }}</b>
          <em>运维记录处理中</em>
        </div>
      </div>

      <!-- 趋势 -->
      <div class="chart-card">
        <div class="cc-head">
          <h3>近 30 天营收与订单趋势</h3>
          <span>柱状：每日净营收（元） · 折线：每日新增订单（单）</span>
        </div>
        <div ref="trendRef" class="chart trend"></div>
      </div>

      <!-- 分布 -->
      <div class="chart-grid">
        <div class="chart-card">
          <div class="cc-head"><h3>分类租赁占比</h3><span>有效订单</span></div>
          <div ref="categoryRef" class="chart"></div>
        </div>
        <div class="chart-card">
          <div class="cc-head"><h3>订单状态分布</h3><span>全部订单</span></div>
          <div ref="statusRef" class="chart"></div>
        </div>
        <div class="chart-card">
          <div class="cc-head"><h3>热门机型排行</h3><span>Redis ZSet 热度值</span></div>
          <div v-show="data.hotRank && data.hotRank.length" ref="hotRef" class="chart"></div>
          <EmptyBlock v-if="!data.hotRank || !data.hotRank.length" compact title="暂无排行数据" desc="有订单审核通过后会自动更新热度排行。" />
        </div>
      </div>

      <!-- 最新订单 -->
      <div class="adm-table-card">
        <div class="table-head">
          <div>
            <h3>最新订单</h3>
            <span>最近创建的 6 笔订单</span>
          </div>
          <router-link to="/admin/orders" class="section-link">全部订单
            <svg viewBox="0 0 16 16" width="13" height="13" aria-hidden="true"><path d="M3 8h9M8.5 4l4 4-4 4" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" /></svg>
          </router-link>
        </div>
        <el-table :data="data.recentOrders" style="width: 100%">
          <el-table-column label="订单号" min-width="168">
            <template #default="{ row }"><span class="num ord-no" @click="openOrder(row.id)">{{ row.orderNo }}</span></template>
          </el-table-column>
          <el-table-column label="用户" min-width="110">
            <template #default="{ row }">{{ row.nickname || row.username }}</template>
          </el-table-column>
          <el-table-column label="电脑" min-width="200">
            <template #default="{ row }">
              <div class="prod-cell">
                <img :src="row.computerImage" :alt="row.computerName" />
                <div><div class="name">{{ row.computerName }}</div><div class="meta">{{ row.startDate }} → {{ row.endDate }}</div></div>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="金额" width="120" align="right">
            <template #default="{ row }"><b class="num">¥{{ money2(row.totalAmount) }}</b></template>
          </el-table-column>
          <el-table-column label="状态" width="100" align="center">
            <template #default="{ row }"><OrderStatusPill :status="row.status" /></template>
          </el-table-column>
          <el-table-column label="下单时间" width="140">
            <template #default="{ row }"><span class="num faint">{{ fmtDateTime(row.createTime) }}</span></template>
          </el-table-column>
        </el-table>
      </div>
    </template>

    <div v-else class="adm-table-card" style="padding: 24px">
      <el-skeleton :rows="10" animated />
    </div>

    <OrderDetailDrawer v-model="orderVisible" :order-id="orderId" admin @update:model-value="(v) => { if (!v) load() }" />
  </div>
</template>

<script setup>
import { ref, computed, nextTick, onMounted, onUnmounted } from 'vue'
import * as echarts from 'echarts/core'
import { BarChart, LineChart, PieChart } from 'echarts/charts'
import { AxisPointerComponent, GridComponent, LegendComponent, TooltipComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import { adminApi } from '@/api'
import { money2, fmtDateTime } from '@/utils/format'
import OrderStatusPill from '@/components/OrderStatusPill.vue'
import OrderDetailDrawer from '@/components/OrderDetailDrawer.vue'
import EmptyBlock from '@/components/EmptyBlock.vue'

// 按需引入图表类型与组件，仅打包看板实际用到的部分，显著减小体积
echarts.use([BarChart, LineChart, PieChart, AxisPointerComponent, GridComponent, LegendComponent, TooltipComponent, CanvasRenderer])

const loading = ref(false)
const data = ref(null)
const trendRef = ref(null)
const categoryRef = ref(null)
const statusRef = ref(null)
const hotRef = ref(null)
const orderVisible = ref(false)
const orderId = ref(null)
let instances = []

const todoCount = computed(() => {
  if (!data.value) return 0
  const o = data.value.overview
  return Number(o.pendingReviewCount || 0) + Number(o.pendingReturnCount || 0) + Number(o.openTickets || 0)
})

function openOrder(id) {
  orderId.value = id
  orderVisible.value = true
}

function disposeCharts() {
  instances.forEach((c) => c.dispose())
  instances = []
}

function makeChart(el, option) {
  if (!el) return
  const chart = echarts.init(el)
  chart.setOption(option)
  instances.push(chart)
}

function renderCharts() {
  if (!data.value) return
  disposeCharts()
  nextTick(() => {
    const d = data.value
    const trend = d.trend || []
    // 1. 趋势
    makeChart(trendRef.value, {
      color: ['#1f49f2', '#12161c'],
      tooltip: {
        trigger: 'axis',
        axisPointer: { type: 'shadow' },
        formatter: (params) => {
          const idx = params[0].dataIndex
          const t = trend[idx]
          return `<b>${t.fullDate}</b><br/>净营收：¥${Number(t.revenue).toLocaleString('zh-CN')}<br/>新增订单：${t.orderCount} 单<br/>新增用户：${t.newUsers} 人`
        }
      },
      legend: { right: 8, top: 0, itemWidth: 12, itemHeight: 8, textStyle: { color: '#5c6675', fontSize: 12 } },
      grid: { left: 8, right: 8, top: 40, bottom: 4, containLabel: true },
      xAxis: {
        type: 'category',
        data: trend.map((t) => t.date),
        axisLine: { lineStyle: { color: '#dce2e9' } },
        axisTick: { show: false },
        axisLabel: { color: '#8b95a5', fontSize: 11, interval: 2 }
      },
      yAxis: [
        {
          type: 'value',
          name: '营收(¥)',
          nameTextStyle: { color: '#8b95a5', fontSize: 11, padding: [0, 0, 0, 12] },
          splitLine: { lineStyle: { color: '#eef1f5' } },
          axisLabel: { color: '#8b95a5', fontSize: 11 }
        },
        {
          type: 'value',
          name: '订单(单)',
          nameTextStyle: { color: '#8b95a5', fontSize: 11 },
          minInterval: 1,
          splitLine: { show: false },
          axisLabel: { color: '#8b95a5', fontSize: 11 }
        }
      ],
      series: [
        {
          name: '净营收',
          type: 'bar',
          barWidth: '46%',
          data: trend.map((t) => Number(t.revenue)),
          itemStyle: { color: '#1f49f2', borderRadius: [5, 5, 0, 0] }
        },
        {
          name: '新增订单',
          type: 'line',
          yAxisIndex: 1,
          smooth: true,
          smoothMonotone: 'x',
          symbol: 'circle',
          symbolSize: 6,
          lineStyle: { width: 2.5, color: '#12161c' },
          itemStyle: { color: '#ffd23f', borderColor: '#12161c', borderWidth: 2 },
          data: trend.map((t) => Number(t.orderCount))
        }
      ]
    })

    // 2. 分类占比
    const cat = d.categoryDist || []
    makeChart(categoryRef.value, {
      color: ['#1f49f2', '#ffd23f', '#12a594', '#f2543d', '#7658f5', '#12161c'],
      tooltip: { trigger: 'item', formatter: '{b}：{c} 单（{d}%）' },
      legend: { bottom: 0, left: 'center', icon: 'circle', itemWidth: 8, itemHeight: 8, textStyle: { color: '#5c6675', fontSize: 12 } },
      series: [
        {
          type: 'pie',
          radius: ['48%', '72%'],
          center: ['50%', '44%'],
          avoidLabelOverlap: true,
          itemStyle: { borderColor: '#fff', borderWidth: 3, borderRadius: 4 },
          label: { show: false },
          emphasis: { label: { show: true, fontSize: 14, fontWeight: 700, formatter: '{b}\n{d}%' } },
          data: cat.map((c) => ({ name: c.name, value: Number(c.value) }))
        }
      ]
    })

    // 3. 订单状态
    const st = d.statusDist || []
    const statusColors = ['#e0a020', '#7658f5', '#1f49f2', '#e07b1a', '#12a594', '#a5afbd', '#e5484d']
    makeChart(statusRef.value, {
      tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' }, formatter: (p) => `${p[0].name}：${p[0].value} 单` },
      grid: { left: 8, right: 34, top: 10, bottom: 4, containLabel: true },
      xAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: '#eef1f5' } }, axisLabel: { color: '#8b95a5', fontSize: 11 } },
      yAxis: {
        type: 'category',
        inverse: true,
        data: st.map((s) => s.name),
        axisLine: { show: false },
        axisTick: { show: false },
        axisLabel: { color: '#3d4653', fontSize: 12, fontWeight: 600 }
      },
      series: [
        {
          type: 'bar',
          barWidth: 14,
          data: st.map((s, i) => ({ value: Number(s.value), itemStyle: { color: statusColors[i % statusColors.length], borderRadius: [0, 7, 7, 0] } })),
          label: { show: true, position: 'right', color: '#5c6675', fontSize: 11, fontWeight: 600 }
        }
      ]
    })

    // 4. 热门排行
    if (d.hotRank && d.hotRank.length) {
      const hot = [...d.hotRank].reverse()
      makeChart(hotRef.value, {
        tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' }, formatter: (p) => `${p[0].name}<br/>热度值：${p[0].value}` },
        grid: { left: 8, right: 40, top: 10, bottom: 4, containLabel: true },
        xAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: '#eef1f5' } }, axisLabel: { color: '#8b95a5', fontSize: 11 } },
        yAxis: {
          type: 'category',
          data: hot.map((h) => (h.name.length > 12 ? h.name.slice(0, 12) + '…' : h.name)),
          axisLine: { show: false },
          axisTick: { show: false },
          axisLabel: { color: '#3d4653', fontSize: 11.5, fontWeight: 600 }
        },
        series: [
          {
            type: 'bar',
            barWidth: 14,
            data: hot.map((h, i) => ({
              value: Number(h.score),
              itemStyle: { color: i === hot.length - 1 ? '#ffd23f' : '#1f49f2', borderRadius: [0, 7, 7, 0] }
            })),
            label: { show: true, position: 'right', color: '#5c6675', fontSize: 11, fontWeight: 600 }
          }
        ]
      })
    }
  })
}

function onResize() {
  instances.forEach((c) => c.resize())
}

async function load(force = false) {
  loading.value = true
  try {
    data.value = await adminApi.dashboard(force ? { refresh: true } : undefined)
    renderCharts()
  } finally {
    loading.value = false
  }
}

function refresh() {
  load(true)
}

onMounted(() => {
  load()
  window.addEventListener('resize', onResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', onResize)
  disposeCharts()
})
</script>

<style scoped>
.dash-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}
.gen-time {
  font-size: 12px;
  color: var(--ink-4);
}
.kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
}
.kpi {
  display: block;
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 16px;
  padding: 16px 18px 14px;
  transition: border-color 0.15s ease, transform 0.15s ease, box-shadow 0.15s ease;
}
.kpi:hover {
  border-color: var(--ink);
  transform: translateY(-2px);
  box-shadow: 0 16px 30px -24px rgba(18, 22, 28, 0.45);
}
.kpi-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.kpi-label {
  font-size: 13px;
  font-weight: 600;
  color: var(--ink-3);
}
.kpi-ico {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 15px;
  font-weight: 800;
  font-family: var(--font-display);
}
.kpi-val {
  margin-top: 10px;
  font-size: 30px;
  font-weight: 700;
  line-height: 1.15;
  color: var(--ink);
  letter-spacing: -0.01em;
}
.kpi-val small {
  font-size: 15px;
  font-weight: 600;
  margin-right: 2px;
}
.kpi-foot {
  margin-top: 9px;
  display: flex;
  flex-wrap: wrap;
  gap: 4px 14px;
  font-size: 12px;
  color: var(--ink-3);
}
.kpi-foot b {
  color: var(--ink-2);
  font-weight: 600;
}
.mini-grid {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: 12px;
}
.mini {
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 14px;
  padding: 12px 14px;
  display: flex;
  flex-direction: column;
}
.mini span {
  font-size: 12px;
  color: var(--ink-4);
}
.mini b {
  font-size: 19px;
  font-weight: 700;
  color: var(--ink);
  line-height: 1.3;
  margin-top: 2px;
}
.mini b small {
  font-size: 12px;
  font-weight: 500;
  color: var(--ink-4);
}
.mini em {
  margin-top: 2px;
  font-style: normal;
  font-size: 11.5px;
  color: var(--ink-3);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.chart-card {
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 16px;
  padding: 16px 18px 10px;
  min-width: 0;
}
.cc-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 10px;
  flex-wrap: wrap;
  margin-bottom: 4px;
}
.cc-head h3 {
  font-size: 15px;
  font-weight: 800;
}
.cc-head span {
  font-size: 12px;
  color: var(--ink-4);
}
.chart {
  width: 100%;
  height: 300px;
}
.chart.trend {
  height: 320px;
}
.chart-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
}
.table-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 2px 10px;
}
.table-head h3 {
  font-size: 15px;
  font-weight: 800;
}
.table-head span {
  font-size: 12px;
  color: var(--ink-4);
}
.ord-no {
  font-weight: 600;
  color: var(--cobalt);
  cursor: pointer;
}
.ord-no:hover {
  text-decoration: underline;
}
@media (max-width: 1200px) {
  .mini-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
  .chart-grid {
    grid-template-columns: 1fr 1fr;
  }
  .chart-grid > :last-child {
    grid-column: 1 / -1;
  }
}
@media (max-width: 900px) {
  .kpi-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (max-width: 680px) {
  .mini-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .chart-grid {
    grid-template-columns: 1fr;
  }
  .chart-grid > :last-child {
    grid-column: auto;
  }
  .kpi-val {
    font-size: 24px;
  }
}
</style>
