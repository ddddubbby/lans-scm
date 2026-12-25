<script setup lang="ts">
/** 寄件、返厂两块的共同部分：标题、轮次、再来一轮和作废；本轮作废后保留作废说明和上一轮已办完的记录 */
import { computed } from "vue";
import ServiceIcon from "./ServiceIcon.vue";
import CopyButton from "./CopyButton.vue";
import FormError from "./FormError.vue";
import type { ReturnNode } from "@/api/servicedesk";
import { useOrder } from "../utils/orderContext";
import { useAction } from "../utils/useAction";
import { ask } from "../utils/feedback";
import { lastDoneRound } from "../utils/progress";
import {
  KIND_NAME,
  NODES,
  dateTime,
  mdOf,
  newRoundKinds,
  nodeRecords,
  voidKinds,
  type LogisticsKind
} from "../utils/domain";

const props = defineProps<{ kind: LogisticsKind; title: string; voided?: boolean }>();
const emit = defineEmits<{ newShip: []; voidRound: [kind: LogisticsKind] }>();
const { order, records, assignee, act, form } = useOrder();
const { busy, error, run } = useAction();

const round = computed(() => (props.kind === "SHIP" ? order.value.shipRound : order.value.returnRound));
const editable = computed(() => assignee.value && order.value.status === "PROCESSING");
const formOpen = computed(() => form.value?.type === (props.kind === "SHIP" ? "ship" : "node"));
const rounds = computed(() => newRoundKinds(order.value));
const voids = computed(() => voidKinds(order.value));
const canNewRound = computed(() => editable.value && rounds.value.includes(props.kind));
const canVoid = computed(() => editable.value && !props.voided && voids.value.includes(props.kind));
/* 两块都能操作时，测试标识只挂一个 */
const firstNewRound = computed(() => (rounds.value.includes("RETURN") ? "RETURN" : "SHIP"));
const firstVoid = computed(() => (voids.value.includes("RETURN") ? "RETURN" : "SHIP"));

const voidNote = computed(() => {
  if (!props.voided) return "";
  const record = [...records.value]
    .reverse()
    .find(r => r.action === "VOID_ROUND" && r.round === round.value && !!r.node === (props.kind === "RETURN"));
  const prefix = `${round.value > 1 ? `第 ${round.value} 轮` : ""}${KIND_NAME[props.kind]}已作废`;
  return record?.content ? `${prefix}：${record.content}` : prefix;
});

/* 本轮已作废时，上面最近一个办完且没被作废的轮次 */
const lastRound = computed(() => (props.voided ? lastDoneRound(props.kind, order.value, records.value) : null));
const lastRecords = computed(() => records.value.filter(r => r.round === lastRound.value));
const shipRecord = computed(() => lastRecords.value.find(r => r.action === "SHIP") || null);
const lastShipTime = computed(() =>
  shipRecord.value ? dateTime(shipRecord.value.occurTime || shipRecord.value.createTime) : ""
);
const lastShipNo = computed(() => shipRecord.value?.trackingNo || "");
const NODE_LABEL: Record<string, string> = {
  WAITING: "待寄回",
  TRANSIT: "在途",
  RECEIVED: "签收",
  REPAIRED: "修好",
  SENT: "发走"
};
const lastReturnLine = computed(() => {
  if (props.kind !== "RETURN" || !lastRound.value) return "";
  const map = nodeRecords(records.value, lastRound.value);
  return NODES.filter(n => map[n])
    .map(n => {
      const r = map[n] as NonNullable<(typeof map)[ReturnNode]>;
      return `${NODE_LABEL[n]} ${mdOf(dateTime(r.occurTime || r.createTime))}`;
    })
    .join("，");
});
const sentRecord = computed(() => lastRecords.value.find(r => r.node === "SENT") || null);
const lastInNo = computed(() => lastRecords.value.find(r => r.node === "TRANSIT")?.trackingNo || "");
const lastOutNo = computed(() => sentRecord.value?.trackingNo || "");
const lastNoExpress = computed(() => !!sentRecord.value && !sentRecord.value.trackingNo);

async function newRound() {
  if (props.kind === "SHIP") return emit("newShip");
  const prev = order.value.returnRound;
  const next = prev + 1;
  const ok = await ask({
    title: `开始第 ${next} 轮返厂？`,
    text: `进度从“待寄回”重新登记，第 ${prev} 轮的记录保留。`,
    okText: `开始第 ${next} 轮`,
    cancelText: "取消",
    tone: "primary"
  });
  if (!ok) return;
  run(() => act("newRound", { type: "RETURN" }, `已开始第 ${next} 轮返厂`));
}
const headingId = `sd-${props.kind.toLowerCase()}-h`;
</script>

<template>
  <section class="sec sec-logistics" :aria-labelledby="headingId">
    <div class="sec-head">
      <div class="sec-title">
        <h2 :id="headingId">{{ title }}</h2>
        <span v-if="!voided && round > 1" class="hint">第 {{ round }} 轮</span>
      </div>
      <span v-if="!formOpen" class="links">
        <slot name="links" />
        <button
          v-if="canNewRound"
          type="button"
          class="btn link"
          :data-testid="firstNewRound === kind ? 'act-newround' : undefined"
          :disabled="busy"
          @click="newRound">
          {{ kind === "SHIP" ? "再寄一轮" : "再返厂一轮" }}
        </button>
        <button
          v-if="canVoid"
          type="button"
          class="btn link"
          :data-testid="firstVoid === kind ? 'act-void' : undefined"
          :aria-label="`作废本轮${KIND_NAME[kind]}`"
          @click="emit('voidRound', kind)">
          作废本轮{{ KIND_NAME[kind] }}
        </button>
      </span>
    </div>
    <template v-if="voided">
      <p class="void-note">
        <ServiceIcon name="ban" />
        <span>{{ voidNote }}</span>
      </p>
      <div v-if="lastRound" class="tracks last-round" data-testid="last-round">
        <div class="track">
          <b>{{ kind === "SHIP" ? `第 ${lastRound} 轮已寄出` : `第 ${lastRound} 轮已发走` }}</b>
        </div>
        <template v-if="kind === 'SHIP'">
          <div class="track">
            <span class="k">寄出时间</span>
            <span class="num">{{ lastShipTime }}</span>
          </div>
          <div class="track">
            <span class="k">快递单号</span>
            <template v-if="lastShipNo">
              <span class="num">{{ lastShipNo }}</span>
              <CopyButton :value="lastShipNo" label="快递单号" />
            </template>
            <template v-else>不走快递</template>
          </div>
        </template>
        <template v-else>
          <div v-if="lastReturnLine" class="track">
            <span>{{ lastReturnLine }}</span>
          </div>
          <div v-if="lastInNo" class="track">
            <span class="k">客户快递单号</span>
            <span class="num">{{ lastInNo }}</span>
            <CopyButton :value="lastInNo" label="客户快递单号" />
          </div>
          <div v-if="lastOutNo" class="track">
            <span class="k">回寄单号</span>
            <span class="num">{{ lastOutNo }}</span>
            <CopyButton :value="lastOutNo" label="回寄单号" />
          </div>
          <div v-if="lastNoExpress" class="track">
            <span class="k">回寄</span>
            不走快递
          </div>
        </template>
      </div>
    </template>
    <slot v-else />
    <FormError :message="error" />
  </section>
</template>
