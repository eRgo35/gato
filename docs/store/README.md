# Store kit

Everything needed to redo the Google Play listing for a new release.

| Path | What |
|---|---|
| `listing.md` | App name, short and full description in English and Polish, ready to paste. |
| `graphics/icon-512.png` | Play app icon: the launcher foreground on `#FFCF3F`, 512×512, from `graphics/icon.svg`. |
| `graphics/feature-1024x500.png` | Play feature graphic, from `graphics/feature.svg` (fonts: Baloo 2 and Pixelify Sans from `app/src/main/res/font/`). |
| `screenshots/phone/`, `screenshots/phone-pl/` | 8 phone screenshots in English and in Polish, 1080×2160, taken by `refresh.py`. |
| `whatsnew/` | Release notes per Play language, at most 500 characters each. |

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

`refresh.py` takes all of them in both languages and rebuilds the README's screenshot board from the English ones:

```bash
./gradlew assembleDebug && docs/store/refresh.py emulator-5554
```

It needs a running API 35 phone emulator with the Clock app (a Google APIs image) and replaces the Gato data on it. It
sets the size to 1080×2160 (Play rejects images over 2:1), blanks the status bar and puts the size back. To change what
a shot shows, edit `take_all`. Look at the result before committing, and keep other brands' logos out of the shots.
`docs/store/refresh.py --board` rebuilds only the board.

## For a new release

1. Run `refresh.py` if the screens changed.
2. Update `listing.md` if there is something new to say, and paste it into Play Console.
3. Rewrite `whatsnew/*.txt`: the release workflow sends them to Play with the bundle.
