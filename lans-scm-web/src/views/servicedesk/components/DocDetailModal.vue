<script setup lang="ts">
/** 关联单据只读详情 */
import { onMounted, ref } from "vue";
import SdModal from "./SdModal.vue";
import FormError from "./FormError.vue";
import { errorText, serviceOrderApi, type DocDetail, type DocLink } from "@/api/servicedesk";
import { DOC_TYPE_NAME, dateTime } from "../utils/domain";

const props = defineProps<{ link: DocLink }>();
const emit = defineEmits<{ close: [] }>();
const doc = ref<DocDetail | null>(null);
const error = ref("");
const money = (n: number | null) => (n === null || n === undefined ? "–" : Number(n).toFixed(2));

onMounted(async () => {
  try {
    doc.value = await serviceOrderApi.docDetail(props.link.docType, props.link.docId);
  } catch (e) {
    error.value = errorText(e);
  }
});
</script>

<template>
  <SdModal :title="`${DOC_TYPE_NAME[link.docType]} ${link.docCode}`" kind="wide" @close="emit('close')">
    <FormError :message="error" />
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
    </template>
  </SdModal>
</template>
