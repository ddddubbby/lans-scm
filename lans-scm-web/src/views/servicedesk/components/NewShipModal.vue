<script setup lang="ts">
import { ref, watch } from "vue";
import SdModal from "./SdModal.vue";
import ServiceIcon from "./ServiceIcon.vue";
import FormError from "./FormError.vue";
import DueDateField from "./DueDateField.vue";
import { useOrder } from "../utils/orderContext";
import { useAction } from "../utils/useAction";
import { useDirtySource } from "../utils/feedback";
import { todayText } from "../utils/domain";

const emit = defineEmits<{ close: [] }>();
const { order, act } = useOrder();
const today = todayText();
const dueDate = ref(today);
const missing = ref("");
watch(dueDate, () => (missing.value = ""));
const { busy, error, run } = useAction();
let done = false;
const isDirty = () => !done && dueDate.value !== today;
useDirtySource(isDirty);

async function submit() {
  missing.value = dueDate.value ? "" : "填要求寄出日期。";
  if (missing.value) return;
  const message = `已开始第 ${order.value.shipRound + 1} 轮寄件`;
  const ok = await run(() => act("newRound", { type: "SHIP", dueDate: dueDate.value }, message));
  if (ok) {
    done = true;
    emit("close");
  }
}
</script>

<template>
  <SdModal title="再寄一轮" :dirty="isDirty" @close="emit('close')">
    <div class="form">
      <DueDateField id="newround-due" v-model="dueDate" :error="missing" />
      <FormError :message="error" />
    </div>
    <template #foot="{ close }">
      <button type="button" class="btn" @click="close">取消</button>
      <button type="button" class="btn primary" data-testid="newround-submit" :disabled="busy" @click="submit">
        <ServiceIcon name="refresh-cw" />
        <span>再寄一轮</span>
      </button>
    </template>
  </SdModal>
</template>
