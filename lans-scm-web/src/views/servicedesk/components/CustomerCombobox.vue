<script setup lang="ts">
/** 选档案客户，也可以直接填写；失焦时按全名匹配唯一档案并带出联系人 */
import { computed, nextTick, onBeforeUnmount, ref, watch } from "vue";
import ServiceIcon from "./ServiceIcon.vue";
import FormError from "./FormError.vue";
import { serviceOrderApi, type CustomerOption } from "@/api/servicedesk";

const props = defineProps<{ modelValue: string; error?: string; linked?: boolean }>();
const emit = defineEmits<{ type: [name: string]; pick: [customer: CustomerOption] }>();

const input = ref<HTMLInputElement>();
const list = ref<CustomerOption[]>([]);
const open = ref(false);
const at = ref(-1);
let timer = 0;
let sequence = 0;
let typedInSession = false;
let pending: Promise<void> | null = null;
let lookupSeq = 0;
const source = ref<"linked" | "manual" | "ambiguous" | "">("");
const ambiguous = ref(0);

const sourceText = computed(() => {
  if (source.value === "linked") return "客户档案";
  if (source.value === "ambiguous") return `有 ${ambiguous.value} 个同名档案，请从列表选择`;
  if (source.value === "manual") return "临时手填，不关联档案";
  return "";
});
watch(
  () => props.linked,
  linked => {
    if (linked && props.modelValue.trim()) source.value = "linked";
    else if (!linked && source.value === "linked") source.value = "";
  },
  { immediate: true }
);

async function search(keyword: string) {
  const mine = ++sequence;
  try {
    const found = await serviceOrderApi.customers(keyword.trim() || undefined);
    if (mine !== sequence) return;
    list.value = found;
    open.value = found.length > 0;
    at.value = -1;
  } catch {
    if (mine === sequence) open.value = false;
  }
}
function onInput(e: Event) {
  const value = (e.target as HTMLInputElement).value;
  typedInSession = true;
  lookupSeq++;
  source.value = "";
  ambiguous.value = 0;
  emit("type", value);
  clearTimeout(timer);
  timer = window.setTimeout(() => search(value), 200);
}
function close() {
  clearTimeout(timer);
  sequence++;
  open.value = false;
  at.value = -1;
}
function onOpenClick() {
  if (!open.value) search(props.modelValue);
}
function toggle() {
  if (open.value) return close();
  input.value?.focus();
  search(props.modelValue);
}
function picked(c: CustomerOption, refocus: boolean) {
  typedInSession = false;
  lookupSeq++;
  source.value = "linked";
  ambiguous.value = 0;
  emit("pick", c);
  close();
  if (refocus) input.value?.focus();
}
function pick(c: CustomerOption) {
  picked(c, true);
}
function move(delta: number) {
  if (!open.value) return search(props.modelValue);
  const n = list.value.length;
  if (!n) return;
  at.value = at.value < 0 ? (delta > 0 ? 0 : n - 1) : (at.value + delta + n) % n;
  nextTick(() => document.getElementById(`sd-cust-${at.value}`)?.scrollIntoView({ block: "nearest" }));
}
function onKeydown(e: KeyboardEvent) {
  if (e.key === "ArrowDown" || e.key === "ArrowUp") {
    e.preventDefault();
    move(e.key === "ArrowDown" ? 1 : -1);
  } else if (e.key === "Enter" && open.value && at.value >= 0) {
    e.preventDefault();
    pick(list.value[at.value]);
  } else if (e.key === "Escape" && open.value) {
    e.preventDefault();
    e.stopPropagation();
    close();
  }
}

/* 失焦后按全名对档案：只有一个同名档案才自动关联；客户已变或已换会话就忽略 */
function lookupOnBlur() {
  const text = props.modelValue.trim();
  if (!typedInSession || !text) return;
  const mine = ++lookupSeq;
  const run = async () => {
    try {
      const found = await serviceOrderApi.customers(text);
      if (mine !== lookupSeq || props.modelValue.trim() !== text) return;
      const same = found.filter(c => c.name.trim() === text);
      if (same.length === 1) {
        picked(same[0], false);
      } else if (same.length > 1) {
        source.value = "ambiguous";
        ambiguous.value = same.length;
      } else {
        source.value = "manual";
      }
    } catch {
      /* 查档案失败不拦手填 */
      if (mine === lookupSeq && props.modelValue.trim() === text) source.value = "manual";
    } finally {
      if (mine === lookupSeq) typedInSession = false;
    }
  };
  const promise = run();
  pending = promise;
  promise.finally(() => {
    if (pending === promise) pending = null;
  });
}
function onBlur() {
  close();
  lookupOnBlur();
}
async function resolvePending() {
  while (pending) await pending;
}
defineExpose({ resolvePending });
onBeforeUnmount(() => clearTimeout(timer));
</script>

<template>
  <div class="field combo">
    <div class="label-row">
      <label for="f-customer" class="req">客户</label>
      <span v-if="source" class="cust-source" :class="source" data-testid="customer-source">{{ sourceText }}</span>
    </div>
    <div class="combo-wrap">
      <input
        id="f-customer"
        ref="input"
        type="text"
        data-testid="f-customer"
        data-autofocus
        role="combobox"
        aria-autocomplete="list"
        :aria-expanded="open"
        aria-controls="f-customer-list"
        :aria-activedescendant="at >= 0 ? `sd-cust-${at}` : undefined"
        aria-required="true"
        :aria-invalid="!!error || undefined"
        :aria-describedby="error ? 'f-customer-err' : undefined"
        autocomplete="off"
        placeholder="选择或填写客户"
        :value="modelValue"
        @input="onInput"
        @click="onOpenClick"
        @keydown="onKeydown"
        @blur="onBlur" />
      <button
        type="button"
        class="combo-btn"
        tabindex="-1"
        aria-label="展开客户列表"
        @mousedown.prevent
        @click="toggle">
        <ServiceIcon name="chevron-down" />
      </button>
      <ul v-show="open" id="f-customer-list" role="listbox" aria-label="客户档案">
        <li
          v-for="(c, i) in list"
          :id="`sd-cust-${i}`"
          :key="c.id"
          role="option"
          :aria-selected="i === at"
          @mousedown.prevent
          @click="pick(c)">
          <span>{{ c.name }}</span>
          <em>{{ c.linkman ? `联系人 ${c.linkman}` : "联系人 未填写" }}</em>
        </li>
      </ul>
    </div>
    <FormError id="f-customer-err" :message="error" />
  </div>
</template>
