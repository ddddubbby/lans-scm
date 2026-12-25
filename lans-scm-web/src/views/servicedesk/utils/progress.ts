/** 寄件期限的日期条、返厂进度的节点轨：只算数据，模板在组件里 */
import type { ReturnNode, ServiceOrder, ServiceRecord } from "@/api/servicedesk";
import { NODES, addDays, dateTime, dayDiff, dayOf, mdOf, nodeRecords, todayText } from "./domain";

const WEEKDAYS = ["日", "一", "二", "三", "四", "五", "六"];
const weekdayOf = (date: string) => new Date(`${date}T00:00:00Z`).getUTCDay();

/**
 * 条上放哪几天。两头相隔 6 天以内画连续 7 天：同一周就画这一周，跨周就把两头居中。
 * 更长时只画两头各两天，中间折叠成一格（null）
 */
export function stripDays(from: string, to: string): (string | null)[] {
  const span = dayDiff(from, to);
  if (span > 6) return [from, addDays(from, 1), null, addDays(to, -1), to];
  const monday = addDays(from, -((weekdayOf(from) + 6) % 7));
  const start = dayDiff(monday, to) <= 6 ? monday : addDays(from, -Math.floor((6 - span) / 2));
  return Array.from({ length: 7 }, (_, i) => addDays(start, i));
}

export function shipSummary(dueDate: string, shippedTime: string | null) {
  const days = dayDiff(dueDate, shippedTime || todayText());
  if (shippedTime) {
    if (days > 0) return { tone: "bad", text: `晚 ${days} 天寄出` };
    return { tone: "ok", text: days === 0 ? "按期寄出" : `提前 ${-days} 天寄出` };
  }
  if (days > 0) return { tone: "bad", text: `已超 ${days} 天` };
  return days === 0 ? { tone: "warn", text: "今天到期" } : { tone: "now", text: `还剩 ${-days} 天` };
}

export interface StripCell {
  key: string;
  gap: number | null;
  classes: string[];
  week: string;
  day: string;
  label: string;
}

export function dateStrip(dueDate: string, shippedTime: string | null): StripCell[] {
  const mark = shippedTime ? dayOf(shippedTime) : todayText();
  const [from, to] = dueDate < mark ? [dueDate, mark] : [mark, dueDate];
  const list = stripDays(from, to);
  return list.map((date, i) => {
    if (!date) return { key: "gap", gap: dayDiff(from, to) - 3, classes: ["gap", "in"], week: "", day: "", label: "" };
    const classes = [
      date >= from && date <= to ? "in" : "",
      date === from ? "from" : "",
      date === to ? "to" : "",
      date === dueDate ? "due" : "",
      date === mark ? "mark" : ""
    ].filter(Boolean);
    const newMonth = i > 0 && date.slice(0, 7) !== (list[i - 1] || list[i - 2]).slice(0, 7);
    return {
      key: date,
      gap: null,
      classes,
      week: newMonth ? `${Number(date.slice(5, 7))}月` : WEEKDAYS[weekdayOf(date)],
      day: String(Number(date.slice(8))),
      label: date === mark ? (shippedTime ? "寄出" : "今天") : date === dueDate ? "要求" : ""
    };
  });
}

export interface RailStep {
  node: ReturnNode;
  state: "todo" | "done" | "now" | "missed";
  current: boolean;
  days: string;
  back: number;
  date: string | null;
}

/** 返厂五步。跳过没登记的节点时，天数写在两个已登记节点的正中 */
export function returnRail(o: ServiceOrder, records: ServiceRecord[]): RailStep[] {
  const map = nodeRecords(records, o.returnRound);
  const current = NODES.indexOf(o.returnNode);
  const complete = o.returnNode === "SENT";
  const dates = NODES.map((n, i) => {
    if (i > current) return null;
    const r = map[n];
    if (r) return dateTime(r.occurTime || r.createTime);
    return i === current && o.returnNodeTime ? dateTime(o.returnNodeTime) : null;
  });
  let from = -1;
  return NODES.map((node, i) => {
    const state = i > current ? "todo" : i < current ? (dates[i] ? "done" : "missed") : complete ? "done" : "now";
    let days = "";
    let back = 0;
    if (dates[i]) {
      if (from >= 0) {
        const count = dayDiff(dates[from], dates[i]);
        days = count === 0 ? "当天" : `${count} 天`;
        back = i - from;
      }
      from = i;
    }
    return { node, state, current: i === current, days, back, date: dates[i] };
  });
}

export function returnSummary(o: ServiceOrder) {
  if (o.returnNode === "SENT") return { tone: "ok", text: "本轮已发走" };
  const stay = o.returnNodeTime ? dayDiff(o.returnNodeTime, todayText()) : 0;
  return { tone: "now", text: stay ? `已停留 ${stay} 天` : "停留不到 1 天" };
}

/** 当前轮已作废时，仍可回看最近一个完整办完且未作废的轮次 */
export function lastDoneRound(kind: "SHIP" | "RETURN", order: ServiceOrder, records: ServiceRecord[]): number | null {
  const current = kind === "SHIP" ? order.shipRound : order.returnRound;
  for (let round = current - 1; round >= 1; round--) {
    const same = records.filter(r => r.round === round);
    const voided = same.some(r => r.action === "VOID_ROUND" && (kind === "SHIP" ? !r.node : !!r.node));
    if (voided) continue;
    const done = kind === "SHIP" ? same.some(r => r.action === "SHIP") : same.some(r => r.node === "SENT");
    if (done) return round;
  }
  return null;
}
export { mdOf };
