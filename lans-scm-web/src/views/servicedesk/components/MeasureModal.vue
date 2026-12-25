<script setup lang="ts">
import { computed, onMounted, ref, watch } from "vue";
import SdModal from "./SdModal.vue";
import SdTip from "./SdTip.vue";
import ServiceIcon from "./ServiceIcon.vue";
import FormError from "./FormError.vue";
import DueDateField from "./DueDateField.vue";
import { errorText, serviceDictApi, type ServiceDict } from "@/api/servicedesk";
import { useOrder } from "../utils/orderContext";
import { useAction } from "../utils/useAction";
import { useDirtySource } from "../utils/feedback";

const emit = defineEmits<{ close: [] }>();
const { order, act } = useOrder();
const title = order.value.measureId ? "更换对策" : "选择对策";
const measures = ref<ServiceDict[]>([]);
const measureId = ref<number | "">("");
const dueDate = ref("");
const errors = ref<{ measure?: string; due?: string }>({});
watch(measureId, () => (errors.value = {}));
watch(dueDate, () => (errors.value.due = undefined));
const { busy, error, run } = useAction();
let done = false;
const isDirty = () => !done && (measureId.value !== "" || !!dueDate.value);
useDirtySource(isDirty);

const picked = computed(() => measures.value.find(m => m.id === measureId.value));
const nextRound = order.value.returnRound + 1;

onMounted(async () => {
  try {
    measures.value = (await serviceDictApi.list("MEASURE")).filter(m => m.enabled);
  } catch (e) {
    error.value = errorText(e);
  }
});
async function submit() {
  errors.value = {
    measure: picked.value ? undefined : "选择对策。",
    due: picked.value?.needShip && !dueDate.value ? "填要求寄出日期。" : undefined
  };
  if (errors.value.measure || errors.value.due) return;
  const m = picked.value;
  const ok = await run(() =>
    act("changeMeasure", { measureId: m.id, dueDate: m.needShip ? dueDate.value : null }, `对策已设为${m.name}`)
  );
  if (ok) {
    done = true;
    emit("close");
  }
}
</script>

<template>
  <SdModal :title="title" :dirty="isDirty" @close="emit('close')">
    <div class="form">
      <div class="field">
        <div class="label-row">
          <label for="measure-select" class="req">对策</label>
          <SdTip
            v-if="picked?.needReturn"
            label="返厂说明"
            :text="`保存后开始${nextRound > 1 ? `第 ${nextRound} 轮` : ''}返厂，状态为待寄回，并勾上“需要维修”。`" />
        </div>
        <select
          id="measure-select"
          v-model="measureId"
          data-testid="measure-select"
          aria-required="true"
          :aria-invalid="!!errors.measure || undefined"
          :aria-describedby="errors.measure ? 'measure-err' : undefined">
          <option value="">请选择</option>
          <option v-for="m in measures" :key="m.id" :value="m.id">{{ m.name }}</option>
        </select>
        <FormError id="measure-err" :message="errors.measure" />
      </div>
      <DueDateField
        v-if="picked?.needShip"
        id="measure-due"
        v-model="dueDate"
        testid="measure-due"
        :error="errors.due" />
      <FormError :message="error" />
    </div>
    <template #foot="{ close }">
      <button type="button" class="btn" @click="close">取消</button>
      <button type="button" class="btn primary" data-testid="measure-submit" :disabled="busy" @click="submit">
        <ServiceIcon name="tag" />
        <span>{{ title }}</span>
      </button>
    </template>
  </SdModal>
</template>
