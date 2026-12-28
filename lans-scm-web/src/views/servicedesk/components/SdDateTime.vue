<script setup lang="ts">
/** 中文日期时间选择：Element Plus 日期框，弹层挂到 body 时也带 sd-scope 令牌 */
import { computed } from "vue";

const props = withDefaults(
  defineProps<{
    modelValue: string;
    type?: "datetime" | "month";
    format?: string;
    valueFormat?: string;
    id?: string;
    placeholder?: string;
    disabledDate?: (date: Date) => boolean;
    disabled?: boolean;
  }>(),
  { type: "datetime" }
);
const emit = defineEmits<{ "update:modelValue": [value: string] }>();
const value = computed({
  get: () => props.modelValue,
  set: (next: string | null) => emit("update:modelValue", next || "")
});
const dateFormat = computed(() => props.format || (props.type === "month" ? "YYYY年MM月" : "YYYY-MM-DD HH:mm"));
const valueFormat = computed(() => props.valueFormat || (props.type === "month" ? "YYYY-MM" : "YYYY-MM-DD HH:mm"));
</script>

<template>
  <el-date-picker
    :id="id"
    v-model="value"
    class="sd-datetime"
    :type="type"
    :format="dateFormat"
    :value-format="valueFormat"
    popper-class="sd-scope sd-date-pop"
    :editable="false"
    :clearable="false"
    :placeholder="placeholder"
    :disabled-date="disabledDate"
    :disabled="disabled" />
</template>
