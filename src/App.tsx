import {useCallback, useEffect, useRef, useState} from 'react';
import {
  ArrowLeftRight,
  Download,
  Loader2,
  Mic,
  Pause,
  Play,
  Plus,
  SlidersHorizontal,
  Sparkles,
  Trash2,
  Volume2,
  X,
} from 'lucide-react';
import {AudioPlayerBar} from './components/AudioPlayerBar';
import {CartoonCharacterSvg} from './components/CartoonCharacterSvg';
import {CharacterSettingsModal} from './components/CharacterSettingsModal';
import {
  CARTOON_MOODS,
  SAMPLE_PRESETS,
  VOCAL_TAGS,
  type CartoonMoodId,
  type CharacterConfig,
  type CharacterRole,
  type DialogueLine,
  type SamplePreset,
  type SavedTake,
  type StudioMode,
  type StudioTab,
} from './types/studio';
import {base64ToUint8Array, downloadWavBase64, formatDuration, parseWavInfo} from './utils/audioUtils';

const STORAGE_KEY = 'toondub_saved_takes_v1';

function createId(): string {
  return typeof crypto !== 'undefined' && crypto.randomUUID
    ? crypto.randomUUID()
    : `${Date.now()}_${Math.random().toString(36).slice(2, 9)}`;
}

export default function App() {
  const [activeTab, setActiveTab] = useState<StudioTab>('QUICK_VOICE');
  const [studioMode, setStudioMode] = useState<StudioMode>('MAIN_ONLY');
  const [selectedMood, setSelectedMood] = useState<CartoonMoodId>('STORYTIME_ROAST');

  const [singleText, setSingleText] = useState(SAMPLE_PRESETS[0].singleText);
  const [duetMainText, setDuetMainText] = useState(
    'Bhai kasam se bata raha hoon, aaj toh scene full tight ho gaya!',
  );
  const [duetSideText, setDuetSideText] = useState(
    '|Arey| kya hua bhai?! Tune phir se kuch kaand kar diya kya? <laugh>',
  );

  const [sceneTopic, setSceneTopic] = useState('');
  const [sceneLines, setSceneLines] = useState<DialogueLine[]>(() =>
    SAMPLE_PRESETS[0].dialogueLines.map((line) => ({...line, id: createId()})),
  );

  const [mainConfig, setMainConfig] = useState<CharacterConfig>({
    role: 'MAIN',
    displayName: 'Aarav',
    voiceName: 'Puck',
    speed: 1.06,
    pitch: 1.0,
  });

  const [sideConfig, setSideConfig] = useState<CharacterConfig>({
    role: 'SIDE',
    displayName: 'Chintu',
    voiceName: 'Fenrir',
    speed: 1.1,
    pitch: 1.14,
  });

  const [editingCharacter, setEditingCharacter] = useState<CharacterRole | null>(null);
  const [savedTakes, setSavedTakes] = useState<SavedTake[]>(() => {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      return raw ? (JSON.parse(raw) as SavedTake[]) : [];
    } catch {
      return [];
    }
  });
  const [activeTake, setActiveTake] = useState<SavedTake | null>(null);

  const [isGenerating, setIsGenerating] = useState(false);
  const [isEnhancing, setIsEnhancing] = useState(false);
  const [isWritingScene, setIsWritingScene] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [statusMsg, setStatusMsg] = useState<string | null>(null);

  // Playback & live Web Audio lip-sync state
  const [playingTakeId, setPlayingTakeId] = useState<string | null>(null);
  const [isPlaying, setIsPlaying] = useState(false);
  const [positionMs, setPositionMs] = useState(0);
  const [durationMs, setDurationMs] = useState(0);
  const [liveAmplitude, setLiveAmplitude] = useState(0);

  const audioCtxRef = useRef<AudioContext | null>(null);
  const sourceRef = useRef<AudioBufferSourceNode | null>(null);
  const rafRef = useRef<number | null>(null);

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(savedTakes.slice(0, 12)));
    } catch {
      // Ignore storage quota errors cleanly
    }
  }, [savedTakes]);

  const stopAudio = useCallback(() => {
    if (rafRef.current !== null) {
      cancelAnimationFrame(rafRef.current);
      rafRef.current = null;
    }
    if (sourceRef.current) {
      try {
        sourceRef.current.onended = null;
        sourceRef.current.stop();
        sourceRef.current.disconnect();
      } catch {
        // Ignore already stopped source
      }
      sourceRef.current = null;
    }
    setIsPlaying(false);
    setLiveAmplitude(0);
    setPositionMs(0);
  }, []);

  useEffect(() => {
    return () => {
      stopAudio();
      if (audioCtxRef.current) {
        void audioCtxRef.current.close();
      }
    };
  }, [stopAudio]);

  const playTake = useCallback(
    async (take: SavedTake) => {
      if (playingTakeId === take.id && isPlaying) {
        stopAudio();
        return;
      }

      stopAudio();
      setActiveTake(take);
      setPlayingTakeId(take.id);

      try {
        const AudioCtx =
          window.AudioContext ||
          (window as unknown as {webkitAudioContext: typeof AudioContext}).webkitAudioContext;
        if (!audioCtxRef.current) {
          audioCtxRef.current = new AudioCtx();
        }
        const ctx = audioCtxRef.current;
        if (ctx.state === 'suspended') {
          await ctx.resume();
        }

        const bytes = base64ToUint8Array(take.audioBase64);
        const arrayBuffer = bytes.buffer.slice(
          bytes.byteOffset,
          bytes.byteOffset + bytes.byteLength,
        ) as ArrayBuffer;
        const decodedBuffer = await ctx.decodeAudioData(arrayBuffer);

        const source = ctx.createBufferSource();
        source.buffer = decodedBuffer;
        source.playbackRate.value = take.speed;
        source.detune.value = Math.log2(Math.max(0.5, take.pitch)) * 1200;

        const analyser = ctx.createAnalyser();
        analyser.fftSize = 256;
        source.connect(analyser);
        analyser.connect(ctx.destination);

        const totalDurationMs = Math.round((decodedBuffer.duration * 1000) / take.speed);
        setDurationMs(totalDurationMs);
        setIsPlaying(true);

        const startTime = ctx.currentTime;
        const timeDomain = new Uint8Array(analyser.fftSize);

        source.onended = () => {
          if (rafRef.current !== null) {
            cancelAnimationFrame(rafRef.current);
            rafRef.current = null;
          }
          sourceRef.current = null;
          setIsPlaying(false);
          setLiveAmplitude(0);
          setPositionMs(0);
        };

        sourceRef.current = source;
        source.start(0);

        const tick = () => {
          if (!sourceRef.current) return;
          const elapsed = Math.min(totalDurationMs, Math.round((ctx.currentTime - startTime) * 1000));
          setPositionMs(elapsed);

          analyser.getByteTimeDomainData(timeDomain);
          let sumSq = 0;
          for (let i = 0; i < timeDomain.length; i++) {
            const norm = (timeDomain[i] - 128) / 128;
            sumSq += norm * norm;
          }
          const rms = Math.sqrt(sumSq / timeDomain.length);
          setLiveAmplitude(Math.min(1, rms * 3.8));

          rafRef.current = requestAnimationFrame(tick);
        };
        rafRef.current = requestAnimationFrame(tick);
      } catch (err) {
        setErrorMsg(err instanceof Error ? err.message : 'Audio playback failed.');
        stopAudio();
      }
    },
    [isPlaying, playingTakeId, stopAudio],
  );

  const saveAndPlayGeneratedAudio = async (params: {
    title: string;
    scriptText: string;
    mode: StudioMode;
    moodLabel: string;
    audioBase64: string;
    speed: number;
    pitch: number;
  }) => {
    const {durationMs: parsedDur, waveform} = parseWavInfo(params.audioBase64);
    const take: SavedTake = {
      id: createId(),
      title: params.title,
      scriptText: params.scriptText,
      mode: params.mode,
      moodLabel: params.moodLabel,
      audioBase64: params.audioBase64,
      durationMs: parsedDur,
      speed: params.speed,
      pitch: params.pitch,
      waveform,
      createdAt: Date.now(),
    };
    setSavedTakes((prev) => [take, ...prev]);
    setActiveTake(take);
    setStatusMsg('Cartoon voice ready and saved to Saved Clips.');
    await playTake(take);
  };

  const handleGenerateQuickVoice = async () => {
    if (isGenerating) return;
    setErrorMsg(null);
    setStatusMsg(null);
    setIsGenerating(true);

    try {
      const moodObj = CARTOON_MOODS.find((m) => m.id === selectedMood) ?? CARTOON_MOODS[0];

      if (studioMode === 'MAIN_ONLY' || studioMode === 'SIDE_ONLY') {
        const clean = singleText.trim();
        if (!clean) {
          throw new Error('Bolne ke liye text likho!');
        }
        const role: CharacterRole = studioMode === 'MAIN_ONLY' ? 'MAIN' : 'SIDE';
        const cfg = role === 'MAIN' ? mainConfig : sideConfig;

        const res = await fetch('/api/tts/single', {
          method: 'POST',
          headers: {'Content-Type': 'application/json'},
          body: JSON.stringify({
            text: clean,
            role,
            voiceName: cfg.voiceName,
            moodId: selectedMood,
          }),
        });
        const data = (await res.json()) as {audioBase64?: string; error?: string};
        if (!res.ok || !data.audioBase64) {
          throw new Error(data.error || 'Voice generation failed.');
        }

        await saveAndPlayGeneratedAudio({
          title: `${cfg.displayName} · ${moodObj.shortTag}`,
          scriptText: clean,
          mode: studioMode,
          moodLabel: moodObj.label,
          audioBase64: data.audioBase64,
          speed: cfg.speed,
          pitch: cfg.pitch,
        });
      } else {
        const mClean = duetMainText.trim();
        const sClean = duetSideText.trim();
        const lines: {speaker: CharacterRole; moodId: CartoonMoodId; text: string}[] = [];
        if (mClean) lines.push({speaker: 'MAIN', moodId: selectedMood, text: mClean});
        if (sClean) lines.push({speaker: 'SIDE', moodId: selectedMood, text: sClean});
        if (lines.length === 0) {
          throw new Error('Dono characters ka dialogue likho!');
        }

        const res = await fetch('/api/tts/dialogue', {
          method: 'POST',
          headers: {'Content-Type': 'application/json'},
          body: JSON.stringify({
            lines,
            mainCharacter: {name: mainConfig.displayName, voiceName: mainConfig.voiceName},
            sideCharacter: {name: sideConfig.displayName, voiceName: sideConfig.voiceName},
          }),
        });
        const data = (await res.json()) as {audioBase64?: string; error?: string};
        if (!res.ok || !data.audioBase64) {
          throw new Error(data.error || 'Duet voice generation failed.');
        }

        const preview = lines
          .map((l) => `${l.speaker === 'MAIN' ? mainConfig.displayName : sideConfig.displayName}: ${l.text}`)
          .join('\n');

        await saveAndPlayGeneratedAudio({
          title: `${mainConfig.displayName} & ${sideConfig.displayName} · Duet`,
          scriptText: preview,
          mode: 'DUET_SCENE',
          moodLabel: moodObj.label,
          audioBase64: data.audioBase64,
          speed: 1.05,
          pitch: 1.0,
        });
      }
    } catch (err) {
      setErrorMsg(err instanceof Error ? err.message : 'Voice generation failed.');
    } finally {
      setIsGenerating(false);
    }
  };

  const handleEnhanceText = async () => {
    if (isEnhancing || isGenerating) return;
    setErrorMsg(null);
    setStatusMsg(null);
    setIsEnhancing(true);

    try {
      const enhanceLine = async (text: string, role: CharacterRole) => {
        const res = await fetch('/api/script/enhance', {
          method: 'POST',
          headers: {'Content-Type': 'application/json'},
          body: JSON.stringify({text, role, moodId: selectedMood}),
        });
        const data = (await res.json()) as {text?: string; error?: string};
        if (!res.ok || !data.text) {
          throw new Error(data.error || 'Could not enhance text.');
        }
        return data.text;
      };

      if (studioMode === 'MAIN_ONLY' || studioMode === 'SIDE_ONLY') {
        if (!singleText.trim()) throw new Error('Pehle kuch text likho!');
        const rewritten = await enhanceLine(
          singleText,
          studioMode === 'MAIN_ONLY' ? 'MAIN' : 'SIDE',
        );
        setSingleText(rewritten);
      } else {
        if (!duetMainText.trim() && !duetSideText.trim()) {
          throw new Error('Main ya Side character ka text likho!');
        }
        const [newMain, newSide] = await Promise.all([
          duetMainText.trim() ? enhanceLine(duetMainText, 'MAIN') : Promise.resolve(''),
          duetSideText.trim() ? enhanceLine(duetSideText, 'SIDE') : Promise.resolve(''),
        ]);
        setDuetMainText(newMain);
        setDuetSideText(newSide);
      }
    } catch (err) {
      setErrorMsg(err instanceof Error ? err.message : 'Could not punch up dialogue.');
    } finally {
      setIsEnhancing(false);
    }
  };

  const handleWriteScene = async () => {
    if (isWritingScene || isGenerating) return;
    setErrorMsg(null);
    setStatusMsg(null);
    setIsWritingScene(true);

    try {
      const res = await fetch('/api/script/scene', {
        method: 'POST',
        headers: {'Content-Type': 'application/json'},
        body: JSON.stringify({topic: sceneTopic, moodId: selectedMood}),
      });
      const data = (await res.json()) as {
        lines?: {speaker: CharacterRole; moodId: CartoonMoodId; text: string}[];
        error?: string;
      };
      if (!res.ok || !data.lines) {
        throw new Error(data.error || 'Could not write comedy scene.');
      }
      setSceneLines(data.lines.map((l) => ({...l, id: createId()})));
      setStatusMsg('Funny 2-character script ready! Click Generate Full Scene Voice.');
    } catch (err) {
      setErrorMsg(err instanceof Error ? err.message : 'Scene script generation failed.');
    } finally {
      setIsWritingScene(false);
    }
  };

  const handleGenerateSceneVoice = async () => {
    if (isGenerating) return;
    const valid = sceneLines.filter((l) => l.text.trim().length > 0);
    if (valid.length === 0) {
      setErrorMsg('Scene mein kam se kam ek line likho!');
      return;
    }

    setErrorMsg(null);
    setStatusMsg(null);
    setIsGenerating(true);

    try {
      const res = await fetch('/api/tts/dialogue', {
        method: 'POST',
        headers: {'Content-Type': 'application/json'},
        body: JSON.stringify({
          lines: valid.map((l) => ({speaker: l.speaker, moodId: l.moodId, text: l.text})),
          mainCharacter: {name: mainConfig.displayName, voiceName: mainConfig.voiceName},
          sideCharacter: {name: sideConfig.displayName, voiceName: sideConfig.voiceName},
        }),
      });
      const data = (await res.json()) as {audioBase64?: string; error?: string};
      if (!res.ok || !data.audioBase64) {
        throw new Error(data.error || 'Scene voice generation failed.');
      }

      const moodObj = CARTOON_MOODS.find((m) => m.id === selectedMood) ?? CARTOON_MOODS[0];
      const preview = valid
        .map((l) => `${l.speaker === 'MAIN' ? mainConfig.displayName : sideConfig.displayName}: ${l.text}`)
        .join('\n');

      await saveAndPlayGeneratedAudio({
        title: `${mainConfig.displayName} & ${sideConfig.displayName} · Scene (${valid.length} lines)`,
        scriptText: preview,
        mode: 'DUET_SCENE',
        moodLabel: moodObj.label,
        audioBase64: data.audioBase64,
        speed: 1.05,
        pitch: 1.0,
      });
    } catch (err) {
      setErrorMsg(err instanceof Error ? err.message : 'Scene voice generation failed.');
    } finally {
      setIsGenerating(false);
    }
  };

  const handleApplyPreset = (preset: SamplePreset) => {
    setSelectedMood(preset.moodId);
    if (activeTab === 'SCENE_BUILDER' && preset.dialogueLines.length > 0) {
      setSceneLines(preset.dialogueLines.map((l) => ({...l, id: createId()})));
    } else {
      setStudioMode(preset.mode);
      setSingleText(preset.singleText);
      const mLine = preset.dialogueLines.find((l) => l.speaker === 'MAIN')?.text;
      const sLine = preset.dialogueLines.find((l) => l.speaker === 'SIDE')?.text;
      if (mLine) setDuetMainText(mLine);
      if (sLine) setDuetSideText(sLine);
    }
    setErrorMsg(null);
  };

  const mainSpeaking =
    isPlaying && (activeTake?.mode === 'MAIN_ONLY' || activeTake?.mode === 'DUET_SCENE');
  const sideSpeaking =
    isPlaying && (activeTake?.mode === 'SIDE_ONLY' || activeTake?.mode === 'DUET_SCENE');

  const stageSpeechPreview =
    activeTab === 'SCENE_BUILDER'
      ? sceneLines.find((l) => l.text.trim())?.text ?? 'Write or auto-generate a funny scene.'
      : studioMode === 'DUET_SCENE'
        ? `${mainConfig.displayName}: "${duetMainText}"`
        : singleText;

  return (
    <div className="min-h-screen bg-[#FAF8F3] text-zinc-900 flex flex-col">
      {/* 3-Zone Top Bar */}
      <header className="border-b border-zinc-200 bg-white/90 backdrop-blur-sm sticky top-0 z-30">
        <div className="max-w-6xl mx-auto px-5 h-16 flex items-center justify-between gap-8">
          <a
            href="#top"
            onClick={(e) => {
              e.preventDefault();
              setActiveTab('QUICK_VOICE');
            }}
            className="font-display text-xl font-extrabold tracking-tight text-zinc-900 whitespace-nowrap shrink-0"
          >
            ToonDub Studio
          </a>

          <nav className="flex items-center gap-6 text-sm font-medium">
            {(
              [
                {id: 'QUICK_VOICE', label: 'Quick Voice'},
                {id: 'SCENE_BUILDER', label: 'Scene Script'},
                {
                  id: 'SAVED_CLIPS',
                  label: savedTakes.length > 0 ? `Saved Clips (${savedTakes.length})` : 'Saved Clips',
                },
              ] as const
            ).map((item) => {
              const active = activeTab === item.id;
              return (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => setActiveTab(item.id)}
                  className={`py-1 transition-colors whitespace-nowrap shrink-0 cursor-pointer border-b-2 ${
                    active
                      ? 'border-[#FF5722] text-zinc-900 font-semibold'
                      : 'border-transparent text-zinc-500 hover:text-zinc-900'
                  }`}
                >
                  {item.label}
                </button>
              );
            })}
          </nav>

          <div className="shrink-0">
            <button
              type="button"
              onClick={() => {
                if (activeTake) {
                  downloadWavBase64(activeTake.audioBase64, 'toondub_voice');
                } else {
                  setActiveTab('SCENE_BUILDER');
                }
              }}
              className="inline-flex items-center gap-2 rounded-lg bg-zinc-900 px-4 py-2 text-xs font-semibold text-white hover:bg-zinc-800 transition-colors whitespace-nowrap shrink-0 cursor-pointer"
            >
              {activeTake ? (
                <>
                  <Download className="w-3.5 h-3.5" />
                  Export WAV
                </>
              ) : (
                <>
                  <Mic className="w-3.5 h-3.5" />
                  Create Skit
                </>
              )}
            </button>
          </div>
        </div>
      </header>

      {/* Main Content */}
      <main id="top" className="flex-1 max-w-6xl w-full mx-auto px-5 py-6">
        {/* Feedback banners */}
        {errorMsg && (
          <div className="mb-5 flex items-center justify-between gap-4 rounded-xl border border-red-400 bg-red-50 px-4 py-3 text-sm text-red-900">
            <span>{errorMsg}</span>
            <button
              type="button"
              onClick={() => setErrorMsg(null)}
              aria-label="Dismiss error"
              className="p-1 rounded hover:bg-red-100 cursor-pointer"
            >
              <X className="w-4 h-4" />
            </button>
          </div>
        )}
        {statusMsg && !errorMsg && (
          <div className="mb-5 flex items-center justify-between gap-4 rounded-xl border border-emerald-400 bg-emerald-50 px-4 py-3 text-sm text-emerald-950">
            <span>{statusMsg}</span>
            <button
              type="button"
              onClick={() => setStatusMsg(null)}
              aria-label="Dismiss notice"
              className="p-1 rounded hover:bg-emerald-100 cursor-pointer"
            >
              <X className="w-4 h-4" />
            </button>
          </div>
        )}

        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
          {/* Left Column: Cartoon Character Stage + Player + Presets */}
          <section className="lg:col-span-5 space-y-5">
            <div className="rounded-2xl border-2 border-zinc-900 bg-white p-5">
              <div className="flex items-baseline justify-between gap-4 mb-4">
                <div>
                  <h1 className="font-display text-xl font-extrabold text-zinc-900">
                    Cartoon Voice Booth
                  </h1>
                  <p className="text-xs text-zinc-500 mt-0.5">
                    Tap a character to speak or tune voice persona
                  </p>
                </div>
                <span className="text-xs font-medium text-zinc-500 whitespace-nowrap">
                  24kHz WAV
                </span>
              </div>

              <div className="grid grid-cols-2 gap-3.5">
                {/* Main Hero Card */}
                <div
                  onClick={() => {
                    setStudioMode('MAIN_ONLY');
                    if (activeTab === 'SAVED_CLIPS') setActiveTab('QUICK_VOICE');
                  }}
                  role="button"
                  tabIndex={0}
                  onKeyDown={(e) => {
                    if (e.key === 'Enter' || e.key === ' ') {
                      e.preventDefault();
                      setStudioMode('MAIN_ONLY');
                    }
                  }}
                  className={`rounded-xl border-2 p-3.5 flex flex-col items-center transition-colors cursor-pointer ${
                    studioMode === 'MAIN_ONLY' || studioMode === 'DUET_SCENE'
                      ? 'border-[#FF5722] bg-[#FFF4F0]'
                      : 'border-zinc-200 bg-white hover:border-zinc-400'
                  }`}
                >
                  <div className="w-full flex items-center justify-between mb-2">
                    <span className="text-xs font-bold text-[#FF5722]">Main Hero</span>
                    <button
                      type="button"
                      onClick={(e) => {
                        e.stopPropagation();
                        setEditingCharacter('MAIN');
                      }}
                      aria-label="Configure Main Hero voice"
                      className="p-1 rounded-md border border-zinc-200 bg-white text-zinc-700 hover:border-zinc-900 cursor-pointer"
                    >
                      <SlidersHorizontal className="w-3.5 h-3.5" />
                    </button>
                  </div>

                  <CartoonCharacterSvg
                    role="MAIN"
                    isSpeaking={mainSpeaking}
                    isSelected={studioMode === 'MAIN_ONLY' || studioMode === 'DUET_SCENE'}
                    amplitude={mainSpeaking ? liveAmplitude : 0}
                    size={96}
                  />

                  <div className="mt-2.5 text-center">
                    <div className="font-display text-sm font-extrabold text-zinc-900">
                      {mainConfig.displayName}
                    </div>
                    <div className="text-xs text-zinc-500 font-mono tabular-nums mt-0.5">
                      {mainConfig.voiceName} · {mainConfig.pitch.toFixed(2)}x
                    </div>
                  </div>
                </div>

                {/* Sidekick Card */}
                <div
                  onClick={() => {
                    setStudioMode('SIDE_ONLY');
                    if (activeTab === 'SAVED_CLIPS') setActiveTab('QUICK_VOICE');
                  }}
                  role="button"
                  tabIndex={0}
                  onKeyDown={(e) => {
                    if (e.key === 'Enter' || e.key === ' ') {
                      e.preventDefault();
                      setStudioMode('SIDE_ONLY');
                    }
                  }}
                  className={`rounded-xl border-2 p-3.5 flex flex-col items-center transition-colors cursor-pointer ${
                    studioMode === 'SIDE_ONLY' || studioMode === 'DUET_SCENE'
                      ? 'border-blue-600 bg-[#EFF5FF]'
                      : 'border-zinc-200 bg-white hover:border-zinc-400'
                  }`}
                >
                  <div className="w-full flex items-center justify-between mb-2">
                    <span className="text-xs font-bold text-blue-600">Sidekick</span>
                    <button
                      type="button"
                      onClick={(e) => {
                        e.stopPropagation();
                        setEditingCharacter('SIDE');
                      }}
                      aria-label="Configure Sidekick voice"
                      className="p-1 rounded-md border border-zinc-200 bg-white text-zinc-700 hover:border-zinc-900 cursor-pointer"
                    >
                      <SlidersHorizontal className="w-3.5 h-3.5" />
                    </button>
                  </div>

                  <CartoonCharacterSvg
                    role="SIDE"
                    isSpeaking={sideSpeaking}
                    isSelected={studioMode === 'SIDE_ONLY' || studioMode === 'DUET_SCENE'}
                    amplitude={sideSpeaking ? liveAmplitude : 0}
                    size={96}
                  />

                  <div className="mt-2.5 text-center">
                    <div className="font-display text-sm font-extrabold text-zinc-900">
                      {sideConfig.displayName}
                    </div>
                    <div className="text-xs text-zinc-500 font-mono tabular-nums mt-0.5">
                      {sideConfig.voiceName} · {sideConfig.pitch.toFixed(2)}x
                    </div>
                  </div>
                </div>
              </div>

              {/* Comic Speech Bubble */}
              <div className="mt-4 rounded-xl border border-zinc-200 bg-[#FAF8F3] px-3.5 py-2.5">
                <p className="text-xs text-zinc-700 line-clamp-2 leading-relaxed">
                  {stageSpeechPreview || 'Type Hinglish dialogue to hear cartoon delivery.'}
                </p>
              </div>
            </div>

            {activeTake && (
              <AudioPlayerBar
                take={activeTake}
                isPlaying={isPlaying && playingTakeId === activeTake.id}
                positionMs={playingTakeId === activeTake.id ? positionMs : 0}
                durationMs={playingTakeId === activeTake.id ? durationMs : activeTake.durationMs}
                onTogglePlay={() => void playTake(activeTake)}
              />
            )}

            {/* Hinglish Presets */}
            <div className="rounded-2xl border border-zinc-200 bg-white p-5">
              <h2 className="font-display text-sm font-bold text-zinc-900 mb-3">
                Ready-to-Try Hinglish Presets
              </h2>
              <div className="grid grid-cols-2 gap-2.5">
                {SAMPLE_PRESETS.map((preset) => {
                  const moodLabel =
                    CARTOON_MOODS.find((m) => m.id === preset.moodId)?.shortTag ?? 'Comedy';
                  const modeLabel =
                    preset.mode === 'DUET_SCENE'
                      ? 'Main & Side'
                      : preset.mode === 'SIDE_ONLY'
                        ? 'Sidekick'
                        : 'Main Hero';
                  return (
                    <button
                      key={preset.id}
                      type="button"
                      onClick={() => handleApplyPreset(preset)}
                      className="rounded-xl border border-zinc-200 bg-[#FAF8F3] p-3 text-left hover:border-zinc-900 transition-colors cursor-pointer"
                    >
                      <div className="text-xs font-bold text-zinc-900 truncate">{preset.title}</div>
                      <div className="text-[11px] text-zinc-500 mt-0.5 truncate">
                        {modeLabel} · {moodLabel}
                      </div>
                    </button>
                  );
                })}
              </div>
            </div>
          </section>

          {/* Right Column: Active Studio Workspace */}
          <section className="lg:col-span-7">
            {activeTab === 'QUICK_VOICE' && (
              <div className="rounded-2xl border-2 border-zinc-900 bg-white p-6 space-y-5">
                {/* Mode segmented switch */}
                <div>
                  <div className="text-xs font-bold text-zinc-700 mb-2">Who Speaks?</div>
                  <div className="grid grid-cols-3 gap-1.5 p-1 rounded-xl bg-zinc-100 border border-zinc-200">
                    {(
                      [
                        {id: 'MAIN_ONLY', label: `${mainConfig.displayName} (Main)`},
                        {id: 'SIDE_ONLY', label: `${sideConfig.displayName} (Side)`},
                        {id: 'DUET_SCENE', label: 'Both (Duet)'},
                      ] as const
                    ).map((opt) => {
                      const active = studioMode === opt.id;
                      return (
                        <button
                          key={opt.id}
                          type="button"
                          onClick={() => setStudioMode(opt.id)}
                          className={`rounded-lg px-3 py-2 text-xs font-semibold transition-colors whitespace-nowrap truncate cursor-pointer ${
                            active
                              ? 'bg-white text-zinc-900 shadow-sm border border-zinc-200'
                              : 'text-zinc-600 hover:text-zinc-900'
                          }`}
                        >
                          {opt.label}
                        </button>
                      );
                    })}
                  </div>
                </div>

                {/* Mood / Lehja buttons */}
                <div>
                  <div className="text-xs font-bold text-zinc-700 mb-2">
                    Cartoon Lehja (Delivery Style)
                  </div>
                  <div className="flex flex-wrap gap-2">
                    {CARTOON_MOODS.map((mood) => {
                      const selected = selectedMood === mood.id;
                      return (
                        <button
                          key={mood.id}
                          type="button"
                          onClick={() => setSelectedMood(mood.id)}
                          className={`rounded-lg px-3 py-1.5 text-xs font-semibold border transition-colors whitespace-nowrap cursor-pointer ${
                            selected
                              ? 'bg-zinc-900 text-white border-zinc-900'
                              : 'bg-white text-zinc-700 border-zinc-200 hover:border-zinc-400'
                          }`}
                        >
                          {mood.label}
                        </button>
                      );
                    })}
                  </div>
                </div>

                {/* Text input(s) */}
                {studioMode === 'DUET_SCENE' ? (
                  <div className="space-y-3.5">
                    <div>
                      <label className="block text-xs font-bold text-[#FF5722] mb-1.5">
                        {mainConfig.displayName} (Main Hero) Dialogue
                      </label>
                      <textarea
                        rows={3}
                        value={duetMainText}
                        onChange={(e) => setDuetMainText(e.target.value)}
                        placeholder="Main hero ka dialogue Hinglish ya Hindi mein likho..."
                        className="w-full rounded-xl border border-zinc-300 px-3.5 py-2.5 text-sm text-zinc-900 focus:outline-none focus:border-[#FF5722]"
                      />
                    </div>
                    <div>
                      <label className="block text-xs font-bold text-blue-600 mb-1.5">
                        {sideConfig.displayName} (Sidekick) Dialogue
                      </label>
                      <textarea
                        rows={3}
                        value={duetSideText}
                        onChange={(e) => setDuetSideText(e.target.value)}
                        placeholder="Sidekick ka funny reply likho..."
                        className="w-full rounded-xl border border-zinc-300 px-3.5 py-2.5 text-sm text-zinc-900 focus:outline-none focus:border-blue-600"
                      />
                    </div>
                  </div>
                ) : (
                  <div>
                    <label className="block text-xs font-bold text-zinc-800 mb-1.5">
                      {studioMode === 'MAIN_ONLY' ? mainConfig.displayName : sideConfig.displayName} ka
                      Dialogue Likho (Hindi / Hinglish / English)
                    </label>
                    <textarea
                      rows={4}
                      value={singleText}
                      onChange={(e) => setSingleText(e.target.value)}
                      placeholder="Jaise: Arey bhai sun! Aaj toh teacher ne sabke saamne beizzati kar di!"
                      className="w-full rounded-xl border border-zinc-300 px-3.5 py-3 text-sm text-zinc-900 leading-relaxed focus:outline-none focus:border-zinc-900"
                    />
                    <div className="mt-2.5 flex flex-wrap items-center gap-1.5">
                      <span className="text-xs text-zinc-500 mr-1">Insert expression:</span>
                      {VOCAL_TAGS.map((tag) => (
                        <button
                          key={tag}
                          type="button"
                          onClick={() =>
                            setSingleText((prev) =>
                              prev.trim() ? `${prev.trimEnd()} ${tag}` : tag,
                            )
                          }
                          className="rounded-md border border-zinc-200 bg-zinc-50 px-2 py-1 font-mono text-[11px] font-medium text-zinc-800 hover:bg-zinc-100 cursor-pointer"
                        >
                          {tag}
                        </button>
                      ))}
                    </div>
                  </div>
                )}

                {/* Action Row */}
                <div className="flex flex-col sm:flex-row gap-3 pt-1">
                  <button
                    type="button"
                    disabled={isEnhancing || isGenerating}
                    onClick={() => void handleEnhanceText()}
                    className="sm:w-48 inline-flex items-center justify-center gap-2 rounded-xl border-2 border-zinc-900 bg-white px-4 py-3 text-sm font-bold text-zinc-900 hover:bg-zinc-50 disabled:opacity-50 transition-colors whitespace-nowrap cursor-pointer"
                  >
                    {isEnhancing ? (
                      <Loader2 className="w-4 h-4 animate-spin" />
                    ) : (
                      <Sparkles className="w-4 h-4" />
                    )}
                    Lehja Tadka
                  </button>

                  <button
                    type="button"
                    disabled={isGenerating || isEnhancing}
                    onClick={() => void handleGenerateQuickVoice()}
                    className={`flex-1 inline-flex items-center justify-center gap-2 rounded-xl px-5 py-3 text-sm font-bold text-white disabled:opacity-50 transition-opacity whitespace-nowrap cursor-pointer ${
                      studioMode === 'SIDE_ONLY'
                        ? 'bg-blue-600'
                        : studioMode === 'DUET_SCENE'
                          ? 'bg-zinc-900'
                          : 'bg-[#FF5722]'
                    }`}
                  >
                    {isGenerating ? (
                      <>
                        <Loader2 className="w-4 h-4 animate-spin" />
                        Generating Cartoon Voice...
                      </>
                    ) : (
                      <>
                        <Volume2 className="w-4 h-4" />
                        Bolke Sunao (Generate Voice)
                      </>
                    )}
                  </button>
                </div>
              </div>
            )}

            {activeTab === 'SCENE_BUILDER' && (
              <div className="space-y-4">
                <div className="rounded-2xl border-2 border-zinc-900 bg-white p-5 space-y-3">
                  <h2 className="font-display text-base font-extrabold text-zinc-900">
                    Auto-Write 2-Character Cartoon Skit
                  </h2>
                  <div className="flex flex-col sm:flex-row gap-2.5">
                    <input
                      type="text"
                      value={sceneTopic}
                      onChange={(e) => setSceneTopic(e.target.value)}
                      placeholder="Topic: Hostel maggi, viva exam, gully cricket..."
                      className="flex-1 rounded-xl border border-zinc-300 px-3.5 py-2.5 text-sm text-zinc-900 focus:outline-none focus:border-zinc-900"
                    />
                    <button
                      type="button"
                      disabled={isWritingScene || isGenerating}
                      onClick={() => void handleWriteScene()}
                      className="inline-flex items-center justify-center gap-2 rounded-xl bg-zinc-900 px-4 py-2.5 text-sm font-bold text-white hover:bg-zinc-800 disabled:opacity-50 whitespace-nowrap shrink-0 cursor-pointer"
                    >
                      {isWritingScene ? (
                        <Loader2 className="w-4 h-4 animate-spin" />
                      ) : (
                        <Sparkles className="w-4 h-4" />
                      )}
                      Write Funny Script
                    </button>
                  </div>
                </div>

                <div className="space-y-3">
                  {sceneLines.map((line) => {
                    const isMain = line.speaker === 'MAIN';
                    const speakerName = isMain ? mainConfig.displayName : sideConfig.displayName;
                    const moodObj =
                      CARTOON_MOODS.find((m) => m.id === line.moodId) ?? CARTOON_MOODS[0];

                    return (
                      <div
                        key={line.id}
                        className={`rounded-xl border-2 bg-white p-4 space-y-2.5 ${
                          isMain ? 'border-[#FF5722]' : 'border-blue-600'
                        }`}
                      >
                        <div className="flex items-center justify-between gap-2">
                          <div className="flex items-center gap-2">
                            <button
                              type="button"
                              onClick={() =>
                                setSceneLines((prev) =>
                                  prev.map((item) =>
                                    item.id === line.id
                                      ? {...item, speaker: isMain ? 'SIDE' : 'MAIN'}
                                      : item,
                                  ),
                                )
                              }
                              className={`inline-flex items-center gap-1.5 rounded-lg border px-2.5 py-1 text-xs font-bold cursor-pointer ${
                                isMain
                                  ? 'border-[#FF5722] bg-[#FFF4F0] text-[#FF5722]'
                                  : 'border-blue-600 bg-[#EFF5FF] text-blue-600'
                              }`}
                            >
                              {speakerName}
                              <ArrowLeftRight className="w-3.5 h-3.5" />
                            </button>

                            <button
                              type="button"
                              onClick={() => {
                                const idx = CARTOON_MOODS.findIndex((m) => m.id === line.moodId);
                                const next = CARTOON_MOODS[(idx + 1) % CARTOON_MOODS.length];
                                setSceneLines((prev) =>
                                  prev.map((item) =>
                                    item.id === line.id ? {...item, moodId: next.id} : item,
                                  ),
                                );
                              }}
                              className="rounded-lg bg-zinc-100 px-2.5 py-1 text-xs font-medium text-zinc-700 hover:bg-zinc-200 cursor-pointer"
                            >
                              {moodObj.shortTag}
                            </button>
                          </div>

                          {sceneLines.length > 1 && (
                            <button
                              type="button"
                              onClick={() =>
                                setSceneLines((prev) => prev.filter((item) => item.id !== line.id))
                              }
                              aria-label="Remove line"
                              className="p-1 text-zinc-400 hover:text-red-600 cursor-pointer"
                            >
                              <Trash2 className="w-4 h-4" />
                            </button>
                          )}
                        </div>

                        <textarea
                          rows={2}
                          value={line.text}
                          onChange={(e) =>
                            setSceneLines((prev) =>
                              prev.map((item) =>
                                item.id === line.id ? {...item, text: e.target.value} : item,
                              ),
                            )
                          }
                          placeholder={`${speakerName} ka dialogue likho...`}
                          className="w-full rounded-lg border border-zinc-200 px-3 py-2 text-sm text-zinc-900 focus:outline-none focus:border-zinc-900"
                        />
                      </div>
                    );
                  })}
                </div>

                <div className="grid grid-cols-2 gap-3">
                  <button
                    type="button"
                    onClick={() =>
                      setSceneLines((prev) => [
                        ...prev,
                        {id: createId(), speaker: 'MAIN', moodId: selectedMood, text: ''},
                      ])
                    }
                    className="inline-flex items-center justify-center gap-1.5 rounded-xl border-2 border-[#FF5722] bg-white px-4 py-2.5 text-xs font-bold text-[#FF5722] hover:bg-[#FFF4F0] cursor-pointer"
                  >
                    <Plus className="w-4 h-4" />
                    Add {mainConfig.displayName}
                  </button>
                  <button
                    type="button"
                    onClick={() =>
                      setSceneLines((prev) => [
                        ...prev,
                        {id: createId(), speaker: 'SIDE', moodId: selectedMood, text: ''},
                      ])
                    }
                    className="inline-flex items-center justify-center gap-1.5 rounded-xl border-2 border-blue-600 bg-white px-4 py-2.5 text-xs font-bold text-blue-600 hover:bg-[#EFF5FF] cursor-pointer"
                  >
                    <Plus className="w-4 h-4" />
                    Add {sideConfig.displayName}
                  </button>
                </div>

                <button
                  type="button"
                  disabled={isGenerating || isWritingScene}
                  onClick={() => void handleGenerateSceneVoice()}
                  className="w-full inline-flex items-center justify-center gap-2 rounded-xl bg-[#FF5722] px-5 py-3.5 text-sm font-bold text-white hover:opacity-95 disabled:opacity-50 cursor-pointer"
                >
                  {isGenerating ? (
                    <>
                      <Loader2 className="w-4 h-4 animate-spin" />
                      Generating Dual-Character Conversation...
                    </>
                  ) : (
                    <>
                      <Volume2 className="w-4 h-4" />
                      Generate Full Scene Voice
                    </>
                  )}
                </button>
              </div>
            )}

            {activeTab === 'SAVED_CLIPS' && (
              <div className="rounded-2xl border-2 border-zinc-900 bg-white p-6">
                {savedTakes.length === 0 ? (
                  <div className="py-12 text-center space-y-3">
                    <h2 className="font-display text-lg font-bold text-zinc-900">
                      Abhi koi Cartoon Voice save nahi hai
                    </h2>
                    <p className="text-sm text-zinc-500 max-w-md mx-auto">
                      Quick Voice ya Scene Script mein text likh kar Bolke Sunao dabao — har
                      generated WAV clip yahan save hogi.
                    </p>
                    <button
                      type="button"
                      onClick={() => setActiveTab('QUICK_VOICE')}
                      className="inline-flex items-center gap-2 rounded-xl bg-[#FF5722] px-5 py-2.5 text-sm font-bold text-white cursor-pointer"
                    >
                      Create First Voice
                    </button>
                  </div>
                ) : (
                  <div className="space-y-4">
                    <div className="flex items-center justify-between">
                      <h2 className="font-display text-base font-extrabold text-zinc-900">
                        Saved Cartoon Voice Clips
                      </h2>
                      <span className="text-xs text-zinc-500 font-mono tabular-nums">
                        {savedTakes.length} clips
                      </span>
                    </div>

                    {savedTakes.map((take) => {
                      const current = playingTakeId === take.id;
                      const playingThis = current && isPlaying;
                      const dur = current && durationMs > 0 ? durationMs : take.durationMs;
                      const pos = current ? positionMs : 0;
                      const progress = dur > 0 ? Math.min(1, pos / dur) : 0;
                      const accentHex =
                        take.mode === 'SIDE_ONLY'
                          ? '#2563EB'
                          : take.mode === 'DUET_SCENE'
                            ? '#F59E0B'
                            : '#FF5722';

                      return (
                        <div
                          key={take.id}
                          className={`rounded-xl border p-4 space-y-3 ${
                            current ? 'border-zinc-900 bg-[#FAF8F3]' : 'border-zinc-200 bg-white'
                          }`}
                        >
                          <div className="flex items-start justify-between gap-3">
                            <div className="min-w-0">
                              <div className="font-display text-sm font-bold text-zinc-900 truncate">
                                {take.title}
                              </div>
                              <div className="text-xs text-zinc-500 font-mono tabular-nums">
                                {take.moodLabel} · {formatDuration(dur)}
                              </div>
                            </div>
                            <div className="flex items-center gap-1 shrink-0">
                              <button
                                type="button"
                                onClick={() =>
                                  downloadWavBase64(
                                    take.audioBase64,
                                    take.title.toLowerCase().replace(/[^a-z0-9]+/g, '_'),
                                  )
                                }
                                aria-label="Download WAV"
                                className="p-1.5 rounded-lg text-zinc-600 hover:text-zinc-900 hover:bg-zinc-100 cursor-pointer"
                              >
                                <Download className="w-4 h-4" />
                              </button>
                              <button
                                type="button"
                                onClick={() => {
                                  if (playingTakeId === take.id) stopAudio();
                                  setSavedTakes((prev) => prev.filter((t) => t.id !== take.id));
                                  if (activeTake?.id === take.id) setActiveTake(null);
                                }}
                                aria-label="Delete clip"
                                className="p-1.5 rounded-lg text-zinc-400 hover:text-red-600 hover:bg-red-50 cursor-pointer"
                              >
                                <Trash2 className="w-4 h-4" />
                              </button>
                            </div>
                          </div>

                          <p className="text-xs text-zinc-700 whitespace-pre-line line-clamp-3">
                            {take.scriptText}
                          </p>

                          <div className="flex items-center gap-3 pt-1">
                            <button
                              type="button"
                              onClick={() => void playTake(take)}
                              aria-label={playingThis ? 'Pause' : 'Play'}
                              className="w-9 h-9 rounded-full text-white flex items-center justify-center shrink-0 cursor-pointer"
                              style={{backgroundColor: accentHex}}
                            >
                              {playingThis ? (
                                <Pause className="w-4 h-4" />
                              ) : (
                                <Play className="w-4 h-4 ml-0.5" />
                              )}
                            </button>
                            <div
                              onClick={() => void playTake(take)}
                              className="flex-1 flex items-center gap-[3px] h-8 cursor-pointer"
                            >
                              {take.waveform.map((amp, idx) => {
                                const played =
                                  progress > 0 && idx / take.waveform.length <= progress;
                                return (
                                  <span
                                    key={idx}
                                    className="flex-1 rounded-[2px]"
                                    style={{
                                      height: `${Math.round(Math.max(0.16, amp) * 28)}px`,
                                      backgroundColor: played ? accentHex : '#D6D3C9',
                                    }}
                                  />
                                );
                              })}
                            </div>
                          </div>
                        </div>
                      );
                    })}
                  </div>
                )}
              </div>
            )}
          </section>
        </div>
      </main>

      {editingCharacter && (
        <CharacterSettingsModal
          config={editingCharacter === 'MAIN' ? mainConfig : sideConfig}
          onClose={() => setEditingCharacter(null)}
          onSave={(updated) => {
            if (updated.role === 'MAIN') {
              setMainConfig(updated);
            } else {
              setSideConfig(updated);
            }
            setEditingCharacter(null);
          }}
        />
      )}
    </div>
  );
}
