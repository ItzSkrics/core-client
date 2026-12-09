# Core Client: notes for Claude

Owner: ItzSkrics. Core Client is a Minecraft Java 1.21.11 client: an Electron launcher (`launcher/`) and a Fabric client mod (`client-mod/`, Yarn 1.21.11+build.6, Fabric API 0.141.7+1.21.11, package `dev.coreclient`).

## How updates ship
- Pushing to `main` runs `.github/workflows/build.yml`, which builds version `1.0.<run number>`. Where it publishes: to this repo if the repo is public (built-in token); if private, to the public `ItzSkrics/core-client-releases` using the `RELEASES_TOKEN` secret; with neither, it only builds (installer in the run's Artifacts).
- Installed launchers self-update from those releases (electron-updater) and download the newest mod jar on every Play.
- So when the user asks for a change, the job is: edit, commit with a clear message (it becomes the release notes), push to `main`, then check the Actions run and report the result.

## Things to keep in mind
- The mod can't be compiled inside Claude's sandbox (Fabric/Mojang hosts are blocked there). CI is the compiler, so check the Actions run after pushing and fix any failure.
- The UI avoids vanilla widget/input APIs: buttons are `UiButton`, drawn by `UiScreen`, with clicks polled through GLFW. Keep it that way so version bumps break less.
- The logo comes from `brand/` (`mark.py`, `word.py`). Run `brand/build.py`, then `brand/make_launcher_html.py`. Edit `launcher/src/ui/index.template.html`, not `index.html`.
- The launcher's CSP blocks inline `style=""` attributes. Put styles in `style.css`.
