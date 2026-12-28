/** 从处理记录里识别校准读数："校准前：…砝码…显示 X;校准后：…显示 Y" */
const GRAMS: Record<string, number> = { g: 1, kg: 1000, 斤: 500 };

export interface CalibrationSide {
  value: string;
  unit: string;
  diff: number;
}
export interface Calibration {
  std: { value: string; unit: string };
  before: CalibrationSide;
  after: CalibrationSide;
}

export function parseCalibration(text: string | null | undefined): Calibration | null {
  const m = String(text || "").match(/校准前[：:]([\s\S]*?)校准后[：:]([\s\S]*)/);
  if (!m) return null;
  const std = m[1].match(/(\d+(?:\.\d+)?)\s*(kg|g|斤)\s*砝码/i);
  const shown = /(?:显示|读数)\s*(?:为|是)?\s*(\d+(?:\.\d+)?)\s*(kg|g|斤)/i;
  const before = m[1].match(shown);
  const after = m[2].match(shown);
  if (!std || !before || !after) return null;
  const grams = (v: string, unit: string) => Number(v) * GRAMS[unit.toLowerCase()];
  const target = grams(std[1], std[2]);
  const side = (x: RegExpMatchArray) => ({
    value: x[1],
    unit: x[2],
    diff: Math.round((grams(x[1], x[2]) - target) * 1000) / 1000
  });
  return { std: { value: std[1], unit: std[2] }, before: side(before), after: side(after) };
}

export const diffText = (g: number) => (g === 0 ? "偏差 0 g" : `${g > 0 ? "偏大" : "偏小"} ${Math.abs(g)} g`);

/* 读数块已经表达的校准句子去掉，只留下其余句子；有拆不干净的句子时返回 null,显示原文 */
const CAL_WORDS = /砝码|标准|同一|显示|读数|测量|结果|数值|为|是|的|和|与|一个|该|台秤|秤/g;

export function calibrationRest(text: string): string | null {
  const c = parseCalibration(text);
  if (!c) return null;
  const norm = (v: string) => v.replace(/\s+/g, "").toLowerCase();
  const tokens = (s: { value: string; unit: string }) => [norm(`${s.value}${s.unit}`)];
  const before = tokens(c.before);
  const after = tokens(c.after);
  const std = tokens(c.std);
  const diffs = [c.before, c.after].flatMap(s => {
    const abs = norm(`偏差${Math.abs(s.diff)}g`);
    return s.diff === 0 ? [abs, norm(diffText(s.diff))] : [abs, norm(diffText(s.diff))];
  });
  const sentences = text.match(/[^。！？!?\n]+[。！？!?]?/g) || [];
  const left: string[] = [];
  let seenBefore = false;
  let seenAfter = false;
  for (const raw of sentences) {
    const s = raw.trim();
    if (!s) continue;
    const isBefore = /^校准前[：:]/.test(s);
    const isAfter = /^校准后[：:]/.test(s);
    if (!isBefore && !isAfter) {
      left.push(s);
      continue;
    }
    if (isBefore ? seenBefore : seenAfter) return null;
    if (isBefore) seenBefore = true;
    else seenAfter = true;
    let rest = norm(s).replace(/^校准(前|后)[：:]/, "");
    if (!(isBefore ? before : after).some(t => rest.includes(t))) return null;
    /* 长的先去掉，免得 "10kg" 把 "10.10kg" 拆成 "10." */
    [...new Set([...std, ...before, ...after, ...diffs])]
      .sort((a, b) => b.length - a.length)
      .forEach(t => (rest = rest.split(t).join("")));
    rest = rest.replace(CAL_WORDS, "").replace(/[，,。.：:；;、！!？?\s]/g, "");
    if (rest) return null;
  }
  return seenBefore && seenAfter ? left.join("") : null;
}

export const CALIBRATION_TEMPLATE = "校准前：__kg 砝码显示 __kg，偏差 __g。处理：重新标定。校准后：同一砝码显示 __kg。";
