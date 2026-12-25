<script setup lang="ts">
import { computed, onMounted } from "vue";
import { useServiceDeskTodoStoreHook } from "@/store/modules/serviceDeskTodo";

const todo = useServiceDeskTodoStoreHook();
const text = computed(() => (todo.count > 99 ? "99+" : String(todo.count)));
onMounted(() => todo.ensure());
</script>

<template>
  <!-- 用 i 是为了避开侧栏给菜单行 span 定的高度 -->
  <i v-if="todo.count > 0" class="sd-menu-badge" data-testid="todo-badge">
    <span class="sr-only">我的待办 </span>{{ text }}
  </i>
</template>

<style scoped>
/* 绝对定位在菜单行右侧，不挤占标题宽度（双栏侧栏很窄） */
.sd-menu-badge {
  position: absolute;
  top: 50%;
  right: 12px;
  min-width: 16px;
  height: 16px;
  padding: 0 4px;
  border-radius: 4px;
  background: var(--el-color-primary);
  color: #f8fbfe;
  font-size: 12px;
  font-style: normal;
  font-variant-numeric: tabular-nums;
  line-height: 16px;
  text-align: center;
  transform: translateY(-50%);
}

.el-menu-item.is-active .sd-menu-badge {
  background: #f8fbfe;
  color: var(--el-color-primary);
}
</style>
