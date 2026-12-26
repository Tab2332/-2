<template>
  <span
    class="avatar"
    :style="{
      width: size + 'px',
      height: size + 'px',
      background: preset.bg,
      color: preset.color || '#12161c',
      fontSize: Math.round(size * 0.52) + 'px'
    }"
    :title="preset.label"
  >{{ preset.emoji }}</span>
</template>

<script setup>
import { computed } from 'vue'
import { avatarOf } from '@/utils/constants'

const props = defineProps({
  avatar: { type: String, default: 'robot' },
  size: { type: Number, default: 36 }
})
const preset = computed(() => avatarOf(props.avatar))
</script>

<style scoped>
.avatar {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  flex-shrink: 0;
  line-height: 1;
  user-select: none;
  overflow: hidden;
}
</style>
