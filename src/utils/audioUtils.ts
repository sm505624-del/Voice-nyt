export function base64ToUint8Array(base64: string): Uint8Array {
  const binary = atob(base64);
  const len = binary.length;
  const bytes = new Uint8Array(len);
  for (let i = 0; i < len; i++) {
    bytes[i] = binary.charCodeAt(i);
  }
  return bytes;
}

export function parseWavInfo(base64: string): {durationMs: number; waveform: number[]} {
  const bytes = base64ToUint8Array(base64);
  const barCount = 40;
  if (bytes.length <= 44) {
    return {durationMs: 0, waveform: Array.from({length: barCount}, () => 0.16)};
  }

  const view = new DataView(bytes.buffer, bytes.byteOffset, bytes.byteLength);
  const byteRate = view.getUint32(28, true) || 48000;
  const dataSize = Math.max(0, bytes.length - 44);
  const durationMs = Math.round((dataSize * 1000) / byteRate);

  const totalSamples = Math.floor(dataSize / 2);
  if (totalSamples <= 0) {
    return {durationMs, waveform: Array.from({length: barCount}, () => 0.16)};
  }

  const samplesPerBar = Math.max(1, Math.floor(totalSamples / barCount));
  const waveform: number[] = [];

  for (let b = 0; b < barCount; b++) {
    const start = b * samplesPerBar;
    const end = Math.min(totalSamples, (b + 1) * samplesPerBar);
    const step = Math.max(1, Math.floor((end - start) / 64));
    let sumSq = 0;
    let count = 0;
    for (let s = start; s < end; s += step) {
      const byteIdx = 44 + s * 2;
      if (byteIdx + 1 < bytes.length) {
        const sample = view.getInt16(byteIdx, true) / 32768;
        sumSq += sample * sample;
        count++;
      }
    }
    const rms = count > 0 ? Math.sqrt(sumSq / count) : 0;
    waveform.push(Math.min(1, Math.max(0.14, Number((rms * 3.3).toFixed(3)))));
  }

  return {durationMs, waveform};
}

export function downloadWavBase64(base64: string, filename: string): void {
  const bytes = base64ToUint8Array(base64);
  const buffer = bytes.buffer.slice(bytes.byteOffset, bytes.byteOffset + bytes.byteLength) as ArrayBuffer;
  const blob = new Blob([buffer], {type: 'audio/wav'});
  const url = URL.createObjectURL(blob);
  const anchor = document.createElement('a');
  anchor.href = url;
  anchor.download = filename.endsWith('.wav') ? filename : `${filename}.wav`;
  document.body.appendChild(anchor);
  anchor.click();
  document.body.removeChild(anchor);
  setTimeout(() => URL.revokeObjectURL(url), 1500);
}

export function formatDuration(ms: number): string {
  const totalSec = Math.max(0, Math.floor(ms / 1000));
  const min = Math.floor(totalSec / 60);
  const sec = totalSec % 60;
  return `${String(min).padStart(2, '0')}:${String(sec).padStart(2, '0')}`;
}
