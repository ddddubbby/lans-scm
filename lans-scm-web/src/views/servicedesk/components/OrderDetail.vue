<script setup lang="ts">
import { nextTick, onBeforeUnmount, onMounted, ref, shallowRef } from "vue";
import DetailSkeleton from "./DetailSkeleton.vue";
import OrderWorkspace from "./OrderWorkspace.vue";
import PageState from "./PageState.vue";
import { errorText, isForbidden, serviceOrderApi, type OrderDetail } from "@/api/servicedesk";

const props = defineProps<{ id: number; todo?: string }>();
const emit = defineEmits<{ denied: [] }>();

const detail = shallowRef<OrderDetail | null>(null);
const failed = ref("");
let alive = true;

async function load() {
  failed.value = "";
  try {
    const result = await serviceOrderApi.detail(props.id);
    if (alive) detail.value = result;
  } catch (e) {
    if (!alive) return;
    if (isForbidden(e)) return emit("denied");
    failed.value = errorText(e);
  }
}
onMounted(async () => {
  await nextTick();
  load();
});
onBeforeUnmount(() => (alive = false));
</script>

<template>
  <div v-if="failed" class="page">
    <div class="panel">
      <PageState title="工单没有打开" :text="failed" @retry="load" />
      <div class="state">
        <router-link class="btn" to="/servicedesk/order">返回工单列表</router-link>
      </div>
    </div>
  </div>
  <OrderWorkspace v-else-if="detail" :initial="detail" :todo="todo" />
  <DetailSkeleton v-else />
</template>
