import {Download, Pause, Play} from 'lucide-react';
import type {SavedTake} from '../types/studio';
import {downloadWavBase64, formatDuration} from '../utils/audioUtils';

interface AudioPlayerBarProps {
  take: SavedTake;
  isPlaying: boolean;
  positionMs: number;
  durationMs: number;
  onTogglePlay: () => void;
}

export function AudioPlayerBar({
  take,
  isPlaying,
  positionMs,
  durationMs,
  onTogglePlay,
}: AudioPlayerBarProps) {
  const effectiveDuration = durationMs > 0 ? durationMs : take.durationMs;
  const progress =
    effectiveDuration > 0 ? Math.min(1, Math.max(0, positionMs / effectiveDuration)) : 0;

  const accentBg =
    take.mode === 'SIDE_ONLY'
      ? 'bg-blue-600'
      : take.mode === 'DUET_SCENE'
        ? 'bg-amber-500'
        : 'bg-[#FF5722]';
  const accentHex =
    take.mode === 'SIDE_ONLY' ? '#2563EB' : take.mode === 'DUET_SCENE' ? '#F59E0B' : '#FF5722';

  const safeFilename = take.title
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, '_')
    .replace(/^_|_$/g, '');

  return (
    <div className="rounded-xl border-2 border-zinc-900 bg-white p-4">
      <div className="flex items-center justify-between gap-4 mb-3">
        <div className="min-w-0">
          <h4 className="font-display text-sm font-bold text-zinc-900 truncate">{take.title}</h4>
          <p className="text-xs text-zinc-500 font-mono tabular-nums mt-0.5">
            {take.moodLabel} <span aria-hidden="true">·</span> {formatDuration(positionMs)} /{' '}
            {formatDuration(effectiveDuration)}
          </p>
        </div>

        <button
          type="button"
          onClick={() => downloadWavBase64(take.audioBase64, safeFilename || 'cartoon_voice')}
          className="inline-flex items-center gap-1.5 rounded-lg border border-zinc-300 bg-zinc-50 px-3 py-1.5 text-xs font-semibold text-zinc-800 hover:bg-zinc-100 transition-colors whitespace-nowrap shrink-0 cursor-pointer"
        >
          <Download className="w-3.5 h-3.5" />
          Export WAV
        </button>
      </div>

      <div className="flex items-center gap-3">
        <button
          type="button"
          onClick={onTogglePlay}
          aria-label={isPlaying ? 'Pause voice' : 'Play voice'}
          className={`w-11 h-11 rounded-full ${accentBg} text-white flex items-center justify-center shrink-0 hover:opacity-90 transition-opacity cursor-pointer`}
        >
          {isPlaying ? <Pause className="w-5 h-5" /> : <Play className="w-5 h-5 ml-0.5" />}
        </button>

        <div
          onClick={onTogglePlay}
          role="button"
          tabIndex={0}
          onKeyDown={(e) => {
            if (e.key === 'Enter' || e.key === ' ') {
              e.preventDefault();
              onTogglePlay();
            }
          }}
          aria-label="Toggle audio playback"
          className="flex-1 flex items-center gap-[3px] h-10 cursor-pointer"
        >
          {take.waveform.map((amp, idx) => {
            const played = progress > 0 && idx / take.waveform.length <= progress;
            return (
              <span
                key={idx}
                className="flex-1 rounded-[2px] transition-colors"
                style={{
                  height: `${Math.round(Math.max(0.16, amp) * 34)}px`,
                  backgroundColor: played ? accentHex : '#D6D3C9',
                }}
              />
            );
          })}
        </div>
      </div>
    </div>
  );
}
