<template>
  <router-link :to="`/computers/${computer.id}`" class="pc-card">
    <div class="pc-art">
      <span class="pc-cat">{{ computer.categoryIcon }} {{ computer.categoryName }}</span>
      <span class="pc-tag num">{{ assetTag(computer.id) }}</span>
      <img :src="computer.image" :alt="computer.name" loading="lazy" />
      <span class="stock-pill" :class="stockClass"><i></i>{{ stockLabel }}</span>
    </div>
    <div class="pc-body">
      <div class="pc-brand">{{ computer.brand }}<template v-if="computer.model"> · {{ computer.model }}</template></div>
      <h3 class="pc-name">{{ computer.name }}</h3>
      <div class="pc-specs">
        <span v-for="s in specs" :key="s" class="spec-chip" :title="s">{{ s }}</span>
      </div>
      <div class="pc-foot">
        <div class="pc-price">
          <div class="price-line">
            <span class="cur">¥</span><strong class="num">{{ money(computer.dailyRent) }}</strong><span class="unit">/天</span>
          </div>
          <div class="deposit">押金 ¥{{ money(computer.deposit) }} · 已租 {{ computer.rentCount || 0 }} 次</div>
        </div>
        <span class="pc-go" :class="{ 'is-out': stock <= 0 }">
          {{ stock <= 0 ? '看看别的' : '去预约' }}
          <svg viewBox="0 0 16 16" width="13" height="13" aria-hidden="true"><path d="M3 8h9M8.5 4l4 4-4 4" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" /></svg>
        </span>
      </div>
    </div>
  </router-link>
</template>

<script setup>
import { computed } from 'vue'
import { assetTag, money } from '@/utils/format'

const props = defineProps({
  computer: { type: Object, required: true }
})

const stock = computed(() => Number(props.computer.availableStock || 0))
const stockClass = computed(() => (stock.value <= 0 ? 'out' : stock.value <= 3 ? 'low' : 'ok'))
const stockLabel = computed(() => (stock.value <= 0 ? '已租完' : stock.value <= 3 ? `仅剩 ${stock.value} 台` : `可租 ${stock.value} 台`))
const specs = computed(() => [props.computer.cpu, props.computer.ram, props.computer.gpu].filter(Boolean).slice(0, 2))
</script>

<style scoped>
.pc-card {
  display: flex;
  flex-direction: column;
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: 16px;
  overflow: hidden;
  transition: transform 0.18s ease, border-color 0.18s ease, box-shadow 0.18s ease;
}
.pc-card:hover {
  transform: translateY(-3px);
  border-color: var(--ink);
  box-shadow: 0 20px 40px -28px rgba(18, 22, 28, 0.45);
}
.pc-art {
  position: relative;
  aspect-ratio: 4 / 3;
  background: #f3f5f8;
  overflow: hidden;
}
.pc-art img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.4s ease;
}
.pc-card:hover .pc-art img {
  transform: scale(1.035);
}
.pc-cat {
  position: absolute;
  top: 12px;
  left: 12px;
  z-index: 1;
  height: 26px;
  padding: 0 10px;
  display: inline-flex;
  align-items: center;
  gap: 4px;
  background: rgba(255, 255, 255, 0.92);
  border: 1px solid rgba(18, 22, 28, 0.08);
  border-radius: 8px;
  font-size: 12px;
  font-weight: 700;
  color: var(--ink-2);
  backdrop-filter: blur(6px);
}
.pc-tag {
  position: absolute;
  top: 15px;
  right: 14px;
  z-index: 1;
  font-size: 11px;
  font-weight: 600;
  color: var(--ink-3);
  background: rgba(255, 255, 255, 0.72);
  padding: 2px 7px;
  border-radius: 6px;
}
.stock-pill {
  position: absolute;
  left: 12px;
  bottom: 12px;
  z-index: 1;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 26px;
  padding: 0 10px;
  border-radius: 999px;
  background: #fff;
  font-size: 12px;
  font-weight: 700;
  box-shadow: 0 4px 12px -6px rgba(18, 22, 28, 0.3);
}
.stock-pill i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: currentColor;
}
.stock-pill.ok { color: var(--green); }
.stock-pill.low { color: var(--amber); }
.stock-pill.out { color: var(--red); }
.pc-body {
  display: flex;
  flex-direction: column;
  flex: 1;
  padding: 15px 16px 14px;
}
.pc-brand {
  font-size: 12px;
  color: var(--ink-4);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.pc-name {
  margin-top: 4px;
  font-size: 16px;
  font-weight: 700;
  line-height: 1.45;
  color: var(--ink);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  min-height: 46px;
}
.pc-specs {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 10px;
}
.spec-chip {
  max-width: 100%;
  padding: 3px 8px;
  border-radius: 6px;
  background: #f1f4f7;
  color: var(--ink-2);
  font-size: 11.5px;
  font-weight: 500;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.pc-foot {
  margin-top: auto;
  padding-top: 14px;
  border-top: 1px dashed var(--line);
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 10px;
}
.price-line {
  display: flex;
  align-items: baseline;
  gap: 2px;
  line-height: 1;
}
.cur {
  font-family: var(--font-display);
  font-weight: 700;
  font-size: 14px;
  color: var(--ink);
}
.price-line strong {
  font-size: 27px;
  font-weight: 700;
  color: var(--ink);
}
.unit {
  font-size: 12px;
  color: var(--ink-3);
  margin-left: 1px;
}
.deposit {
  margin-top: 6px;
  font-size: 11.5px;
  color: var(--ink-4);
}
.pc-go {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  height: 34px;
  padding: 0 12px;
  border-radius: 10px;
  background: var(--cobalt-soft);
  color: var(--cobalt);
  font-size: 12.5px;
  font-weight: 700;
  flex-shrink: 0;
  transition: background 0.16s ease, color 0.16s ease;
}
.pc-card:hover .pc-go {
  background: var(--cobalt);
  color: #fff;
}
.pc-go.is-out {
  background: #eef1f4;
  color: var(--ink-3);
}
.pc-card:hover .pc-go.is-out {
  background: #eef1f4;
  color: var(--ink-3);
}
</style>
