<script setup lang="ts">
/** 月度统计报表。月份放在地址里，返回和刷新不丢 */
import { computed, onMounted, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import "../styles";
import ServiceIcon from "../components/ServiceIcon.vue";
import SdTip from "../components/SdTip.vue";
import SdFeedback from "../components/SdFeedback.vue";
import PageState from "../components/PageState.vue";
import AccessDenied from "../components/AccessDenied.vue";
import {
  errorText,
  isForbidden,
  serviceOrderApi,
  serviceReportApi,
  type DrillKey,
  type MonthlyReport
} from "@/api/servicedesk";
import { dateTime, todayText } from "../utils/domain";

defineOptions({ name: "ServiceReport" });

const route = useRoute();
const router = useRouter();
const current = todayText().slice(0, 7);
const queryMonth = typeof route.query.month === "string" ? route.query.month : "";
const month = /^\d{4}-(0[1-9]|1[0-2])$/.test(queryMonth) ? queryMonth : current;

const report = ref<MonthlyReport | null>(null);
const denied = ref(false);
const failed = ref("");
/* 明细接口不带责任人，按工单取一次 */
const owners = ref<Record<number, string>>({});

async function load() {
  failed.value = "";
  report.value = null;
  try {
    report.value = await serviceReportApi.monthly(month);
    loadOwners();
  } catch (e) {
    if (isForbidden(e)) denied.value = true;
    else failed.value = errorText(e);
  }
}
async function loadOwners() {
  const ids = [...new Set(report.value.repairDetails.map(r => r.orderId))];
  for (let i = 0; i < ids.length; i += 8) {
    await Promise.all(
      ids.slice(i, i + 8).map(async id => {
        try {
          owners.value[id] = (await serviceOrderApi.detail(id)).order.assigneeName;
        } catch {
          owners.value[id] = "–";
        }
      })
    );
  }
}
function pickMonth(e: Event) {
  const value = (e.target as HTMLInputElement).value;
  if (/^\d{4}-(0[1-9]|1[0-2])$/.test(value) && value !== month)
    router.replace({ path: "/servicedesk/report", query: { month: value } });
}

const hours = (h: number | null) => (h === null || h === undefined ? "—" : String(Math.round(h * 10) / 10));
const pct = (n: number) => Number(n).toFixed(1);
const drill = (key: DrillKey) => ({ path: "/servicedesk/order", query: { drill: key, month } });

const rows = computed(() => {
  const r = report.value;
  const unclosedPct = r.totalCount ? (r.unclosedCount * 100) / r.totalCount : 0;
  return [
    { key: "unclosed", name: "未关闭", count: r.unclosedCount, pct: unclosedPct, testid: undefined },
    { key: "quality", name: "质量", count: r.qualityCount, pct: r.qualityPct, testid: "m-quality" },
    { key: "training", name: "培训", count: r.trainingCount, pct: r.trainingPct, testid: "m-training" },
    { key: "calibration", name: "需要校准", count: r.calibrationCount, pct: r.calibrationPct, testid: "m-calibration" },
    { key: "repair", name: "需要维修", count: r.repairCount, pct: r.repairPct, testid: "m-repair" },
    { key: "parts", name: "卖出配件", count: r.partsOrderCount, pct: r.partsOrderPct, testid: "m-parts" }
  ] as { key: DrillKey; name: string; count: number; pct: number; testid?: string }[];
});
const openOrder = (id: number) => router.push({ path: "/servicedesk/order", query: { id } });
onMounted(load);
</script>

<template>
  <AccessDenied v-if="denied" title="没有统计报表权限" heading="统计报表" back-to-orders />
  <div v-else class="sd-root sd-scope">
    <div class="page page-report">
      <div class="page-head">
        <h1>统计报表</h1>
        <input
          type="month"
          class="month num"
          data-testid="report-month"
          aria-label="统计月份"
          :value="month"
          :max="current"
          @change="pickMonth" />
      </div>

      <div v-if="failed" class="panel">
        <PageState title="报表没有加载出来" :text="failed" @retry="load" />
      </div>
      <div v-else-if="!report" class="panel" aria-busy="true">
        <p class="empty pad">加载中</p>
      </div>
      <template v-else>
        <section class="panel">
          <div class="kpi">
            <router-link
              class="kpi-cell"
              :to="drill('total')"
              data-testid="m-total"
              :data-value="report.totalCount"
              :data-pct="report.totalCount ? '100.0' : '0.0'">
              <span class="kpi-label">工单总起数</span>
              <span class="kpi-val">
                <b class="num">{{ report.totalCount }}</b>
                <span>起</span>
              </span>
            </router-link>
            <router-link class="kpi-cell" :to="drill('unclosed')">
              <span class="kpi-label">未关闭</span>
              <span class="kpi-val">
                <b class="num">{{ report.unclosedCount }}</b>
                <span>起</span>
                <span class="ratio">
                  占
                  <span class="num">{{ pct(rows[0].pct) }}%</span>
                </span>
              </span>
            </router-link>
            <router-link
              class="kpi-cell"
              :to="drill('repairTime')"
              data-testid="m-time"
              :data-value="report.avgRepairHours === null ? '' : hours(report.avgRepairHours)"
              data-pct=""
              :aria-label="`平均维修时长 ${hours(report.avgRepairHours)} 小时，查看对应工单`">
              <span class="kpi-label">平均维修时长</span>
              <span class="kpi-val">
                <b class="num">{{ hours(report.avgRepairHours) }}</b>
                <span>小时</span>
              </span>
            </router-link>
          </div>
          <div class="dist">
            <div class="sec-head">
              <h2>工单分布</h2>
              <SdTip
                label="统计口径"
                :text="`各项按本月新建工单计算，同一张可计入多项。统计时间 ${dateTime(report.statTime)}。`" />
            </div>
            <div class="distribution">
              <div v-for="row in rows" :key="row.key" class="drow">
                <span class="dname-cell">
                  <router-link
                    class="dname"
                    :to="drill(row.key)"
                    :data-testid="row.testid"
                    :data-value="row.testid ? row.count : undefined"
                    :data-pct="row.testid ? pct(row.pct) : undefined">
                    {{ row.name }}
                    <span class="sr">，{{ row.count }} 起，占 {{ pct(row.pct) }}%</span>
                  </router-link>
                  <SdTip
                    v-if="row.key === 'parts' && report.partsQty"
                    label="卖出配件"
                    :text="`收费配件 ${report.partsQty} 件`" />
                </span>
                <span class="bar" aria-hidden="true">
                  <i :style="{ transform: `scaleX(${Math.min(Math.max(row.pct, 0), 100) / 100})` }" />
                </span>
                <span class="right dcount num" aria-hidden="true">{{ row.count }}</span>
                <span class="right dpct num" aria-hidden="true">{{ pct(row.pct) }}%</span>
                <span class="chev"><ServiceIcon name="chevron-right" :size="14" /></span>
              </div>
            </div>
          </div>
        </section>

        <section class="panel repair" aria-labelledby="rep-h">
          <div class="sec-head">
            <div>
              <h2 id="rep-h">维修时间明细</h2>
              <SdTip
                label="维修时间口径"
                text="按修好月份统计，含上月创建的工单。每轮从签收到修好，取最后一次登记的时间，未修好和已作废的不算。" />
            </div>
            <span class="hint">
              共
              <span class="num">{{ report.repairDetails.length }}</span>
              条
            </span>
          </div>
          <table v-if="report.repairDetails.length" class="plain-table rounds">
            <caption class="sr">
              维修时间明细
            </caption>
            <thead>
              <tr>
                <th scope="col">工单号</th>
                <th scope="col">客户</th>
                <th scope="col">责任人</th>
                <th scope="col">签收时间</th>
                <th scope="col">修好时间</th>
                <th scope="col" class="right">维修时长</th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="x in report.repairDetails"
                :key="`${x.orderId}-${x.round}`"
                data-row
                :data-code="x.orderCode"
                @click="openOrder(x.orderId)">
                <td data-k="工单号">
                  <a class="num" href="#" @click.prevent.stop="openOrder(x.orderId)">{{ x.orderCode }}</a>
                  <span v-if="x.round > 1" class="hint">第 {{ x.round }} 轮</span>
                </td>
                <td data-k="客户">{{ x.customerName }}</td>
                <td data-k="责任人">{{ owners[x.orderId] }}</td>
                <td data-k="签收时间" class="num">{{ dateTime(x.receivedTime) }}</td>
                <td data-k="修好时间" class="num">{{ dateTime(x.repairedTime) }}</td>
                <td data-k="维修时长" class="right">
                  <span class="go">
                    <span>
                      <span class="num">{{ hours(x.hours) }}</span>
                      小时
                    </span>
                    <span class="chev"><ServiceIcon name="chevron-right" :size="14" /></span>
                  </span>
                </td>
              </tr>
            </tbody>
          </table>
          <p v-else class="empty pad">本月没有修好的返厂</p>
        </section>
      </template>
    </div>
    <SdFeedback />
  </div>
</template>
