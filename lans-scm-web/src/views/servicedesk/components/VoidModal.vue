<script setup lang="ts">
import { computed, ref, watch } from "vue";
import SdModal from "./SdModal.vue";
import ServiceIcon from "./ServiceIcon.vue";
import FormError from "./FormError.vue";
import { useOrder } from "../utils/orderContext";
import { useAction } from "../utils/useAction";
import { useDirtySource } from "../utils/feedback";
import { KIND_NAME, type LogisticsKind } from "../utils/domain";

const props = defineProps<{ kind: LogisticsKind }>();
const emit = defineEmits<{ close: [] }>();
const { order, act } = useOrder();
const reason = ref("");
const missing = ref("");
watch(reason, () => (missing.value = ""));
const { busy, error, run } = useAction();
let done = false;
const isDirty = () => !done && !!reason.value.trim();
useDirtySource(isDirty);

const round = computed(() => (props.kind === "SHIP" ? order.value.shipRound : order.value.returnRound));
const name = computed(() => `${round.value > 1 ? `第 ${round.value} 轮` : ""}${KIND_NAME[props.kind]}`);
const title = computed(() => `作废${name.value}`);
const tip = computed(() =>
  props.kind === "RETURN"
    ? "只作废这一轮，工单继续处理。已有记录保留，本轮不计入维修时间。"
    : "只作废这一轮，工单继续处理。已有记录保留。"
);

async function submit() {
  missing.value = reason.value.trim() ? "" : "写下作废原因。";
  if (missing.value) return;
  const message = `${name.value}已作废`;
  const ok = await run(() => act("voidRound", { type: props.kind, content: reason.value.trim() }, message));
  if (ok) {
    done = true;
    emit("close");
  }
}
</script>

<template>
  <SdModal :title="title" :dirty="isDirty" @close="emit('close')">
    <div class="form">
      <p class="confirm-text">{{ tip }}</p>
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
