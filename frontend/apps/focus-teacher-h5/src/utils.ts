export interface DimDef {
  key: 'scoreAttention' | 'scoreEmotion' | 'scorePeer' | 'scoreTask' | 'scoreRule';
  label: string;
  short: string;
  hint: string;
}

/** 课堂快评五维（PRD F18.2：注意力维持、情绪稳定、同伴互动、任务完成、支持策略使用）。 */
export const DIMS: DimDef[] = [
  { key: 'scoreAttention', label: '注意力维持', short: '注意力', hint: '专注与任务维持' },
  { key: 'scoreEmotion', label: '情绪稳定', short: '情绪', hint: '情绪调节与稳定' },
  { key: 'scorePeer', label: '同伴互动', short: '同伴', hint: '同伴交流与合作' },
  { key: 'scoreTask', label: '任务完成', short: '任务', hint: '任务理解与完成' },
  { key: 'scoreRule', label: '支持策略使用', short: '策略', hint: '视觉 / 强化等策略使用' },
];

export const SCENES = [
  { value: '1', label: '课堂' },
  { value: '2', label: '课间' },
  { value: '3', label: '活动' },
];

export function sceneValue(v: unknown): string {
  const s = String(v ?? '').trim();
  if (s === '2' || s === '课间') return '2';
  if (s === '3' || s === '活动' || s === '户外') return '3';
  return '1';
}

export function sceneLabel(v: unknown): string {
  const val = sceneValue(v);
  return SCENES.find((s) => s.value === val)?.label || '课堂';
}

export const BEHAVIOR_TAGS = ['举手', '专注', '离座', '同伴互动', '情绪波动', '任务启动困难', '需要提示'];

export const TEMPLATE_CATEGORIES: Record<string, string> = {
  '1': '视觉支持',
  '2': '任务分解',
  '3': '社交故事',
  '4': '代币强化',
  '5': '感统调节',
  '6': '沟通支持',
};

export function templateCategoryLabel(c: unknown): string {
  const key = String(c ?? '').trim();
  return TEMPLATE_CATEGORIES[key] || key || '通用策略';
}

export const STRATEGY_SOURCES: Record<string, string> = {
  '1': 'IEP 目标生成',
  '2': '模板生成',
  '3': 'AI 草稿',
  '4': '手工创建',
};

export function strategySourceLabel(v: unknown): string {
  return STRATEGY_SOURCES[String(v ?? '')] || '策略卡';
}

export function observationStatusLabel(status: unknown): string {
  const s = String(status ?? '');
  if (s === '3') return '已复核';
  if (s === '2') return '已停止接收';
  return '已提交';
}

export function observationStatusTone(status: unknown): 'ok' | 'warn' | 'muted' {
  const s = String(status ?? '');
  if (s === '3') return 'ok';
  if (s === '2') return 'warn';
  return 'muted';
}

export function noticeTypeLabel(type: unknown): string {
  const s = String(type ?? '');
  if (s === '1') return '通知';
  if (s === '2') return '公告';
  return '消息';
}

export function roleLabel(role: string): string {
  const map: Record<string, string> = {
    focus_teacher: '融合教育教师',
    focus_resource_teacher: '资源教师',
    focus_class_teacher: '随班就读班主任',
    focus_itinerant_teacher: '巡回指导教师',
  };
  return map[role] || role;
}

export function parseJson<T>(raw: unknown, fallback: T): T {
  if (raw === null || raw === undefined || raw === '') return fallback;
  if (typeof raw !== 'string') return raw as T;
  try {
    return JSON.parse(raw) as T;
  } catch {
    return fallback;
  }
}

export function pad2(n: number): string {
  return String(n).padStart(2, '0');
}

export function nowDateTime(): string {
  const d = new Date();
  return `${d.getFullYear()}-${pad2(d.getMonth() + 1)}-${pad2(d.getDate())} ${pad2(d.getHours())}:${pad2(d.getMinutes())}:${pad2(d.getSeconds())}`;
}

export function toDateTimeLocal(d = new Date()): string {
  return `${d.getFullYear()}-${pad2(d.getMonth() + 1)}-${pad2(d.getDate())}T${pad2(d.getHours())}:${pad2(d.getMinutes())}`;
}

export function dateTimeLocalToApi(v: string): string {
  if (!v) return nowDateTime();
  const normalized = v.replace('T', ' ');
  return normalized.length === 16 ? `${normalized}:00` : normalized;
}

export function todayStr(): string {
  const d = new Date();
  return `${d.getFullYear()}-${pad2(d.getMonth() + 1)}-${pad2(d.getDate())}`;
}

export function shortDate(v: unknown): string {
  const s = String(v ?? '');
  if (!s) return '—';
  const m = s.match(/^(\d{4})-(\d{2})-(\d{2})[ T]?(\d{2}:\d{2})?/);
  if (!m) return s;
  const [, y, mo, d, hm] = m;
  return `${Number(mo)}月${Number(d)}日${hm ? ` ${hm}` : ''}${y !== String(new Date().getFullYear()) ? ` · ${y}` : ''}`;
}

export function shortTime(v: unknown): string {
  const s = String(v ?? '');
  const m = s.match(/[ T](\d{2}:\d{2})/);
  return m ? m[1] : s;
}

export function dayLabel(dateStr: unknown): string {
  const s = String(dateStr ?? '').slice(0, 10);
  if (!s) return '';
  const today = todayStr();
  if (s === today) return '今天';
  const tomorrow = new Date();
  tomorrow.setDate(tomorrow.getDate() + 1);
  const tm = `${tomorrow.getFullYear()}-${pad2(tomorrow.getMonth() + 1)}-${pad2(tomorrow.getDate())}`;
  if (s === tm) return '明天';
  const yesterday = new Date();
  yesterday.setDate(yesterday.getDate() - 1);
  const ym = `${yesterday.getFullYear()}-${pad2(yesterday.getMonth() + 1)}-${pad2(yesterday.getDate())}`;
  if (s === ym) return '昨天';
  const parts = s.split('-');
  return parts.length === 3 ? `${Number(parts[1])}月${Number(parts[2])}日` : s;
}

/** 隐藏 iframe 打印：用于工具包与巡回指导记录单，避免弹窗拦截。 */
export function printSheet(title: string, bodyHtml: string) {
  const old = document.getElementById('teacher-print-frame');
  if (old) old.remove();
  const frame = document.createElement('iframe');
  frame.id = 'teacher-print-frame';
  frame.style.position = 'fixed';
  frame.style.right = '0';
  frame.style.bottom = '0';
  frame.style.width = '0';
  frame.style.height = '0';
  frame.style.border = '0';
  document.body.appendChild(frame);
  const doc = frame.contentWindow?.document;
  if (!doc) return;
  doc.open();
  doc.write(`<!doctype html><html lang="zh-CN"><head><meta charset="utf-8" /><title>${escapeHtml(title)}</title>
  <style>
    body { font-family: -apple-system, BlinkMacSystemFont, "PingFang SC", "Microsoft YaHei", sans-serif; color: #211d29; padding: 28px 32px; line-height: 1.7; }
    h1 { margin: 0 0 4px; font-size: 22px; }
    .meta { margin: 0 0 18px; font-size: 12px; color: #5c708e; }
    h2 { margin: 18px 0 6px; font-size: 15px; color: #6725e8; }
    p { margin: 0 0 8px; font-size: 13px; white-space: pre-wrap; }
    ul { margin: 4px 0 10px; padding-left: 20px; font-size: 13px; }
    .tag { display: inline-block; padding: 2px 8px; margin: 0 6px 6px 0; font-size: 12px; background: #efe7ff; color: #5b3bd0; border-radius: 999px; }
    .box { padding: 10px 12px; margin: 6px 0 10px; font-size: 13px; background: #f8f7fa; border: 1px solid #ede7f5; border-radius: 10px; white-space: pre-wrap; }
    .foot { margin-top: 24px; padding-top: 10px; font-size: 11px; color: #898493; border-top: 1px solid #ede7f5; }
  </style></head><body>${bodyHtml}<div class="foot">AI-IEP 融合教育支持 · 教师端生成 · 打印时间 ${escapeHtml(nowDateTime())}</div></body></html>`);
  doc.close();
  const win = frame.contentWindow;
  setTimeout(() => {
    try {
      win?.focus();
      win?.print();
    } catch {
      // 忽略打印异常
    }
  }, 120);
}

export function escapeHtml(v: unknown): string {
  return String(v ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}