import {useState} from 'react';
import {X} from 'lucide-react';
import {VOICE_OPTIONS, type CharacterConfig, type VoiceName} from '../types/studio';
import {CartoonCharacterSvg} from './CartoonCharacterSvg';

interface CharacterSettingsModalProps {
  config: CharacterConfig;
  onClose: () => void;
  onSave: (updated: CharacterConfig) => void;
}

export function CharacterSettingsModal({
  config,
  onClose,
  onSave,
}: CharacterSettingsModalProps) {
  const [displayName, setDisplayName] = useState(config.displayName);
  const [voiceName, setVoiceName] = useState<VoiceName>(config.voiceName);
  const [speed, setSpeed] = useState(config.speed);
  const [pitch, setPitch] = useState(config.pitch);

  const isMain = config.role === 'MAIN';
  const accentText = isMain ? 'text-[#FF5722]' : 'text-blue-600';
  const accentBg = isMain ? 'bg-[#FF5722]' : 'bg-blue-600';
  const activeBorder = isMain ? 'border-[#FF5722] bg-[#FFF2ED]' : 'border-blue-600 bg-blue-50';

  const handleReset = () => {
    if (isMain) {
      setDisplayName('Aarav');
      setVoiceName('Puck');
      setSpeed(1.06);
      setPitch(1.0);
    } else {
      setDisplayName('Chintu');
      setVoiceName('Fenrir');
      setSpeed(1.1);
      setPitch(1.14);
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4"
      role="dialog"
      aria-modal="true"
      aria-label="Character voice settings"
    >
      <div className="w-full max-w-md rounded-2xl border-2 border-zinc-900 bg-white p-6 shadow-xl">
        <div className="flex items-start justify-between gap-4 mb-5">
          <div className="flex items-center gap-3">
            <CartoonCharacterSvg
              role={config.role}
              isSpeaking={false}
              isSelected={true}
              amplitude={0}
              size={56}
            />
            <div>
              <h3 className="font-display text-lg font-bold text-zinc-900">
                {isMain ? 'Main Hero Voice Setup' : 'Sidekick Voice Setup'}
              </h3>
              <p className="text-xs text-zinc-500">
                Name, voice actor persona, speed and pitch
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close modal"
            className="p-1.5 rounded-lg text-zinc-500 hover:text-zinc-900 hover:bg-zinc-100 cursor-pointer"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="space-y-4">
          <div>
            <label className="block text-xs font-semibold text-zinc-700 mb-1.5">
              Character Name
            </label>
            <input
              type="text"
              value={displayName}
              onChange={(e) => setDisplayName(e.target.value)}
              className="w-full rounded-lg border border-zinc-300 px-3 py-2 text-sm text-zinc-900 focus:outline-none focus:border-zinc-900"
            />
          </div>

          <div>
            <label className="block text-xs font-semibold text-zinc-700 mb-1.5">
              Voice Base Persona
            </label>
            <div className="space-y-2">
              {VOICE_OPTIONS.map((opt) => {
                const chosen = voiceName === opt.voiceName;
                return (
                  <button
                    key={opt.voiceName}
                    type="button"
                    onClick={() => setVoiceName(opt.voiceName)}
                    className={`w-full flex items-center justify-between rounded-xl border px-3.5 py-2.5 text-left transition-colors cursor-pointer ${
                      chosen ? activeBorder : 'border-zinc-200 hover:border-zinc-400 bg-white'
                    }`}
                  >
                    <div>
                      <div className="text-sm font-bold text-zinc-900">{opt.voiceName}</div>
                      <div className="text-xs text-zinc-500">{opt.subtitle}</div>
                    </div>
                    {chosen && (
                      <span className={`text-xs font-bold ${accentText}`}>Active</span>
                    )}
                  </button>
                );
              })}
            </div>
          </div>

          <div>
            <div className="flex justify-between text-xs font-semibold mb-1">
              <span className="text-zinc-700">Cartoon Speed</span>
              <span className={`font-mono tabular-nums ${accentText}`}>{speed.toFixed(2)}x</span>
            </div>
            <input
              type="range"
              min="0.80"
              max="1.35"
              step="0.02"
              value={speed}
              onChange={(e) => setSpeed(Number(e.target.value))}
              className="w-full accent-zinc-900 cursor-pointer"
            />
          </div>

          <div>
            <div className="flex justify-between text-xs font-semibold mb-1">
              <span className="text-zinc-700">Cartoon Pitch</span>
              <span className={`font-mono tabular-nums ${accentText}`}>{pitch.toFixed(2)}x</span>
            </div>
            <input
              type="range"
              min="0.80"
              max="1.35"
              step="0.02"
              value={pitch}
              onChange={(e) => setPitch(Number(e.target.value))}
              className="w-full accent-zinc-900 cursor-pointer"
            />
          </div>
        </div>

        <div className="flex items-center gap-3 mt-6">
          <button
            type="button"
            onClick={handleReset}
            className="flex-1 rounded-xl border border-zinc-300 px-4 py-2.5 text-sm font-semibold text-zinc-800 hover:bg-zinc-50 cursor-pointer"
          >
            Reset Default
          </button>
          <button
            type="button"
            onClick={() =>
              onSave({
                ...config,
                displayName: displayName.trim() || (isMain ? 'Aarav' : 'Chintu'),
                voiceName,
                speed,
                pitch,
              })
            }
            className={`flex-1 rounded-xl ${accentBg} px-4 py-2.5 text-sm font-bold text-white hover:opacity-90 cursor-pointer`}
          >
            Save Voice
          </button>
        </div>
      </div>
    </div>
  );
}
