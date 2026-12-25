<script setup lang="ts">
/** 每个页面放一个：轻提示和确认框 */
import SdModal from "./SdModal.vue";
import ServiceIcon from "./ServiceIcon.vue";
import { confirmState, currentToast } from "../utils/feedback";

const ICON = { ok: "check", bad: "circle-alert", info: "info" };
</script>

<template>
  <Teleport to="body">
    <div class="sd-scope">
      <div class="sd-toasts" role="status" aria-live="polite">
        <div v-if="currentToast" :key="currentToast.id" class="toast" :class="currentToast.tone" data-testid="toast">
          <span class="toast-ico"><ServiceIcon :name="ICON[currentToast.tone]" /></span>
          <span>{{ currentToast.text }}</span>
        </div>
      </div>
    </div>
  </Teleport>
  <SdModal v-if="confirmState" :title="confirmState.title" kind="small" @close="confirmState.resolve(false)">
    <p v-if="confirmState.text" class="confirm-text">{{ confirmState.text }}</p>
    <template #foot>
      <button type="button" class="btn" data-autofocus @click="confirmState.resolve(false)">
        {{ confirmState.cancelText }}
      </button>
      <button
        type="button"
        class="btn"
        :class="confirmState.tone === 'primary' ? 'primary' : 'danger'"
        data-testid="confirm-ok"
        @click="confirmState.resolve(true)">
        {{ confirmState.okText }}
      </button>
    </template>
  </SdModal>
</template>
