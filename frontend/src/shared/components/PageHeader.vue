<script setup lang="ts">
import { LoaderCircle, RefreshCw } from 'lucide-vue-next'

defineProps<{ eyebrow: string; title: string; description: string; loading?: boolean }>()
const emit = defineEmits<{ refresh: [] }>()
</script>

<template>
  <div class="intro">
    <div>
      <p class="eyebrow">{{ eyebrow }}</p>
      <h2>{{ title }}</h2>
      <p>{{ description }}</p>
    </div>
    <button class="refresh-button" type="button" :aria-label="`Atualizar ${title.toLowerCase()}`" :disabled="loading" @click="emit('refresh')">
      <LoaderCircle v-if="loading" class="spin" :size="18" /><RefreshCw v-else :size="18" />
    </button>
  </div>
</template>
