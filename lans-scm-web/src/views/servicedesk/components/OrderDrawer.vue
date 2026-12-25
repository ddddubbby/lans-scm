<script setup lang="ts">
/** 新建工单和修改基本信息共用一张表单 */
import { computed, onUnmounted, reactive, ref, watch } from "vue";
import { useRouter } from "vue-router";
import SdModal from "./SdModal.vue";
import ServiceIcon from "./ServiceIcon.vue";
import FormError from "./FormError.vue";
import Thumbs from "./Thumbs.vue";
import AddImageButton from "./AddImageButton.vue";
import CustomerCombobox from "./CustomerCombobox.vue";
import {
  errorText,
  serviceOrderApi,
  type CustomerOption,
  type OrderDetail,
  type OrderForm,
  type SerialInfo,
  type ServiceOrder
} from "@/api/servicedesk";
import { TYPE_NAME } from "../utils/domain";
import { toast, useDirtySource } from "../utils/feedback";
import { addImages, pastedImages } from "../utils/images";

/** 传 order 就是修改 */
const props = defineProps<{ order?: ServiceOrder }>();
const emit = defineEmits<{
  close: [];
  created: [detail: OrderDetail, assign: boolean];
  saved: [detail: OrderDetail];
}>();
const router = useRouter();
const o = props.order;

const form = reactive<OrderForm>({
  id: o?.id,
  version: o?.version,
  customerId: o?.customerId || null,
  customerName: o?.customerName || "",
  linkman: o?.linkman || "",
  linkphone: o?.linkphone || "",
  serialCode: o?.serialCode || "",
  goodsName: o?.goodsName || "",
  serviceType: o?.serviceType || "",
  problem: o?.problem || "",
  images: o ? undefined : []
});
const start = JSON.stringify(form);
const sent = ref(false);
const isDirty = () => !sent.value && JSON.stringify(form) !== start;
useDirtySource(isDirty);

const errors = reactive<Record<string, string>>({});
for (const [field, key] of [
  ["customerName", "customer"],
  ["serviceType", "type"],
  ["problem", "problem"]
] as const)
  watch(
    () => form[field],
    () => delete errors[key]
  );
const busy = ref(false);
const root = ref<HTMLElement>();

/* 只覆盖自动带出的联系人、电话，手填的不动 */
const auto = { linkman: "", linkphone: "" };
function fill(key: "linkman" | "linkphone", value: string) {
  if (form[key] && form[key] !== auto[key]) return;
  form[key] = value;
  auto[key] = value;
}
/* 货品：新建时按匹配到的货品档案自动带出，切换机器号后清掉旧自动值；手填或已有值不动 */
let goodsManual = false;
let goodsAutoFilled = false;
function fillGoods(name: string | null | undefined) {
  const next = (name || "").trim();
  if (next) {
    if (!goodsManual && (form.goodsName.trim() === "" || goodsAutoFilled)) {
      form.goodsName = next;
      goodsAutoFilled = true;
    }
  } else if (goodsAutoFilled) {
    form.goodsName = "";
    goodsAutoFilled = false;
  }
}
function onGoodsInput() {
  goodsAutoFilled = false;
  goodsManual = true;
}
function typeCustomer(name: string) {
  form.customerName = name;
  if (form.customerId) {
    form.customerId = null;
    fill("linkman", "");
    fill("linkphone", "");
  }
}
function pickCustomer(c: CustomerOption) {
  form.customerId = c.id;
  form.customerName = c.name;
  fill("linkman", c.linkman || "");
  fill("linkphone", c.mobile || "");
  delete errors.customer;
}

/* 机器号：原始输入原样查货品和历史，后端会统一格式后保存 */
const serial = ref<SerialInfo | null>(null);
const serialLookupFailed = ref(false);
let resolvedFor = "";
let timer = 0;
let sequence = 0;
let lookupSession = 0;
let disposed = false;
let acknowledgedOpenKey = "";
let acknowledgedFailureRaw = "";
let inFlightSerialPromise: Promise<SerialInfo> | null = null;
let inFlightSerialRaw = "";

function openOrdersKey(openOrders: SerialInfo["openOrders"]) {
  return openOrders
    .map(x => x.id)
    .sort((a, b) => a - b)
    .join(",");
}
function requestSerial(raw: string): Promise<SerialInfo> {
  if (inFlightSerialPromise && inFlightSerialRaw === raw) return inFlightSerialPromise;
  const promise = serviceOrderApi.serialInfo(raw);
  inFlightSerialPromise = promise;
  inFlightSerialRaw = raw;
  const clear = () => {
    if (inFlightSerialPromise === promise) {
      inFlightSerialPromise = null;
      inFlightSerialRaw = "";
    }
  };
  promise.then(clear, clear);
  return promise;
}
function applySerialResult(raw: string, info: SerialInfo) {
  serial.value = info;
  resolvedFor = raw;
  serialLookupFailed.value = false;
  acknowledgedFailureRaw = "";
  acknowledgedOpenKey = info.openOrders.length ? openOrdersKey(info.openOrders) : "";
  fillGoods(info.goodsName);
}
function markLookupFailed() {
  serial.value = null;
  resolvedFor = "";
  serialLookupFailed.value = true;
  acknowledgedOpenKey = "";
}
async function lookupSerial() {
  const raw = form.serialCode.trim();
  const mine = ++sequence;
  if (!raw) {
    serial.value = null;
    resolvedFor = "";
    serialLookupFailed.value = false;
    acknowledgedOpenKey = "";
    return;
  }
  let info: SerialInfo;
  try {
    info = await requestSerial(raw);
  } catch {
    if (mine !== sequence || disposed) return;
    markLookupFailed();
    return;
  }
  if (mine !== sequence || disposed) return;
  applySerialResult(raw, info);
}
function lookupNow() {
  clearTimeout(timer);
  lookupSerial();
}
function retrySerialLookup() {
  acknowledgedFailureRaw = "";
  lookupNow();
}
watch(
  () => form.serialCode,
  () => {
    lookupSession++;
    sequence++;
    acknowledgedOpenKey = "";
    acknowledgedFailureRaw = "";
    serialLookupFailed.value = false;
    clearTimeout(timer);
    timer = window.setTimeout(lookupSerial, 300);
  }
);
if (form.serialCode) lookupSerial();
function closeDrawer() {
  disposed = true;
  lookupSession++;
  clearTimeout(timer);
  emit("close");
}
onUnmounted(() => {
  disposed = true;
  lookupSession++;
  clearTimeout(timer);
});
/* 新建时先等机器号查重结果：查重失败或看到新的未关闭工单先提示，确认后再点一次才提交 */
async function checkSerialBeforeCreate(): Promise<boolean> {
  const raw = form.serialCode.trim();
  if (!raw) return true;
  const acknowledgedBeforeClick = acknowledgedOpenKey;
  let info: SerialInfo | null = null;
  let failed = false;
  if (inFlightSerialPromise && inFlightSerialRaw === raw) {
    /* 正在刷新的查重结果必须等，不能用旧缓存绕过 */
    try {
      info = await inFlightSerialPromise;
    } catch {
      failed = true;
    }
  } else if (resolvedFor === raw && serial.value && !serialLookupFailed.value) {
    info = serial.value;
  } else {
    clearTimeout(timer);
    const mine = ++sequence;
    try {
      info = await requestSerial(raw);
    } catch {
      failed = true;
    }
    if (mine !== sequence) return false;
  }
  if (disposed || form.serialCode.trim() !== raw) return false;
  if (failed) {
    markLookupFailed();
    if (acknowledgedFailureRaw === raw) return true;
    acknowledgedFailureRaw = raw;
    return false;
  }
  if (!info) return true;
  applySerialResult(raw, info);
  const key = info.openOrders.length ? openOrdersKey(info.openOrders) : "";
  return !key || key === acknowledgedBeforeClick;
}

/* 修改时后端把本单也算进次数，提示里去掉 */
const history = computed(() => {
  if (!serial.value) return null;
  const self = !!o && o.serialCode === serial.value.serialCode;
  const count = serial.value.serviceCount - (self ? 1 : 0);
  const open = serial.value.openOrders.filter(x => x.id !== o?.id).sort((a, b) => b.code.localeCompare(a.code));
  return count > 0 ? { count, open } : null;
});

function validate() {
  for (const key of Object.keys(errors)) delete errors[key];
  if (!form.customerName.trim()) errors.customer = "填写客户名称。";
  if (!form.serviceType) errors.type = "选择服务类型。";
  if (!form.problem.trim()) errors.problem = "写下客户遇到的问题。";
  return !Object.keys(errors).length;
}
function focusError() {
  requestAnimationFrame(() => {
    const el =
      root.value?.querySelector<HTMLElement>('[aria-invalid="true"]') ||
      root.value?.querySelector<HTMLElement>('[data-testid="form-error"]');
    el?.focus();
    el?.scrollIntoView({ block: "nearest" });
  });
}

async function submit(assign = false) {
  if (busy.value) return;
  const mySession = lookupSession;
  busy.value = true;
  try {
    if (!o) {
      const canCreate = await checkSerialBeforeCreate();
      if (disposed || mySession !== lookupSession) return;
      if (!validate()) return focusError();
      if (!canCreate) return;
    } else if (!validate()) {
      return focusError();
    }
    const body: OrderForm = { ...form, serialCode: form.serialCode.trim() };
    if (o) {
      const result = await serviceOrderApi.updateInfo(body);
      if (disposed || mySession !== lookupSession) return;
      sent.value = true;
      if ("unchanged" in result) {
        toast("没有改动", "info");
        closeDrawer();
      } else {
        toast("基本信息已保存");
        emit("saved", result);
      }
    } else {
      const detail = await serviceOrderApi.create(body);
      if (disposed || mySession !== lookupSession) return;
      sent.value = true;
      toast(`工单 ${detail.order.code} 已创建`);
      emit("created", detail, assign);
    }
  } catch (e) {
    if (disposed || mySession !== lookupSession) return;
    errors.form = errorText(e);
    focusError();
  } finally {
    if (!disposed) busy.value = false;
  }
}

function openExisting(id: number) {
  router.push({ path: "/servicedesk/order", query: { id } });
}
function onPaste(e: ClipboardEvent) {
  const files = pastedImages(e);
  if (!files.length || o) return;
  e.preventDefault();
  addImages(form.images, files);
}
</script>

<template>
  <SdModal
    :title="o ? `修改基本信息 ${o.code}` : '新建工单'"
    kind="drawer"
    :dirty="isDirty"
    @close="closeDrawer"
    @paste="onPaste">
    <form ref="root" class="form" novalidate @submit.prevent="submit()">
      <fieldset class="group">
        <legend>客户与机器</legend>
        <CustomerCombobox
          :model-value="form.customerName"
          :error="errors.customer"
          @type="typeCustomer"
          @pick="pickCustomer" />
        <div class="grid2">
          <div class="field">
            <label for="f-linkman">联系人</label>
            <input id="f-linkman" v-model="form.linkman" type="text" data-testid="f-linkman" autocomplete="off" />
          </div>
          <div class="field">
            <label for="f-phone">电话</label>
            <input
              id="f-phone"
              v-model="form.linkphone"
              type="tel"
              class="num"
              data-testid="f-phone"
              autocomplete="off" />
          </div>
        </div>
        <div class="grid2">
          <div class="field">
            <label for="f-serial">机器号</label>
            <input
              id="f-serial"
              v-model="form.serialCode"
              type="text"
              class="num"
              data-testid="f-serial"
              autocomplete="off"
              @change="lookupNow" />
          </div>
          <div class="field">
            <label for="f-goods">货品</label>
            <input
              id="f-goods"
              v-model="form.goodsName"
              type="text"
              autocomplete="off"
              :disabled="!!serial?.serialProductId"
              @input="onGoodsInput" />
          </div>
        </div>
        <div data-testid="serial-hint" aria-live="polite">
          <div v-if="serialLookupFailed" class="serial-box no-open" role="alert">
            <div class="serial-head">
              <span class="serial-ico"><ServiceIcon name="triangle-alert" :size="14" /></span>
              <b>机器号查重失败，请重试或再次点击继续创建</b>
            </div>
            <div class="serial-retry">
              <button type="button" class="btn sm" data-testid="retry-serial" @click="retrySerialLookup">
                重试查重
              </button>
            </div>
          </div>
          <div v-else-if="history" class="serial-box" :class="{ 'no-open': !history.open.length }">
            <div class="serial-head">
              <span class="serial-ico"><ServiceIcon name="history" :size="14" /></span>
              <b>
                这台机器服务过 {{ history.count }} 次{{
                  history.open.length ? `，${history.open.length} 张未关闭` : ""
                }}
              </b>
            </div>
            <ul v-if="history.open.length">
              <li v-for="x in history.open" :key="x.id">
                <a href="#" @click.prevent="openExisting(x.id)">
                  <span class="num">{{ x.code }}</span>
                  <span>责任人 {{ x.assigneeName }}</span>
                  <span class="sr">打开工单</span>
                  <span class="chev"><ServiceIcon name="chevron-right" :size="14" /></span>
                </a>
              </li>
            </ul>
          </div>
        </div>
      </fieldset>
      <fieldset class="group">
        <legend>服务问题</legend>
        <div class="field">
          <label for="f-type" class="req">服务类型</label>
          <select
            id="f-type"
            v-model="form.serviceType"
            data-testid="f-type"
            aria-required="true"
            :aria-invalid="!!errors.type || undefined"
            :aria-describedby="errors.type ? 'f-type-err' : undefined">
            <option value="">请选择</option>
            <option v-for="(name, key) in TYPE_NAME" :key="key" :value="key">{{ name }}</option>
          </select>
          <FormError id="f-type-err" :message="errors.type" />
        </div>
        <div class="field">
          <label for="f-problem" class="req">问题</label>
          <textarea
            id="f-problem"
            v-model="form.problem"
            data-testid="f-problem"
            rows="4"
            maxlength="2000"
            aria-required="true"
            :aria-invalid="!!errors.problem || undefined"
            :aria-describedby="errors.problem ? 'f-problem-err' : undefined" />
          <FormError id="f-problem-err" :message="errors.problem" />
        </div>
      </fieldset>
      <template v-if="!o">
        <Thumbs :images="form.images" removable @remove="form.images.splice($event, 1)" />
        <div><AddImageButton :images="form.images" /></div>
      </template>
      <FormError :message="errors.form" />
    </form>
    <template #foot="{ close }">
      <button type="button" class="btn" @click="close">取消</button>
      <button v-if="o" type="button" class="btn primary" data-testid="info-submit" :disabled="busy" @click="submit()">
        保存修改
      </button>
      <template v-else>
        <button type="button" class="btn" data-testid="create-assign" :disabled="busy" @click="submit(true)">
          创建并派发
        </button>
        <button type="button" class="btn primary" data-testid="create-submit" :disabled="busy" @click="submit()">
          创建工单
        </button>
      </template>
    </template>
  </SdModal>
</template>
