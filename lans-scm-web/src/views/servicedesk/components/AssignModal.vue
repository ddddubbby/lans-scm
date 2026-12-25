<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from "vue";
import SdModal from "./SdModal.vue";
import ServiceIcon from "./ServiceIcon.vue";
import FormError from "./FormError.vue";
import { errorText, serviceOrderApi, type UserOption } from "@/api/servicedesk";
import { useOrder } from "../utils/orderContext";
import { useAction } from "../utils/useAction";
import { useDirtySource } from "../utils/feedback";

const emit = defineEmits<{ close: [] }>();
const { order, act } = useOrder();
const keyword = ref("");
const people = ref<UserOption[]>([]);
const selected = ref<UserOption | null>(null);
const searching = ref(false);
const userId = ref<number | "">("");
const note = ref("");
const missing = ref("");
watch(userId, id => {
  missing.value = "";
  if (id === "") selected.value = null;
  else {
    const found = people.value.find(u => u.id === id);
    if (found) selected.value = found;
  }
});
const { busy, error, run } = useAction();
let done = false;
const isDirty = () => !done && (userId.value !== "" || !!note.value.trim());
useDirtySource(isDirty);
const nameOf = (u: UserOption) => u.nickname || u.username;
/* 搜索换了一批人时，已选的人仍留在下拉里，避免选中项突然消失 */
const options = computed(() => {
  if (selected.value && !people.value.some(u => u.id === selected.value.id)) return [selected.value, ...people.value];
  return people.value;
});

let timer = 0;
let sequence = 0;
async function loadPeople(text: string) {
  const mine = ++sequence;
  searching.value = true;
  error.value = "";
  try {
    const list = await serviceOrderApi.assignees(text.trim() || undefined);
    if (mine !== sequence) return;
    people.value = list.filter(u => u.id !== order.value.assigneeId);
  } catch (e) {
    if (mine === sequence) error.value = errorText(e);
  } finally {
    if (mine === sequence) searching.value = false;
  }
}
function onSearchInput() {
  clearTimeout(timer);
  timer = window.setTimeout(() => loadPeople(keyword.value), 200);
}
onMounted(() => loadPeople(""));
onBeforeUnmount(() => clearTimeout(timer));
async function submit() {
  missing.value = userId.value === "" ? "选择派发给谁。" : "";
  if (missing.value) return;
  const user = options.value.find(u => u.id === userId.value);
  const ok = await run(() =>
    act(
      "assign",
      { assigneeId: userId.value, content: note.value.trim() || null },
      `已派发给 ${user ? nameOf(user) : ""}`
    )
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
        <label for="assign-search">搜索员工</label>
        <input
          id="assign-search"
          v-model="keyword"
          type="text"
          data-testid="assign-search"
          placeholder="按姓名或账号搜索员工"
          autocomplete="off"
          @input="onSearchInput" />
      </div>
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
          <option v-for="u in options" :key="u.id" :value="u.id">{{ nameOf(u) }}（{{ u.username }}）</option>
        </select>
        <p v-if="!searching && keyword.trim() && !people.length" class="hint" data-testid="assign-empty">
          没有匹配的员工
        </p>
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
