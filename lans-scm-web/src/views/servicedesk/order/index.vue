<script setup lang="ts">
/**
 * 服务工单：地址里带 id 是详情，否则是列表。
 * 布局按完整地址重建页面组件，所以地址参数在创建时读一次即可。
 */
import { onBeforeUnmount, onMounted, ref } from "vue";
import { onBeforeRouteLeave, onBeforeRouteUpdate, useRoute, useRouter } from "vue-router";
import "../styles";
import OrderList from "../components/OrderList.vue";
import OrderDetail from "../components/OrderDetail.vue";
import OrderDrawer from "../components/OrderDrawer.vue";
import AccessDenied from "../components/AccessDenied.vue";
import SdFeedback from "../components/SdFeedback.vue";
import type { DrillKey, OrderDetail as Detail } from "@/api/servicedesk";
import { anyDirty, confirmLeave, leavePromptOpen } from "../utils/feedback";
import { closeHostDrawer } from "../utils/closeHostDrawer";
import { useServiceDeskTodoStoreHook } from "@/store/modules/serviceDeskTodo";

defineOptions({ name: "ServiceOrder" });

const route = useRoute();
const router = useRouter();
const text = (value: unknown) => (typeof value === "string" ? value : undefined);
const orderId = Number(route.query.id) || null;
/* 进详情时要直接打开的操作，只用一次 */
const todo = text(window.history.state?.sdTodo);
if (todo) window.history.replaceState({ ...window.history.state, sdTodo: null }, "");
const rawMonth = text(route.query.drillMonth) || text(route.query.month) || "";
const month = /^\d{4}-\d{2}$/.test(rawMonth) ? rawMonth : null;
const rawMetric = text(route.query.drillMetric) || text(route.query.drill) || "";
const drill = month ? (rawMetric as DrillKey) || null : null;
const drillLabel = text(route.query.drillLabel) || null;

const denied = ref(false);
const creating = ref(false);

function created(detail: Detail) {
  creating.value = false;
  useServiceDeskTodoStoreHook().refresh();
  router.push({
    path: "/servicedesk/order",
    query: { id: detail.order.id }
  });
}

onBeforeRouteUpdate(confirmLeave);
onBeforeRouteLeave(confirmLeave);
function onBeforeUnload(e: BeforeUnloadEvent) {
  if (!anyDirty() || leavePromptOpen()) return;
  e.preventDefault();
  e.returnValue = "";
}
onMounted(() => {
  closeHostDrawer();
  window.addEventListener("beforeunload", onBeforeUnload);
});
onBeforeUnmount(() => window.removeEventListener("beforeunload", onBeforeUnload));
</script>

<template>
  <AccessDenied v-if="denied" />
  <div v-else class="sd-root sd-scope" :class="{ 'sd-detail': orderId }">
    <OrderDetail v-if="orderId" :id="orderId" :todo="todo" @denied="denied = true" />
    <OrderList
      v-else
      :drill="drill"
      :drill-month="month"
      :drill-label="drillLabel"
      @create="creating = true"
      @denied="denied = true" />
    <OrderDrawer v-if="creating" @close="creating = false" @created="created" />
    <SdFeedback />
  </div>
</template>
