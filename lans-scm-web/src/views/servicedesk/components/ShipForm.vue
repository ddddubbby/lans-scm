<script setup lang="ts">
import { reactive, ref, watch } from "vue";
import ServiceIcon from "./ServiceIcon.vue";
import FormError from "./FormError.vue";
import { useOrder } from "../utils/orderContext";
import { useAction } from "../utils/useAction";
import { useDirtySource } from "../utils/feedback";

const { act, closeForm, setFormDirty } = useOrder();
const draft = reactive({ trackingNo: "", noExpress: false });
let done = false;
const isDirty = () => !done && (!!draft.trackingNo.trim() || draft.noExpress);
useDirtySource(isDirty);
setFormDirty(isDirty);
const missing = ref("");
const { busy, error, run } = useAction();
const input = ref<HTMLInputElement>();
watch(
  () => [draft.trackingNo, draft.noExpress],
  () => {
    missing.value = "";
    error.value = "";
  }
);
/* 勾了不走快递：去掉单号，也不再算必填 */
watch(
  () => draft.noExpress,
  value => {
    if (value) draft.trackingNo = "";
  }
);

async function submit() {
  missing.value = draft.noExpress || draft.trackingNo.trim() ? "" : "填快递单号，或勾选不走快递。";
  if (missing.value) return input.value.focus();
  const ok = await run(() =>
    act(
      "ship",
      { trackingNo: draft.noExpress ? null : draft.trackingNo.trim(), noExpress: draft.noExpress },
      "已登记寄出"
    )
  );
  if (ok) {
    done = true;
    closeForm();
  }
}
</script>

<template>
  <form class="inline-form inline-anchor" novalidate @submit.prevent="submit">
    <h3>登记寄出</h3>
    <div class="field">
      <label for="ship-no" :class="{ req: !draft.noExpress }">快递单号</label>
      <input
        id="ship-no"
        ref="input"
        v-model="draft.trackingNo"
        type="text"
        class="num"
        data-testid="ship-no"
        data-autofocus
        autocomplete="off"
        maxlength="64"
        :disabled="draft.noExpress"
        :aria-required="!draft.noExpress || undefined"
        :aria-invalid="!!missing || undefined"
        :aria-describedby="missing ? 'ship-no-err' : undefined" />
      <FormError id="ship-no-err" :message="missing" />
    </div>
    <label class="check">
      <input v-model="draft.noExpress" type="checkbox" data-testid="ship-noexpress" />
      <span>不走快递</span>
    </label>
    <FormError :message="error" />
    <div class="form-foot">
      <button type="button" class="btn" @click="closeForm">取消</button>
      <button type="submit" class="btn primary" data-testid="ship-submit" :disabled="busy">
        <ServiceIcon name="send" />
        <span>登记寄出</span>
      </button>
    </div>
  </form>
</template>
