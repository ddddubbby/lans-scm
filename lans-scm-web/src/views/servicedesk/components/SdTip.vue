<script setup lang="ts">
/** 说明提示：悬停、键盘聚焦、点按都能看到，Esc 只收起提示 */
import { nextTick, onBeforeUnmount, reactive, ref } from "vue";
import ServiceIcon from "./ServiceIcon.vue";

defineProps<{ text: string; label?: string }>();
const button = ref<HTMLButtonElement>();
const pop = ref<HTMLElement>();
const open = ref(false);
const position = reactive({ left: "0px", top: "0px" });
let timer = 0;

function place() {
  if (!button.value || !pop.value) return;
  const a = button.value.getBoundingClientRect();
  const { offsetWidth: w, offsetHeight: h } = pop.value;
  const width = document.documentElement.clientWidth;
  let top = a.bottom + 4;
  if (top + h > window.innerHeight - 8) top = a.top - h - 4;
  position.left = `${Math.min(Math.max(a.left + a.width / 2 - w / 2, 8), width - w - 8)}px`;
  position.top = `${Math.max(top, 8)}px`;
}
function onKey(e: KeyboardEvent) {
  if (e.key !== "Escape") return;
  e.preventDefault();
  e.stopPropagation();
  hide();
}
function onOutside(e: Event) {
  const t = e.target as Node;
  if (!button.value?.contains(t) && !pop.value?.contains(t)) hide();
}
async function show() {
  clearTimeout(timer);
  if (!open.value) {
    open.value = true;
    document.addEventListener("keydown", onKey, true);
    document.addEventListener("pointerdown", onOutside, true);
    document.addEventListener("scroll", place, true);
  }
  await nextTick();
  place();
}
function hide() {
  clearTimeout(timer);
  open.value = false;
  document.removeEventListener("keydown", onKey, true);
  document.removeEventListener("pointerdown", onOutside, true);
  document.removeEventListener("scroll", place, true);
}
/* 鼠标能从图标移到提示上，所以晚一点收 */
const later = () => (timer = window.setTimeout(hide, 120));
onBeforeUnmount(hide);
</script>

<template>
  <button
    ref="button"
    type="button"
    class="tip"
    :aria-label="`${label || '说明'}：${text}`"
    @mouseenter="show"
    @mouseleave="later"
    @focus="show"
    @blur="hide"
    @click.stop.prevent="show">
    <ServiceIcon name="info" :size="14" />
  </button>
  <span v-if="open" ref="pop" class="tip-pop" role="tooltip" :style="position" @mouseenter="show" @mouseleave="later">
    {{ text }}
  </span>
</template>
