import { ref } from "vue";
import { errorText } from "@/api/servicedesk";

/** 一次提交：防重复点击，失败原因就地显示 */
export function useAction() {
  const busy = ref(false);
  const error = ref("");
  async function run(task: () => Promise<unknown>) {
    if (busy.value) return false;
    busy.value = true;
    error.value = "";
    try {
      await task();
      return true;
    } catch (e) {
      error.value = errorText(e);
      return false;
    } finally {
      busy.value = false;
    }
  }
  return { busy, error, run };
}
