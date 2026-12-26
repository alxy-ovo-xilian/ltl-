<template>
  <div class="elysia-empty" :class="{ 'is-compact': compact }">
    <div class="elysia-empty__halo">
      <img class="elysia-empty__img" :src="emojiSrc" alt="爱莉希雅" />
    </div>
    <p class="elysia-empty__text">{{ text }}</p>
    <p v-if="hint" class="elysia-empty__hint">{{ hint }}</p>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import emojiClosed from '@/assets/elysia/character-closed.webp'
import emojiNeutral from '@/assets/elysia/character-neutral.webp'
import emojiTea from '@/assets/elysia/character-tea.webp'

const props = defineProps({
  text: { type: String, default: '这里空空的，还没有内容~' },
  hint: { type: String, default: '' },
  /** closed | neutral | tea */
  mood: { type: String, default: 'closed' },
  compact: { type: Boolean, default: false }
})

const emojiSrc = computed(() => {
  const map = { closed: emojiClosed, neutral: emojiNeutral, tea: emojiTea }
  return map[props.mood] || emojiClosed
})
</script>

<style scoped lang="scss">
.elysia-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 22px 12px 18px;
  text-align: center;
}
.elysia-empty__halo {
  width: 92px;
  height: 92px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: radial-gradient(circle at 50% 40%, #fff 0%, #faf1f7 55%, #f2e5f1 100%);
  border: 1px solid #f0e0ed;
  margin-bottom: 10px;
}
.elysia-empty__img {
  width: 76px;
  height: 76px;
  object-fit: contain;
  opacity: 0.95;
  filter: drop-shadow(0 5px 10px rgba(160, 110, 160, 0.18));
}
.elysia-empty__text {
  font-size: 13px;
  color: var(--elysia-text-sub);
  line-height: 1.6;
}
.elysia-empty__hint {
  margin-top: 4px;
  font-size: 12px;
  color: var(--elysia-text-mute);
  line-height: 1.6;
}
.elysia-empty.is-compact {
  padding: 8px 8px;
}
.elysia-empty.is-compact .elysia-empty__halo {
  width: 64px;
  height: 64px;
  margin-bottom: 8px;
}
.elysia-empty.is-compact .elysia-empty__img { width: 52px; height: 52px; }
</style>
