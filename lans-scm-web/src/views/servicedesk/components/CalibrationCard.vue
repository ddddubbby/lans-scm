<script setup lang="ts">
import ServiceIcon from "./ServiceIcon.vue";
import { diffText, type Calibration } from "../utils/calibration";

defineProps<{ value: Calibration }>();
</script>

<template>
  <div class="calib" role="group" aria-label="校准读数">
    <p class="cal-std">
      <ServiceIcon name="scale" :size="14" />
      标准砝码
      <b class="num">{{ value.std.value }} {{ value.std.unit }}</b>
    </p>
    <div class="cal-box">
      <div class="cal-side">
        <span class="cal-label">校准前</span>
        <span class="cal-read">
          <b class="num">{{ value.before.value }}</b>
          <small>{{ value.before.unit }}</small>
        </span>
        <span class="cal-diff" :class="{ ok: value.before.diff === 0 }">{{ diffText(value.before.diff) }}</span>
      </div>
      <span class="cal-arrow"><ServiceIcon name="arrow-right" /></span>
      <div class="cal-side">
        <span class="cal-label">校准后</span>
        <span class="cal-read">
          <b class="num">{{ value.after.value }}</b>
          <small>{{ value.after.unit }}</small>
        </span>
        <span class="cal-diff" :class="{ ok: value.after.diff === 0 }">{{ diffText(value.after.diff) }}</span>
      </div>
    </div>
  </div>
</template>
