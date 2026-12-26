<template>
  <div class="empty" :class="{ compact }">
    <div class="empty-art" aria-hidden="true">
      <svg viewBox="0 0 96 72" width="96" height="72">
        <rect x="14" y="10" width="68" height="44" rx="7" fill="#fff" stroke="#12161c" stroke-width="2.4" />
        <rect x="22" y="18" width="52" height="28" rx="3" fill="#e9eeff" />
        <path d="M8 58h80l6 7H2z" fill="#ffd23f" stroke="#12161c" stroke-width="2.4" stroke-linejoin="round" />
        <circle cx="48" cy="32" r="6" fill="none" stroke="#1f49f2" stroke-width="2.4" />
      </svg>
    </div>
    <h3>{{ title }}</h3>
    <p v-if="desc">{{ desc }}</p>
    <div v-if="actionText || $slots.default" class="empty-action">
      <slot>
        <button class="btn btn-primary" type="button" @click="$emit('action')">{{ actionText }}</button>
      </slot>
    </div>
  </div>
</template>

<script setup>
defineProps({
  title: { type: String, default: '这里暂时是空的' },
  desc: { type: String, default: '' },
  actionText: { type: String, default: '' },
  compact: { type: Boolean, default: false }
})
defineEmits(['action'])
</script>

<style scoped>
.empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  text-align: center;
  padding: 56px 24px;
  background: var(--surface);
  border: 1px dashed #cfd6df;
  border-radius: var(--radius-lg);
}
.empty.compact {
  padding: 32px 20px;
  border: none;
  background: transparent;
}
.empty-art {
  margin-bottom: 14px;
}
.empty h3 {
  font-size: 16px;
  font-weight: 800;
}
.empty p {
  margin-top: 6px;
  max-width: 340px;
  color: var(--ink-3);
  font-size: 13.5px;
}
.empty-action {
  margin-top: 18px;
}
</style>
