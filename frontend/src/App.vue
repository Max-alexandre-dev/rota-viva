<script setup lang="ts">
import { watch } from 'vue'
import { RouterView, useRoute } from 'vue-router'
import AppLayout from '@/layouts/AppLayout.vue'
import { useAuthStore } from '@/modules/auth/stores/auth'

const route = useRoute()
const auth = useAuthStore()

watch(() => auth.isAuthenticated, authenticated => { if (authenticated) auth.loadCurrent() }, { immediate: true })
</script>

<template>
  <RouterView v-if="route.meta.public || !route.matched.length" />
  <AppLayout v-else><RouterView /></AppLayout>
</template>
