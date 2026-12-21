import { getSpeechVolume, isSpeechEnabled } from '#/utils/preferences';

function getSynth(): null | SpeechSynthesis {
  if (typeof window === 'undefined' || !('speechSynthesis' in window)) {
    return null;
  }
  return window.speechSynthesis;
}

function pickChineseVoice(synth: SpeechSynthesis): null | SpeechSynthesisVoice {
  const voices = synth.getVoices();
  return (
    voices.find((voice) => voice.lang === 'zh-CN') ??
    voices.find((voice) => voice.lang.startsWith('zh')) ??
    null
  );
}

/** 朗读指导语；无 Web Speech API / 已关闭朗读 / 无网络时静默降级 */
export function speak(text: string): void {
  const synth = getSynth();
  if (!synth || !isSpeechEnabled() || !text.trim()) return;
  try {
    synth.cancel();
    const utterance = new SpeechSynthesisUtterance(text);
    utterance.lang = 'zh-CN';
    utterance.rate = 0.92;
    utterance.pitch = 1.05;
    utterance.volume = getSpeechVolume();
    const voice = pickChineseVoice(synth);
    if (voice) {
      utterance.voice = voice;
    }
    synth.speak(utterance);
  } catch {
    // 静默降级，不打断任务
  }
}

export function stopSpeaking(): void {
  try {
    getSynth()?.cancel();
  } catch {
    // ignore
  }
}
