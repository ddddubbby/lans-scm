<script setup lang="ts">
/** 寄件、返厂两块的共同部分：标题、轮次、再来一轮和作废；本轮作废后只剩一句说明 */
import { computed } from "vue";
import ServiceIcon from "./ServiceIcon.vue";
import { useOrder } from "../utils/orderContext";
import { useAction } from "../utils/useAction";
import { KIND_NAME, newRoundKinds, voidKinds, type LogisticsKind } from "../utils/domain";
import FormError from "./FormError.vue";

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
const canVoid = computed(() => editable.value && voids.value.includes(props.kind));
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

function newRound() {
  if (props.kind === "SHIP") return emit("newShip");
  const next = order.value.returnRound + 1;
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
          :aria-label="`作废${KIND_NAME[kind]}`"
          @click="emit('voidRound', kind)">
          作废
        </button>
      </span>
    </div>
    <p v-if="voided" class="void-note">
      <ServiceIcon name="ban" />
      <span>{{ voidNote }}</span>
    </p>
    <slot v-else />
    <FormError :message="error" />
  </section>
</template>
