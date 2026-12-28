<script lang="ts">
export interface TreeHandlers {
  editing: { kind: "measure" | "tag"; id: number | "new"; parentId: number } | null;
  children: (parentId: number) => import("@/api/servicedesk").ServiceDict[];
  collapsed: Set<number>;
  toggle: (id: number) => void;
  add: (parentId: number) => void;
  rename: (item: import("@/api/servicedesk").ServiceDict) => void;
  setEnabled: (item: import("@/api/servicedesk").ServiceDict) => void;
}
</script>

<script setup lang="ts">
/** 问题标签树的一行和它的子标签，最多 3 级 */
import { computed, inject } from "vue";
import ServiceIcon from "./ServiceIcon.vue";
import NameEditor from "./NameEditor.vue";
import type { ServiceDict } from "@/api/servicedesk";
import { MAX_TAG_LEVEL } from "../utils/domain";

defineOptions({ name: "TagNode" });
const props = defineProps<{ tag: ServiceDict; level: number; parentOff: boolean }>();
const tree = inject<TreeHandlers>("sd-tag-tree");

const off = computed(() => !props.tag.enabled || props.parentOff);
const editing = computed(() => tree.editing?.kind === "tag" && tree.editing.id === props.tag.id);
const adding = computed(
  () => tree.editing?.kind === "tag" && tree.editing.id === "new" && tree.editing.parentId === props.tag.id
);
const kids = computed(() => tree.children(props.tag.id));
const hasKids = computed(() => kids.value.length > 0 || adding.value);
const closed = computed(() => hasKids.value && tree.collapsed.has(props.tag.id));
</script>

<template>
  <li :style="{ '--depth': level - 1 }">
    <div class="trow" :class="{ off, editing }">
      <span class="t-name">
        <button
          v-if="hasKids"
          type="button"
          class="twist"
          :aria-expanded="!closed"
          :aria-label="`${tag.name}的子标签`"
          @click="tree.toggle(tag.id)">
          <ServiceIcon :name="closed ? 'chevron-right' : 'chevron-down'" :size="14" />
        </button>
        <span v-else class="twist-gap" />
        <NameEditor v-if="editing" label="标签名称" />
        <span v-else>{{ tag.name }}</span>
        <span class="sr">，第 {{ level }} 级</span>
        <span v-if="off" class="tag">{{ parentOff && tag.enabled ? "随上级停用" : "停用" }}</span>
      </span>
      <span class="s-ops">
        <template v-if="!editing">
          <button
            v-if="level < MAX_TAG_LEVEL && !off"
            type="button"
            class="btn link"
            :aria-label="`给${tag.name}新增子标签`"
            @click="tree.add(tag.id)">
            新增子标签
          </button>
          <button type="button" class="btn link" :aria-label="`改名 ${tag.name}`" @click="tree.rename(tag)">
            改名
          </button>
          <button
            v-if="!(parentOff && tag.enabled)"
            type="button"
            class="btn link"
            :aria-label="`${tag.enabled ? '停用' : '启用'}${tag.name}`"
            @click="tree.setEnabled(tag)">
            {{ tag.enabled ? "停用" : "启用" }}
          </button>
        </template>
      </span>
    </div>
    <ul v-if="hasKids && !closed" :style="{ '--parent-depth': level - 1 }">
      <TagNode v-for="child in kids" :key="child.id" :tag="child" :level="level + 1" :parent-off="off" />
      <li v-if="adding" :style="{ '--depth': level }">
        <div class="trow editing">
          <span class="t-name">
            <span class="twist-gap" />
            <NameEditor label="新标签名称" />
          </span>
        </div>
      </li>
    </ul>
  </li>
</template>
