<script setup lang="ts">
// Lucide 图标（ISC），见 ../assets/lucide-icons.json
import data from "../assets/lucide-icons.json";

withDefaults(defineProps<{ name: string; size?: number }>(), { size: 16 });
const icons = data.icons as Record<string, string>;
</script>

<template>
  <svg
    class="i"
    :width="size"
    :height="size"
    viewBox="0 0 24 24"
    fill="none"
    stroke="currentColor"
    stroke-width="1.5"
    stroke-linecap="round"
    stroke-linejoin="round"
    aria-hidden="true"
    focusable="false"
    v-html="icons[name]" />
</template>
