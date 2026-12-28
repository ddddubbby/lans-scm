/** ERP 固定页头时，页面在 el-scrollbar 里滚动，否则是整页滚动 */
export const scroller = (): HTMLElement =>
  document.querySelector<HTMLElement>(".app-main .el-scrollbar__wrap") || document.documentElement;

/** 返回解绑函数 */
export function onScroll(handler: () => void) {
  const el = scroller();
  const target: HTMLElement | Window = el === document.documentElement ? window : el;
  target.addEventListener("scroll", handler, { passive: true });
  window.addEventListener("resize", handler, { passive: true });
  return () => {
    target.removeEventListener("scroll", handler);
    window.removeEventListener("resize", handler);
  };
}
