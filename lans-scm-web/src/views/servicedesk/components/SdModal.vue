<script setup lang="ts">
/** 原生 <dialog>:焦点陷阱、Esc、关闭后焦点还原；有未保存内容时底栏先确认 */
import { nextTick, onBeforeUnmount, onMounted, ref } from "vue";
import ServiceIcon from "./ServiceIcon.vue";

defineOptions({ inheritAttrs: false });
const props = defineProps<{ title: string; kind?: string; dirty?: () => boolean; testid?: string }>();
const emit = defineEmits<{ close: [] }>();

const dialog = ref<HTMLDialogElement>();
const keep = ref<HTMLButtonElement>();
const asking = ref(false);
const opener = document.activeElement as HTMLElement | null;
const titleId = `sd-modal-${Math.random().toString(36).slice(2, 8)}`;
/* 在内容里按下、拖到遮罩上松开不算点遮罩 */
let pressedOnBackdrop = false;
const onMousedown = (e: MouseEvent) => (pressedOnBackdrop = e.target === dialog.value);
const onClick = (e: MouseEvent) => e.target === dialog.value && pressedOnBackdrop && requestClose();

function requestClose() {
  if (asking.value) {
    asking.value = false;
  } else if (props.dirty?.()) {
    asking.value = true;
    nextTick(() => keep.value?.focus());
  } else {
    emit("close");
  }
}
function focusables() {
  const all = dialog.value.querySelectorAll<HTMLElement>(
    'a[href],button:not([disabled]),input:not([disabled]):not([type="file"]),select:not([disabled]),textarea:not([disabled]),[tabindex]:not([tabindex="-1"])'
  );
  return Array.from(all).filter(el => el.tabIndex !== -1 && !el.closest("[inert]") && el.getClientRects().length);
}
function trapTab(e: KeyboardEvent) {
  const list = focusables();
  if (!list.length) return;
  const first = list[0];
  const last = list[list.length - 1];
  if (e.shiftKey && document.activeElement === first) {
    e.preventDefault();
    last.focus();
  } else if (!e.shiftKey && document.activeElement === last) {
    e.preventDefault();
    first.focus();
  }
}
onMounted(async () => {
  dialog.value.showModal();
  await nextTick();
  const target =
    dialog.value.querySelector<HTMLElement>("[data-autofocus]") ||
    dialog.value.querySelector<HTMLElement>(
      ".modal-body :is(input:not([type='file']),select,textarea):not([disabled])"
    );
  target?.focus();
});
onBeforeUnmount(() => {
  dialog.value?.close();
  setTimeout(() => {
    if (opener?.isConnected && opener !== document.body) opener.focus({ preventScroll: true });
  });
});
defineExpose({ requestClose });
</script>

<template>
  <Teleport to="body">
    <div class="sd-scope">
      <dialog
        v-bind="$attrs"
        ref="dialog"
        :class="['modal', kind]"
        :data-testid="testid"
        :aria-labelledby="titleId"
        @cancel.prevent="requestClose"
        @keydown.esc.prevent="requestClose"
        @keydown.tab="trapTab"
        @mousedown="onMousedown"
        @click="onClick">
        <div class="modal-box" :class="{ asking }">
          <div class="modal-head" :inert="asking || undefined">
            <div class="modal-title">
              <h2 :id="titleId">{{ title }}</h2>
              <slot name="title-extra" />
            </div>
            <button type="button" class="icon-btn" aria-label="关闭" @click="requestClose">
              <ServiceIcon name="x" />
            </button>
          </div>
          <div class="modal-body" :inert="asking || undefined"><slot /></div>
          <div v-if="asking" class="modal-foot asking">
            <p>放弃填写的内容？</p>
            <button ref="keep" type="button" class="btn" @click="asking = false">继续填写</button>
            <button type="button" class="btn danger" data-testid="confirm-ok" @click="emit('close')">放弃</button>
          </div>
          <div v-else-if="$slots.foot" class="modal-foot"><slot name="foot" :close="requestClose" /></div>
        </div>
      </dialog>
    </div>
  </Teleport>
</template>
