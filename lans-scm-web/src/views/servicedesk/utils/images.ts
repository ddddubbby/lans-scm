import { toast } from "./feedback";
import { MAX_IMAGES } from "./domain";
import { compressImage } from "./imageCompress";

/** 把选中或粘贴的文件压缩后追加到列表里 */
export async function addImages(list: string[], files: ArrayLike<File>) {
  const all = Array.from(files);
  const images = all.filter(f => f.type.startsWith("image/"));
  if (all.length && !images.length) return toast("只能添加图片", "bad");
  if (images.length > MAX_IMAGES - list.length) toast(`最多 ${MAX_IMAGES} 张`, "bad");
  for (const file of images) {
    if (list.length >= MAX_IMAGES) break;
    try {
      const data = await compressImage(file);
      if (list.length < MAX_IMAGES) list.push(data);
    } catch {
      toast("这张图片打不开或太大，换一张再试", "bad");
    }
  }
}

export function pastedImages(event: ClipboardEvent) {
  return Array.from(event.clipboardData?.files || []).filter(f => f.type.startsWith("image/"));
}
