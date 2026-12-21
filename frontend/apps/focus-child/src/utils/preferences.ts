const SPEECH_KEY = 'aiep_child_speech_enabled';
const MOTION_KEY = 'aiep_child_motion_enabled';
const VOLUME_KEY = 'aiep_child_speech_volume';

function readBoolean(key: string, fallback: boolean): boolean {
  try {
    const raw = localStorage.getItem(key);
    if (raw === null) return fallback;
    return raw === '1' || raw === 'true';
  } catch {
    return fallback;
  }
}

function writeBoolean(key: string, value: boolean): void {
  try {
    localStorage.setItem(key, value ? '1' : '0');
  } catch {
    // ignore
  }
}

/** 朗读开关（默认开启，无网络时静默降级） */
export function isSpeechEnabled(): boolean {
  return readBoolean(SPEECH_KEY, true);
}

export function setSpeechEnabled(enabled: boolean): void {
  writeBoolean(SPEECH_KEY, enabled);
}

/** 动效开关（关闭时给根节点加 data-reduce-motion，停用云朵与过渡动效） */
export function isMotionEnabled(): boolean {
  return readBoolean(MOTION_KEY, true);
}

export function setMotionEnabled(enabled: boolean): void {
  writeBoolean(MOTION_KEY, enabled);
  applyMotionPreference();
}

export function getSpeechVolume(): number {
  try {
    const raw = Number.parseFloat(localStorage.getItem(VOLUME_KEY) ?? '0.8');
    if (Number.isNaN(raw)) return 0.8;
    return Math.min(1, Math.max(0, raw));
  } catch {
    return 0.8;
  }
}

export function setSpeechVolume(volume: number): void {
  try {
    const clamped = Math.min(1, Math.max(0, volume));
    localStorage.setItem(VOLUME_KEY, String(clamped));
  } catch {
    // ignore
  }
}

export function applyMotionPreference(): void {
  if (typeof document === 'undefined') return;
  if (isMotionEnabled()) {
    delete document.documentElement.dataset.reduceMotion;
  } else {
    document.documentElement.dataset.reduceMotion = 'true';
  }
}
