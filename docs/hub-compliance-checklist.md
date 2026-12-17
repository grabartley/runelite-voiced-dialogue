# Plugin Hub compliance record

What the [RuneLite Plugin Hub](https://github.com/runelite/plugin-hub) requires of
**Voiced Dialogue** (internal name `voiced-dialogue`) and how this repo satisfies it,
focused on the requirements the Hub review is strictest about: outbound network access,
third-party API usage, user-provided secrets, bundled binaries, and user consent. The
compliance story is **Cloud-only, no subprocess, no bundled binaries**: the plugin voices
dialogue solely through outbound HTTPS to the configured provider
(`generativelanguage.googleapis.com` for Google AI Studio, or `openrouter.ai`), spawns no
external process, and ships no engine, native library, or model.

This is the verification record. How the Hub listing itself works lives in
[`hub-submission.md`](hub-submission.md).

## Requirements

### Outbound HTTP uses the injected client only

**Verified.** No `new OkHttpClient()` / `new OkHttpClient.Builder()` anywhere in the cloud
path (`grep -rn "new OkHttpClient" src/` returns nothing). Every component receives
RuneLite's injected `OkHttpClient` and, where it needs different timeouts or a keepalive
pool, derives from it via `newBuilder()` (allowed):

- `VoicedDialoguePlugin.java`: `@Inject private OkHttpClient okHttpClient;`, passed into every
  network component.
- `OpenRouterTtsBackend.java`: derives a keepalive HTTP/1.1 client via
  `httpClient.newBuilder()...build()`; `OpenRouterTranslator` and the warm-up path share that
  derived client.
- `AiStudioTtsBackend.java`: derives its own keepalive client via
  `httpClient.newBuilder()...build()`; `AiStudioTranslator` shares that derived client.
- `OpenRouterUsageClient.java`: the `::voicedspend` balance read, using the injected client
  as-is.
- `speaker/wiki/WikiNpcClient.java`: optional NPC auto-learn lookups, also through the injected
  client.
- `panel/ChatheadImages.java`: chat-head pictures for the **NPC Voices** side panel, read from the
  OSRS Wiki by NPC name through the injected client.

### All network and synthesis stays off the game thread

**Verified.** `DialogueAudioService` runs synthesis on dedicated daemon executors: a 2-thread
bounded synthesis pool, a warm-up thread for the cloud connection handshake, a 2-thread prefetch
pool, and, for ambient chatter, a 6-thread synthesis pool and a playback pool. The cloud HTTP calls
for both providers execute on those threads.

The two ambient pools are the only ones not bounded by a fixed size and queue, so they are worth
stating plainly. The ambient synthesis queue is unbounded because ambient chatter must not silently
drop a speaker, and it is fed only by nearby NPCs talking on screen while the feature is switched
on, which is off by default. The playback pool has no configured maximum because its real limit is
how many audio lines the mixer will open; it starts at zero threads, takes one thread per bark
actually sounding rather than per bark queued, and retires idle threads after 30 seconds. Both are
daemon pools, both are shut down in `close()`, and a bark holds no thread at all while it waits on
its turn or on its own synthesis.

Ambient chatter also reads NPC positions on the game thread, once per tick per sounding bark, which
is a coordinate subtraction and no more. Nothing else about the feature touches the game thread. Disk cache
I/O also stays on those pool threads: the prefetch fast-path checks only the in-memory tier,
so the game thread never reads the on-disk cache. NPC auto-learn lookups run on their own
`tts-wiki-learn` daemon thread, the `::voicedspend` balance read runs on a dedicated
spend executor thread, and the side panel's wiki chat-heads load on a `tts-chathead` daemon
thread. User-facing notices are hopped back to the client thread via
`clientThread.invokeLater(...)` in `ChatNoticeManager`. The game thread never makes a network
call, reads the disk cache, or blocks on synthesis.

### Local files and the clipboard only on a player's click

**Verified.** The **NPC Voices** panel's **Export** and **Import** read and write only a file the
player picks in a `JFileChooser`, or the system clipboard, and only from the click that asked for
it. Nothing is uploaded: the JSON holds the player's own voice edits and stays local. An import is
parsed, validated, and sanitized with `DirectionSanitizer` before anything is written, and a file
over 1 MB is refused unread (`panel/NpcVoiceTransfer.java`).

### No subprocess, no `Thread.sleep`, no thread interrupt

**Verified.** `src/main` spawns no external process (`grep -rn "ProcessBuilder\|Runtime.*exec"
src/main` returns nothing), never sleeps a thread (`grep -rn "sleep(" src/main` returns nothing),
and never interrupts one (`grep -rn "Thread.currentThread\|\.interrupt(\|shutdownNow" src/main`
returns nothing).

Deliberate waits are a delayed `CompletableFuture` joined to completion rather than a sleeping
thread: the cloud retry backoff in `CloudBackendSupport`, and the 500 ms rate limit
`WikiCallThrottle` puts between wiki lookups. `CompletableFuture.join()` needs no
`InterruptedException` handling.

Two waits in `src/main` are interruptible, and nothing interrupts either. `DialogueAudioService`
gives an already-running worker a bounded two seconds per pool to finish while closing, on the
client thread only while the player is disabling the plugin. The playback thread in
`StreamingAudioPlayer` polls its chunk queue with a timeout, on its own thread, so a stream that
ends mid-flight releases it rather than parking forever.

Every executor is closed with `ExecutorService.shutdown()`, so a worker already running finishes on
its own and none is ever interrupted. `shutdown()` still lets a queued task start, so each pool
carries its own guard that makes an abandoned task a no-op before it can reach the network, the
disk, or the audio line:

| Pool | Guard checked before any work |
|---|---|
| Synthesis | `epoch` generation counter in `DialogueAudioService` |
| Warm | `closed` flag in `DialogueAudioService` |
| Prefetch | `prefetchEpoch` generation counter in `DialogueAudioService` |
| Ambient synthesis and playback | `ambientEpoch` generation counter in `DialogueAudioService` |
| `tts-wiki-learn` | `NpcLearningService.close()`, checked either side of the throttle wait and again once the wiki answers |
| `tts-spend` | `spendEpoch` generation counter in `VoicedDialoguePlugin` |

Cutting a line already playing is `DialogueAudioService.cutPlayback()`, which bumps the `epoch`
counter and stops the audio line.

### API keys are secrets, never logged, sent only to their own provider

**Verified.**

- Stored via the RuneLite config items `openRouterApiKey` and `googleAiStudioApiKey`, both
  declared `secret = true` (`VoicedDialogueConfig.java`), so RuneLite masks them in the UI and
  config store.
- Each key is read only to authenticate its own provider: the `Authorization: Bearer <key>`
  header in `OpenRouterTtsBackend`, `OpenRouterTranslator`, and `OpenRouterUsageClient`, and
  the `x-goog-api-key` header in `AiStudioTtsBackend` and `AiStudioTranslator`.
  Neither key is ever sent to the other provider's host.
- Never logged: error logs record HTTP status, content-type, generation id, and a body
  snippet, never the key or the `Authorization` header. No `log.*` statement references the
  key.
- Never bundled: the key only ever exists in the user's local RuneLite config.

### In-plugin consent / privacy notice for cloud

**Verified.** That dialogue text leaves the machine is disclosed in multiple places:

- First-run onboarding chat notice (`ChatNoticeManager`): "...Your dialogue text is then sent
  to that provider to be voiced. Until a key is set, lines stay silent."
- The **Voice Provider** setting names the service that receives the text and bills the calls.
- The Hub listing itself carries the off-machine-data `warning=` in the descriptor; the
  canonical disclosure text lives in [`hub-submission.md`](hub-submission.md).

### Graceful behaviour when outbound network is blocked or the key is invalid

**Verified by code audit** (re-verify by hand per below). Each backend
gates on `isAvailable()` (false when no key) and wraps every request in try/catch: non-2xx
responses, empty or undecodable audio, `IOException`, and unexpected
`RuntimeException` all return `null` after a one-time chat notice. Audio judged cut off still plays
but is not cached. A `null` synthesis result
leaves the single line unvoiced; nothing is thrown to the game thread. With no key set, the
line stays silent with a one-time "add your API key" notice naming the selected provider.

### No secrets or large binaries in the built jar

**Verified by inspecting `build/libs` after `./gradlew jar`.** The jar is ~547 KiB
(well under the Hub's 10 MiB limit) and contains only compiled classes plus three data
resources, all loaded via `getResourceAsStream`:

| Resource | Size | What it is |
|----------|------|------------|
| `npc-voices.json` | ~2.4 MiB uncompressed | Precomputed NPC race/gender/ethnicity + voice profile table + cache symbols for shared names |
| `expression-emotions.json` | ~1.5 KiB | Chat-head animation → emotion map |
| `profanity.txt` | ~1.0 KiB | Offline profanity blocklist |

No API keys, no model files, no native libraries, and no synthesis engine of any kind: the
plugin is Cloud-only and voices dialogue over HTTPS, so there is nothing to bundle and nothing
to download at runtime.

### Main sources compile under the Hub's Java 11 standard build

**Verified.** `build=standard` discards our `build.gradle` and compiles `src/main` at
`options.release=11`. Our own `compileJava` pins the same release level so a Java 12+ syntax or
API in main sources fails locally before it reaches the Hub. `src/main` carries no records,
pattern-matching `instanceof`, or other Java 12+ constructs; tests stay on release 17 and are
never built by the Hub.

## Hub listing text

From `runelite-plugin.properties` (the `version` is written by the `Release` workflow onto
each tagged release commit):

- **displayName:** Voiced Dialogue
- **author:** Graham Bartley
- **support:** https://github.com/grabartley/runelite-voiced-dialogue
- **description:** Voices NPC and player dialogue using cloud text-to-speech (Google AI Studio or OpenRouter).
- **tags:** tts, voice, dialogue, audio, immersion, accessibility, npc, speech, talk, text-to-speech
- **build:** standard

The descriptor's `warning=` disclosure text is kept in
[`hub-submission.md`](hub-submission.md).

## Re-verifying by hand

Code review confirms the above; the network-blocked path and jar contents are re-confirmed
by hand on the target machine (per `run-game-client`) whenever this record needs
re-validating:

1. Run with the network disabled or an invalid key and confirm dialogue stays silent with a
   single chat notice, no crash, and no game-thread exception in the logs.
2. Inspect `build/libs/*.jar` contents and confirm no API key, no model binary, no
   disallowed dependency.
3. Confirm the logs never print the API key.
