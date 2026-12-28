<script setup lang="ts">
import { computed, ref } from "vue";
import ServiceIcon from "./ServiceIcon.vue";
import { MAX_IMAGES } from "../utils/domain";
import { addImages } from "../utils/images";

const props = defineProps<{ images: string[]; kind?: string }>();
const input = ref<HTMLInputElement>();
const full = computed(() => props.images.length >= MAX_IMAGES);

async function onFiles(e: Event) {
  const el = e.target as HTMLInputElement;
  await addImages(props.images, el.files);
  el.value = "";
}
</script>

<template>
  <button
    type="button"
    class="btn"
    :class="kind"
    :aria-disabled="full || undefined"
    :aria-label="full ? `添加图片，最多 ${MAX_IMAGES} 张` : undefined"
    :title="full ? `最多 ${MAX_IMAGES} 张` : undefined"
    @click="!full && input.click()">
    <ServiceIcon name="image-plus" />
    <span>添加图片</span>
  </button>
  <input ref="input" type="file" accept="image/*" multiple hidden @change="onFiles" />
</template>
