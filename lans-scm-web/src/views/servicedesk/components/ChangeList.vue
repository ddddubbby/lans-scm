<script setup lang="ts">
import ServiceIcon from "./ServiceIcon.vue";

defineProps<{ changes: { field: string; before: string; after: string }[]; verb: string }>();
</script>

<template>
  <div v-for="c in changes" :key="c.field" class="change">
    <span class="change-field">{{ c.field }}</span>
    <span>
      {{ verb }}前
      <b>{{ c.before }}</b>
    </span>
    <ServiceIcon name="arrow-right" />
    <span>
      {{ verb }}后
      <b>{{ c.after }}</b>
    </span>
  </div>
</template>
