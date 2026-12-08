import 'dotenv/config';
import express from 'express';
import path from 'path';
import {fileURLToPath} from 'url';
import {GoogleGenAI, Type} from '@google/genai';
import {
  CARTOON_MOODS,
  type CartoonMoodId,
  type CharacterRole,
  type VoiceName,
} from './src/types/studio.ts';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const PORT = 3000;

let cachedAi: GoogleGenAI | null = null;
let cachedTtsAi: GoogleGenAI | null = null;

function ensureApiKey(): string {
  const key = process.env.GEMINI_API_KEY;
  if (!key || key === 'MY_GEMINI_API_KEY') {
    throw new Error(
      'GEMINI_API_KEY is not configured. Please add your API key in Settings > Secrets.',
    );
  }
  return key;
}

function getAiClient(): GoogleGenAI {
  const key = ensureApiKey();
  if (!cachedAi) {
    cachedAi = new GoogleGenAI({
      apiKey: key,
      httpOptions: {
        headers: {'User-Agent': 'aistudio-build'},
      },
    });
  }
  return cachedAi;
}

function getTtsAiClient(): GoogleGenAI {
  const key = ensureApiKey();
  if (!cachedTtsAi) {
    cachedTtsAi = new GoogleGenAI({
      apiKey: key,
      apiVersion: 'v1beta',
      httpOptions: {
        headers: {'User-Agent': 'aistudio-build'},
      },
    });
  }
  return cachedTtsAi;
}

function getMoodConfig(moodId: CartoonMoodId) {
  return CARTOON_MOODS.find((m) => m.id === moodId) ?? CARTOON_MOODS[0];
}

function ensureWavBuffer(rawOrWav: Buffer): Buffer {
  if (rawOrWav.length >= 4 && rawOrWav.subarray(0, 4).toString('ascii') === 'RIFF') {
    return rawOrWav;
  }
  const sampleRate = 24000;
  const channels = 1;
  const bitsPerSample = 16;
  const byteRate = (sampleRate * channels * bitsPerSample) / 8;
  const blockAlign = (channels * bitsPerSample) / 8;
  const dataSize = rawOrWav.length;
  const header = Buffer.alloc(44);
  header.write('RIFF', 0, 'ascii');
  header.writeUInt32LE(dataSize + 36, 4);
  header.write('WAVE', 8, 'ascii');
  header.write('fmt ', 12, 'ascii');
  header.writeUInt32LE(16, 16);
  header.writeUInt16LE(1, 20);
  header.writeUInt16LE(channels, 22);
  header.writeUInt32LE(sampleRate, 24);
  header.writeUInt32LE(byteRate, 28);
  header.writeUInt16LE(blockAlign, 32);
  header.writeUInt16LE(bitsPerSample, 34);
  header.write('data', 36, 'ascii');
  header.writeUInt32LE(dataSize, 40);
  return Buffer.concat([header, rawOrWav]);
}

function extractErrorMessage(err: unknown): {status: number; message: string} {
  const message = err instanceof Error ? err.message : 'Unexpected server error.';
  if (message.includes('GEMINI_API_KEY')) {
    return {status: 400, message};
  }
  if (message.includes('403') || message.includes('PERMISSION_DENIED')) {
    return {
      status: 403,
      message: 'API key permission denied. Check GEMINI_API_KEY in Settings > Secrets.',
    };
  }
  if (message.includes('429') || message.includes('RESOURCE_EXHAUSTED')) {
    return {
      status: 429,
      message: 'Rate limit or quota reached. Please wait a moment and try again.',
    };
  }
  return {status: 500, message};
}

const app = express();
app.use(express.json({limit: '2mb'}));

app.get('/api/health', (_req, res) => {
  res.json({ok: true});
});

app.post('/api/tts/single', async (req, res) => {
  try {
    const ttsAi = getTtsAiClient();
    const {text, role, voiceName, moodId} = req.body as {
      text?: string;
      role?: CharacterRole;
      voiceName?: VoiceName;
      moodId?: CartoonMoodId;
    };

    const cleanText = (text ?? '').trim();
    if (!cleanText) {
      res.status(400).json({error: 'Bolne ke liye kuch text likho!'});
      return;
    }

    const mood = getMoodConfig(moodId ?? 'STORYTIME_ROAST');
    const style = role === 'SIDE' ? mood.sideStylePrompt : mood.mainStylePrompt;
    const chosenVoice = voiceName ?? (role === 'SIDE' ? 'Fenrir' : 'Puck');

    const response = await ttsAi.models.generateContent({
      model: 'gemini-3.8-flash-tts',
      contents: [
        {
          role: 'user',
          parts: [
            {
              text: cleanText,
              speechMetadata: {style},
            },
          ],
        },
      ],
      config: {
        responseModalities: ['AUDIO'],
        speechConfig: {
          voiceConfig: {
            prebuiltVoiceConfig: {voiceName: chosenVoice},
          },
        },
      },
    });

    const base64Audio = response.candidates?.[0]?.content?.parts?.[0]?.inlineData?.data;
    if (!base64Audio) {
      throw new Error('No audio returned from TTS model. Please try again.');
    }

    const wavBuffer = ensureWavBuffer(Buffer.from(base64Audio, 'base64'));
    res.json({
      audioBase64: wavBuffer.toString('base64'),
      mimeType: 'audio/wav',
    });
  } catch (err) {
    const {status, message} = extractErrorMessage(err);
    res.status(status).json({error: message});
  }
});

app.post('/api/tts/dialogue', async (req, res) => {
  try {
    const ttsAi = getTtsAiClient();
    const {lines, mainCharacter, sideCharacter} = req.body as {
      lines?: {speaker: CharacterRole; moodId: CartoonMoodId; text: string}[];
      mainCharacter?: {name: string; voiceName: VoiceName};
      sideCharacter?: {name: string; voiceName: VoiceName};
    };

    const validLines = (lines ?? []).filter((l) => l.text && l.text.trim().length > 0);
    if (validLines.length === 0) {
      res.status(400).json({error: 'Kam se kam ek dialogue line likho!'});
      return;
    }

    const mainName = (mainCharacter?.name ?? 'Aarav').trim() || 'Aarav';
    const rawSideName = (sideCharacter?.name ?? 'Chintu').trim() || 'Chintu';
    const sideName =
      rawSideName.toLowerCase() === mainName.toLowerCase() ? `${rawSideName} Jr` : rawSideName;

    const mainVoice = mainCharacter?.voiceName ?? 'Puck';
    const sideVoice = sideCharacter?.voiceName ?? 'Fenrir';

    const hasMain = validLines.some((l) => l.speaker === 'MAIN');
    const hasSide = validLines.some((l) => l.speaker === 'SIDE');

    if (!hasMain || !hasSide) {
      const onlyRole: CharacterRole = hasMain ? 'MAIN' : 'SIDE';
      const firstMood = getMoodConfig(validLines[0].moodId ?? 'STORYTIME_ROAST');
      const style = onlyRole === 'MAIN' ? firstMood.mainStylePrompt : firstMood.sideStylePrompt;
      const chosenVoice = onlyRole === 'MAIN' ? mainVoice : sideVoice;
      const combinedText = validLines.map((l) => l.text.trim()).join(' ');

      const singleRes = await ttsAi.models.generateContent({
        model: 'gemini-3.8-flash-tts',
        contents: [
          {
            role: 'user',
            parts: [{text: combinedText, speechMetadata: {style}}],
          },
        ],
        config: {
          responseModalities: ['AUDIO'],
          speechConfig: {
            voiceConfig: {prebuiltVoiceConfig: {voiceName: chosenVoice}},
          },
        },
      });
      const base64Audio = singleRes.candidates?.[0]?.content?.parts?.[0]?.inlineData?.data;
      if (!base64Audio) {
        throw new Error('No audio returned from TTS model.');
      }
      const wavBuffer = ensureWavBuffer(Buffer.from(base64Audio, 'base64'));
      res.json({audioBase64: wavBuffer.toString('base64'), mimeType: 'audio/wav'});
      return;
    }

    const parts = validLines.map((line) => {
      const speaker = line.speaker === 'MAIN' ? mainName : sideName;
      const mood = getMoodConfig(line.moodId ?? 'STORYTIME_ROAST');
      const style = line.speaker === 'MAIN' ? mood.mainStylePrompt : mood.sideStylePrompt;
      return {
        text: `${speaker}: ${line.text.trim()}`,
        speechMetadata: {speaker, style},
      };
    });

    const response = await ttsAi.models.generateContent({
      model: 'gemini-3.8-flash-tts',
      contents: [{role: 'user', parts}],
      config: {
        responseModalities: ['AUDIO'],
        speechConfig: {
          multiSpeakerVoiceConfig: {
            speakerVoiceConfigs: [
              {
                speaker: mainName,
                voiceConfig: {prebuiltVoiceConfig: {voiceName: mainVoice}},
              },
              {
                speaker: sideName,
                voiceConfig: {prebuiltVoiceConfig: {voiceName: sideVoice}},
              },
            ],
          },
        },
      },
    });

    const base64Audio = response.candidates?.[0]?.content?.parts?.[0]?.inlineData?.data;
    if (!base64Audio) {
      throw new Error('No audio returned from multi-speaker TTS model.');
    }

    const wavBuffer = ensureWavBuffer(Buffer.from(base64Audio, 'base64'));
    res.json({
      audioBase64: wavBuffer.toString('base64'),
      mimeType: 'audio/wav',
    });
  } catch (err) {
    const {status, message} = extractErrorMessage(err);
    res.status(status).json({error: message});
  }
});

app.post('/api/script/enhance', async (req, res) => {
  try {
    const ai = getAiClient();
    const {text, role, moodId} = req.body as {
      text?: string;
      role?: CharacterRole;
      moodId?: CartoonMoodId;
    };

    const cleanText = (text ?? '').trim();
    if (!cleanText) {
      res.status(400).json({error: 'Pehle kuch text likho!'});
      return;
    }

    const mood = getMoodConfig(moodId ?? 'STORYTIME_ROAST');
    const roleDesc =
      role === 'SIDE'
        ? 'Sidekick Character (goofy, hyper-dramatic, funny Indian cartoon friend)'
        : 'Main Character (energetic, relatable, witty Indian animated YouTube storyteller)';

    const response = await ai.models.generateContent({
      model: 'gemini-4-hydrogen',
      contents: cleanText,
      config: {
        systemInstruction: `You rewrite short user lines into punchy, hilarious Hinglish (Hindi written in Roman script mixed with everyday English) in the energetic style of Indian animated storytime YouTube channels. Keep the user's original meaning intact, make the cadence snappy and spoken-word natural. Target speaker: ${roleDesc}. Target mood: ${mood.label}. You may include at most 1 or 2 expressive audio tags from [<laugh>, <gasp>, <breath>, |arey|, |bhai|, |haan|] where natural. Return ONLY the rewritten spoken line as plain text without quotes.`,
      },
    });

    const rewritten = (response.text ?? '').trim().replace(/^"|"$/g, '');
    if (!rewritten) {
      throw new Error('Script rewrite returned empty text.');
    }
    res.json({text: rewritten});
  } catch (err) {
    const {status, message} = extractErrorMessage(err);
    res.status(status).json({error: message});
  }
});

app.post('/api/script/scene', async (req, res) => {
  try {
    const ai = getAiClient();
    const {topic, moodId} = req.body as {topic?: string; moodId?: CartoonMoodId};
    const mood = getMoodConfig(moodId ?? 'STORYTIME_ROAST');
    const cleanTopic = (topic ?? '').trim() || 'Dost ke saath exam ki tayyari';

    const response = await ai.models.generateContent({
      model: 'gemini-4-hydrogen',
      contents: `Topic: ${cleanTopic}`,
      config: {
        systemInstruction: `You write hilarious, punchy 4-to-5 line cartoon banter scripts in natural Hinglish (Romanized Hindi + everyday English) inspired by Indian animated YouTube storytime channels. Characters: "MAIN" (expressive, fast-talking main hero storyteller) and "SIDE" (goofy, hyper-reactive funny sidekick). Mood focus: ${mood.label}. Sprinkle subtle vocal bursts like <laugh>, <gasp>, <breath>, |arey|, |bhai|, |haan| sparingly.`,
        responseMimeType: 'application/json',
        responseSchema: {
          type: Type.ARRAY,
          items: {
            type: Type.OBJECT,
            properties: {
              speaker: {type: Type.STRING},
              moodId: {type: Type.STRING},
              text: {type: Type.STRING},
            },
            required: ['speaker', 'moodId', 'text'],
          },
        },
      },
    });

    const rawJson = (response.text ?? '[]').trim();
    const parsed = JSON.parse(rawJson) as Array<{
      speaker?: string;
      moodId?: string;
      text?: string;
    }>;

    const lines = parsed
      .filter((item) => item.text && item.text.trim().length > 0)
      .map((item) => {
        const speaker: CharacterRole = String(item.speaker).toUpperCase().includes('SIDE')
          ? 'SIDE'
          : 'MAIN';
        const validMood = CARTOON_MOODS.find((m) => m.id === item.moodId)?.id ?? mood.id;
        return {
          speaker,
          moodId: validMood,
          text: String(item.text).trim(),
        };
      });

    if (lines.length === 0) {
      throw new Error('Could not generate scene lines. Try another topic.');
    }
    res.json({lines});
  } catch (err) {
    const {status, message} = extractErrorMessage(err);
    res.status(status).json({error: message});
  }
});

async function startServer() {
  if (process.env.NODE_ENV !== 'production') {
    const {createServer: createViteServer} = await import('vite');
    const vite = await createViteServer({
      server: {middlewareMode: true},
      appType: 'spa',
    });
    app.use(vite.middlewares);
  } else {
    const distDir = path.resolve(__dirname, 'dist');
    app.use(express.static(distDir));
    app.get('*', (_req, res) => {
      res.sendFile(path.join(distDir, 'index.html'));
    });
  }

  app.listen(PORT, '0.0.0.0', () => {
    console.log(`ToonDub Studio server listening on http://0.0.0.0:${PORT}`);
  });
}

startServer();
