<script setup lang="ts">
import { CircleAlert } from 'lucide-vue-next'

defineProps<{ message?: string }>()
</script>

<template>
  <p v-if="message" class="api-error" role="alert"><CircleAlert :size="18" /><span>{{ message }}</span></p>
</template>
