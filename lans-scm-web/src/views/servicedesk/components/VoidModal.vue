<script setup lang="ts">
import { ref, watch } from "vue";
import SdModal from "./SdModal.vue";
import SdTip from "./SdTip.vue";
import ServiceIcon from "./ServiceIcon.vue";
import FormError from "./FormError.vue";
import { useOrder } from "../utils/orderContext";
import { useAction } from "../utils/useAction";
import { useDirtySource } from "../utils/feedback";
import { KIND_NAME, voidKinds, type LogisticsKind } from "../utils/domain";

const props = defineProps<{ kind: LogisticsKind }>();
const emit = defineEmits<{ close: [] }>();
const { order, act } = useOrder();
const kinds = voidKinds(order.value);
const kind = ref<LogisticsKind>(kinds.includes(props.kind) ? props.kind : kinds[0]);
const reason = ref("");
const missing = ref("");
watch(reason, () => (missing.value = ""));
const { busy, error, run } = useAction();
let done = false;
const isDirty = () => !done && !!reason.value.trim();
useDirtySource(isDirty);

/* 第 1 轮不写轮次 */
const roundText = (k: LogisticsKind) => {
  const round = k === "SHIP" ? order.value.shipRound : order.value.returnRound;
  return round > 1 ? `第 ${round} 轮` : "";
};
const name = (k: LogisticsKind) => `${roundText(k)}${KIND_NAME[k]}`;
const title = kinds.length > 1 ? "作废" : `作废${name(kind.value)}`;

async function submit() {
  missing.value = reason.value.trim() ? "" : "写下作废原因。";
  if (missing.value) return;
  const message = `${name(kind.value)}已作废`;
  const ok = await run(() => act("voidRound", { type: kind.value, content: reason.value.trim() }, message));
  if (ok) {
    done = true;
    emit("close");
  }
}
</script>

<template>
  <SdModal :title="title" :dirty="isDirty" @close="emit('close')">
    <template #title-extra>
      <SdTip text="作废后这一轮不再要求办完，也不计入维修时间。已有记录保留。" />
    </template>
    <div class="form">
      <div v-if="kinds.length > 1" class="field">
        <label for="void-kind">作废哪一项</label>
        <select id="void-kind" v-model="kind">
          <option v-for="k in kinds" :key="k" :value="k">{{ name(k) }}</option>
        </select>
      </div>
      <div class="field">
        <label for="void-reason" class="req">原因</label>
        <textarea
          id="void-reason"
          v-model="reason"
          data-testid="void-reason"
          maxlength="500"
          aria-required="true"
          :aria-invalid="!!missing || undefined"
          :aria-describedby="missing ? 'void-reason-err' : undefined" />
        <FormError id="void-reason-err" :message="missing" />
      </div>
      <FormError :message="error" />
    </div>
    <template #foot="{ close }">
      <button type="button" class="btn" @click="close">取消</button>
      <button type="button" class="btn danger" data-testid="void-submit" :disabled="busy" @click="submit">
        <ServiceIcon name="ban" />
        <span>作废</span>
      </button>
    </template>
  </SdModal>
</template>
