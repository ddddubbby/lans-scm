<script setup lang="ts">
import { computed, ref } from "vue";
import CalibrationCard from "./CalibrationCard.vue";
import ChangeList from "./ChangeList.vue";
import CopyButton from "./CopyButton.vue";
import RecordImages from "./RecordImages.vue";
import { useOrder } from "../utils/orderContext";
import { useMedia } from "../utils/useMedia";
import { describeRecord } from "../utils/records";
import { dateTime, mdhmOf } from "../utils/domain";

const { order, records, fresh } = useOrder();
const ascending = ref(false);
const showAll = ref(false);
const mobile = useMedia("(max-width: 767px)");

const items = computed(() => {
  const sorted = [...records.value].sort((a, b) => a.createTime.localeCompare(b.createTime) || a.id - b.id);
  if (!ascending.value) sorted.reverse();
  return sorted;
});
const limit = computed(() => (mobile.value ? 3 : 8));
const collapsible = computed(() => items.value.length > limit.value);
/* 收起时保留最新的几条 */
const shown = computed(() => {
  if (!collapsible.value || showAll.value) return items.value;
  return ascending.value ? items.value.slice(-limit.value) : items.value.slice(0, limit.value);
});
const views = computed(() => shown.value.map(r => ({ r, view: describeRecord(r, order.value, records.value) })));
</script>

<template>
  <section class="sec sec-timeline" aria-labelledby="tl-h">
    <div class="sec-head">
      <h2 id="tl-h">处理记录</h2>
      <select v-model="ascending" class="plain" aria-label="处理记录排序">
        <option :value="false">最新在前</option>
        <option :value="true">最早在前</option>
      </select>
    </div>
    <slot />
    <ol class="timeline" data-testid="timeline">
      <li
        v-for="{ r, view } in views"
        :key="r.id"
        class="rec"
        :class="{ 'is-new': fresh.includes(r.id) }"
        data-testid="record"
        :data-action="r.action">
        <span class="avatar sm" :class="{ plain: r.operatorId !== order.assigneeId }" aria-hidden="true">
          {{ (r.operatorName || "?").slice(0, 1) }}
        </span>
        <div class="rec-body">
          <div class="rec-head">
            <p class="rec-title">
              <b>{{ r.operatorName }}</b>
              <span>{{ view.title }}</span>
              <b v-if="view.strong">{{ view.strong }}</b>
              <span v-if="view.number" class="num rec-no">{{ view.number }}</span>
              <CopyButton
                v-if="view.number && (r.action === 'SHIP' || r.action === 'RETURN_NODE')"
                :value="view.number"
                label="快递单号" />
              <span v-for="hint in view.hints" :key="hint" class="hint">{{ hint }}</span>
            </p>
            <time class="num" :datetime="r.createTime" :title="dateTime(r.createTime)">{{ mdhmOf(r.createTime) }}</time>
          </div>
          <p v-if="view.happened" class="rec-when">
            发生于
            <span class="num">{{ view.happened }}</span>
          </p>
          <CalibrationCard v-if="view.calibration" :value="view.calibration" />
          <p v-if="view.text" class="rec-text">{{ view.text }}</p>
          <ChangeList v-if="view.changes" :changes="view.changes.list" :verb="view.changes.verb" />
          <RecordImages v-if="r.imageCount > 0" :record-id="r.id" :count="r.imageCount" />
        </div>
      </li>
    </ol>
    <button
      v-if="collapsible"
      type="button"
      class="btn link tl-all"
      :aria-expanded="showAll"
      @click="showAll = !showAll">
      {{ showAll ? "收起" : "显示更多" }}
    </button>
  </section>
</template>
