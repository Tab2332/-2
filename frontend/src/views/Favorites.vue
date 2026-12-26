<template>
  <div class="fav-page">
    <div class="container">
      <div class="page-hero fav-hero">
        <div>
          <h1>我的收藏</h1>
          <p>把心仪的机型先收藏起来，等需要时再回来预约。</p>
        </div>
        <router-link to="/computers" class="btn btn-ink">去发现更多电脑</router-link>
      </div>

      <div v-if="loading" class="fav-grid">
        <div v-for="i in 4" :key="i" class="pc-skeleton"></div>
      </div>
      <template v-else-if="list.length">
        <div class="fav-count">共收藏 <b class="num">{{ list.length }}</b> 款机型</div>
        <div class="fav-grid">
          <ComputerCard v-for="pc in list" :key="pc.id" :computer="pc" />
        </div>
      </template>
      <EmptyBlock
        v-else
        title="还没有收藏任何电脑"
        desc="在电脑详情页点击「收藏」，就能把喜欢的机型保存到这里，随时回来查看库存与价格。"
        action-text="去挑电脑"
        @action="router.push('/computers')"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { userApi } from '@/api'
import ComputerCard from '@/components/ComputerCard.vue'
import EmptyBlock from '@/components/EmptyBlock.vue'

const router = useRouter()
const loading = ref(true)
const list = ref([])

onMounted(async () => {
  try {
    list.value = (await userApi.favorites()) || []
  } catch (e) {
    list.value = []
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.fav-page {
  padding-bottom: 24px;
}
.fav-hero {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
}
.fav-count {
  margin-bottom: 14px;
  font-size: 13.5px;
  color: var(--ink-3);
}
.fav-count b {
  color: var(--ink);
  font-size: 16px;
}
.fav-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 20px;
}
.pc-skeleton {
  height: 388px;
  border-radius: 16px;
  background: linear-gradient(90deg, #e7ebef 25%, #f4f6f8 37%, #e7ebef 63%);
  background-size: 400% 100%;
  animation: shimmer 1.3s infinite linear;
}
@keyframes shimmer {
  0% { background-position: 100% 0; }
  100% { background-position: -100% 0; }
}
@media (max-width: 1100px) {
  .fav-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}
@media (max-width: 820px) {
  .fav-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 14px;
  }
}
@media (max-width: 520px) {
  .fav-grid {
    grid-template-columns: 1fr;
  }
}
</style>
