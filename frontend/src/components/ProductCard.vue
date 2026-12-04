<template>
  <article class="pcard" @click="$router.push('/product/' + p.id)">
    <div class="thumb" :style="gameStyle(p.game)">
      <span class="mk">{{ gameMark(p.game) }}</span>
      <span class="game">{{ p.game }}</span>
    </div>
    <div class="body">
      <div class="title">{{ p.title }}</div>
      <div class="meta">
        <span class="vx-tag">{{ p.server }}</span>
        <span class="vx-tag">{{ typeText }}</span>
      </div>
      <div class="stats">
        <span>{{ p.level || '-' }}</span>
        <span>{{ p.rankName || '-' }}</span>
        <span>{{ p.skins || 0 }} 皮肤</span>
      </div>
      <div class="foot">
        <div class="price">
          <b>{{ priceText(p) }}</b>
          <small v-if="p.type === 'BOTH'">支持按天出租</small>
        </div>
        <div class="seller">
          <span>{{ p.sellerName }}</span>
          <i>★ {{ p.sellerRating }}</i>
        </div>
      </div>
    </div>
  </article>
</template>

<script setup>
import { computed } from 'vue'
import { money, priceText, gameStyle, gameMark } from '@/utils/format'

const props = defineProps({ p: { type: Object, required: true } })

const typeText = computed(() => {
  if (props.p.type === 'SALE') return '仅出售'
  if (props.p.type === 'RENT') return '可出租'
  return '出售 / 出租'
})
</script>

<style scoped>
.pcard {
  background: var(--card);
  border: 1px solid var(--line);
  border-radius: var(--r);
  overflow: hidden;
  cursor: pointer;
  transition: 0.18s;
  display: flex;
  flex-direction: column;
}

.pcard:hover {
  transform: translateY(-3px);
  border-color: var(--line-2);
  box-shadow: 0 16px 40px rgba(0, 0, 0, 0.45);
}

.thumb {
  height: 96px;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 16px;
  position: relative;
}

.thumb::after {
  content: '';
  position: absolute;
  inset: 0;
  background: repeating-linear-gradient(0deg, rgba(255, 255, 255, 0.05) 0 1px, transparent 1px 8px);
  opacity: 0.6;
}

.mk {
  font-family: var(--mono);
  font-size: 26px;
  font-weight: 700;
  color: rgba(255, 255, 255, 0.95);
  letter-spacing: 0.06em;
}

.game {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.85);
  border: 1px solid rgba(255, 255, 255, 0.3);
  padding: 1px 7px;
  border-radius: 20px;
}

.body {
  padding: 14px 15px 15px;
  display: flex;
  flex-direction: column;
  gap: 9px;
  flex: 1;
}

.title {
  font-size: 14px;
  font-weight: 600;
  line-height: 1.5;
  height: 42px;
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.meta {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.stats {
  display: flex;
  gap: 12px;
  font-size: 11.5px;
  color: var(--dim);
}

.foot {
  margin-top: auto;
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  padding-top: 4px;
}

.price b {
  font-family: var(--mono);
  color: var(--acc);
  font-size: 17px;
}

.price small {
  display: block;
  color: var(--dim);
  font-size: 11px;
}

.seller {
  text-align: right;
  font-size: 11.5px;
  color: var(--mut);
}

.seller i {
  display: block;
  color: var(--warn);
  font-style: normal;
  font-family: var(--mono);
  font-size: 11px;
}
</style>
