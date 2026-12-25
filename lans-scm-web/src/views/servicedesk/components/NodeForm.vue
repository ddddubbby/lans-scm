<script setup lang="ts">
import { computed, onBeforeUnmount, reactive, ref, watch } from "vue";
import ServiceIcon from "./ServiceIcon.vue";
import SdTip from "./SdTip.vue";
import FormError from "./FormError.vue";
import Thumbs from "./Thumbs.vue";
import AddImageButton from "./AddImageButton.vue";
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
  nowText,
  toInputTime
} from "../utils/domain";

const props = defineProps<{ initial?: ReturnNode }>();
const { order, records, act, closeForm, setFormDirty, paste } = useOrder();
const options = computed(() => allowedNodes(order.value, records.value));

/* 节点换了，单号和时间跟着换成这个节点的默认值 */
function defaultsFor(node: ReturnNode) {
  const again = !!options.value.find(n => n.node === node)?.again;
  const record = nodeRecords(records.value, order.value.returnRound)[node];
  const trackingNo = node === "TRANSIT" ? order.value.returnInNo : node === "SENT" ? order.value.returnOutNo : null;
  return {
    node,
    trackingNo: trackingNo || "",
    noExpress: again && node === "SENT" && !trackingNo,
    time: toInputTime(again && record ? dateTime(record.occurTime || record.createTime) : dateTime(nowText()))
  };
}
const first = props.initial || (options.value.find(n => !n.again) || options.value[options.value.length - 1]).node;
const draft = reactive({ ...defaultsFor(first), content: "", images: [] as string[] });
let pristine = JSON.stringify(draft);
let initialTime = draft.time;
watch(
  () => draft.node,
  node => {
    Object.assign(draft, defaultsFor(node));
    initialTime = draft.time;
    pristine = JSON.stringify({ ...draft, content: "", images: [] });
    for (const key of Object.keys(errors)) delete errors[key];
  }
);
let done = false;
const isDirty = () => !done && JSON.stringify(draft) !== pristine;
useDirtySource(isDirty);
setFormDirty(isDirty);
paste.form = draft.images;
onBeforeUnmount(() => (paste.form = null));

const again = computed(() => !!options.value.find(n => n.node === draft.node)?.again);
const needNo = computed(() => draft.node === "TRANSIT" || draft.node === "SENT");
const range = computed(() => nodeTimeRange(order.value, records.value, draft.node));
const limits = computed(() =>
  [
    range.value.min ? `不早于${NODE_NAME[range.value.prev]} ${range.value.min.slice(5)}` : "",
    again.value ? `不晚于${range.value.next ? NODE_NAME[range.value.next] : "现在"} ${range.value.max.slice(5)}` : ""
  ]
    .filter(Boolean)
    .join("，")
);
const submitLabel = computed(() => (draft.node === "WAITING" || again.value ? "保存更正" : NODE_ACTION[draft.node]));

const errors = reactive<{ no?: string; time?: string }>({});
watch(
  () => [draft.trackingNo, draft.noExpress],
  () => delete errors.no
);
watch(
  () => draft.time,
  () => delete errors.time
);
const root = ref<HTMLElement>();
const { busy, error, run } = useAction();

/*
 * 没改过时间就不传，由后端记当前时间（更正时传原来的完整时间）。
 * 时间框只到分钟，和上一节点同一分钟时用上一节点的完整时间，避免被判早于它
 */
function occurTime() {
  const map = nodeRecords(records.value, order.value.returnRound);
  const full = (node: ReturnNode) => (map[node]?.occurTime || map[node]?.createTime || "").replace("T", " ");
  if (draft.time === initialTime) return again.value ? full(draft.node) || null : null;
  const chosen = draft.time.replace("T", " ");
  if (range.value.prev && chosen === range.value.min) return full(range.value.prev);
  return `${chosen}:00`;
}
async function submit() {
  errors.no =
    draft.node === "TRANSIT" && !draft.trackingNo.trim()
      ? "填客户快递单号。"
      : draft.node === "SENT" && !draft.noExpress && !draft.trackingNo.trim()
        ? "填回寄单号，或勾选不走快递。"
        : undefined;
  errors.time = draft.time ? undefined : "填发生时间。";
  if (errors.no || errors.time) {
    requestAnimationFrame(() => root.value?.querySelector<HTMLElement>('[aria-invalid="true"]')?.focus());
    return;
  }
  const message = again.value ? `已更正${NODE_NAME[draft.node]}` : `已${NODE_ACTION[draft.node]}`;
  const noExpress = draft.node === "SENT" && draft.noExpress;
  const ok = await run(() =>
    act(
      "returnNode",
      {
        node: draft.node,
        trackingNo: needNo.value && !noExpress ? draft.trackingNo.trim() : null,
        noExpress,
        occurTime: occurTime(),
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
    <h3>登记返厂进度</h3>
    <div class="field">
      <label for="node-select" class="req">进度</label>
      <select id="node-select" v-model="draft.node" data-testid="node-select" data-autofocus aria-required="true">
        <option v-for="n in options" :key="n.node" :value="n.node">
          {{ n.again ? `更正：${NODE_NAME[n.node]}` : NODE_NAME[n.node] }}
        </option>
      </select>
    </div>
    <div v-if="needNo" class="field">
      <label for="node-no" class="req">{{ draft.node === "TRANSIT" ? "客户快递单号" : "回寄单号" }}</label>
      <input
        id="node-no"
        v-model="draft.trackingNo"
        type="text"
        class="num"
        data-testid="node-no"
        autocomplete="off"
        maxlength="64"
        :disabled="draft.node === 'SENT' && draft.noExpress"
        :aria-required="!(draft.node === 'SENT' && draft.noExpress) || undefined"
        :aria-invalid="!!errors.no || undefined"
        :aria-describedby="errors.no ? 'node-no-err' : undefined" />
      <FormError id="node-no-err" :message="errors.no" />
    </div>
    <label v-if="draft.node === 'SENT'" class="check">
      <input v-model="draft.noExpress" type="checkbox" data-testid="node-noexpress" />
      <span>不走快递</span>
    </label>
    <div class="field">
      <div class="label-row">
        <label for="node-time" class="req">发生时间</label>
        <SdTip v-if="limits" label="发生时间范围" :text="limits" />
      </div>
      <input
        id="node-time"
        v-model="draft.time"
        type="datetime-local"
        class="num"
        data-testid="node-time"
        aria-required="true"
        :min="range.min ? toInputTime(range.min) : undefined"
        :max="toInputTime(range.max)"
        :aria-invalid="!!errors.time || undefined"
        :aria-describedby="errors.time ? 'node-time-err node-time-hint' : 'node-time-hint'" />
      <p id="node-time-hint" class="sr">{{ limits }}</p>
      <FormError id="node-time-err" :message="errors.time" />
    </div>
    <div class="field">
      <label for="node-note">备注</label>
      <textarea id="node-note" v-model="draft.content" rows="2" maxlength="500" />
    </div>
    <Thumbs :images="draft.images" removable @remove="draft.images.splice($event, 1)" />
    <div><AddImageButton :images="draft.images" kind="sm" /></div>
    <FormError :message="error" />
    <div class="form-foot">
      <button type="button" class="btn" @click="closeForm">取消</button>
      <button type="submit" class="btn primary" data-testid="node-submit" :disabled="busy">
        <ServiceIcon :name="NODE_ICON[draft.node]" />
        <span>{{ submitLabel }}</span>
      </button>
    </div>
  </form>
</template>
