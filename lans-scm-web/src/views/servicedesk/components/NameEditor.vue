<script setup lang="ts">
/** 设置页的行内改名：输入框、保存和取消、错误，状态由设置页提供 */
import { inject, onMounted, ref } from "vue";
import FormError from "./FormError.vue";

export interface EditorState {
  value: string;
  error: string;
  busy: boolean;
  save: () => void;
  cancel: () => void;
}
defineProps<{ label: string }>();
const editor = inject<EditorState>("sd-name-editor");
const input = ref<HTMLInputElement>();
onMounted(() => {
  input.value.focus();
  input.value.select();
});
</script>

<template>
  <form class="name-form" @submit.prevent="editor.save">
    <span class="name-edit">
      <input
        ref="input"
        v-model="editor.value"
        type="text"
        maxlength="20"
        :aria-label="label"
        :aria-invalid="!!editor.error || undefined"
        @keydown.esc.prevent="editor.cancel" />
    </span>
    <button type="submit" class="btn link" :disabled="editor.busy">保存名称</button>
    <button type="button" class="btn link plain" @click="editor.cancel">取消</button>
    <FormError :message="editor.error" />
  </form>
</template>

<style scoped>
.name-form {
  display: flex;
  flex: 1;
  flex-wrap: wrap;
  gap: 4px 16px;
  align-items: center;
}
</style>
