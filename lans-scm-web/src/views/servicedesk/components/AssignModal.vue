<script setup lang="ts">
import { ref, watch } from "vue";
import SdModal from "./SdModal.vue";
import ServiceIcon from "./ServiceIcon.vue";
import FormError from "./FormError.vue";
import AssigneeSelect from "./AssigneeSelect.vue";
import type { UserOption } from "@/api/servicedesk";
import { useOrder } from "../utils/orderContext";
import { useAction } from "../utils/useAction";
import { useDirtySource } from "../utils/feedback";

const emit = defineEmits<{ close: [] }>();
const { order, act } = useOrder();
const userId = ref<number | "">("");
const selected = ref<UserOption | null>(null);
const note = ref("");
const missing = ref("");
watch(userId, () => (missing.value = ""));
const { busy, error, run } = useAction();
let done = false;
const isDirty = () => !done && (userId.value !== "" || !!note.value.trim());
useDirtySource(isDirty);
const nameOf = (u: UserOption) => u.nickname || u.username;

async function submit() {
  missing.value = userId.value === "" ? "选择转派给谁。" : "";
  if (missing.value) return;
  const ok = await run(() =>
    act(
      "assign",
      { assigneeId: userId.value, content: note.value.trim() || null },
      `已转派给 ${selected.value ? nameOf(selected.value) : ""}`
    )
  );
  if (ok) {
    done = true;
    emit("close");
  }
}
</script>

<template>
  <SdModal :title="`转派 ${order.code}`" :dirty="isDirty" @close="emit('close')">
    <div class="form">
      <AssigneeSelect
        id="assign-user"
        v-model="userId"
        label="转派给"
        required
        :exclude-id="order.assigneeId"
        :error="missing"
        @select="selected = $event" />
      <div class="field">
        <label for="assign-note">交接说明（选填）</label>
        <textarea id="assign-note" v-model="note" maxlength="500" />
      </div>
      <FormError :message="error" />
    </div>
    <template #foot="{ close }">
      <button type="button" class="btn" @click="close">取消</button>
      <button type="button" class="btn primary" data-testid="assign-submit" :disabled="busy" @click="submit">
        <ServiceIcon name="user-check" />
        <span>转派</span>
      </button>
    </template>
  </SdModal>
</template>
