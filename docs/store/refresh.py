#!/usr/bin/env python3
"""Retakes the store screenshots in English and Polish and rebuilds the README's screenshot board.

Usage: docs/store/refresh.py SERIAL        (an API 35 phone emulator; see README.md here)
       docs/store/refresh.py --board       (only the board, from the screenshots already here)
Needs adb, ImageMagick and rsvg-convert, and a debug build of the app.
"""
import os, re, subprocess, sys, tempfile, time
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
STORE = ROOT / "docs/store"
APP = "com.c2yz.gato"
CLOCK = "com.google.android.deskclock"
W, H = 1080, 2160  # Play rejects images over 2:1
LANGS = {"en": "phone", "pl": "phone-pl"}


def run(*cmd, **kw):
    return subprocess.run(cmd, check=True, capture_output=True, **kw).stdout


class Phone:
    def __init__(self, serial, lang):
        self.serial, self.lang = serial, lang
        self.out = STORE / "screenshots" / LANGS[lang]
        self.out.mkdir(parents=True, exist_ok=True)
        res = "values" if lang == "en" else f"values-{lang}"
        tree = ET.parse(ROOT / f"app/src/main/res/{res}/strings.xml")
        self.text = {s.get("name"): (s.text or "").replace("\\'", "'") for s in tree.iter("string")}

    def sh(self, cmd):
        return run("adb", "-s", self.serial, "shell", cmd).decode()

    def bounds(self, label):
        """The box (left, top, right, bottom) of the first thing on screen with this text or description."""
        self.sh("uiautomator dump /sdcard/ui.xml")
        ui = ET.fromstring(run("adb", "-s", self.serial, "exec-out", "cat", "/sdcard/ui.xml"))
        for n in ui.iter("node"):
            if label in (n.get("text"), n.get("content-desc")):
                return tuple(map(int, re.findall(r"\d+", n.get("bounds"))))
        sys.exit(f"{self.lang}: '{label}' is not on the screen")

    def tap(self, name):
        l, t, r, b = self.bounds(self.text[name])
        self.sh(f"input tap {(l + r) // 2} {(t + b) // 2}")

    def open(self, **changes):
        """Starts Gato as Miso the ginger cat, with these settings changed."""
        s = dict(onboarded=True, roam=False) | changes
        flags = "".join(f'<boolean name="{k}" value="{str(v).lower()}" />' for k, v in s.items())
        prefs = (
            "<?xml version='1.0' encoding='utf-8' standalone='yes' ?><map>"
            '<string name="name">Miso</string><string name="nature">60.70.50.60</string>'
            '<string name="genes">ginger.stripe.slim.short.pointy.long.ink.pounce</string>'
            f'{flags}<int name="roamY" value="72" /></map>'
        )
        self.sh(f"am force-stop {APP}")
        run("adb", "-s", self.serial, "shell", f"run-as {APP} sh -c 'mkdir -p shared_prefs; cat > shared_prefs/gato.xml'", input=prefs.encode())
        self.sh(f"am start -W -n {APP}/.MainActivity")
        time.sleep(2)

    def shot(self, name):
        path = self.out / f"{name}.png"
        path.write_bytes(run("adb", "-s", self.serial, "exec-out", "screencap", "-p"))
        # Blank the status bar with the colour just below it. Play wants no alpha.
        below = run("magick", path, "-format", f"%[pixel:p{{5,{self.bar + 3}}}]", "info:").decode()
        run("magick", path, "-fill", below, "-draw", f"rectangle 0,0,{W - 1},{self.bar}", "-alpha", "off", "-strip", f"PNG24:{path}")
        print(path.relative_to(ROOT))

    def take_all(self):
        for app in (APP, CLOCK):
            self.sh(f"cmd locale set-app-locales {app} --locales {self.lang}")
        self.open()
        middle = self.bounds(self.text["poke"].replace("%1$s", "Miso"))
        self.bar = int(re.search(r"type=statusBars frame=\[0,0\]\[\d+,(\d+)\]", self.sh("dumpsys window")).group(1))
        poke = self.text["poke"].replace("%1$s", "Miso")
        self.shot("01-home")
        l, t, r, b = middle

        # Holding its side: it kneads and purrs. Reopened, so that it still stands in the middle.
        self.open()
        x, y = l + (r - l) * 9 // 32, t + (b - t) * 23 // 28
        hold = subprocess.Popen(["adb", "-s", self.serial, "shell", f"input swipe {x} {y} {x} {y} 5000"])
        time.sleep(1.3)
        self.shot("02-pet")
        hold.wait()

        self.open()
        self.tap("act_feed")
        time.sleep(1.4)
        self.shot("03-feed")

        # The dot is led to its nose; it stops there and plays.
        self.open()
        l, t, r, b = self.bounds(poke)
        self.tap("act_play")
        x, y = r - 60, b + 20
        self.sh(f"input swipe {x - 200} {y - 200} {x} {y} 400")
        time.sleep(2.6)
        self.shot("04-play")

        self.open(onboarded=False)
        self.shot("05-look")
        self.tap("tab_nature")
        self.sh("input swipe 80 1500 80 900 800")
        time.sleep(1.5)
        self.shot("06-personality")

        self.sh(f"appops set {APP} SYSTEM_ALERT_WINDOW allow")
        self.sh(f"pm grant {APP} android.permission.POST_NOTIFICATIONS")
        # The Clock shows a different tip each of the first times it opens; get them over with.
        clock = f"monkey -p {CLOCK} -c android.intent.category.LAUNCHER 1"
        for _ in range(3):
            self.sh(clock)
            time.sleep(4)
            self.sh(f"am force-stop {CLOCK}")
        self.open(roam=True)
        self.sh(clock)
        time.sleep(5)
        self.shot("07-roaming")

        self.open()
        self.tap("act_nap")
        time.sleep(3.5)
        self.shot("08-nap")


def screenshots(serial):
    apk = ROOT / "app/build/outputs/apk/debug/app-debug.apk"
    adb = ["adb", "-s", serial]
    run(*adb, "install", "-r", apk)
    run(*adb, "shell", f"wm size {W}x{H}; dumpsys battery unplug")  # on the charger it would only nap
    try:
        for lang in LANGS:
            Phone(serial, lang).take_all()
    finally:
        run(*adb, "shell", "wm size reset; dumpsys battery reset")


def board():
    """Four of the English screenshots in phone frames: docs/images/readme/showcase.png."""
    phones = [
        ("02-pet", "Pet it", "#FF9FC0"), ("04-play", "Play", "#B5E36B"),
        ("06-personality", "Make your own", "#FFCF3F"), ("07-roaming", "Let it roam", "#5BC0EB"),
    ]
    ink, pw, ph = "#1B1B1B", 360, 692
    parts = []
    for i, (shot, label, color) in enumerate(phones):
        x, y = 72 + i * 432, 56
        lw = 78 + len(label) * 19
        lx = x + (pw - lw) / 2
        parts.append(f'''
  <rect x="{x + 10}" y="{y + 12}" width="{pw}" height="{ph}" rx="44" fill="{ink}" opacity="0.18"/>
  <rect x="{x}" y="{y}" width="{pw}" height="{ph}" rx="44" fill="{ink}"/>
  <clipPath id="s{i}"><rect x="{x + 14}" y="{y + 14}" width="{pw - 28}" height="{ph - 28}" rx="30"/></clipPath>
  <image href="{shot}.png" x="{x + 14}" y="{y + 14}" width="{pw - 28}" height="{ph - 28}" preserveAspectRatio="xMidYMid slice" clip-path="url(#s{i})"/>
  <rect x="{lx + 6}" y="782" width="{lw}" height="64" rx="32" fill="{ink}"/>
  <rect x="{lx}" y="776" width="{lw}" height="64" rx="32" fill="{color}" stroke="{ink}" stroke-width="5"/>
  <text x="{x + pw / 2}" y="821" text-anchor="middle" font-family="'Baloo 2'" font-weight="800" font-size="38" fill="{ink}">{label}</text>''')
    svg = f'''<svg xmlns="http://www.w3.org/2000/svg" width="1800" height="890" viewBox="0 0 1800 890">
  <pattern id="d" width="40" height="40" patternUnits="userSpaceOnUse"><rect x="17" y="17" width="6" height="6" fill="{ink}" opacity="0.06"/></pattern>
  <rect width="1800" height="890" rx="40" fill="#FFF7DC"/><rect width="1800" height="890" rx="40" fill="url(#d)"/>{"".join(parts)}
</svg>'''
    out = ROOT / "docs/images/readme/showcase.png"
    with tempfile.TemporaryDirectory() as tmp:
        tmp = Path(tmp)  # rsvg-convert only loads images that lie next to the SVG
        for shot, *_ in phones:
            (tmp / f"{shot}.png").write_bytes((STORE / f"screenshots/phone/{shot}.png").read_bytes())
        (tmp / "board.svg").write_text(svg)
        (tmp / "fonts.conf").write_text(
            '<?xml version="1.0"?><fontconfig><include>/etc/fonts/fonts.conf</include>'
            f'<dir>{ROOT / "app/src/main/res/font"}</dir></fontconfig>')
        run("rsvg-convert", tmp / "board.svg", "-o", tmp / "board.png", env={**os.environ, "FONTCONFIG_FILE": str(tmp / "fonts.conf")})
        run("magick", tmp / "board.png", "-strip", "-colors", "256", out)
    print(out.relative_to(ROOT))


if __name__ == "__main__":
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    if sys.argv[1] != "--board":
        screenshots(sys.argv[1])
    board()
