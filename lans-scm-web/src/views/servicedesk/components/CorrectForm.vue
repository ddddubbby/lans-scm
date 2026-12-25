<script setup lang="ts">
import { computed, onBeforeUnmount, reactive, ref, watch } from "vue";
import ServiceIcon from "./ServiceIcon.vue";
import FormError from "./FormError.vue";
import TagSelect from "./TagSelect.vue";
import Thumbs from "./Thumbs.vue";
import AddImageButton from "./AddImageButton.vue";
import ChangeList from "./ChangeList.vue";
import { useOrder } from "../utils/orderContext";
import { useAction } from "../utils/useAction";
import { useDirtySource } from "../utils/feedback";
import { STATS } from "../utils/domain";

const { order, act, closeForm, setFormDirty, paste } = useOrder();
const o = order.value;
const draft = reactive({
  content: "",
  images: [] as string[],
  tagId: (o.tagId || "") as number | "",
  statQuality: o.statQuality,
  statTraining: o.statTraining,
  statCalibration: o.statCalibration,
  statRepair: o.statRepair
});
const start = JSON.stringify(draft);
let done = false;
const isDirty = () => !done && JSON.stringify(draft) !== start;
useDirtySource(isDirty);
setFormDirty(isDirty);
paste.form = draft.images;
onBeforeUnmount(() => (paste.form = null));

const tagPaths = ref(new Map<number, string>());
const changes = computed(() => {
  const list: { field: string; before: string; after: string }[] = [];
  const current = order.value;
  if ((draft.tagId || null) !== (current.tagId || null))
    list.push({
      field: "问题标签",
      before: current.tagName || "无",
      after: tagPaths.value.get(draft.tagId as number) || "无"
    });
  for (const [key, label] of STATS)
    if (draft[key] !== current[key])
      list.push({ field: label, before: current[key] ? "是" : "否", after: draft[key] ? "是" : "否" });
  return list;
});

const missing = ref("");
watch(
  () => draft.content,
  () => (missing.value = "")
);
const area = ref<HTMLTextAreaElement>();
const { busy, error, run } = useAction();
async function submit() {
  missing.value = draft.content.trim() ? "" : "写下更正说明。";
  if (missing.value) return area.value.focus();
  const ok = await run(() =>
    act("correct", { ...draft, content: draft.content.trim(), tagId: draft.tagId || null }, "已追加更正")
  );
  if (ok) {
    done = true;
    closeForm();
  }
}
</script>

<template>
  <section class="sec sec-correct inline-anchor" aria-labelledby="cor-h">
    <div class="sec-head">
      <h2 id="cor-h">追加更正</h2>
    </div>
    <div class="form">
      <div class="field">
        <label for="correct-text" class="req">更正说明</label>
        <textarea
          id="correct-text"
          ref="area"
          v-model="draft.content"
          data-testid="correct-text"
          data-autofocus
          maxlength="1000"
          aria-required="true"
          :aria-invalid="!!missing || undefined"
          :aria-describedby="missing ? 'correct-err' : undefined" />
        <FormError id="correct-err" :message="missing" />
      </div>
      <Thumbs :images="draft.images" removable @remove="draft.images.splice($event, 1)" />
      <div><AddImageButton :images="draft.images" kind="sm" /></div>
      <div class="field">
        <label for="cor-tag">问题标签</label>
        <TagSelect id="cor-tag" v-model="draft.tagId" @loaded="tagPaths = $event" />
      </div>
      <fieldset class="field">
        <legend>统计项</legend>
        <div class="checks">
          <label v-for="[key, label] in STATS" :key="key" class="check">
            <input v-model="draft[key]" type="checkbox" :data-testid="`sum-${key.slice(4).toLowerCase()}`" />
            <span>{{ label }}</span>
          </label>
        </div>
      </fieldset>
      <div class="correct-preview" aria-live="polite">
        <template v-if="changes.length">
          <h3 class="preview-title">将要记录</h3>
          <ChangeList :changes="changes" verb="更正" />
        </template>
      </div>
      <FormError :message="error" />
      <div class="form-foot">
        <button type="button" class="btn" @click="closeForm">取消</button>
        <button type="button" class="btn primary" data-testid="correct-submit" :disabled="busy" @click="submit">
          <ServiceIcon name="pencil" />
          <span>追加更正</span>
        </button>
      </div>
    </div>
  </section>
</template>
