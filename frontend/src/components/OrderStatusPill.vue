<template>
  <span class="pill" :class="'pill-' + info.tone">
    <i v-if="dot" class="dot"></i>{{ info.label }}
  </span>
</template>

<script setup>
import { computed } from 'vue'
import { ORDER_STATUS } from '@/utils/constants'

const props = defineProps({
  status: { type: [Number, String], default: 0 },
  dot: { type: Boolean, default: false }
})
const info = computed(() => ORDER_STATUS[Number(props.status)] || { label: '未知', tone: 'muted' })
</script>
