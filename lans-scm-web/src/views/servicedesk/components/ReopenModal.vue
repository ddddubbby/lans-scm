<script setup lang="ts">
/** 退回处理：填选填原因，提交后工单回到处理中，已暂存的总结保留 */
import { ref } from "vue";
import SdModal from "./SdModal.vue";
import ServiceIcon from "./ServiceIcon.vue";
import FormError from "./FormError.vue";
import { useOrder } from "../utils/orderContext";
import { useAction } from "../utils/useAction";
import { useDirtySource } from "../utils/feedback";

const emit = defineEmits<{ close: [] }>();
const { order, act } = useOrder();
const reason = ref("");
const { busy, error, run } = useAction();
let done = false;
const isDirty = () => !done && !!reason.value.trim();
useDirtySource(isDirty);

async function submit() {
  const ok = await run(() => act("reopen", { content: reason.value.trim() || null }, "已退回处理"));
  if (ok) {
    done = true;
    emit("close");
  }
}
</script>

<template>
  <SdModal :title="`退回处理 ${order.code}`" :dirty="isDirty" @close="emit('close')">
    <div class="form">
      <p class="confirm-text">工单回到处理中，已暂存的总结会保留。</p>
      <div class="field">
        <label for="reopen-reason">原因（选填）</label>
        <textarea id="reopen-reason" v-model="reason" data-testid="reopen-reason" maxlength="500" />
      </div>
      <FormError :message="error" />
    </div>
    <template #foot="{ close }">
      <button type="button" class="btn" @click="close">取消</button>
      <button type="button" class="btn primary" data-testid="reopen-submit" :disabled="busy" @click="submit">
        <ServiceIcon name="rotate-ccw" />
        <span>退回处理</span>
      </button>
    </template>
  </SdModal>
</template>
