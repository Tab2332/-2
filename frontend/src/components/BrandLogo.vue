<template>
  <router-link to="/" class="brand" :class="{ 'brand-light': light }" aria-label="极客租首页">
    <svg class="brand-mark" viewBox="0 0 64 64" aria-hidden="true">
      <rect width="64" height="64" rx="17" fill="#1F49F2" />
      <path d="M16 22h32a4 4 0 0 1 4 4v14a4 4 0 0 1-4 4H16a4 4 0 0 1-4-4V26a4 4 0 0 1 4-4z" fill="#fff" />
      <rect x="18" y="26" width="28" height="14" rx="2" fill="#12161C" />
      <path d="M12 44h40l4 6a2 2 0 0 1-2 3H10a2 2 0 0 1-2-3z" fill="#FFD23F" />
      <circle cx="32" cy="35" r="4" fill="#FFD23F" />
    </svg>
    <span class="brand-text">
      <strong>极客租</strong>
      <em>GEEK RENT</em>
    </span>
  </router-link>
</template>

<script setup>
defineProps({
  light: { type: Boolean, default: false }
})
</script>

<style scoped>
.brand {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}
.brand-mark {
  width: 36px;
  height: 36px;
  border-radius: 10px;
  flex-shrink: 0;
}
.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.05;
}
.brand-text strong {
  font-size: 18px;
  font-weight: 900;
  letter-spacing: 0.02em;
  color: var(--ink);
}
.brand-text em {
  font-style: normal;
  font-family: var(--font-display);
  font-size: 9.5px;
  font-weight: 700;
  letter-spacing: 0.16em;
  color: var(--ink-4);
  margin-top: 2px;
}
.brand-light .brand-text strong {
  color: #fff;
}
.brand-light .brand-text em {
  color: rgba(255, 255, 255, 0.55);
}
</style>
