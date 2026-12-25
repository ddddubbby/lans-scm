<script setup lang="ts">
import { onMounted, ref, watch } from "vue";
import SdModal from "./SdModal.vue";
import ServiceIcon from "./ServiceIcon.vue";
import FormError from "./FormError.vue";
import { errorText, serviceOrderApi, type UserOption } from "@/api/servicedesk";
import { useOrder } from "../utils/orderContext";
import { useAction } from "../utils/useAction";
import { useDirtySource } from "../utils/feedback";

const emit = defineEmits<{ close: [] }>();
const { order, act } = useOrder();
const people = ref<UserOption[]>([]);
const userId = ref<number | "">("");
const note = ref("");
const missing = ref("");
watch(userId, () => (missing.value = ""));
const { busy, error, run } = useAction();
let done = false;
const isDirty = () => !done && (userId.value !== "" || !!note.value.trim());
useDirtySource(isDirty);
const nameOf = (u: UserOption) => u.nickname || u.username;

onMounted(async () => {
  try {
    people.value = (await serviceOrderApi.assignees()).filter(u => u.id !== order.value.assigneeId);
  } catch (e) {
    error.value = errorText(e);
  }
});
async function submit() {
  missing.value = userId.value === "" ? "选择派发给谁。" : "";
  if (missing.value) return;
  const user = people.value.find(u => u.id === userId.value);
  const ok = await run(() =>
    act("assign", { assigneeId: userId.value, content: note.value.trim() || null }, `已派发给 ${nameOf(user)}`)
  );
  if (ok) {
    done = true;
    emit("close");
  }
}
</script>

<template>
  <SdModal :title="`派发 ${order.code}`" :dirty="isDirty" @close="emit('close')">
    <div class="form">
      <div class="field">
        <label for="assign-user" class="req">派发给</label>
        <select
          id="assign-user"
          v-model="userId"
          data-testid="assign-user"
          aria-required="true"
          :aria-invalid="!!missing || undefined"
          :aria-describedby="missing ? 'assign-user-err' : undefined">
          <option value="">请选择</option>
          <option v-for="u in people" :key="u.id" :value="u.id">{{ nameOf(u) }}（{{ u.username }}）</option>
        </select>
        <FormError id="assign-user-err" :message="missing" />
      </div>
      <div class="field">
        <label for="assign-note">交接说明</label>
        <textarea id="assign-note" v-model="note" maxlength="500" />
      </div>
      <FormError :message="error" />
    </div>
    <template #foot="{ close }">
      <button type="button" class="btn" @click="close">取消</button>
      <button type="button" class="btn primary" data-testid="assign-submit" :disabled="busy" @click="submit">
        <ServiceIcon name="user-check" />
        <span>派发</span>
      </button>
    </template>
  </SdModal>
</template>
