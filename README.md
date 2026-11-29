# Creatorium Emotes

A NeoForge 21.1.265 (Minecraft 1.21.1) mod that puts the Curatorium Discord server's custom emojis
in Minecraft chat, animated ones included.

- Type `:name:` in chat and everyone with the mod sees the emoji. Discord messages relayed into the
  game show their emojis too. On Discord, game chat shows the real emoji (that part is done by
  [Curatorium Essentials](../curatorium-essentials)).
- The list stays current without restarts: Essentials' bot (Ashru) gets Discord's emoji events,
  and the server sends the new list to every player.
- The **emote button** above the right end of the chat box opens a grid of every emote. Typing
  `:cat` filters it. Click to type `:name:`; shift-click to pick several.
- **Tab** completes `:cat` to `:catjam:`.
- Hovering an emote in chat shows its name; shift-clicking puts `:name:` in your chat box.

## Where it goes

| Side | What it does | Needs |
|---|---|---|
| Server | Sends Essentials' emoji list to players with the mod (on join and on every change) | Curatorium Essentials 1.1.0+ with its Discord bot on |
| Client (modpack) | Downloads the images, draws them in chat, the picker | Nothing else |

Both sides are optional. A player without the mod joins as normal and sees `:name:` as text, and so
does a player with the mod on a server without it. Nothing is drawn until the server sends a list.

## How it works

- **Network:** one optional play channel, `creatorium_emotes:list`, carrying the whole list
  (name, Discord id, animated). There are no deltas: a few hundred emotes are a few KB.
- **Images:** from `https://cdn.discordapp.com/emojis/<id>.gif|.png?size=64`, four at a time, capped at
  1 MB each, cached in `<game dir>/creatorium_emotes/cache/<id>.*` (an id's image never changes).
  Decoded off the main thread; GIF frames are composited (offsets, disposal) and scaled to 32 px.
- **Drawing:** a font of its own, `creatorium_emotes:emoji`, added to the game's fonts after every
  resource reload (`FontManagerMixin`). Each emote has a Private Use Area character in that font,
  drawn from the emote's own texture. Animation swaps the frame inside that texture, and only for
  emotes drawn in the last 3 seconds. The text shadow is skipped for emotes.
- **Chat:** incoming messages (`ClientChatReceivedEvent`) are rewritten: each known `:name:` becomes
  that character in white, with the name on hover and as the shift-click insertion. The colours
  and click events around it are kept, unknown names stay as they are, and names match exactly
  first, then ignoring case (as Essentials does).

## Settings

`config/creatorium_emotes-client.toml`:

| Setting | Default | |
|---|---|---|
| `enabled` | `true` | Off leaves `:name:` as text and downloads nothing |
| `animate` | `true` | Off shows the first frame of animated emotes |

## Building

Build Curatorium Essentials first; this project compiles against the jar named by `essentials_jar`
in `gradle.properties`.

```
./gradlew build
```

The jar is `build/libs/creatorium_emotes-<version>.jar`. `./gradlew test` runs the unit tests.

### Dev runs

- `./gradlew runServer` / `./gradlew runClient` load any jars in `run/mods`. To test against the
  Essentials dev server, put this jar in `../curatorium-essentials/run/mods`, and the server's
  other two-sided mods (Create, Numismatics, Claims) in `run/mods` here.
- `./gradlew runClient -Pjoin=127.0.0.1:25570` joins that server straight away.
- The Essentials dev server uses the real bot, and its relay posts to the real Discord channels.
  Set `messageTypes` to `=none` in its `discord.toml` while testing.

## Default emojis

Discord's default emojis work too: type `:smile:`, `:thumbsup_tone3:`, `:flag_us:`..., or paste emoji characters
(messages relayed from Discord already contain them). They are drawn with [Twemoji](https://github.com/jdecked/twemoji)
(graphics CC-BY 4.0, Twitter, Inc. and contributors), downloaded from jsDelivr the first time each one appears and
cached in `creatorium_emotes/cache`. Shortcodes come from [discord-emoji](https://www.npmjs.com/package/discord-emoji) (MIT).
Turn them off with `defaultEmojis = false` in `config/creatorium_emotes-client.toml`. Rebuild the table with
`tools/build_default_emoji_table.py`.
