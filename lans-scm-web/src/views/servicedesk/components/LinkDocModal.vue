<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from "vue";
import SdModal from "./SdModal.vue";
import ServiceIcon from "./ServiceIcon.vue";
import FormError from "./FormError.vue";
import { errorText, serviceOrderApi, type DocSearchItem, type DocType } from "@/api/servicedesk";
import { useOrder } from "../utils/orderContext";
import { useAction } from "../utils/useAction";
import { DOC_TYPE_NAME, dateTime } from "../utils/domain";

const emit = defineEmits<{ close: [] }>();
const { order, act } = useOrder();
const query = ref("");
const remark = ref("");
const docs = ref<DocSearchItem[] | null>(null);
const { busy, error, run } = useAction();
let timer = 0;
let sequence = 0;

/* 后端要求按单据类型查，三类一起查再合并：本客户的排前面，再按日期新到旧 */
async function search() {
  const mine = ++sequence;
  try {
    const keyword = query.value.trim() || undefined;
    const lists = await Promise.all(
      (Object.keys(DOC_TYPE_NAME) as DocType[]).map(type => serviceOrderApi.searchDocs(type, keyword))
    );
    if (mine !== sequence) return;
    const own = (d: DocSearchItem) => (d.customerName === order.value.customerName ? 1 : 0);
    docs.value = lists.flat().sort((a, b) => own(b) - own(a) || dateTime(b.docDate).localeCompare(dateTime(a.docDate)));
  } catch (e) {
    if (mine === sequence) error.value = errorText(e);
  }
}
function onType() {
  clearTimeout(timer);
  timer = window.setTimeout(search, 300);
}
const linkedText = (d: DocSearchItem) =>
  !d.linkedOrderId ? "" : d.linkedOrderId === order.value.id ? "已关联到本工单" : `已关联到 ${d.linkedOrderCode}`;

async function pick(d: DocSearchItem) {
  if (d.linkedOrderId) {
    error.value = `${d.code} ${linkedText(d)}。`;
    return;
  }
  const ok = await run(() =>
    act("linkDoc", { docType: d.docType, docId: d.docId, remark: remark.value.trim() || null }, `已关联 ${d.code}`)
  );
  if (ok) emit("close");
  else search();
}
onMounted(search);
onBeforeUnmount(() => clearTimeout(timer));
</script>

<template>
  <!-- 单据选择没有"未保存内容" -->
  <SdModal title="关联单据" kind="wide" @close="emit('close')">
    <div class="form">
      <div class="field">
        <label for="doc-search">按单号或客户搜索</label>
        <span class="field-ico">
          <ServiceIcon name="search" />
          <input
            id="doc-search"
            v-model="query"
            type="text"
            data-testid="doc-search"
            data-autofocus
            autocomplete="off"
            @input="onType" />
        </span>
      </div>
      <div class="field">
        <label for="doc-remark">换件备注</label>
        <input id="doc-remark" v-model="remark" type="text" maxlength="255" />
      </div>
      <FormError :message="error" />
      <div aria-live="polite">
        <p v-if="!docs" class="empty">查找中</p>
        <p v-else-if="!docs.length" class="empty">没有匹配的单据</p>
        <ul v-else class="doc-pick">
          <li v-for="d in docs" :key="`${d.docType}-${d.docId}`">
            <button
              type="button"
              data-testid="doc-item"
              :data-code="d.code"
              :aria-disabled="!!d.linkedOrderId || undefined"
              :disabled="busy"
              @click="pick(d)">
              <span class="d-main">
                <b class="num">{{ d.code }}</b>
                <span>{{ DOC_TYPE_NAME[d.docType] }}</span>
                <span class="num">{{ dateTime(d.docDate).slice(0, 10) }}</span>
              </span>
              <span class="d-sub">
                <span>{{ d.customerName }}</span>
                <span>{{ d.itemSummary }}</span>
                <span v-if="d.amount" class="num">{{ Number(d.amount).toFixed(2) }} 元</span>
              </span>
              <span class="d-state">
                <ServiceIcon :name="d.linkedOrderId ? 'ban' : 'plus'" />
                {{ linkedText(d) || "关联" }}
              </span>
            </button>
          </li>
        </ul>
      </div>
    </div>
    <template #foot="{ close }">
      <button type="button" class="btn" @click="close">关闭</button>
    </template>
  </SdModal>
</template>
