<script setup lang="ts">
import { ref } from "vue";
import SdModal from "./SdModal.vue";
import ServiceIcon from "./ServiceIcon.vue";

const props = defineProps<{ images: string[]; removable?: boolean }>();
const emit = defineEmits<{ remove: [index: number] }>();
const at = ref<number | null>(null);
const step = (d: number) => (at.value = (at.value + d + props.images.length) % props.images.length);
</script>

<template>
  <ul v-if="images.length" class="thumbs">
    <li v-for="(src, i) in images" :key="i">
      <button type="button" class="thumb" :aria-label="`查看第 ${i + 1} 张图片`" @click="at = i">
        <img :src="src" alt="" width="128" height="96" />
      </button>
      <button
        v-if="removable"
        type="button"
        class="thumb-x"
        :aria-label="`移除第 ${i + 1} 张图片`"
        @click="emit('remove', i)">
        <ServiceIcon name="x" />
      </button>
    </li>
  </ul>
  <SdModal
    v-if="at !== null && images[at]"
    :title="`图片 ${at + 1} / ${images.length}`"
    kind="lightbox"
    @close="at = null"
    @keydown.left="step(-1)"
    @keydown.right="step(1)">
    <img :src="images[at]" :alt="`第 ${at + 1} 张图片`" />
    <template #foot="{ close }">
      <button v-if="images.length > 1" type="button" class="btn" @click="step(-1)">上一张</button>
      <button type="button" class="btn" data-autofocus @click="close">返回</button>
      <button v-if="images.length > 1" type="button" class="btn" @click="step(1)">下一张</button>
    </template>
  </SdModal>
</template>
