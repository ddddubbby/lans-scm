<script setup lang="ts">
/** 问题标签下拉：只列启用的（连同上级），已选中的停用标签也保留 */
import { computed, onMounted, ref } from "vue";
import { errorText, serviceDictApi, type ServiceDict } from "@/api/servicedesk";
import { toast } from "../utils/feedback";

const props = defineProps<{
  modelValue: number | "";
  id: string;
  error?: string;
  required?: boolean;
  emptyLabel?: string;
}>();
const emit = defineEmits<{
  "update:modelValue": [value: number | ""];
  loaded: [paths: Map<number, string>];
}>();
const tags = ref<ServiceDict[]>([]);

const paths = computed(() => {
  const byId = new Map(tags.value.map(t => [t.id, t]));
  return new Map(
    tags.value.map(t => {
      const names: string[] = [];
      let enabled = true;
      for (let x: ServiceDict = t; x; x = byId.get(x.parentId)) {
        names.unshift(x.name);
        enabled &&= x.enabled;
      }
      return [t.id, { label: names.join(" / "), enabled }];
    })
  );
});
const options = computed(() => {
  const out: { id: number; label: string }[] = [];
  const walk = (parentId: number) =>
    tags.value
      .filter(t => t.parentId === parentId)
      .forEach(t => {
        const info = paths.value.get(t.id);
        if (info.enabled || t.id === props.modelValue) out.push({ id: t.id, label: info.label });
        walk(t.id);
      });
  walk(0);
  return out;
});

onMounted(async () => {
  try {
    tags.value = await serviceDictApi.list("TAG");
    emit("loaded", new Map([...paths.value].map(([id, info]) => [id, info.label])));
  } catch (e) {
    toast(errorText(e), "bad");
  }
});
</script>

<template>
  <select
    :id="id"
    data-testid="sum-tag"
    :aria-required="required || undefined"
    :aria-invalid="!!error || undefined"
    :aria-describedby="error ? `${id}-err` : undefined"
    :value="options.some(o => o.id === modelValue) ? modelValue : ''"
    @change="
      emit(
        'update:modelValue',
        ($event.target as HTMLSelectElement).value ? Number(($event.target as HTMLSelectElement).value) : ''
      )
    ">
    <option value="">{{ emptyLabel || "请选择" }}</option>
    <option v-for="o in options" :key="o.id" :value="o.id">{{ o.label }}</option>
  </select>
</template>
