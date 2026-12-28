<script setup lang="ts">
/** 服务设置：处理对策和问题标签。只停用不删除 */
import { computed, onBeforeUnmount, onMounted, provide, reactive, ref, watch } from "vue";
import { onBeforeRouteLeave } from "vue-router";
import "../styles";
import ServiceIcon from "../components/ServiceIcon.vue";
import SdTip from "../components/SdTip.vue";
import SdFeedback from "../components/SdFeedback.vue";
import PageState from "../components/PageState.vue";
import FormError from "../components/FormError.vue";
import NameEditor from "../components/NameEditor.vue";
import TagNode from "../components/TagNode.vue";
import AccessDenied from "../components/AccessDenied.vue";
import { errorText, isForbidden, serviceDictApi, type DictForm, type ServiceDict } from "@/api/servicedesk";
import { ask, toast, useDirtySource, confirmLeave, anyDirty, leavePromptOpen } from "../utils/feedback";
import { MAX_TAG_LEVEL } from "../utils/domain";
import { closeHostDrawer } from "../utils/closeHostDrawer";

defineOptions({ name: "ServiceSetting" });

const items = ref<ServiceDict[]>([]);
const loaded = ref(false);
const denied = ref(false);
const failed = ref("");
const actionError = ref("");
const measures = computed(() => items.value.filter(i => i.type === "MEASURE"));
const tags = computed(() => items.value.filter(i => i.type === "TAG"));
const childTags = (parentId: number) => tags.value.filter(t => t.parentId === parentId);

async function load() {
  failed.value = "";
  try {
    items.value = await serviceDictApi.list();
    loaded.value = true;
  } catch (e) {
    if (isForbidden(e)) denied.value = true;
    else failed.value = errorText(e);
  }
}

/* 改开关和启停也要带名称 */
const formOf = (i: ServiceDict): DictForm => ({
  id: i.id,
  type: i.type,
  parentId: i.parentId,
  name: i.name,
  needShip: i.needShip,
  needReturn: i.needReturn,
  enabled: i.enabled,
  sort: i.sort
});
const saving = ref(false);
async function save(form: DictForm, message: (saved: ServiceDict) => string) {
  if (saving.value) return;
  saving.value = true;
  actionError.value = "";
  try {
    const saved = await serviceDictApi.save(form);
    await load();
    toast(message(saved));
  } catch (e) {
    actionError.value = errorText(e);
  } finally {
    saving.value = false;
  }
}
const toggleFlag = (i: ServiceDict, key: "needShip" | "needReturn", label: string) =>
  save({ ...formOf(i), [key]: !i[key] }, s => `${s.name}：${label}已${s[key] ? "打开" : "关闭"}`);
/* 停用前确认：带上会一起停用的启用下级数量；启用不打断 */
function enabledDescendants(id: number): number {
  return childTags(id).reduce((n, c) => n + (c.enabled ? 1 : 0) + enabledDescendants(c.id), 0);
}
async function setEnabled(i: ServiceDict) {
  if (i.enabled) {
    const count = enabledDescendants(i.id);
    const ok = await ask({
      title: `停用“${i.name}”？`,
      text: count > 0 ? `${count} 个下级标签会一起停用，历史记录保留。` : "以后不能再选，历史记录保留。",
      okText: "停用",
      cancelText: "取消"
    });
    if (!ok) return;
  }
  save({ ...formOf(i), enabled: !i.enabled }, s => (s.enabled ? `已启用“${s.name}”` : `已停用“${s.name}”`));
}

/* ---------- 行内新增和改名：同一时间只编辑一处 ---------- */
const editing = ref<{ kind: "measure" | "tag"; id: number | "new"; parentId: number } | null>(null);
let original = "";
let opener: HTMLElement | null = null;
const newMeasure = reactive({ needShip: false, needReturn: false });
const editor = reactive({ value: "", error: "", busy: false, save: saveName, cancel: () => cancelName() });
watch(
  () => editor.value,
  () => (editor.error = "")
);
const editDirty = () =>
  !!editing.value &&
  (editor.value !== original ||
    (editing.value.kind === "measure" && editing.value.id === "new" && (newMeasure.needShip || newMeasure.needReturn)));
useDirtySource(editDirty);
provide("sd-name-editor", editor);

async function startEdit(next: { kind: "measure" | "tag"; id: number | "new"; parentId: number }, name = "") {
  if (editDirty() && !(await ask({ title: "放弃修改？", okText: "放弃", cancelText: "继续编辑" }))) return;
  opener = document.activeElement as HTMLElement;
  editor.value = original = name;
  editor.error = "";
  editing.value = next;
  if (next.kind === "measure" && next.id === "new") {
    newMeasure.needShip = false;
    newMeasure.needReturn = false;
  }
  if (next.kind === "tag" && next.parentId) collapsed.delete(next.parentId);
}
function endEdit() {
  editing.value = null;
  requestAnimationFrame(() => opener?.isConnected && opener.focus());
}
function cancelName() {
  endEdit();
}
function nextSort(kind: "measure" | "tag", parentId: number) {
  const siblings = kind === "measure" ? measures.value : childTags(parentId);
  return siblings.reduce((max, x) => Math.max(max, x.sort), 0) + 1;
}
async function saveName() {
  const target = editing.value;
  if (!target || editor.busy) return;
  const name = editor.value.trim();
  if (!name) {
    editor.error = "填写名称。";
    return;
  }
  const current = items.value.find(i => i.id === target.id);
  const form: DictForm = current
    ? { ...formOf(current), name }
    : target.kind === "measure"
      ? {
          type: "MEASURE",
          parentId: target.parentId,
          name,
          needShip: newMeasure.needShip,
          needReturn: newMeasure.needReturn,
          sort: nextSort("measure", 0)
        }
      : { type: "TAG", parentId: target.parentId, name, sort: nextSort("tag", target.parentId) };
  editor.busy = true;
  editor.error = "";
  try {
    const saved = await serviceDictApi.save(form);
    await load();
    toast(current ? `已改名为“${saved.name}”` : `已新增“${saved.name}”`);
    endEdit();
  } catch (e) {
    editor.error = errorText(e);
  } finally {
    editor.busy = false;
  }
}

const collapsed = reactive(new Set<number>());
provide("sd-tag-tree", {
  get editing() {
    return editing.value;
  },
  children: childTags,
  collapsed,
  toggle: (id: number) => (collapsed.has(id) ? collapsed.delete(id) : collapsed.add(id)),
  add: (parentId: number) => startEdit({ kind: "tag", id: "new", parentId }),
  rename: (i: ServiceDict) => startEdit({ kind: "tag", id: i.id, parentId: i.parentId }, i.name),
  setEnabled
});

onBeforeRouteLeave(confirmLeave);
function onBeforeUnload(e: BeforeUnloadEvent) {
  if (!anyDirty() || leavePromptOpen()) return;
  e.preventDefault();
  e.returnValue = "";
}
onMounted(() => {
  closeHostDrawer();
  load();
  window.addEventListener("beforeunload", onBeforeUnload);
});
onBeforeUnmount(() => window.removeEventListener("beforeunload", onBeforeUnload));
</script>

<template>
  <AccessDenied v-if="denied" title="没有服务设置权限" heading="服务设置" back-to-orders />
  <div v-else class="sd-root sd-scope">
    <div class="page page-settings">
      <div class="page-head">
        <h1>服务设置</h1>
      </div>
      <div v-if="failed" class="panel">
        <PageState title="设置没有加载出来" :text="failed" @retry="load" />
      </div>
      <div v-else-if="!loaded" class="panel" aria-busy="true">
        <p class="empty pad">加载中</p>
      </div>
      <template v-else>
        <FormError :message="actionError" />
        <div class="set-cols">
          <section class="panel" aria-labelledby="ms-h">
            <div class="set-head">
              <div>
                <h2 id="ms-h">对策</h2>
                <SdTip label="对策开关" text="开关决定选用对策后要办哪些物流，只影响以后选择此对策的工单。" />
              </div>
              <button type="button" class="btn outline" @click="startEdit({ kind: 'measure', id: 'new', parentId: 0 })">
                <ServiceIcon name="plus" />
                <span>新增对策</span>
              </button>
            </div>
            <div class="srow shead" aria-hidden="true">
              <span>对策名称</span>
              <span>我方寄配件</span>
              <span>客户返厂</span>
              <span>操作</span>
            </div>
            <ul class="measures">
              <li
                v-for="m in measures"
                :key="m.id"
                class="srow"
                :class="{ off: !m.enabled, editing: editing?.id === m.id }">
                <span v-if="editing?.kind === 'measure' && editing.id === m.id" class="s-name s-edit">
                  <NameEditor label="对策名称" />
                </span>
                <template v-else>
                  <span class="s-name">
                    {{ m.name }}
                    <span v-if="!m.enabled" class="tag">停用</span>
                  </span>
                  <span class="s-ship">
                    <span class="s-k">我方寄配件</span>
                    <button
                      type="button"
                      class="switch"
                      role="switch"
                      :aria-checked="m.needShip"
                      :aria-label="`${m.name}：我方寄配件`"
                      :disabled="saving"
                      @click="toggleFlag(m, 'needShip', '我方寄配件')">
                      <i />
                    </button>
                  </span>
                  <span class="s-ret">
                    <span class="s-k">客户返厂</span>
                    <button
                      type="button"
                      class="switch"
                      role="switch"
                      :aria-checked="m.needReturn"
                      :aria-label="`${m.name}：客户返厂`"
                      :disabled="saving"
                      @click="toggleFlag(m, 'needReturn', '客户返厂')">
                      <i />
                    </button>
                  </span>
                  <span class="s-ops">
                    <button
                      type="button"
                      class="btn link"
                      :aria-label="`改名 ${m.name}`"
                      @click="startEdit({ kind: 'measure', id: m.id, parentId: 0 }, m.name)">
                      改名
                    </button>
                    <button
                      type="button"
                      class="btn link"
                      :aria-label="`${m.enabled ? '停用' : '启用'}${m.name}`"
                      :disabled="saving"
                      @click="setEnabled(m)">
                      {{ m.enabled ? "停用" : "启用" }}
                    </button>
                  </span>
                </template>
              </li>
              <li v-if="editing?.kind === 'measure' && editing.id === 'new'" class="srow editing">
                <span class="s-name"><NameEditor label="新对策名称" /></span>
                <span class="s-ship">
                  <span class="s-k">我方寄配件</span>
                  <input
                    v-model="newMeasure.needShip"
                    type="checkbox"
                    data-testid="new-need-ship"
                    aria-label="新对策：我方寄配件" />
                </span>
                <span class="s-ret">
                  <span class="s-k">客户返厂</span>
                  <input
                    v-model="newMeasure.needReturn"
                    type="checkbox"
                    data-testid="new-need-return"
                    aria-label="新对策：客户返厂" />
                </span>
              </li>
            </ul>
          </section>

          <section class="panel" aria-labelledby="tg-h">
            <div class="set-head">
              <div>
                <h2 id="tg-h">问题标签</h2>
                <SdTip label="标签规则" :text="`最多 ${MAX_TAG_LEVEL} 级，同级不能重名。停用后保留历史记录。`" />
              </div>
              <button type="button" class="btn outline" @click="startEdit({ kind: 'tag', id: 'new', parentId: 0 })">
                <ServiceIcon name="plus" />
                <span>新增标签</span>
              </button>
            </div>
            <div class="thead-tree" aria-hidden="true">
              <span>标签名称</span>
              <span>操作</span>
            </div>
            <ul class="tree">
              <TagNode v-for="t in childTags(0)" :key="t.id" :tag="t" :level="1" :parent-off="false" />
              <li v-if="editing?.kind === 'tag' && editing.id === 'new' && !editing.parentId" :style="{ '--depth': 0 }">
                <div class="trow editing">
                  <span class="t-name">
                    <span class="twist-gap" />
                    <NameEditor label="新标签名称" />
                  </span>
                </div>
              </li>
            </ul>
          </section>
        </div>
      </template>
    </div>
    <SdFeedback />
  </div>
</template>
