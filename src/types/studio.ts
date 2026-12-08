export type CharacterRole = 'MAIN' | 'SIDE';

export type StudioMode = 'MAIN_ONLY' | 'SIDE_ONLY' | 'DUET_SCENE';

export type StudioTab = 'QUICK_VOICE' | 'SCENE_BUILDER' | 'SAVED_CLIPS';

export type VoiceName = 'Puck' | 'Fenrir' | 'Charon' | 'Zephyr' | 'Kore';

export type CartoonMoodId =
  | 'STORYTIME_ROAST'
  | 'FULL_DRAMA'
  | 'SARCASTIC_DEADPAN'
  | 'HYPER_COMEDY'
  | 'EMOTIONAL_FLASHBACK';

export interface CartoonMoodConfig {
  id: CartoonMoodId;
  label: string;
  shortTag: string;
  mainStylePrompt: string;
  sideStylePrompt: string;
}

export interface CharacterConfig {
  role: CharacterRole;
  displayName: string;
  voiceName: VoiceName;
  speed: number;
  pitch: number;
}

export interface DialogueLine {
  id: string;
  speaker: CharacterRole;
  moodId: CartoonMoodId;
  text: string;
}

export interface SavedTake {
  id: string;
  title: string;
  scriptText: string;
  mode: StudioMode;
  moodLabel: string;
  audioBase64: string;
  durationMs: number;
  speed: number;
  pitch: number;
  waveform: number[];
  createdAt: number;
}

export interface SamplePreset {
  id: string;
  title: string;
  mode: StudioMode;
  moodId: CartoonMoodId;
  singleText: string;
  dialogueLines: Omit<DialogueLine, 'id'>[];
}

export const VOICE_OPTIONS: {voiceName: VoiceName; subtitle: string}[] = [
  {voiceName: 'Puck', subtitle: 'Youthful, punchy & energetic'},
  {voiceName: 'Fenrir', subtitle: 'Bold, goofy & high-drama'},
  {voiceName: 'Charon', subtitle: 'Deep, deadpan & sarcastic'},
  {voiceName: 'Zephyr', subtitle: 'Bright, fast & animated'},
  {voiceName: 'Kore', subtitle: 'Sharp, expressive & crisp'},
];

export const CARTOON_MOODS: CartoonMoodConfig[] = [
  {
    id: 'STORYTIME_ROAST',
    label: 'Storytime Roast',
    shortTag: 'Classic NYT',
    mainStylePrompt:
      'Fast-paced, animated Indian Hinglish YouTube storyteller like comedic animation channels. Expressive high energy, sharp comedic pauses, relatable desi sarcasm, punchy delivery, natural conversational Hindi-English flow.',
    sideStylePrompt:
      'Quirky, goofy Indian Hinglish cartoon sidekick. High energy, dramatic reactions, funny interruptions, slightly exaggerated playful voice with crisp comedic timing.',
  },
  {
    id: 'FULL_DRAMA',
    label: 'Full Drama & Panic',
    shortTag: 'Dramatic',
    mainStylePrompt:
      'Over-the-top dramatic Indian animated narrator panicking hilariously in Hinglish. Wide pitch swings, shocked emphasis, urgent fast pacing, breathless comedic delivery.',
    sideStylePrompt:
      'Panicked cartoon sidekick screaming excuses in Hinglish. High-pitched squeaky urgency, nervous stammers, hilarious exaggerated alarm.',
  },
  {
    id: 'SARCASTIC_DEADPAN',
    label: 'Sarcastic Deadpan',
    shortTag: 'Deadpan',
    mainStylePrompt:
      'Dry, unimpressed, heavily sarcastic Indian Hinglish cartoon host. Sharp eye-roll tone, deliberate slow-then-fast timing, witty roasting cadence.',
    sideStylePrompt:
      'Cluelessly earnest yet cheeky cartoon sidekick in Hinglish. Innocent questioning tone mixed with sudden silly comebacks.',
  },
  {
    id: 'HYPER_COMEDY',
    label: 'Hyper Comedy',
    shortTag: 'Hyper',
    mainStylePrompt:
      'Super enthusiastic, loud, rapid-fire Indian cartoon comedy storyteller in Hinglish. Bouncy rhythm, excited bursts, big animated expressions.',
    sideStylePrompt:
      'Chaotic hyperactive cartoon sidekick bouncing off the walls in Hinglish. Super snappy, bubbly, mischievous comedic tone.',
  },
  {
    id: 'EMOTIONAL_FLASHBACK',
    label: 'Dramatic Flashback',
    shortTag: 'Flashback',
    mainStylePrompt:
      'Melodramatic Bollywood-parody animated storyteller in Hinglish. Mock-serious emotional weight, theatrical pauses, sudden comedic undercut.',
    sideStylePrompt:
      'Sympathetic yet hilariously dramatic cartoon sidekick in Hinglish. Sniffly mock-tragic tone with funny timing.',
  },
];

export const VOCAL_TAGS = ['<laugh>', '<gasp>', '<breath>', '|arey|', '|haan|', '|bhai|'];

export const SAMPLE_PRESETS: SamplePreset[] = [
  {
    id: 'chappal',
    title: 'Mummy Ki Chappal',
    mode: 'DUET_SCENE',
    moodId: 'FULL_DRAMA',
    singleText:
      'Arey bhai sun! Subah subah mummy ne jab mera report card dekha na, <gasp> unki chappal hawa mein bullet train ban gayi!',
    dialogueLines: [
      {
        speaker: 'MAIN',
        moodId: 'FULL_DRAMA',
        text: 'Bhai kasam se bata raha hoon, jaise hi mummy ne report card khola <gasp> room ka temperature seedha minus ten ho gaya!',
      },
      {
        speaker: 'SIDE',
        moodId: 'HYPER_COMEDY',
        text: '|Arey| toh tu bhaaga kyun nahi? Chappal toh radar lock kar leti hai na bhai! <laugh>',
      },
      {
        speaker: 'MAIN',
        moodId: 'SARCASTIC_DEADPAN',
        text: 'Haan genius! Main Spiderman hoon na jo deewar pe chadh jaunga? Seedha headshot pada!',
      },
    ],
  },
  {
    id: 'udhaar',
    title: '500 Ka Udhaar',
    mode: 'DUET_SCENE',
    moodId: 'STORYTIME_ROAST',
    singleText:
      'Bhai dekho, dosti apni jagah hai, par jab paanch sau rupaye wapas maango toh saamne wala achanak network problem mein chala jata hai!',
    dialogueLines: [
      {
        speaker: 'MAIN',
        moodId: 'STORYTIME_ROAST',
        text: 'Oye sun! Pichle mahine ke paanch sau rupaye kab de raha hai? Ab toh byaaj bhi lag gaya!',
      },
      {
        speaker: 'SIDE',
        moodId: 'EMOTIONAL_FLASHBACK',
        text: '|Bhai| kya bol raha hai? <breath> Meri awaaz cut rahi hai... hello? Hello? Tunnel mein aa gaya hoon!',
      },
      {
        speaker: 'MAIN',
        moodId: 'SARCASTIC_DEADPAN',
        text: 'Tu mere saamne sofa pe baitha hai besharam! Phone kaat ke drama mat kar, GPay khol!',
      },
    ],
  },
  {
    id: 'cricket',
    title: 'Gully Cricket',
    mode: 'MAIN_ONLY',
    moodId: 'HYPER_COMEDY',
    singleText:
      'Dekho gully cricket ka ek hi rule hota hai: jiska bat hota hai, <breath> wahi pehle batting karega, aur out hone par bolega ye toh trial ball thi! <laugh>',
    dialogueLines: [],
  },
  {
    id: 'test',
    title: 'Surprise Test Panic',
    mode: 'SIDE_ONLY',
    moodId: 'FULL_DRAMA',
    singleText:
      'Sir please aaj test mat lo! <gasp> Kal raat ko light chali gayi thi, aur meri kitaab billi chaba gayi, kasam se sir!',
    dialogueLines: [],
  },
];
