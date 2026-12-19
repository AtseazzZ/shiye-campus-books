<script setup>
import { computed } from 'vue'
import { BookOpen } from 'lucide-vue-next'
const props = defineProps({ book: Object })
const backgrounds = [
  '#eee7dd',
  '#e5ecf1',
  '#eee5db',
  '#e1e9e3',
  '#efeade',
  '#ede6e3',
  '#e2e9ec',
  '#eeebdf',
  '#e4eceb',
  '#f1e7d7',
]
const index = computed(() => Math.abs(20 - props.book.id))
</script>
<template>
  <div
    class="shelf"
    :style="{
      background: backgrounds[index % 10],
      '--tilt': [-5, 4, -7, 2, -4, 6, -1, -6, 5, 1][index % 10] + 'deg',
      '--scale': [0.76, 0.735, 0.755, 0.79, 0.74][index % 5],
    }"
  >
    <div class="volume">
      <img v-if="book.cover" :src="book.cover" :alt="book.title + '封面'" draggable="false" />
      <div
        v-else
        class="fallback"
        :style="{ background: ['#33576c', '#166253', '#813e38', '#93642c'][index % 4] }"
      >
        <BookOpen :size="22" /><strong>{{ book.title }}</strong
        ><small>{{ book.author }}</small>
      </div>
    </div>
    <slot />
  </div>
</template>
