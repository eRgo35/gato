# Store kit

Everything needed to redo the Google Play listing for a new release.

| Path | What |
|---|---|
| `listing.md` | App name, short and full description in English and Polish, ready to paste. |
| `graphics/icon-512.png` | Play app icon: the launcher foreground on `#FFCF3F`, 512×512, from `graphics/icon.svg`. |
| `graphics/feature-1024x500.png` | Play feature graphic, from `graphics/feature.svg` (fonts: Baloo 2 and Pixelify Sans from `app/src/main/res/font/`). |
| `screenshots/phone/` | 8 phone screenshots, 1080×2160 (Pixel 7 emulator `notae-api35-phone` at `wm size 1080x2160`), status bar blanked. |

## Graphics

`rsvg-convert` needs the app's fonts on fontconfig's path:

```bash
mkdir -p /tmp/gato-fonts && cp app/src/main/res/font/*.ttf /tmp/gato-fonts/
printf '<?xml version="1.0"?><fontconfig><include>/etc/fonts/fonts.conf</include><dir>/tmp/gato-fonts</dir></fontconfig>' > /tmp/gato-fonts/fonts.conf
FONTCONFIG_FILE=/tmp/gato-fonts/fonts.conf rsvg-convert docs/store/graphics/feature.svg -o docs/store/graphics/feature-1024x500.png
rsvg-convert docs/store/graphics/icon.svg -o docs/store/graphics/icon-512.png
```

Play wants 24-bit PNG with no alpha: `magick in.png -background white -alpha remove -alpha off PNG24:out.png`.

## Screenshots

1. Fresh install: `adb uninstall com.c2yz.gato; adb install app/build/outputs/apk/debug/app-debug.apk`.
2. `adb shell wm size 1080x2160` (Play rejects images over 2:1), and `adb shell wm size reset` afterwards.
3. Shots: first setup with Ginger picked (Look tab, then Personality tab scrolled to the sliders), home, Pet, Feed, Play (red dot caught), roaming over the Clock app (grant overlay with `adb shell appops set com.c2yz.gato SYSTEM_ALERT_WINDOW allow`, turn on **Let her roam**, open Clock), Settings scrolled to the bottom.
4. Avoid other brands' logos in the shots (no launcher with Google app icons).
5. `adb exec-out screencap -p > shot.png`, then blank the status bar (122 px on the Pixel 7 emulator at 1080×2160) with the colour just below it:
   `magick shot.png -fill "$(magick shot.png -format '%[pixel:p{5,125}]' info:)" -draw "rectangle 0,0,1079,121" shot.png`
