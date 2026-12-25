/** 手机端从侧栏导航进业务页后，壳层遮罩可能还盖在页面上；进页面时关掉它 */
import { useAppStoreHook } from "@/store/modules/app";

export function closeHostDrawer() {
  const app = useAppStoreHook();
  if (app.device === "mobile" && app.sidebar.opened) app.toggleSideBar(false, "resize");
}
