<script setup lang="ts">
import { computed, onBeforeUnmount, reactive, ref, watch } from "vue";
import ServiceIcon from "./ServiceIcon.vue";
import FormError from "./FormError.vue";
import Thumbs from "./Thumbs.vue";
import AddImageButton from "./AddImageButton.vue";
import SdDateTime from "./SdDateTime.vue";
import type { ReturnNode } from "@/api/servicedesk";
import { useOrder } from "../utils/orderContext";
import { useAction } from "../utils/useAction";
import { useDirtySource } from "../utils/feedback";
import {
  NODE_ACTION,
  NODE_ICON,
  NODE_NAME,
  allowedNodes,
  dateTime,
  nodeRecords,
  nodeTimeRange,
  nowText
} from "../utils/domain";

const props = defineProps<{ correcting?: boolean }>();
const { order, records, act, closeForm, setFormDirty, paste } = useOrder();
const correcting = computed(() => !!props.correcting);
const options = computed(() => {
  const all = allowedNodes(order.value, records.value);
  return correcting.value ? all.filter(n => n.again) : all.filter(n => !n.again);
});
function firstNode(): ReturnNode | "" {
  if (correcting.value) return options.value.length === 1 ? options.value[0].node : "";
  return options.value[0]?.node || "";
}

const errors = reactive<{ node?: string; no?: string; time?: string }>({});
const { busy, error, run } = useAction();

function recordFor(node: ReturnNode) {
  return nodeRecords(records.value, order.value.returnRound)[node];
}
/* 节点换了，单号和时间跟着换成这个节点的默认值 */
function defaultsFor(node: ReturnNode) {
  const record = recordFor(node);
  const currentTracking =
    node === "TRANSIT" ? order.value.returnInNo : node === "SENT" ? order.value.returnOutNo : null;
  const trackingNo = (correcting.value && record?.trackingNo) || currentTracking || "";
  return {
    node,
    trackingNo,
    noExpress: correcting.value && node === "SENT" && !trackingNo,
    time: correcting.value && record ? dateTime(record.occurTime || record.createTime) : dateTime(nowText())
  };
}
const draft = reactive({
  node: firstNode() as ReturnNode | "",
  trackingNo: "",
  noExpress: false,
  time: "",
  content: "",
  images: [] as string[]
});
if (draft.node) Object.assign(draft, defaultsFor(draft.node as ReturnNode));
else draft.time = dateTime(nowText());
let initialTime = draft.time;
let pristine = JSON.stringify({ ...draft, content: "", images: [] });
let done = false;
const isDirty = () => !done && JSON.stringify(draft) !== pristine;
useDirtySource(isDirty);
setFormDirty(isDirty);
paste.form = draft.images;
onBeforeUnmount(() => (paste.form = null));

watch(
  () => draft.node,
  value => {
    error.value = "";
    for (const key of Object.keys(errors)) delete errors[key];
    if (!value) {
      initialTime = draft.time;
      pristine = JSON.stringify({ ...draft, content: "", images: [] });
      return;
    }
    Object.assign(draft, defaultsFor(value as ReturnNode));
    initialTime = draft.time;
    pristine = JSON.stringify({ ...draft, content: "", images: [] });
  }
);
watch(
  () => draft.noExpress,
  value => {
    error.value = "";
    if (value) {
      draft.trackingNo = "";
      delete errors.no;
    }
  }
);
watch(
  () => draft.trackingNo,
  () => {
    error.value = "";
    delete errors.no;
  }
);
watch(
  () => draft.time,
  () => {
    error.value = "";
    delete errors.time;
  }
);

const needNo = computed(() => draft.node === "TRANSIT" || draft.node === "SENT");
const range = computed(() => nodeTimeRange(order.value, records.value, (draft.node || "TRANSIT") as ReturnNode));
const rangeText = computed(() => {
  if (!draft.node) return "";
  const r = range.value;
  const lower = r.min && r.prev ? `不早于${NODE_NAME[r.prev]} ${r.min.slice(5)}` : "";
  const upper = r.next ? `不晚于${NODE_NAME[r.next]} ${r.max.slice(5)}` : "不晚于现在";
  return [lower, upper].filter(Boolean).join("，");
});
const submitLabel = computed(() =>
  correcting.value ? "保存更正" : draft.node ? NODE_ACTION[draft.node as ReturnNode] || "登记" : "保存"
);
const root = ref<HTMLElement>();

/*
 * 没改过时间就不传，由后端记当前时间（更正时传原来的完整时间）。
 * 时间框只到分钟，和上一节点同一分钟时用上一节点的完整时间，避免被判早于它。
 * 选到比模块当前时间还晚的时间时传 null，由后端按当前时间记。
 */
function full(node: ReturnNode) {
  return (recordFor(node)?.occurTime || recordFor(node)?.createTime || "").replace("T", " ");
}
function occurTime(node: ReturnNode) {
  const now = dateTime(nowText());
  if (!draft.time || draft.time > now) return null;
  if (draft.time === initialTime) return correcting.value ? full(node) || null : null;
  if (range.value.prev && draft.time === range.value.min) return full(range.value.prev);
  return `${draft.time}:00`;
}
async function submit() {
  const node = draft.node as ReturnNode | "";
  const noExpress = node === "SENT" && draft.noExpress;
  errors.node = node ? undefined : "选择要更正的节点。";
  errors.no =
    node === "TRANSIT" && !draft.trackingNo.trim()
      ? "填客户快递单号。"
      : node === "SENT" && !noExpress && !draft.trackingNo.trim()
        ? "填回寄单号，或勾选不走快递。"
        : undefined;
  errors.time = node && !draft.time ? "填发生时间。" : undefined;
  if (errors.node || errors.no || errors.time) {
    requestAnimationFrame(() => root.value?.querySelector<HTMLElement>('[aria-invalid="true"]')?.focus());
    return;
  }
  if (!node) return;
  const message = correcting.value ? `已更正${NODE_NAME[node]}` : `已${NODE_ACTION[node]}`;
  const ok = await run(() =>
    act(
      "returnNode",
      {
        node,
        trackingNo: needNo.value && !noExpress ? draft.trackingNo.trim() : null,
        noExpress,
        occurTime: occurTime(node),
        content: draft.content.trim() || null,
        images: draft.images
      },
      message
    )
  );
  if (ok) {
    done = true;
    closeForm();
  }
}
</script>

<template>
  <form ref="root" class="inline-form inline-anchor" novalidate @submit.prevent="submit">
    <h3>{{ correcting ? "更正返厂记录" : "登记返厂进度" }}</h3>
    <div class="field">
      <label for="node-select" :class="{ req: correcting }">{{ correcting ? "要更正的节点" : "进度" }}</label>
      <select
        id="node-select"
        v-model="draft.node"
        data-testid="node-select"
        data-autofocus
        :aria-required="correcting || undefined"
        :aria-invalid="!!errors.node || undefined"
        :aria-describedby="errors.node ? 'node-select-err' : undefined">
        <option v-if="correcting && options.length > 1" value="">请选择要更正的节点</option>
        <option v-for="n in options" :key="n.node" :value="n.node">{{ NODE_NAME[n.node] }}</option>
      </select>
      <FormError id="node-select-err" :message="errors.node" />
    </div>
    <template v-if="draft.node">
      <div v-if="needNo" class="field">
        <label for="node-no" :class="{ req: !(draft.node === 'SENT' && draft.noExpress) }">
          {{ draft.node === "TRANSIT" ? "客户快递单号" : "回寄单号" }}
        </label>
        <input
          id="node-no"
          v-model="draft.trackingNo"
          type="text"
          class="num"
          data-testid="node-no"
          autocomplete="off"
          maxlength="64"
          :disabled="draft.node === 'SENT' && draft.noExpress"
          :aria-required="draft.node === 'TRANSIT' || (draft.node === 'SENT' && !draft.noExpress) || undefined"
          :aria-invalid="!!errors.no || undefined"
          :aria-describedby="errors.no ? 'node-no-err' : undefined" />
        <FormError id="node-no-err" :message="errors.no" />
      </div>
      <label v-if="draft.node === 'SENT'" class="check">
        <input v-model="draft.noExpress" type="checkbox" data-testid="node-noexpress" />
        <span>不走快递</span>
      </label>
      <div class="field">
        <label for="node-time" class="req">发生时间</label>
        <SdDateTime
          id="node-time"
          v-model="draft.time"
          type="datetime"
          format="YYYY-MM-DD HH:mm"
          value-format="YYYY-MM-DD HH:mm"
          placeholder="选择发生时间" />
        <p v-if="rangeText" class="field-note">{{ rangeText }}</p>
        <FormError id="node-time-err" :message="errors.time" />
      </div>
      <div class="field">
        <label for="node-note">备注</label>
        <textarea id="node-note" v-model="draft.content" rows="2" maxlength="500" />
      </div>
      <Thumbs :images="draft.images" removable @remove="draft.images.splice($event, 1)" />
      <div><AddImageButton :images="draft.images" kind="sm" /></div>
    </template>
    <FormError :message="error" />
    <div class="form-foot">
      <button type="button" class="btn" @click="closeForm">取消</button>
      <button type="submit" class="btn primary" data-testid="node-submit" :disabled="busy">
        <ServiceIcon :name="draft.node ? NODE_ICON[draft.node as ReturnNode] : 'wrench'" />
        <span>{{ submitLabel }}</span>
      </button>
    </div>
  </form>
</template>
