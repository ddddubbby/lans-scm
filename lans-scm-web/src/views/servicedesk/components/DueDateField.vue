<script setup lang="ts">
/** 要求寄出日期：日期框加"今天/明天" */
import { computed } from "vue";
import FormError from "./FormError.vue";
import { addDays, todayText } from "../utils/domain";

const props = defineProps<{ modelValue: string; error?: string; testid?: string; id: string }>();
const emit = defineEmits<{ "update:modelValue": [value: string] }>();
const today = todayText();
const tomorrow = addDays(today, 1);
const WEEK = "日一二三四五六";
const readout = computed(() => {
  const value = props.modelValue;
  if (!/^\d{4}-\d{2}-\d{2}$/.test(value)) return "";
  return `${value} 周${WEEK[new Date(`${value}T00:00:00Z`).getUTCDay()]}`;
});
</script>

<template>
  <div class="field">
    <label :for="id" class="req">要求寄出日期</label>
    <div class="date-row">
      <input
        :id="id"
        type="date"
        class="num"
        :data-testid="testid"
        aria-required="true"
        :aria-invalid="!!error || undefined"
        :aria-describedby="error ? `${id}-err` : undefined"
        :value="modelValue"
        @input="emit('update:modelValue', ($event.target as HTMLInputElement).value)" />
      <button type="button" class="btn" :aria-pressed="modelValue === today" @click="emit('update:modelValue', today)">
        今天
      </button>
      <button
        type="button"
        class="btn"
        :aria-pressed="modelValue === tomorrow"
        @click="emit('update:modelValue', tomorrow)">
        明天
      </button>
    </div>
    <p v-if="modelValue && modelValue < today" class="field-note warn">这个日期早于今天，保存后记为超期。</p>
    <p v-else-if="readout" class="field-note num">{{ readout }}</p>
    <FormError :id="`${id}-err`" :message="error" />
  </div>
</template>
