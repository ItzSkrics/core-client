# Core Client

A clean Minecraft **Java 1.21.11** client: your own launcher, plus a Fabric client mod.

```
CoreClient/
├─ client-mod/        Fabric mod (menu, HUD, keystrokes, zoom, toggle sprint)
├─ launcher/          Electron launcher (Microsoft login, auto-installs everything)
├─ brand/            Logo: mark, wordmark, lockup, app icon (SVG + PNG) and the scripts that build them
├─ previews/         GIFs of the launcher and in-game intro animations
├─ build-all.bat      One click: builds the mod, bundles it, makes the installer
└─ run-launcher-dev.bat  Runs the launcher without packaging (for tweaking)
```

## Auto-updates (how it works)

- **`ItzSkrics/core-client` (private):** holds the code.
- **`ItzSkrics/core-client-releases` (public):** holds only the installers and mod jars.

**Every push to `main` builds a new version.** The workflow compiles the mod, builds the Windows installer, numbers it `1.0.<build number>`, and publishes both as a release in the public repo.

- **Install once:** download `CoreClient-Setup-….exe` from github.com/ItzSkrics/core-client-releases/releases.
- **After that it updates itself:** the launcher checks on start and every 15 minutes. It downloads updates in the background and shows **"Update ready · Restart"** in the title bar. If you don't click it, the update installs when you close the launcher.
- **Mod updates arrive even sooner:** each time you press Play, the launcher grabs the newest client mod.

### One-time setup: pick ONE

**A. Easiest: make this repo public.** Go to github.com/ItzSkrics/core-client/settings, scroll down to **Danger Zone**, click **Change visibility** and choose **Public**. Releases are then published in this repo, with no token needed. Anyone could read the code, but nobody can change it.

**B. Keep the code private:**


1. **Create the public repo:** go to github.com/new, name it `core-client-releases`, set it to **Public**, and tick **Add a README** so it isn't empty.
2. **Create a token:** go to github.com/settings/personal-access-tokens/new.
   - **Token name:** `core-client releases`. **Expiration:** 1 year, or "No expiration".
   - **Repository access:** Only select repositories → `core-client-releases`.
   - **Permissions:** Repository permissions → **Contents: Read and write**.
   - Click **Generate token** and copy it.
3. **Add the token to the private repo:** go to github.com/ItzSkrics/core-client/settings/secrets/actions, then **New repository secret**. Name it `RELEASES_TOKEN`, paste the token as the value, and save.
4. **Run a build:** go to the **Actions** tab, open **Build & release Core Client**, and click **Run workflow**. Every push after that publishes automatically.

Until the token is set up, builds still run. You can download the installer from each run's **Artifacts** section, but those builds won't auto-update.

## Build it locally (optional)

You need two free tools installed once:

1. **Java 25 JDK**: https://adoptium.net (Temurin 25). The build tools need 25; the mod still runs on Java 21
2. **Node.js LTS**: https://nodejs.org

Then double-click **`build-all.bat`**. Builds made this way don't auto-update; only builds published through GitHub do.

## Logo & animations

The mark is a triangular shell made of three light pieces around a solid triangle core. The core always takes the **theme accent color**: cyan in the launcher, and whatever accent you pick in-game.

The intro plays in the same order in the launcher splash and the in-game main menu:
1. The three pieces of the shell fly in one after another and turn into place.
2. The triangle core pops in with the accent color and a flash of glow.
3. The logo zooms in.
4. **CORE** fades in underneath. In game, the buttons then rise in.

In the launcher you can click the splash to skip it. In game, the full intro plays once per session; after that the menu just fades in. While the game is getting ready, a small version of the logo pulses inside the Play button.

Logo files are in `brand/`. To change the logo, edit `brand/mark.py` (shape) or `brand/word.py` (text). Then run `brand/build.py` followed by `brand/make_launcher_html.py`; this rebuilds the SVGs, icons, in-game textures and the launcher page.

## What players get

**Launcher**
- **Layout like Lunar and Dawn:** a slim sidebar (Home, Mods, Settings, account) with full pages instead of pop-ups, a slowly drifting glow in your theme colour, and an "In game" card listing the controls.
- **Mods page (Modrinth):** search every Fabric 1.21.11 mod and filter by category or sort order. Installing pulls in required dependencies automatically. You can switch mods on and off or remove them, and mods you drop into the folder yourself show up too. Modrinth mods update when you press Play, or when you click "Check for updates".
- **Themes:** Cyan, Violet, Rose, Mint, Amber and Ice. The theme recolours the whole launcher, including the logo intro, the glow and the loading animation. By default the game's accent colour follows the launcher theme; you can turn that off in Settings.
- Sign in with Microsoft (the session is saved, encrypted)
- Installs Java 21, Fabric and the client mod automatically. Players don't need anything installed.
- Keeps performance mods updated from Modrinth: Sodium, Lithium, FerriteCore, Entity Culling, ImmediatelyFast (Iris shaders can be turned on)
- Memory slider, tuned G1 JVM flags, "join a server on launch", console view
- Mods players add to the `mods` folder themselves are never touched

**In game**
- **Cosmetics (35), all coloured from your skin:**
  - **Head:** Halo, Crown, Horns, Cat ears, Headband, Top hat, Wizard hat, Beanie, Antlers, Bunny ears, Headphones, Cyber visor, Propeller cap
  - **Back:** Wings, Core cape, Backpack, Dragon wings, Butterfly, Sword, Jetpack, Devil tail, Fox tail
  - **Aura:** Orbit shards, Crystals, Gyro rings, Spirit orbs, Cube pet
  - **Trail:** Sparkle, Embers, Flames, Hearts, Music notes, Snow, Soul fire, Enchant runes

  Pick them in the **Wardrobe** (pause menu), which shows a live, spinnable preview.

- **Colour grading (Right Shift → Colour):** plain sliders for Brightness, Contrast, Saturation, Vibrance, Temperature, Tint, Sharpness and Vignette, from -100 to +100 with 0 meaning no change. Changes show live on the world (not the HUD), the menu fades while you drag, right-click a slider to put it back to 0, and Reset all clears everything. With every slider at 0 the shader is off completely.
- **Keybinds (Right Shift → Keybinds):** change the keys for the Core menu, Zoom, Freelook, the Emote wheel, Toggle fullbright and Edit HUD. Click a keybind, press the new key (mouse middle and side buttons work too); Esc cancels, Backspace clears. They're normal Minecraft keybinds, so they also show under "Core Client" in Options → Controls.
- **Mod settings:** mods with options have a "•••" button on their card: Zoom (key, hold or toggle, zoom level, scroll to zoom, smooth zoom, cinematic camera), Freelook (key, hold or toggle), Fullbright (toggle key), Custom crosshair (style, colour, size, gap, outline), Time changer (any time of day), Emote wheel (key).
- **Mods (Right Shift → Mods):** Freelook (hold Left Alt), Fullbright, Zoom (hold C), Toggle sprint, custom Crosshair (Cross, Dot, Circle, Plus + dot; white or accent, keeps the attack cooldown), Time changer and Clear weather (only for you), Hide scoreboard, Hide effect icons.
- **3D you on the launcher:** the Home page shows your own skin in 3D, spinning on a glowing ring in your theme colour. Pick one of 10 animated poses (Idle, Walk, Run, Wave, Dance, Dab, Victory, Fight, Sneak, Fly) with the arrows or dots; it whirls round and the ring pulses when you switch, and it remembers your pick. Drag to spin it yourself. Built with skinview3d (MIT).
- **Menu backgrounds (Right Shift → Look → Menu background):** Liquid metal, Silk, Aurora, Gradient, Contours, Smoke, Stars, Panorama or Plain. All the animated ones are calm, slow, in your theme colour, and react to clicks.
- **Liquid metal menus:** every menu outside a world (Singleplayer, Multiplayer, Options, loading screens, Core's screens) sits on a full-resolution liquid chrome shader that slowly flows in your theme colour. Clicking drops a splash into the metal that ripples out across the screen (and carries over to the next screen), and menu buttons squash, flash and make a little water-drip sound when pressed.
- **Liquid metal main menu:** mercury-like blobs flow, merge and split behind the menu, the logo and CORE wordmark turn to chrome after the intro (the core of the logo is liquid metal in your theme colour), and the buttons are chrome with a sheen that sweeps across on hover. Everything follows your theme colour. Switch to the panorama or a plain background under Right Shift → Look → Menu background.
- **HUD style (Right Shift → HUD → HUD style):** Core (rounded), Vanilla (Minecraft's hotbar slot, so texture packs restyle it), Classic (square boxes, keys turn white when pressed) or Text only. Plus HUD size, value and label colours, label format (FPS 240, 240 FPS, [FPS: 240], 240), background opacity and text shadow, with a live preview.
- **More HUD modules:** Reach, Combo, Speed, Totems, Effects (icons and time left, blinks before running out), Target HUD (health of who you hit), Memory, Biome, Day counter.
- **Emotes (50):** hold **B** for the emote wheel, point at an emote and let go. The first page holds your 8 favourites. Flip pages with **Q / E**, the arrow keys, **1–8** or the side arrows, and press **F** on an emote to star or unstar it (right-click in the wardrobe works too). The 50 include Wave, Dab, Floss, Griddy, Robot, Running man, Air guitar, Drums, Boxing, Zombie, Chicken, Swim, Meditate, Sleep, Salute, Bow, T-pose and more; the dances loop until you move. Emotes use a full rig: elbows and knees bend (drawn from your own skin, sleeves and pants included), the torso turns and leans from the hips and carries the head and arms with it, and the hips can dip, squat or jump while the legs keep your feet on the ground. Dances are choreographed on a beat. Turn it off with Bendy limbs in the Emotes settings. The camera swings round so you can see yourself, and moving ends the emote. On a server running the Core relay, other Core players see your emotes too; everywhere else, only you see them.
- **Mod menu (Right Shift):** a sidebar with HUD, Gameplay, Emotes and Look categories, plus mod cards with descriptions and switches.
- **Panorama main menu:** the rotating world sits behind the Core menu. You can turn it off under Look.
- Custom main menu with the animated logo intro
- HUD: FPS, CPS, ping, coordinates, direction, armor and durability, server IP, clock, sprint status
- Keystrokes: WASD, LMB/RMB with CPS, and space, with smooth press fades
- **HUD editor:** drag modules anywhere (snaps to center), right-click to hide
- **Zoom:** hold `C` · **Toggle sprint** · 6 accent colors · HUD opacity · text shadow
- **Right Shift** or the "Core" button in the pause menu opens settings
- Settings save to `config/core-client.json`

The game files live in `%APPDATA%\.coreclient` (the launcher has an "Open game folder" button).

## Customising

| Want to change | File |
|---|---|
| Accent colors / menu colors | `client-mod/.../ui/Theme.java` |
| Main menu layout | `client-mod/.../screen/CoreMenuScreen.java` |
| Add a HUD module | `client-mod/.../hud/Hud.java` (add a `TextModule` line) |
| Launcher look | `launcher/src/ui/style.css` |
| Bundled performance mods | `MODS` list in `launcher/src/installer.js` |
| Version number | `client-mod/gradle.properties` and `launcher/package.json` |

## Notes

- Built against Fabric for 1.21.11 (Yarn `1.21.11+build.6`, Fabric API `0.141.7`). GitHub compiles it on every push.
- Windows may show a SmartScreen warning the first time because the installer isn't code-signed. Click "More info → Run anyway".
- Everything here is cosmetic or a vanilla-equivalent feature (no reach, no autoclicker), so it's safe on servers that allow clients like Lunar and Feather.
