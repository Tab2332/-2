<template>
  <div class="adm-page">
    <div class="adm-page-title">
      <div>
        <h2>用户管理</h2>
        <p>查看注册用户与消费情况，支持禁用账号（立即踢下线）与重置密码。</p>
      </div>
    </div>

    <div class="adm-toolbar">
      <el-input v-model="query.keyword" placeholder="搜索用户名 / 昵称 / 手机号" clearable style="width: 250px" @keyup.enter="onSearch" @clear="onSearch" />
      <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 130px" @change="onSearch">
        <el-option :value="1" label="正常" />
        <el-option :value="0" label="已禁用" />
      </el-select>
      <el-button @click="onSearch">查询</el-button>
      <el-button link @click="resetQuery">重置</el-button>
      <span class="grow"></span>
      <span class="toolbar-count">共 <b class="num">{{ total }}</b> 位用户</span>
    </div>

    <div class="adm-table-card">
      <el-table v-loading="loading" :data="records" style="width: 100%">
        <el-table-column label="用户" min-width="200">
          <template #default="{ row }">
            <div class="user-cell">
              <UserAvatar :avatar="row.avatar" :size="36" />
              <div>
                <div class="u-name">{{ row.nickname || row.username }} <span v-if="row.role === 'ADMIN'" class="pill pill-yellow">管理员</span></div>
                <div class="u-sub num">@{{ row.username }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="联系方式" min-width="190">
          <template #default="{ row }">
            <div class="contact"><span class="num">{{ row.phone || '未填写手机号' }}</span><em>{{ row.email || '未填写邮箱' }}</em></div>
          </template>
        </el-table-column>
        <el-table-column label="订单数" width="90" align="center">
          <template #default="{ row }"><span class="num">{{ row.orderCount ?? 0 }}</span></template>
        </el-table-column>
        <el-table-column label="累计消费" width="120" align="right">
          <template #default="{ row }"><b class="num">¥{{ money2(row.totalSpent) }}</b></template>
        </el-table-column>
        <el-table-column label="注册时间" width="150">
          <template #default="{ row }"><span class="num faint">{{ fmtDateTime(row.createTime) }}</span></template>
        </el-table-column>
        <el-table-column label="最近登录" width="150">
          <template #default="{ row }"><span class="num faint">{{ row.lastLoginTime ? fmtDateTime(row.lastLoginTime) : '从未登录' }}</span></template>
        </el-table-column>
        <el-table-column label="账号状态" width="100" align="center">
          <template #default="{ row }">
            <el-switch
              :model-value="row.status === 1"
              :disabled="row.role === 'ADMIN' || row.id === auth.user?.id"
              @change="(val) => toggleStatus(row, val)"
            />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="130" align="center" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" :disabled="row.role === 'ADMIN' || row.id === auth.user?.id" @click="resetPassword(row)">重置密码</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <EmptyBlock compact title="没有符合条件的用户" desc="调整关键词或状态筛选后再试试。" />
        </template>
      </el-table>
      <div v-if="total > size" class="adm-pager">
        <el-pagination background layout="total, prev, pager, next" :total="total" :page-size="size" :current-page="page" @current-change="onPage" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi } from '@/api'
import { useAuthStore } from '@/stores/auth'
import { money2, fmtDateTime } from '@/utils/format'
import UserAvatar from '@/components/UserAvatar.vue'
import EmptyBlock from '@/components/EmptyBlock.vue'

const auth = useAuthStore()
const loading = ref(false)
const records = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const query = reactive({ keyword: '', status: null })

async function load() {
  loading.value = true
  try {
    const data = await adminApi.users({
      page: page.value,
      size,
      keyword: query.keyword.trim() || undefined,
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
  query.status = null
  onSearch()
}

function onPage(p) {
  page.value = p
  load()
}

async function toggleStatus(row, val) {
  if (!val) {
    try {
      await ElMessageBox.confirm(`禁用后「${row.nickname || row.username}」将立即被强制下线且无法登录，确认禁用吗？`, '禁用账号', {
        confirmButtonText: '确认禁用',
        cancelButtonText: '取消',
        type: 'warning'
      })
    } catch (e) {
      return
    }
  }
  await adminApi.updateUserStatus(row.id, val ? 1 : 0)
  row.status = val ? 1 : 0
  ElMessage.success(val ? '账号已启用' : '账号已禁用，登录令牌已失效')
}

async function resetPassword(row) {
  try {
    await ElMessageBox.confirm(`确定将「${row.nickname || row.username}」的密码重置为 123456 吗？重置后该用户需要重新登录。`, '重置密码', {
      confirmButtonText: '确认重置',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  await adminApi.resetUserPassword(row.id)
  ElMessage.success('密码已重置为 123456')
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
.user-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}
.u-name {
  display: flex;
  align-items: center;
  gap: 6px;
  font-weight: 700;
  color: var(--ink);
  line-height: 1.4;
}
.u-sub {
  font-size: 12px;
  color: var(--ink-4);
}
.contact {
  display: flex;
  flex-direction: column;
  line-height: 1.5;
}
.contact span {
  font-size: 13px;
  color: var(--ink-2);
}
.contact em {
  font-style: normal;
  font-size: 12px;
  color: var(--ink-4);
}
</style>
