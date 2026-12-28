/** 上传前压缩：长边不超过 1600px,JPEG 不超过 500KB(技术设计 §5) */
const MAX_EDGE = 1600;
const MAX_BYTES = 500 * 1024;

const bytesOf = (dataUrl: string) => Math.floor(((dataUrl.length - dataUrl.indexOf(",") - 1) * 3) / 4);

export function compressImage(file: File): Promise<string> {
  return new Promise((resolve, reject) => {
    const url = URL.createObjectURL(file);
    const img = new Image();
    img.onload = () => {
      let edge = MAX_EDGE;
      let quality = 0.85;
      let out = "";
      for (let i = 0; i < 10; i++) {
        const scale = Math.min(1, edge / Math.max(img.width, img.height));
        const canvas = document.createElement("canvas");
        canvas.width = Math.max(1, Math.round(img.width * scale));
        canvas.height = Math.max(1, Math.round(img.height * scale));
        const ctx = canvas.getContext("2d");
        // JPEG 没有透明通道，先铺底色
        ctx.fillStyle = "#F8FBFE";
        ctx.fillRect(0, 0, canvas.width, canvas.height);
        ctx.drawImage(img, 0, 0, canvas.width, canvas.height);
        out = canvas.toDataURL("image/jpeg", quality);
        if (bytesOf(out) <= MAX_BYTES) break;
        if (quality > 0.6) quality -= 0.1;
        else edge = Math.round(edge * 0.82);
      }
      URL.revokeObjectURL(url);
      if (bytesOf(out) > MAX_BYTES) reject(new Error("too large"));
      else resolve(out);
    };
    img.onerror = () => {
      URL.revokeObjectURL(url);
      reject(new Error("decode failed"));
    };
    img.src = url;
  });
}
