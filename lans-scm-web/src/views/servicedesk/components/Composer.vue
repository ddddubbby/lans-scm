<script setup lang="ts">
/** 写处理记录。待总结时默认收起 */
import { nextTick, onBeforeUnmount, ref, watch } from "vue";
import ServiceIcon from "./ServiceIcon.vue";
import FormError from "./FormError.vue";
import Thumbs from "./Thumbs.vue";
import AddImageButton from "./AddImageButton.vue";
import { useOrder } from "../utils/orderContext";
import { useAction } from "../utils/useAction";
import { useDirtySource } from "../utils/feedback";
import { CALIBRATION_SAMPLE } from "../utils/calibration";

defineProps<{ collapsible?: boolean }>();
const { act, paste } = useOrder();
const text = ref("");
const images = ref<string[]>([]);
const open = ref(false);
const missing = ref("");
watch(text, () => (missing.value = ""));
const area = ref<HTMLTextAreaElement>();
const { busy, error, run } = useAction();
useDirtySource(() => !!text.value.trim() || images.value.length > 0);

paste.note = images.value;
onBeforeUnmount(() => (paste.note = null));

async function submit() {
  missing.value = text.value.trim() ? "" : "写下处理情况。";
  if (missing.value) return area.value.focus();
  const ok = await run(() => act("process", { content: text.value.trim(), images: images.value }, "处理记录已添加"));
  if (ok) {
    text.value = "";
    images.value.splice(0);
    nextTick(() => area.value?.focus({ preventScroll: true }));
  }
}
async function insertSample() {
  text.value = text.value.trim() ? `${text.value.replace(/\s+$/, "")}\n${CALIBRATION_SAMPLE}` : CALIBRATION_SAMPLE;
  await nextTick();
  area.value.focus();
  area.value.setSelectionRange(text.value.length, text.value.length);
}
function onKeydown(e: KeyboardEvent) {
  if ((e.metaKey || e.ctrlKey) && e.key === "Enter") {
    e.preventDefault();
    submit();
  }
}
</script>

<template>
  <div class="sec-composer">
    <button v-if="collapsible" type="button" class="btn link" :aria-expanded="open" @click="open = !open">
      写处理记录
    </button>
    <div :class="{ 'composer-body': collapsible }" :hidden="collapsible && !open">
      <div class="composer">
        <textarea
          ref="area"
          v-model="text"
          data-testid="note-text"
          aria-label="写处理记录"
          placeholder="写处理记录"
          maxlength="2000"
          :aria-invalid="!!missing || undefined"
          :aria-describedby="missing ? 'note-err' : undefined"
          @keydown="onKeydown" />
        <Thumbs :images="images" removable @remove="images.splice($event, 1)" />
        <div class="composer-tools">
          <AddImageButton :images="images" kind="ghost" />
          <button type="button" class="btn ghost" @click="insertSample">
            <ServiceIcon name="scale" />
            <span>插入校准示例</span>
          </button>
          <button type="button" class="btn soft sm" data-testid="note-submit" :disabled="busy" @click="submit">
            添加记录
          </button>
        </div>
      </div>
      <FormError id="note-err" :message="missing" />
      <FormError :message="error" />
    </div>
  </div>
</template>
