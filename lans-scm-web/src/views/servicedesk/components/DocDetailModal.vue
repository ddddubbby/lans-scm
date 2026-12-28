<script setup lang="ts">
/** 单据只读详情；从关联单据选择器打开时可以在底部直接关联这张单据 */
import { computed, onMounted, ref } from "vue";
import SdModal from "./SdModal.vue";
import FormError from "./FormError.vue";
import ServiceIcon from "./ServiceIcon.vue";
import { errorText, serviceOrderApi, type DocDetail, type DocType } from "@/api/servicedesk";
import { useOrder } from "../utils/orderContext";
import { useAction } from "../utils/useAction";
import { ask } from "../utils/feedback";
import { DOC_TYPE_NAME, dateTime } from "../utils/domain";

const props = defineProps<{
  docType: DocType;
  docId: number;
  docCode: string;
  linkable?: boolean;
  remark?: string;
}>();
const emit = defineEmits<{ close: []; linked: [] }>();
const { order, act } = useOrder();
const { busy, error: actionError, run } = useAction();
const doc = ref<DocDetail | null>(null);
const error = ref("");
const money = (n: number | null) => (n === null || n === undefined ? "–" : Number(n).toFixed(2));
const own = computed(() => {
  const name = doc.value?.header.customerName?.trim();
  return !!name && name === order.value.customerName.trim();
});

onMounted(async () => {
  try {
    doc.value = await serviceOrderApi.docDetail(props.docType, props.docId);
  } catch (e) {
    error.value = errorText(e);
  }
});

async function link() {
  if (!doc.value || busy.value) return;
  if (!own.value) {
    const ok = await ask({
      title: "关联其他客户的单据？",
      text: `单据客户是 ${doc.value.header.customerName || "未填写"}，工单客户是 ${order.value.customerName}。`,
      okText: "仍要关联",
      cancelText: "取消"
    });
    if (!ok) return;
  }
  const ok = await run(() =>
    act(
      "linkDoc",
      { docType: props.docType, docId: props.docId, remark: props.remark?.trim() || null },
      `已关联 ${props.docCode}`
    )
  );
  if (ok) emit("linked");
}
</script>

<template>
  <SdModal :title="`${DOC_TYPE_NAME[docType]} ${docCode}`" kind="wide" @close="emit('close')">
    <FormError :message="error || actionError" />
    <p v-if="!doc && !error" class="empty">加载中</p>
    <template v-if="doc">
      <dl class="kv">
        <div>
          <dt>客户</dt>
          <dd>{{ doc.header.customerName || "–" }}</dd>
        </div>
        <div>
          <dt>日期</dt>
          <dd class="num">{{ dateTime(doc.header.docDate).slice(0, 10) }}</dd>
        </div>
        <div>
          <dt>金额</dt>
          <dd class="num">{{ money(doc.header.amount) }} 元</dd>
        </div>
        <div v-if="doc.header.remark">
          <dt>备注</dt>
          <dd>{{ doc.header.remark }}</dd>
        </div>
      </dl>
      <table class="plain-table">
        <thead>
          <tr>
            <th scope="col">货品</th>
            <th scope="col" class="right">数量</th>
            <th scope="col" class="right">单价（元）</th>
            <th scope="col" class="right">小计（元）</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="(line, i) in doc.items" :key="i">
            <td>
              {{ line.goodsName }}
              <span v-if="line.goodsSpec" class="hint">{{ line.goodsSpec }}</span>
              <p v-if="line.serialCodes" class="hint num">机器号 {{ line.serialCodes }}</p>
              <p v-if="line.oldGoodsName" class="hint">换下 {{ line.oldGoodsName }} {{ line.oldSerialCodes }}</p>
            </td>
            <td class="right num">{{ line.qty ?? line.returnQty }} {{ line.goodsUnit }}</td>
            <td class="right num">{{ money(line.price) }}</td>
            <td class="right num">{{ money(line.sum) }}</td>
          </tr>
        </tbody>
      </table>
    </template>
    <template #foot="{ close }">
      <button type="button" class="btn" data-autofocus @click="close">关闭</button>
      <button
        v-if="linkable"
        type="button"
        class="btn primary"
        data-testid="doc-detail-link"
        :disabled="busy || !doc"
        @click="link">
        <ServiceIcon name="plus" />
        <span>关联这张单据</span>
      </button>
    </template>
  </SdModal>
</template>
