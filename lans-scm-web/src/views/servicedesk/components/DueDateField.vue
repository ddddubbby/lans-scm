<script setup lang="ts">
/** 要求寄出日期：日期框加"今天/明天" */
import FormError from "./FormError.vue";
import { addDays, todayText } from "../utils/domain";

defineProps<{ modelValue: string; error?: string; testid?: string; id: string }>();
const emit = defineEmits<{ "update:modelValue": [value: string] }>();
const today = todayText();
const tomorrow = addDays(today, 1);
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
    <FormError :id="`${id}-err`" :message="error" />
  </div>
</template>
