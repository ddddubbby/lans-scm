<script setup lang="ts">
import ServiceIcon from "./ServiceIcon.vue";

defineProps<{ message?: string; id?: string }>();
</script>

<template>
  <p v-if="message" :id="id" class="form-error" data-testid="form-error" role="alert" tabindex="-1">
    <ServiceIcon name="circle-alert" />
    <span>{{ message }}</span>
  </p>
</template>
