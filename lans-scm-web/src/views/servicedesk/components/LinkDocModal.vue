<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from "vue";
import SdModal from "./SdModal.vue";
import ServiceIcon from "./ServiceIcon.vue";
import FormError from "./FormError.vue";
import DocDetailModal from "./DocDetailModal.vue";
import { errorText, serviceOrderApi, type DocSearchItem, type DocType } from "@/api/servicedesk";
import { useOrder } from "../utils/orderContext";
import { useAction } from "../utils/useAction";
import { ask } from "../utils/feedback";
import { DOC_TYPE_NAME, dateTime } from "../utils/domain";

const emit = defineEmits<{ close: [] }>();
const { order, act } = useOrder();
const query = ref("");
const remark = ref("");
const docs = ref<DocSearchItem[] | null>(null);
const preview = ref<DocSearchItem | null>(null);
const docType = ref<"" | DocType>("");
const { busy, error, run } = useAction();
let timer = 0;
let sequence = 0;

const TABS: { key: "" | DocType; label: string; testid: string }[] = [
  { key: "", label: "全部", testid: "doc-type-all" },
  { key: "SALE_OUT", label: "销售出库单", testid: "doc-type-SALE_OUT" },
  { key: "RETURN", label: "退货单", testid: "doc-type-RETURN" },
  { key: "EXCHANGE", label: "换货单", testid: "doc-type-EXCHANGE" }
];

const ownName = computed(() => order.value.customerName.trim());
const isOwn = (d: DocSearchItem) => !!d.customerName && d.customerName.trim() === ownName.value;
const filteredDocs = computed(() => {
  if (!docs.value) return [];
  return docType.value ? docs.value.filter(d => d.docType === docType.value) : docs.value;
});

/* 后端要求按单据类型查，三类一起查再合并：本客户的排前面，再按日期新到旧。
 * 首次加载还按工单客户名称查一遍并去重，避免每类 30 条上限漏掉本客户的单据 */
async function search() {
  const mine = ++sequence;
  try {
    const keyword = query.value.trim() || undefined;
    const types = Object.keys(DOC_TYPE_NAME) as DocType[];
    const calls = types.map(type => serviceOrderApi.searchDocs(type, keyword));
    if (!keyword && ownName.value) {
      types.forEach(type => calls.push(serviceOrderApi.searchDocs(type, ownName.value)));
    }
    const lists = await Promise.all(calls);
    if (mine !== sequence) return;
    const merged = new Map<string, DocSearchItem>();
    for (const d of lists.flat()) merged.set(`${d.docType}-${d.docId}`, d);
    const own = (d: DocSearchItem) => (isOwn(d) ? 1 : 0);
    docs.value = [...merged.values()].sort(
      (a, b) => own(b) - own(a) || dateTime(b.docDate).localeCompare(dateTime(a.docDate))
    );
  } catch (e) {
    if (mine === sequence) error.value = errorText(e);
  }
}
function onType() {
  clearTimeout(timer);
  timer = window.setTimeout(search, 300);
}
onMounted(search);
onBeforeUnmount(() => clearTimeout(timer));

async function link(d: DocSearchItem) {
  if (d.linkedOrderId || busy.value) return;
  if (!isOwn(d)) {
    const ok = await ask({
      title: "关联其他客户的单据？",
      text: `单据客户是 ${d.customerName || "未填写"}，工单客户是 ${order.value.customerName}。`,
      okText: "仍要关联",
      cancelText: "取消"
    });
    if (!ok) return;
  }
  const ok = await run(() =>
    act("linkDoc", { docType: d.docType, docId: d.docId, remark: remark.value.trim() || null }, `已关联 ${d.code}`)
  );
  if (ok) emit("close");
  else search();
}
function onPreviewLinked() {
  emit("close");
}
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
        <label for="doc-remark">关联备注（选填）</label>
        <input
          id="doc-remark"
          v-model="remark"
          type="text"
          maxlength="255"
          placeholder="会显示在工单的这张单据下面"
          autocomplete="off" />
      </div>
      <div class="doc-tabs" role="group" aria-label="单据类型">
        <button
          v-for="tab in TABS"
          :key="tab.testid"
          type="button"
          class="btn sm"
          :aria-pressed="docType === tab.key"
          :data-testid="tab.testid"
          @click="docType = tab.key">
          {{ tab.label }}
        </button>
      </div>
      <FormError :message="error" />
      <div aria-live="polite">
        <p v-if="!docs" class="empty">查找中</p>
        <p v-else-if="!filteredDocs.length" class="empty">没有匹配的单据，可按单号或客户名称搜索</p>
        <ul v-else class="doc-pick">
          <li v-for="d in filteredDocs" :key="`${d.docType}-${d.docId}`" data-testid="doc-item" :data-code="d.code">
            <div class="d-main">
              <b class="num">{{ d.code }}</b>
              <span>{{ DOC_TYPE_NAME[d.docType] }}</span>
              <span class="num">{{ dateTime(d.docDate).slice(0, 10) }}</span>
            </div>
            <div class="d-sub">
              <span class="d-cust" :class="{ warn: !isOwn(d) }">{{ d.customerName || "未填写" }}</span>
              <span class="tag" :class="{ warn: !isOwn(d) }">{{ isOwn(d) ? "本客户" : "其他客户" }}</span>
              <span>{{ d.itemSummary }}</span>
              <span v-if="d.amount" class="num">{{ Number(d.amount).toFixed(2) }} 元</span>
            </div>
            <div class="d-actions">
              <button type="button" class="btn link" data-testid="doc-preview" @click="preview = d">查看明细</button>
              <router-link
                v-if="d.linkedOrderId && d.linkedOrderId !== order.id"
                class="doc-linked-link"
                :to="{ path: '/servicedesk/order', query: { id: d.linkedOrderId } }"
                @click="emit('close')">
                已关联到 {{ d.linkedOrderCode }}
              </router-link>
              <span v-else-if="d.linkedOrderId === order.id" class="d-linked">已关联到本工单</span>
              <button
                v-else
                type="button"
                class="btn outline sm"
                data-testid="doc-link"
                :disabled="busy"
                @click="link(d)">
                关联
              </button>
            </div>
          </li>
        </ul>
      </div>
    </div>
    <template #foot="{ close }">
      <button type="button" class="btn" @click="close">关闭</button>
    </template>
  </SdModal>
  <DocDetailModal
    v-if="preview"
    :doc-type="preview.docType"
    :doc-id="preview.docId"
    :doc-code="preview.code"
    :remark="remark"
    :linkable="!preview.linkedOrderId"
    @close="preview = null"
    @linked="onPreviewLinked" />
</template>
