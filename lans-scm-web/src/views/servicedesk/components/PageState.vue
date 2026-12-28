<script setup lang="ts">
/** 加载失败：说明原因，给一个重新加载 */
import ServiceIcon from "./ServiceIcon.vue";

defineProps<{ title: string; text?: string }>();
const emit = defineEmits<{ retry: [] }>();
</script>

<template>
  <div class="state bad sd-page-error" role="alert">
    <h2>{{ title }}</h2>
    <p v-if="text">{{ text }}</p>
    <button type="button" class="btn" @click="emit('retry')">
      <ServiceIcon name="refresh-cw" />
      <span>重新加载</span>
    </button>
  </div>
</template>
