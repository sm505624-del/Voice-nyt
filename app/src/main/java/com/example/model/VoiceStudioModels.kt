package com.example.model

import java.util.UUID

enum class CharacterRole(val label: String, val defaultSpeakerName: String) {
  MAIN("Main Hero", "Aarav"),
  SIDE("Sidekick", "Chintu"),
}

enum class StudioMode(val label: String) {
  MAIN_ONLY("Main Hero"),
  SIDE_ONLY("Sidekick"),
  DUET_SCENE("Both (Duet)"),
}

enum class VoiceOption(
  val voiceName: String,
  val displayName: String,
  val subtitle: String,
) {
  PUCK("Puck", "Puck", "Youthful, punchy & energetic"),
  FENRIR("Fenrir", "Fenrir", "Bold, goofy & high-drama"),
  CHARON("Charon", "Charon", "Deep, deadpan & sarcastic"),
  ZEPHYR("Zephyr", "Zephyr", "Bright, fast & animated"),
  KORE("Kore", "Kore", "Sharp, expressive & crisp"),
}

enum class CartoonMood(
  val label: String,
  val shortTag: String,
  val mainStylePrompt: String,
  val sideStylePrompt: String,
) {
  STORYTIME_ROAST(
    label = "Storytime Roast",
    shortTag = "Classic NYT",
    mainStylePrompt =
      "Fast-paced, animated Indian Hinglish YouTube storyteller like comedic animation channels. Expressive high energy, sharp comedic pauses, relatable desi sarcasm, punchy delivery, natural conversational Hindi-English flow.",
    sideStylePrompt =
      "Quirky, goofy Indian Hinglish cartoon sidekick. High energy, dramatic reactions, funny interruptions, slightly exaggerated playful voice with crisp comedic timing.",
  ),
  FULL_DRAMA(
    label = "Full Drama & Panic",
    shortTag = "Dramatic",
    mainStylePrompt =
      "Over-the-top dramatic Indian animated narrator panicking hilariously in Hinglish. Wide pitch swings, shocked emphasis, urgent fast pacing, breathless comedic delivery.",
    sideStylePrompt =
      "Panicked cartoon sidekick screaming excuses in Hinglish. High-pitched squeaky urgency, nervous stammers, hilarious exaggerated alarm.",
  ),
  SARCASTIC_DEADPAN(
    label = "Sarcastic Deadpan",
    shortTag = "Deadpan",
    mainStylePrompt =
      "Dry, unimpressed, heavily sarcastic Indian Hinglish cartoon host. Sharp eye-roll tone, deliberate slow-then-fast timing, witty roasting cadence.",
    sideStylePrompt =
      "Cluelessly earnest yet cheeky cartoon sidekick in Hinglish. Innocent questioning tone mixed with sudden silly comebacks.",
  ),
  HYPER_COMEDY(
    label = "Hyper Comedy",
    shortTag = "Hyper",
    mainStylePrompt =
      "Super enthusiastic, loud, rapid-fire Indian cartoon comedy storyteller in Hinglish. Bouncy rhythm, excited bursts, big animated expressions.",
    sideStylePrompt =
      "Chaotic hyperactive cartoon sidekick bouncing off the walls in Hinglish. Super snappy, bubbly, mischievous comedic tone.",
  ),
  EMOTIONAL_FLASHBACK(
    label = "Dramatic Flashback",
    shortTag = "Flashback",
    mainStylePrompt =
      "Melodramatic Bollywood-parody animated storyteller in Hinglish. Mock-serious emotional weight, theatrical pauses, sudden comedic undercut.",
    sideStylePrompt =
      "Sympathetic yet hilariously dramatic cartoon sidekick in Hinglish. Sniffly mock-tragic tone with funny timing.",
  ),
}

data class CharacterConfig(
  val role: CharacterRole,
  val displayName: String,
  val voiceName: String,
  val speed: Float,
  val pitch: Float,
)

data class DialogueLine(
  val id: String = UUID.randomUUID().toString(),
  val speaker: CharacterRole,
  val mood: CartoonMood = CartoonMood.STORYTIME_ROAST,
  val text: String,
)

data class SamplePreset(
  val title: String,
  val mode: StudioMode,
  val mood: CartoonMood,
  val singleText: String,
  val dialogueLines: List<DialogueLine>,
)

object CartoonPresets {
  val vocalTags = listOf("<laugh>", "<gasp>", "<breath>", "|arey|", "|haan|", "|bhai|")

  val samples =
    listOf(
      SamplePreset(
        title = "Mummy Ki Chappal",
        mode = StudioMode.DUET_SCENE,
        mood = CartoonMood.FULL_DRAMA,
        singleText =
          "Arey bhai sun! Subah subah mummy ne jab mera report card dekha na, <gasp> unki chappal hawa mein bullet train ban gayi!",
        dialogueLines =
          listOf(
            DialogueLine(
              speaker = CharacterRole.MAIN,
              mood = CartoonMood.FULL_DRAMA,
              text =
                "Bhai kasam se bata raha hoon, jaise hi mummy ne report card khola <gasp> room ka temperature seedha minus ten ho gaya!",
            ),
            DialogueLine(
              speaker = CharacterRole.SIDE,
              mood = CartoonMood.HYPER_COMEDY,
              text =
                "|Arey| toh tu bhaaga kyun nahi? Chappal toh radar lock kar leti hai na bhai! <laugh>",
            ),
            DialogueLine(
              speaker = CharacterRole.MAIN,
              mood = CartoonMood.SARCASTIC_DEADPAN,
              text =
                "Haan genius! Main Spiderman hoon na jo deewar pe chadh jaunga? Seedha headshot pada!",
            ),
          ),
      ),
      SamplePreset(
        title = "500 Ka Udhaar",
        mode = StudioMode.DUET_SCENE,
        mood = CartoonMood.STORYTIME_ROAST,
        singleText =
          "Bhai dekho, dosti apni jagah hai, par jab paanch sau rupaye wapas maango toh saamne wala achanak network problem mein chala jata hai!",
        dialogueLines =
          listOf(
            DialogueLine(
              speaker = CharacterRole.MAIN,
              mood = CartoonMood.STORYTIME_ROAST,
              text =
                "Oye sun! Pichle mahine ke paanch sau rupaye kab de raha hai? Ab toh byaaj bhi lag gaya!",
            ),
            DialogueLine(
              speaker = CharacterRole.SIDE,
              mood = CartoonMood.EMOTIONAL_FLASHBACK,
              text =
                "|Bhai| kya bol raha hai? <breath> Meri awaaz cut rahi hai... hello? Hello? Tunnel mein aa gaya hoon!",
            ),
            DialogueLine(
              speaker = CharacterRole.MAIN,
              mood = CartoonMood.SARCASTIC_DEADPAN,
              text =
                "Tu mere saamne sofa pe baitha hai besharam! Phone kaat ke drama mat kar, GPay khol!",
            ),
          ),
      ),
      SamplePreset(
        title = "Gully Cricket",
        mode = StudioMode.MAIN_ONLY,
        mood = CartoonMood.HYPER_COMEDY,
        singleText =
          "Dekho gully cricket ka ek hi rule hota hai: jiska bat hota hai, <breath> wahi pehle batting karega, aur out hone par bolega ye toh trial ball thi! <laugh>",
        dialogueLines = emptyList(),
      ),
      SamplePreset(
        title = "School Surprise Test",
        mode = StudioMode.SIDE_ONLY,
        mood = CartoonMood.FULL_DRAMA,
        singleText =
          "Sir please aaj test mat lo! <gasp> Kal raat ko light chali gayi thi, aur meri kitaab billi chaba gayi, kasam se sir!",
        dialogueLines = emptyList(),
      ),
    )
}
