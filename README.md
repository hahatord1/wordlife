# Words Limited (NeoForge 1.21.8)

A Minecraft mod inspired by Cash and Nico's "Minecraft, but WORDS are LIMITED".

- A floating **WORDS: 1000** counter replaces the name tag above each player's head.
- Your microphone is captured by **Simple Voice Chat** and transcribed **offline** by **Vosk**.
- Each recognized word subtracts 1 from your counter. Partial results update it while you talk.
- A red **TALKING** badge shows while you are speaking.
- Starting word count is configurable.

> **Status:** this source tree was written in an environment that could not reach Maven,
> NeoForge, or Modrinth, so it has **not been compiled or run**. See "Before you build" below.

---

## 1. Requirements

| Thing | Version |
|---|---|
| Minecraft Java Edition | 1.21.8 |
| NeoForge | 21.8.x (latest) |
| Simple Voice Chat | Version for 1.21.8 NeoForge (install on client and server) |
| Vosk English model | `vosk-model-small-en-us-0.15` (about 40 MB) |
| JDK (to build only) | 21 |
| Gradle (to build only) | 8.8 or newer, or use the wrapper |

## 2. Before you build: check these versions

Open `gradle.properties` and confirm each value:

- `neo_version`: the latest 21.8.x on https://neoforged.net/ (the value shipped is a placeholder).
- `moddev_version`: the latest ModDevGradle release (https://github.com/neoforged/ModDevGradle/releases).
- `voicechat_api_version`: the Simple Voice Chat API version that matches your installed SVC jar.
- `vosk_version`, `jna_version`: current Vosk and JNA releases.

## 3. Build the jar

```bash
cd wordslimited
gradle build            # or: ./gradlew build, after running `gradle wrapper` once
```

The mod jar is written to `build/libs/wordslimited-1.0.0.jar`. Vosk and JNA are copied into
that jar, so it's the only file you need besides Simple Voice Chat.

To test without installing: `gradle runClient` launches a dev Minecraft client.

## 4. Install with the Modrinth App

1. **Create a profile.** Open the Modrinth App, click *Create profile*, choose **Minecraft 1.21.8**
   and the **NeoForge** loader (latest 21.8.x).
2. **Install Simple Voice Chat.** Open the profile, click *Add content*, search
   "Simple Voice Chat", and install the version for 1.21.8 NeoForge.
3. **Add the mod.** Open the profile's folder (the folder icon) and copy
   `wordslimited-1.0.0.jar` into `mods/`. Or drag the jar into the profile's content list.
4. **Add the speech model.** Download `vosk-model-small-en-us-0.15.zip` from https://alphacephei.com/vosk/models,
   unzip it, and move the folder so it ends up at:
   `<profile folder>/config/wordslimited/vosk-model/`
   (The folder should contain subfolders like `am`, `conf`, and `graph`.)
5. **Launch** the profile and join a world or server.
6. **Set up your microphone** in Simple Voice Chat (press **V** or open Options → Voice Chat).
   Pick your mic and use voice activation or push-to-talk. Words are only counted when Simple
   Voice Chat sends your mic audio.
7. **Change the starting word count (optional).** Edit `wordslimited-common.toml`:
   - Singleplayer: `<world>/serverconfig/wordslimited-common.toml`
   - Server: `config/wordslimited-common.toml`

   Set `startingWords = 500` (for example), then rejoin. Applies on join.

Everyone who should see the counters needs the mod and Simple Voice Chat, and the server needs both too.

## 5. Project layout

```
build.gradle, gradle.properties, settings.gradle
src/main/resources/META-INF/neoforge.mods.toml
src/main/java/com/example/wordslimited/
  WordsLimitedMod.java         mod entry point, registers config and events
  Config.java                  startingWords (common) and voskModelPath (client)
  network/Networking.java      payloads: SpeechUpdate (client -> server), CounterSync (server -> clients)
  server/WordTracker.java      authoritative per-player counters, broadcast to clients
  server/ServerEvents.java     join/leave hooks
  client/ClientWordState.java  client copy of everyone's counter
  client/ClientEvents.java     draws "WORDS: N" + red TALKING above heads; TALKING timeout
  voice/WordsVoicechatPlugin.java   Simple Voice Chat plugin, hooks mic packets
  voice/SpeechEngine.java      Opus decode -> 16 kHz PCM -> Vosk -> word counts
  voice/WordCounter.java       partial/final word counting -> server
```

## 6. Known limitations

- Word counts are estimates. Vosk can revise a partial result after words were already counted,
  and those words are not refunded.
- Counters reset each time you join. They are not saved between sessions.
- Recognition accuracy depends on the small English model and your mic. Mumbling, fast speech,
  and background noise will reduce accuracy.
- The counter replaces the player's name tag. Change `ClientEvents.onNameTag` if you want
  both the name and the counter.

## 7. Before you rely on this: items to verify

These were written from knowledge of the NeoForge, Simple Voice Chat, and Vosk APIs, but I could not
check them against the real libraries. If the build fails, look here first:

- `RenderNameTagEvent` package and `setContent` signature (NeoForge 21.8).
- `ModConfigSpec` and `registerConfig` usage.
- Simple Voice Chat: `ForgeVoicechatPlugin`, `VoicechatPlugin`, `EventRegistration.registerEvent`,
  `MicrophonePacketEvent.getPacket().getOpusEncodedData()`, `VoicechatApi.createDecoder()`,
  and `OpusDecoder.decode(byte[])` returning `short[]`.
- Vosk Java: `new Model(String)`, `new Recognizer(Model, float)`, `acceptWaveForm(byte[], int)`,
  `getResult()`, `getPartialResult()`.
- The mic packet event fires only on the client; if SVC changed this, `SpeechEngine` needs adjusting.
