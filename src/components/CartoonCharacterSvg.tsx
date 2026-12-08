import type {CharacterRole} from '../types/studio';

interface CartoonCharacterSvgProps {
  role: CharacterRole;
  isSpeaking: boolean;
  isSelected: boolean;
  amplitude: number;
  size?: number;
}

export function CartoonCharacterSvg({
  role,
  isSpeaking,
  isSelected,
  amplitude,
  size = 112,
}: CartoonCharacterSvgProps) {
  const mouthOpen = isSpeaking ? Math.min(1, Math.max(0.18, amplitude)) : 0;
  const bounceY = isSpeaking ? -(mouthOpen * 5) : 0;
  const accent = role === 'MAIN' ? '#FF5722' : '#2563EB';
  const backdrop =
    role === 'MAIN'
      ? isSelected || isSpeaking
        ? '#FFD8C8'
        : '#FFEFE8'
      : isSelected || isSpeaking
        ? '#CEE0FF'
        : '#EAF1FF';

  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 120 120"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      className="select-none shrink-0"
      aria-label={role === 'MAIN' ? 'Main Hero cartoon avatar' : 'Sidekick cartoon avatar'}
    >
      <circle
        cx="60"
        cy="62"
        r="54"
        fill={backdrop}
        stroke={isSpeaking ? accent : '#18181B'}
        strokeWidth="3.5"
      />

      <g transform={`translate(0, ${bounceY.toFixed(2)})`}>
        {role === 'MAIN' ? (
          <>
            {/* Hoodie shoulders */}
            <path
              d="M26 112C30 86 42 84 60 84C78 84 90 86 94 112Z"
              fill="#FF5722"
              stroke="#18181B"
              strokeWidth="3.5"
              strokeLinejoin="round"
            />
            {/* Headphone band */}
            <path
              d="M27 57C27 33 41 21 60 21C79 21 93 33 93 57"
              stroke="#27272A"
              strokeWidth="7"
              strokeLinecap="round"
            />
            {/* Headphone cups */}
            <rect
              x="20"
              y="48"
              width="12"
              height="22"
              rx="6"
              fill="#3F3F46"
              stroke="#18181B"
              strokeWidth="3"
            />
            <rect
              x="88"
              y="48"
              width="12"
              height="22"
              rx="6"
              fill="#3F3F46"
              stroke="#18181B"
              strokeWidth="3"
            />
            {/* Face */}
            <rect
              x="32"
              y="32"
              width="56"
              height="58"
              rx="27"
              fill="#F7C9A6"
              stroke="#18181B"
              strokeWidth="3.5"
            />
            {/* Spiky hair */}
            <path
              d="M31 48L28 33L40 24L50 31L60 19L71 30L82 25L91 37L88 48C72 37 46 37 31 48Z"
              fill="#202026"
              stroke="#18181B"
              strokeWidth="3"
              strokeLinejoin="round"
            />
            {/* Eyebrows */}
            <path
              d={`M42 ${isSpeaking ? 46 : 48}L54 ${isSpeaking ? 48 : 50}`}
              stroke="#18181B"
              strokeWidth="3"
              strokeLinecap="round"
            />
            <path
              d={`M66 ${isSpeaking ? 48 : 50}L78 ${isSpeaking ? 45 : 47}`}
              stroke="#18181B"
              strokeWidth="3"
              strokeLinecap="round"
            />
            {/* Eyes */}
            <circle cx="48" cy="58" r="6.5" fill="#FFFFFF" stroke="#18181B" strokeWidth="2.8" />
            <circle cx="49" cy="58" r="2.8" fill="#18181B" />
            <circle cx="72" cy="58" r="6.5" fill="#FFFFFF" stroke="#18181B" strokeWidth="2.8" />
            <circle cx="71" cy="58" r="2.8" fill="#18181B" />
            {/* Lip-synced mouth */}
            {mouthOpen > 0.14 ? (
              <ellipse
                cx="60"
                cy="74"
                rx="9.5"
                ry={3.5 + mouthOpen * 8.5}
                fill="#7F1D1D"
                stroke="#18181B"
                strokeWidth="2.8"
              />
            ) : (
              <path
                d="M50 74Q60 80 71 73"
                stroke="#18181B"
                strokeWidth="3"
                strokeLinecap="round"
              />
            )}
          </>
        ) : (
          <>
            {/* Tee */}
            <path
              d="M28 112C32 88 43 85 60 85C77 85 88 88 92 112Z"
              fill="#2563EB"
              stroke="#18181B"
              strokeWidth="3.5"
              strokeLinejoin="round"
            />
            {/* Ears */}
            <circle cx="30" cy="60" r="7" fill="#F3BF99" stroke="#18181B" strokeWidth="3" />
            <circle cx="90" cy="60" r="7" fill="#F3BF99" stroke="#18181B" strokeWidth="3" />
            {/* Face */}
            <rect
              x="32"
              y="34"
              width="56"
              height="55"
              rx="27"
              fill="#F3BF99"
              stroke="#18181B"
              strokeWidth="3.5"
            />
            {/* Cap crown */}
            <path
              d="M31 44C38 22 82 22 89 44Z"
              fill="#1D4ED8"
              stroke="#18181B"
              strokeWidth="3.2"
              strokeLinejoin="round"
            />
            {/* Side cap brim */}
            <rect
              x="74"
              y="37"
              width="25"
              height="8.5"
              rx="4"
              fill="#FACC15"
              stroke="#18181B"
              strokeWidth="2.8"
            />
            {/* Round comic glasses */}
            <circle cx="46.5" cy="58" r="10" fill="#FFFFFF" stroke="#18181B" strokeWidth="3" />
            <circle cx="73.5" cy="58" r="10" fill="#FFFFFF" stroke="#18181B" strokeWidth="3" />
            <line x1="56.5" y1="58" x2="63.5" y2="58" stroke="#18181B" strokeWidth="3" />
            <circle
              cx="47.5"
              cy={isSpeaking ? 56.5 : 58}
              r="3.5"
              fill="#18181B"
            />
            <circle
              cx="72.5"
              cy={isSpeaking ? 56.5 : 58}
              r="3.5"
              fill="#18181B"
            />
            {/* Lip-synced mouth */}
            {mouthOpen > 0.14 ? (
              <ellipse
                cx="60"
                cy="75"
                rx="10.5"
                ry={3.5 + mouthOpen * 9}
                fill="#991B1B"
                stroke="#18181B"
                strokeWidth="2.8"
              />
            ) : (
              <path
                d="M49 74Q60 82 71 74"
                stroke="#18181B"
                strokeWidth="3"
                strokeLinecap="round"
              />
            )}
          </>
        )}
      </g>
    </svg>
  );
}
