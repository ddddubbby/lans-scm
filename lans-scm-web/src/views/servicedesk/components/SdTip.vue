<script setup lang="ts">
/** 说明提示：鼠标悬停、键盘聚焦、触屏点按都能看到；再点或点外面收起。弹层挂到最近的 dialog 或 body，避免被祖先裁切 */
import { nextTick, onBeforeUnmount, reactive, ref } from "vue";
import ServiceIcon from "./ServiceIcon.vue";

defineProps<{ text: string; label?: string }>();
const button = ref<HTMLButtonElement>();
const pop = ref<HTMLElement>();
const target = ref<HTMLElement | null>(null);
const open = ref(false);
const position = reactive({ left: "0px", top: "0px" });
let timer = 0;
let pointerDriven = false;
let lastPointer = "";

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
function listen(on: boolean) {
  const action = on ? "addEventListener" : "removeEventListener";
  document[action]("keydown", onKey, true);
  document[action]("pointerdown", onOutside, true);
  document[action]("scroll", place, true);
}
async function show() {
  clearTimeout(timer);
  if (!target.value) target.value = button.value?.closest<HTMLElement>("dialog[open]") || document.body;
  if (!open.value) {
    open.value = true;
    listen(true);
  }
  await nextTick();
  place();
}
function hide() {
  clearTimeout(timer);
  if (!open.value) return;
  open.value = false;
  listen(false);
}
/* 鼠标能从图标移到提示上，所以晚一点收 */
const later = () => (timer = window.setTimeout(hide, 120));
function onPointerEnter(e: PointerEvent) {
  if (e.pointerType === "mouse") show();
}
function onPointerLeave(e: PointerEvent) {
  if (e.pointerType === "mouse") later();
}
function onPointerDown(e: PointerEvent) {
  pointerDriven = true;
  lastPointer = e.pointerType || "mouse";
}
function onFocus() {
  if (!pointerDriven) show();
}
function onBlur() {
  if (!pointerDriven) hide();
}
function onClick(e: MouseEvent) {
  pointerDriven = false;
  /* 键盘触发的 click（detail 为 0）只负责打开 */
  if (e.detail === 0) {
    show();
    return;
  }
  if (lastPointer === "mouse") {
    show();
    return;
  }
  if (open.value) hide();
  else show();
}
onBeforeUnmount(() => {
  clearTimeout(timer);
  listen(false);
});
</script>

<template>
  <button
    ref="button"
    type="button"
    class="tip"
    :aria-label="`${label || '说明'}：${text}`"
    :aria-expanded="open"
    @pointerenter="onPointerEnter"
    @pointerleave="onPointerLeave"
    @pointerdown="onPointerDown"
    @focus="onFocus"
    @blur="onBlur"
    @click.stop="onClick">
    <ServiceIcon name="info" :size="14" />
  </button>
  <Teleport v-if="target" :to="target">
    <div class="sd-scope sd-tip-layer">
      <span
        v-if="open"
        ref="pop"
        class="tip-pop"
        role="tooltip"
        :style="position"
        @pointerenter="onPointerEnter"
        @pointerleave="onPointerLeave">
        {{ text }}
      </span>
    </div>
  </Teleport>
</template>
