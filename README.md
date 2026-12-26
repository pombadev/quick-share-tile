# Quick Share Tile

A small Android app that adds a Quick Settings tile that opens Quick Share, for devices where the built-in tile is missing.

- Android 7 and later
- No ads, no trackers, no permissions requested
- Opens Google's Quick Share receive screen, or Samsung's Quick Share if that isn't available
- Uses the tile icon from the Quick Share already installed on the device, when there is one

## Build

On Ubuntu:

```sh
sudo apt install aapt apksigner zipalign dalvik-exchange libandroid-23-java default-jdk
./build.sh
```

This creates `QuickShareTile.apk`. The script signs with `key.jks` and generates one if it is missing. Keep that file private and reuse it: Android only installs an update over the existing app if both are signed with the same key.

`stubs/` holds compile-only declarations for newer Android APIs. They are not included in the APK.

Not affiliated with Google or Samsung.
