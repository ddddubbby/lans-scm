/** 轻提示、确认框、未保存内容登记：模块级状态，由页面里的 SdToaster / SdConfirm 渲染 */
import { onBeforeUnmount, ref, shallowRef } from "vue";

export type ToastTone = "ok" | "bad" | "info";
export const currentToast = ref<{ id: number; text: string; tone: ToastTone } | null>(null);
let toastId = 0;
let toastTimer = 0;
export function toast(text: string, tone: ToastTone = "ok") {
  currentToast.value = { id: ++toastId, text, tone };
  clearTimeout(toastTimer);
  toastTimer = window.setTimeout(() => (currentToast.value = null), 4200);
}

export interface ConfirmOptions {
  title: string;
  okText: string;
  cancelText: string;
}
export const confirmState = shallowRef<(ConfirmOptions & { resolve: (ok: boolean) => void }) | null>(null);
export function ask(options: ConfirmOptions) {
  confirmState.value?.resolve(false);
  return new Promise<boolean>(resolve => {
    confirmState.value = {
      ...options,
      resolve: ok => {
        confirmState.value = null;
        resolve(ok);
      }
    };
  });
}
export const askDiscard = () => ask({ title: "放弃填写的内容？", okText: "放弃", cancelText: "继续填写" });

const dirtySources = new Set<() => boolean>();
export function useDirtySource(isDirty: () => boolean) {
  dirtySources.add(isDirty);
  onBeforeUnmount(() => dirtySources.delete(isDirty));
}
export const anyDirty = () => [...dirtySources].some(isDirty => isDirty());
export const confirmLeave = async () => !anyDirty() || askDiscard();

export async function copyText(text: string) {
  try {
    await navigator.clipboard.writeText(text);
  } catch {
    const area = document.createElement("textarea");
    area.value = text;
    document.body.appendChild(area);
    area.select();
    const ok = document.execCommand("copy");
    area.remove();
    if (!ok) return toast("复制失败，请手动选择", "bad");
  }
  toast(`已复制 ${text}`);
}
