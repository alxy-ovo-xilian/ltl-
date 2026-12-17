<template>
  <div class="elysia-empty">
    <img class="elysia-empty__img" :src="emojiSrc" alt="爱莉希雅" />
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
  mood: { type: String, default: 'closed' }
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
  padding: 28px 0 20px;
  .elysia-empty__img {
    width: 118px;
    height: auto;
    opacity: 0.92;
    filter: drop-shadow(0 8px 18px rgba(200, 150, 200, 0.28));
  }
  .elysia-empty__text {
    margin-top: 8px;
    font-size: 13px;
    color: #a98bbd;
  }
  .elysia-empty__hint {
    margin-top: 4px;
    font-size: 12px;
    color: #c4b0d4;
  }
}
</style>
