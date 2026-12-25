<script setup lang="ts">
import { computed } from "vue";
import LogisticsSection from "./LogisticsSection.vue";
import ShipForm from "./ShipForm.vue";
import CopyButton from "./CopyButton.vue";
import { useOrder } from "../utils/orderContext";
import { dateStrip, shipSummary } from "../utils/progress";
import { dateTime } from "../utils/domain";
import type { LogisticsKind } from "../utils/domain";

const emit = defineEmits<{ newShip: []; voidRound: [kind: LogisticsKind] }>();
const { order, form } = useOrder();
const summary = computed(() => shipSummary(order.value.shipDueDate, order.value.shippedTime));
const cells = computed(() => dateStrip(order.value.shipDueDate, order.value.shippedTime));
/* 上一轮寄完后再换到不需要寄件的对策：只保留结论、寄出时间和单号，不再显示日期条 */
const showStrip = computed(() => order.value.needShip || !order.value.shippedTime);
</script>

<template>
  <LogisticsSection
    kind="SHIP"
    title="寄件期限"
    :voided="!order.shipDueDate"
    @new-ship="emit('newShip')"
    @void-round="emit('voidRound', $event)">
    <div class="verdict" :class="summary.tone">
      <strong>{{ summary.text }}</strong>
      <span class="v-side">
        要求寄出
        <time class="num" :datetime="order.shipDueDate">{{ order.shipDueDate }}</time>
      </span>
    </div>
    <ol v-if="showStrip" class="strip" :class="summary.tone" aria-hidden="true">
      <li v-for="cell in cells" :key="cell.key" :class="cell.classes">
        <span v-if="cell.gap !== null" class="d-num">中间 {{ cell.gap }} 天</span>
        <template v-else>
          <span class="d-week">{{ cell.week }}</span>
          <span class="d-num">{{ cell.day }}</span>
          <span class="d-label">{{ cell.label }}</span>
        </template>
      </li>
    </ol>
    <div v-if="order.shippedTime" class="tracks">
      <div class="track">
        <span class="k">寄出时间</span>
        <span class="num">{{ dateTime(order.shippedTime) }}</span>
      </div>
      <div class="track">
        <span class="k">快递单号</span>
        <template v-if="order.shipNo">
          <span class="num">{{ order.shipNo }}</span>
          <CopyButton :value="order.shipNo" label="快递单号" />
        </template>
        <template v-else>不走快递</template>
      </div>
    </div>
    <ShipForm v-if="form?.type === 'ship'" :key="form.key" />
  </LogisticsSection>
</template>
