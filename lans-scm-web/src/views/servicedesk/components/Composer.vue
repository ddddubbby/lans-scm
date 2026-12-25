<script setup lang="ts">
/** 写处理记录。待总结时默认收起；框随内容长高到 240px 后滚动 */
import { nextTick, onBeforeUnmount, onMounted, ref, watch } from "vue";
import ServiceIcon from "./ServiceIcon.vue";
import FormError from "./FormError.vue";
import Thumbs from "./Thumbs.vue";
import AddImageButton from "./AddImageButton.vue";
import { useOrder } from "../utils/orderContext";
import { useAction } from "../utils/useAction";
import { useDirtySource } from "../utils/feedback";
import { CALIBRATION_TEMPLATE } from "../utils/calibration";

defineProps<{ collapsible?: boolean }>();
const { act, paste } = useOrder();
const text = ref("");
const images = ref<string[]>([]);
const open = ref(false);
const missing = ref("");
const area = ref<HTMLTextAreaElement>();
const { busy, error, run } = useAction();
useDirtySource(() => !!text.value.trim() || images.value.length > 0);

paste.note = images.value;
onBeforeUnmount(() => (paste.note = null));

const MAX_HEIGHT = 240;
function grow() {
  const el = area.value;
  if (!el) return;
  el.style.height = "auto";
  el.style.height = `${Math.min(el.scrollHeight, MAX_HEIGHT)}px`;
  el.style.overflowY = el.scrollHeight > MAX_HEIGHT ? "auto" : "hidden";
}
watch(text, () => {
  missing.value = "";
  nextTick(grow);
});
watch(open, value => {
  if (value) nextTick(grow);
});
onMounted(() => nextTick(grow));

/* 校准模板里还留着 __ 的行：返回第一个 __ 的位置，-1 表示没有 */
function firstBlankTemplateIndex(value: string): number {
  let offset = 0;
  for (const line of value.split("\n")) {
    if (/校准(前|后)/.test(line)) {
      const at = line.indexOf("__");
      if (at >= 0) return offset + at;
    }
    offset += line.length + 1;
  }
  return -1;
}
async function submit() {
  missing.value = text.value.trim() ? "" : "写下处理情况。";
  if (missing.value) return area.value?.focus();
  const blankAt = firstBlankTemplateIndex(text.value);
  if (blankAt >= 0) {
    missing.value = "还有 __ 没填，填好读数再添加。";
    await nextTick();
    area.value?.focus();
    area.value?.setSelectionRange(blankAt, blankAt + 2);
    const el = area.value;
    if (el) {
      el.parentElement?.scrollIntoView({ block: "nearest" });
      el.focus({ preventScroll: true });
    }
    return;
  }
  const ok = await run(() => act("process", { content: text.value.trim(), images: images.value }, "处理记录已添加"));
  if (ok) {
    text.value = "";
    images.value.splice(0);
    nextTick(() => {
      grow();
      area.value?.focus({ preventScroll: true });
    });
  }
}
async function insertTemplate() {
  let selectAt = firstBlankTemplateIndex(text.value);
  if (selectAt < 0) {
    const existing = text.value.replace(/\s+$/, "");
    const prefix = existing ? `${existing}\n` : "";
    text.value = `${prefix}${CALIBRATION_TEMPLATE}`;
    selectAt = prefix.length + CALIBRATION_TEMPLATE.indexOf("__");
  }
  await nextTick();
  grow();
  area.value?.focus();
  if (selectAt >= 0) area.value?.setSelectionRange(selectAt, selectAt + 2);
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
          rows="4"
          aria-label="写处理记录"
          placeholder="写处理记录"
          maxlength="2000"
          :aria-invalid="!!missing || undefined"
          :aria-describedby="missing ? 'note-err' : undefined"
          @input="grow"
          @keydown="onKeydown" />
        <Thumbs :images="images" removable @remove="images.splice($event, 1)" />
        <div class="composer-tools">
          <AddImageButton :images="images" kind="ghost" />
          <button type="button" class="btn ghost" @click="insertTemplate">
            <ServiceIcon name="scale" />
            <span>插入校准模板</span>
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
