<script setup lang="ts">
/** 选档案客户，也可以直接填写 */
import { nextTick, onBeforeUnmount, ref } from "vue";
import ServiceIcon from "./ServiceIcon.vue";
import FormError from "./FormError.vue";
import { serviceOrderApi, type CustomerOption } from "@/api/servicedesk";

const props = defineProps<{ modelValue: string; error?: string }>();
const emit = defineEmits<{ type: [name: string]; pick: [customer: CustomerOption] }>();

const input = ref<HTMLInputElement>();
const list = ref<CustomerOption[]>([]);
const open = ref(false);
const at = ref(-1);
let timer = 0;
let sequence = 0;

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
function toggle() {
  if (open.value) return close();
  input.value.focus();
  search("");
}
function pick(c: CustomerOption) {
  emit("pick", c);
  close();
  input.value.focus();
}
function move(delta: number) {
  if (!open.value) return search(props.modelValue);
  const n = list.value.length;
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
onBeforeUnmount(() => clearTimeout(timer));
</script>

<template>
  <div class="field combo">
    <label for="f-customer" class="req">客户</label>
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
        @keydown="onKeydown"
        @blur="close" />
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
          <em>{{ c.linkman }}</em>
        </li>
      </ul>
    </div>
    <FormError id="f-customer-err" :message="error" />
  </div>
</template>
