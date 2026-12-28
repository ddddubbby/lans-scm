<script lang="ts">
/** 记录写入后图片不会变，按记录缓存 */
const cache = new Map<number, string[]>();
</script>

<script setup lang="ts">
/** 进入视口才取图片 */
import { onBeforeUnmount, onMounted, ref } from "vue";
import Thumbs from "./Thumbs.vue";
import { errorText, serviceOrderApi } from "@/api/servicedesk";

const props = defineProps<{ recordId: number; count: number }>();
const images = ref<string[]>(cache.get(props.recordId) || []);
const failed = ref("");
const holder = ref<HTMLElement>();
let observer: IntersectionObserver;

async function load() {
  failed.value = "";
  try {
    images.value = await serviceOrderApi.recordImages(props.recordId);
    cache.set(props.recordId, images.value);
  } catch (e) {
    failed.value = errorText(e);
  }
}
onMounted(() => {
  if (images.value.length) return;
  observer = new IntersectionObserver(entries => {
    if (!entries.some(e => e.isIntersecting)) return;
    observer.disconnect();
    load();
  });
  observer.observe(holder.value);
});
onBeforeUnmount(() => observer?.disconnect());
</script>

<template>
  <div ref="holder" class="rec-images">
    <Thumbs v-if="images.length" :images="images" />
    <p v-else-if="failed" class="hint">
      图片没有取到，{{ failed }}
      <button type="button" class="btn link" @click="load">重试</button>
    </p>
    <ul v-else class="thumbs" :aria-label="`${count} 张图片，加载中`">
      <li v-for="i in count" :key="i"><span class="thumb loading bone" /></li>
    </ul>
  </div>
</template>
