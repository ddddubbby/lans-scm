<script setup lang="ts">
import ServiceIcon from "./ServiceIcon.vue";
import { copyText } from "../utils/feedback";

defineProps<{ value: string; label: string }>();
</script>

<template>
  <button type="button" class="icon-btn sm" :aria-label="`复制${label} ${value}`" @click="copyText(value)">
    <ServiceIcon name="copy" />
  </button>
</template>
