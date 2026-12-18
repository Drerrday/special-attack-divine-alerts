![Special attack and divine potion](icon.png)

# Special Attack & Divine Alerts

This passive RuneLite plugin plays the nine bundled recordings without setup. It never sends game input, displays overlays, downloads sounds or sends telemetry.

## Player settings

After approval, open the RuneLite Plugin Hub, search for **Special Attack & Divine Alerts**, install it and open its gear menu. This release has not been submitted. Use the developer launcher below for pre-release testing. The thin JAR requires RuneLite.

* **Special Attack Alerts** starts enabled. Turn the master checkbox off to mute the category while keeping individual settings. Each of 25%, 50%, 75% and 100% starts enabled with Full Sound. Select Short Sound or Custom Sound independently for each. A jump from 20% to 100% plays only the highest enabled crossing. Spending energy below a threshold rearms it.
* **Divine Potion Alerts** starts enabled. Set Warning Before Expiration to 5–20 seconds in one-second steps (default 10). Divine Warning Sound uses DivineExpire.wav unless you choose Custom Sound. One selection covers every potion. No second sound plays at expiry.
* **Sound tools** — Enable the plugin and open its gear settings. Under Sound tools, select an alert in **Alert to edit**. Click **Preview** to hear its current recording at master volume. Both checking and unchecking repeat the action. Preview works even when the individual gameplay alert is off.
* **Custom files** — Click **Choose WAV**, select a local recording and click Open. Cancel keeps your settings. Selecting a file switches only that alert to Custom Sound. Click Preview to listen immediately. Reopen plugin settings to refresh the path and dropdown. The recording stays on your computer, so keep it in place. To restore a bundled sound, change the dropdown in plugin settings. You can also enter the full local path including the .wav extension without quotes in the corresponding field. Use a regular 16-bit little-endian PCM WAV, mono or stereo, 44.1 or 48 kHz, up to 15 seconds and 3 MiB. A missing or invalid file uses the full recording or divine default. Check the RuneLite log for diagnostics. Avoid sensitive paths because RuneLite handles settings through its profile system.
* **Audio** — Master Alert Volume controls both categories from 0% (silent) to 100% (default). This uses software scaling. The system output must support the selected format. Each category has one worker and one pending slot. New alerts replace pending work in that category. RuneLite owns playback once started, so active clips can finish after disabling. To limit overlap, each category skips new sounds while two clips are expected to be playing.

## Timing and limitations

Each special attack threshold has its own 10-second cooldown. All divine warnings share a separate 10-second cooldown. Repeated triggers during those 10 seconds are skipped without extending the cooldown or queuing a delayed sound. A suppressed crossing never falls back to a lower threshold. Manual previews bypass cooldowns and leave them unchanged.

The first reliable logged-in tick establishes the baseline. VarbitChanged reports VarPlayerID.SA_ENERGY in tenths of a percent. Changes while disabled still update the baseline. Changing settings never initiates playback.

Divine super attack, super strength, super defence, ranging, magic, super combat, bastion and battlemage use eight gameval VarbitID potion timers. The first three correspond to attack, strength and defence. There are no additional ordinary divine melee potions in these definitions. The game normally grants five minutes (500 game ticks). The plugin reads remaining ticks directly each GameTick, following [RuneLite's timer implementation](https://github.com/runelite/runelite/blob/master/runelite-client/src/main/java/net/runelite/client/plugins/timersandbuffs/TimersAndBuffsPlugin.java). It ignores defence time covered by moonlight, allowing a tick of skew.

A timer increase replaces its previous deadline. Independent effects with different deadlines can warn separately. Simultaneous crossings produce one sound. The current setting applies to both sides of each crossing, so moving the warning past the current remaining time cannot trigger a late alert. An already delivered warning stays consumed until refresh. Missing or cleared timers produce no estimate. Login, hops and death discard prior state. An effect first seen inside the warning window stays silent. Warnings use the nearest nominal 600 ms tick, so server delays and audio device latency affect real time. Refreshes indistinguishable in successive server snapshots cannot be inferred.

## Audio Credits

The plugin author generated all nine bundled WAV recordings using the free plan from [ElevenLabs](https://elevenlabs.io). These recordings are intended for non-commercial use and are excluded from the project's BSD 2-Clause license. This notice grants no separate redistribution rights.

## Development and Plugin Hub

Use JDK 21 and the included Gradle wrapper. Run `./gradlew clean build` (Windows users can use gradlew.bat), then `./gradlew run` for developer mode. The project targets Java 11 bytecode and uses RuneLite latest.release. JUnit and Mockito are test-only. Test results appear in build/reports/tests/test/index.html. The configuration test uses RuneLite's real proxy and serialization with in-memory profile storage.

Before release, test in a live client with sound enabled. Check login at full energy, a natural crossing, multi-threshold restoration, spend and rearm, death, hopping mid-effect, potion refresh before and after warning, overlapping potions, simultaneous audio, mute, device compatibility, settings after restart and disabling during playback.

Keep the ElevenLabs support transcript with the release records. Review the applicable free-plan terms before publication and revisit licensing if the project accepts donations, sponsorships or other revenue. The BSD 2-Clause license covers the plugin code. The Gradle wrapper retains its upstream license. Publish the project root in a public Git repository. Follow the [Plugin Hub submission guide](https://github.com/runelite/plugin-hub#readme) and current rules. In a fork of plugin-hub add plugins/special-attack-divine-alerts with repository= followed by the HTTPS Git clone URL and commit= followed by the reviewed 40-character commit hash on the next line. Open a pull request explaining the passive alerts, bundled audio and optional read-only local WAV access. Maintainer review is required.
