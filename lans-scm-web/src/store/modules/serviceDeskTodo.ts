/** 服务工单菜单上的待办数。只有菜单里渲染出「服务工单」的用户才会请求 */
import { defineStore } from "pinia";
import { store } from "@/store";
import { useUserStoreHook } from "@/store/modules/user";
import { serviceOrderApi } from "@/api/servicedesk";

let inflight: Promise<void> | null = null;
let generation = 0;
let watchingUser = false;

export const useServiceDeskTodoStore = defineStore({
  id: "service-desk-todo",
  state: () => ({ count: 0, ownerUid: null as number | null }),
  actions: {
    reset() {
      generation++;
      inflight = null;
      this.count = 0;
      this.ownerUid = null;
    },
    /** 菜单渲染时调用：同一用户只取一次 */
    ensure() {
      if (!watchingUser) {
        watchingUser = true;
        useUserStoreHook().$onAction(({ name }) => {
          if (name === "logOut" || name === "loginByUsername") this.reset();
        }, true);
      }
      if (this.ownerUid === useUserStoreHook().uid) return inflight;
      return this.refresh();
    },
    /** 建单、派发、关闭之后调用 */
    refresh() {
      const uid = useUserStoreHook().uid;
      if (this.ownerUid !== uid) this.count = 0;
      this.ownerUid = uid;
      const mine = ++generation;
      inflight = serviceOrderApi
        .todoCount()
        .then(count => {
          if (mine === generation) this.count = count;
        })
        // 菜单角标取不到就不显示，不打扰用户
        .catch(() => {})
        .finally(() => {
          if (mine === generation) inflight = null;
        });
      return inflight;
    }
  }
});

export function useServiceDeskTodoStoreHook() {
  return useServiceDeskTodoStore(store);
}
