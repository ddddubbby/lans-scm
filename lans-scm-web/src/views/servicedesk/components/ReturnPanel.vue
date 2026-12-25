<script setup lang="ts">
import { computed } from "vue";
import LogisticsSection from "./LogisticsSection.vue";
import NodeForm from "./NodeForm.vue";
import ServiceIcon from "./ServiceIcon.vue";
import CopyButton from "./CopyButton.vue";
import { useOrder } from "../utils/orderContext";
import { returnRail, returnSummary } from "../utils/progress";
import { NODE_ACTION, NODE_NAME, mdOf, nextNode, nextStep, type LogisticsKind } from "../utils/domain";

const emit = defineEmits<{ voidRound: [kind: LogisticsKind] }>();
const { order, records, assignee, fresh, form, openForm } = useOrder();
const summary = computed(() => returnSummary(order.value));
const steps = computed(() => (order.value.returnNode ? returnRail(order.value, records.value) : []));
const flash = computed(() => records.value.some(r => r.action === "RETURN_NODE" && fresh.value.includes(r.id)));
const canCorrect = computed(() => assignee.value && order.value.status === "PROCESSING" && !!order.value.returnNode);
const primaryIsNode = computed(() => nextStep(order.value).action === "returnNode");
/* 寄件占着页头主按钮时，返厂的下一步在这里露出一个文字入口 */
const registerNode = computed(() => (canCorrect.value && !primaryIsNode.value ? nextNode(order.value) : null));
const tracks = computed(() =>
  [
    { label: "客户快递单号", value: order.value.returnInNo },
    { label: "回寄单号", value: order.value.returnOutNo }
  ].filter(t => t.value)
);
/* 发走了但没有回寄单号 */
const noExpressOut = computed(() => order.value.returnNode === "SENT" && !order.value.returnOutNo);
</script>

<template>
  <LogisticsSection kind="RETURN" title="返厂进度" :voided="!order.returnNode" @void-round="emit('voidRound', $event)">
    <template #links>
      <button
        v-if="registerNode"
        type="button"
        class="btn link"
        data-testid="act-node"
        @click="openForm('node', { correcting: false })">
        {{ NODE_ACTION[registerNode] }}
      </button>
      <button
        v-if="canCorrect"
        type="button"
        class="btn link"
        data-testid="act-node-correct"
        @click="openForm('node', { correcting: true })">
        更正返厂记录
      </button>
    </template>
    <div class="verdict" :class="summary.tone">
      <strong>{{ summary.text }}</strong>
    </div>
    <ol class="rail" :class="{ complete: order.returnNode === 'SENT' }" aria-label="返厂进度">
      <li
        v-for="step in steps"
        :key="step.node"
        :class="[step.state, { 'is-new': flash && step.current }]"
        :aria-current="step.current ? 'step' : undefined">
        <span v-if="step.days" class="r-days" :style="{ '--back': step.back }">{{ step.days }}</span>
        <span class="r-dot"><ServiceIcon v-if="step.state === 'done'" name="check" :size="12" /></span>
        <span class="r-name">{{ NODE_NAME[step.node] }}</span>
        <time v-if="step.date" class="r-date num" :datetime="step.date" :title="step.date">{{ mdOf(step.date) }}</time>
        <span v-else-if="step.state === 'missed'" class="r-date">未登记</span>
      </li>
    </ol>
    <div v-if="tracks.length || noExpressOut" class="tracks">
      <div v-for="t in tracks" :key="t.label" class="track">
        <span class="k">{{ t.label }}</span>
        <span class="num">{{ t.value }}</span>
        <CopyButton :value="t.value" :label="t.label" />
      </div>
      <div v-if="noExpressOut" class="track">
        <span class="k">回寄</span>
        不走快递
      </div>
    </div>
    <NodeForm v-if="form?.type === 'node'" :key="form.key" :correcting="!!form.correcting" />
  </LogisticsSection>
</template>
