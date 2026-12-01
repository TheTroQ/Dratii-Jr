# Dratii Jr

Parcel tracking Discord bot written in Java. It polls the carriers below once an hour and sends
you a DM when a package changes status.

Supported carriers: InPost, Cainiao, PostNL, DPD, GLS, YunTrack.

## Setup

1. Copy `config.example.json` to `config.json` and fill in your values.
2. Run `./gradlew shadowJar` (or `gradlew.bat shadowJar` on Windows).
3. Start the bot with `java -jar build/libs/Dratii_Jr-<version>-all.jar`.

The bot reads/writes `packages/packs.json` relative to the working directory, so keep that
directory writable. Both files are git-ignored because they contain secrets and user data.

## Discord commands

- `/addpackage packagenumber:<number> carrier:<carrier> name:<friendly name>`
- `/removepackage` — shows buttons for the packages you track.

## Development

```bash
./gradlew build   # compile + run tests
./gradlew test    # tests only
```

The tracking interval is one hour. Requests are spaced by 60 seconds by default to stay polite
to the carrier APIs; override it with `-Dtracker.requestDelaySeconds=<seconds>`.
