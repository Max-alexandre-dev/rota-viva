<script setup lang="ts">
import { ref } from 'vue'
import { Eye, EyeOff } from 'lucide-vue-next'

defineOptions({ inheritAttrs: false })

const model = defineModel<string>({ required: true })
const visible = ref(false)
</script>

<template>
  <span class="password-field">
    <input v-model="model" v-bind="$attrs" :type="visible ? 'text' : 'password'" />
    <button type="button" class="password-toggle" :aria-label="visible ? 'Ocultar senha' : 'Mostrar senha'" :aria-pressed="visible" @click="visible = !visible">
      <EyeOff v-if="visible" :size="18" /><Eye v-else :size="18" />
    </button>
  </span>
</template>
