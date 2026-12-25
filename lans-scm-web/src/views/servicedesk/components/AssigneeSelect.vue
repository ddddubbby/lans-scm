<script setup lang="ts">
/** 员工选择：默认只显示昵称，重名或昵称为空才补账号；人多时才出现搜索框 */
import { computed, onBeforeUnmount, onMounted, ref, watch } from "vue";
import FormError from "./FormError.vue";
import { errorText, serviceOrderApi, type UserOption } from "@/api/servicedesk";

const props = withDefaults(
  defineProps<{
    modelValue: number | "";
    id?: string;
    label?: string;
    excludeId?: number | null;
    error?: string;
    required?: boolean;
  }>(),
  { id: "assign-user", label: "派给谁", required: false }
);
const emit = defineEmits<{
  "update:modelValue": [value: number | ""];
  select: [user: UserOption | null];
}>();

const people = ref<UserOption[]>([]);
const known = ref(new Map<number, UserOption>());
const keyword = ref("");
const searching = ref(false);
const showSearch = ref(false);
const selected = ref<UserOption | null>(null);
const loadError = ref("");
let timer = 0;
let sequence = 0;
let firstLoad = true;

function display(u: UserOption) {
  const nick = (u.nickname || "").trim();
  if (!nick) return `（${u.username}）`;
  const same = [...known.value.values()].filter(x => (x.nickname || "").trim() === nick).length > 1;
  return same ? `${nick}（${u.username}）` : nick;
}
const options = computed(() => {
  const list = people.value;
  if (selected.value && !list.some(u => u.id === selected.value?.id)) return [selected.value, ...list];
  return list;
});

function syncSelected() {
  const id = props.modelValue;
  if (id === "") {
    selected.value = null;
    emit("select", null);
    return;
  }
  const found = known.value.get(id) || people.value.find(u => u.id === id) || null;
  if (found) {
    selected.value = found;
    emit("select", found);
  }
}

async function loadPeople(text: string) {
  const mine = ++sequence;
  searching.value = true;
  loadError.value = "";
  try {
    const list = await serviceOrderApi.assignees(text.trim() || undefined);
    if (mine !== sequence) return;
    for (const u of list) known.value.set(u.id, u);
    if (firstLoad) {
      firstLoad = false;
      showSearch.value = list.length > 8;
    }
    people.value = list.filter(u => u.id !== props.excludeId);
    syncSelected();
  } catch (e) {
    if (mine === sequence) loadError.value = errorText(e);
  } finally {
    if (mine === sequence) searching.value = false;
  }
}
function onSearchInput() {
  clearTimeout(timer);
  timer = window.setTimeout(() => loadPeople(keyword.value), 200);
}
function onChange(e: Event) {
  const raw = (e.target as HTMLSelectElement).value;
  const next = raw ? Number(raw) : "";
  emit("update:modelValue", next);
  if (next === "") {
    selected.value = null;
    emit("select", null);
  } else {
    const found = known.value.get(next) || people.value.find(u => u.id === next) || null;
    selected.value = found;
    emit("select", found);
  }
}
watch(() => props.modelValue, syncSelected);
onMounted(() => loadPeople(""));
onBeforeUnmount(() => clearTimeout(timer));
defineExpose({ reload: () => loadPeople(keyword.value) });
</script>

<template>
  <div class="assignee-select">
    <div v-if="showSearch" class="field">
      <label for="assign-search">搜索员工</label>
      <input
        id="assign-search"
        v-model="keyword"
        type="text"
        data-testid="assign-search"
        placeholder="按姓名或账号搜索员工"
        autocomplete="off"
        @input="onSearchInput" />
    </div>
    <div class="field">
      <label :for="id" :class="{ req: required }">{{ label }}</label>
      <select
        :id="id"
        data-testid="assign-user"
        :value="modelValue"
        :aria-required="required || undefined"
        :aria-invalid="!!error || undefined"
        :aria-describedby="error ? `${id}-err` : undefined"
        @change="onChange">
        <option value="">请选择</option>
        <option v-for="u in options" :key="u.id" :value="u.id">{{ display(u) }}</option>
      </select>
      <p v-if="!searching && keyword.trim() && !people.length" class="hint" data-testid="assign-empty">
        没有匹配的员工
      </p>
      <FormError :id="`${id}-err`" :message="error || loadError" />
    </div>
  </div>
</template>
