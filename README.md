# freej2me

![Java CI](https://github.com/hex007/freej2me/workflows/Java%20CI/badge.svg)

A free J2ME emulator with libretro, awt and sdl2 frontends.

Authors :
- David Richardson [Recompile@retropie]
- Saket Dandawate  [Hex@retropie]

---

## Controls

* `Q` and `W` for left and right softkeys.
* Arrow keys for nav, unless phone is set to "Standard", when arrow keys become 2, 4, 6, and 8.
* Numbers work as expected, the number pad is inverted (123 swap with 789, like a phone)
* `E` and `R` are alternatives to `*` and `#`.
* Enter functions as the Fire key or `5` on "Standard" mode
* ESC brings up the settings menu
* In the AWT frontend (freej2me.jar) `Ctrl+C` takes a screenshot and `+`/`-` can be used to control the window scaling factor

Click [here](KEYMAP.md) for information about more keybindings

## Phone profiles

Games written for a specific vendor expect that vendor's keycodes, so the codes a MIDlet receives for the softkeys, the Fire key and the arrows depend on the selected profile. The profile is chosen with a command-line flag, the settings menu item `Phone`, or the config file key `phone`:

* `Standard` — the default; softkeys `-6`/`-7`, Fire `53`, arrows map to the number keys `2`, `4`, `6`, `8`
* `Nokia` — softkeys `-6`/`-7`, Fire `-5`, arrows `-1`/`-2`/`-3`/`-4`
* `Siemens` — softkeys `-1`/`-4`, Fire `-26`, arrows `-59`/`-60`/`-61`/`-62`
* `Motorola` — softkeys `-21`/`-22`, Fire `-20`, arrows `-1`/`-6`/`-2`/`-5`
* `SonyEricsson` — softkeys `-6`/`-7`, Fire `-5`, arrows `-1`/`-2`/`-3`/`-4` (the same codes Nokia games expect), and the MIDlet is given the platform identification of a real Sony Ericsson handset: `microedition.platform` reports `SonyEricssonK750/JAVASDK` and `com.sonyericsson.imei` is set, both visible to `MIDlet.getAppProperty()` and `System.getProperty()`

The vendor codes overlap (`-1` is Nokia UP, Siemens SOFT1 and Motorola UP), so `Canvas.getGameAction()`, `getKeyCode()` and `getKeyName()` can only decode them when the matching profile is selected.

## Monochrome mode

Games run in color by default. Monochrome mode quantizes every frame to honest 1-bit output, rendered with a configurable ink and paper color pair. It is enabled with the `mono` command-line flag, the settings menu item `Monochrome`, or the config file key `mono:on`, and turned back off with the `color` flag.

The ink and paper colors come from presets, selected with a command-line flag or the settings menu item `Mono Colors`, and stored in the config file as `monofg`/`monobg` (hex RRGGBB):

* `white` — White/Black: fg `000000` on bg `ffffff`
* `green` — Green LCD: fg `0f380f` on bg `9bbc0f` (Game Boy DMG)
* `amber` — Amber LCD: fg `331900` on bg `ffb600`
* `blue` — Blue LCD: fg `e8f0ff` on bg `6f8fff`
* `elumin` — EL Backlight: fg `000000` on bg `005d52`

## Text size

The default FreeJ2ME font (12 pt) is roughly twice the size of a real handset font, so on small LCDs (96x64 and the like) a menu fits a single line, labels like `TIME` overflow their frames, and the softkey labels drawn at the bottom get clipped. Like the text size setting of real phones, the text size preset switches every font a MIDlet uses between two sizes:

* `medium` — the default: original FreeJ2ME desktop-font rendering, metrics unchanged from upstream
* `small` — a 5x7 bitmap font in the style of real handset fonts: 5x8 glyph cells, 6 px advance, 8 px line height.

The preset is chosen with a command-line flag, the settings menu item `Text Size`, or the config file key `font:Small|Medium`. It applies to every font the game requests — the default font and explicit `Font.getFont(...)` alike — so games that layout with `Font.getHeight()`/`stringWidth()` reflow themselves, and the emulator's Form/List/settings menu layouts follow the font height as well (at `medium` they are byte-identical to the old rendering). Strings with characters outside the bitmap (e.g. Cyrillic) fall back to the desktop font. Changing the size applies to a running game immediately, no MIDlet restart needed.

## Links
Screenshots:
  https://imgur.com/a/2vAeC

Discussion/Support thread:
  https://retropie.org.uk/forum/topic/13084/freej2me-support-thread

Development thread:
  https://retropie.org.uk/forum/topic/11441/would-you-like-to-play-nokia-j2me-games-on-retropie/

----
**FreeJ2ME Jar Compilation:**

>From the root directory, running the following commands:
>```
> > cd freej2me/
> > ant
>```
> Will create three different jar files inside `build/`:
>
> `freej2me.jar` -> Standalone AWT jar executable
> 
> `freej2me-lr.jar` -> Libretro executable (has to be placed on the frontend's `system/` folder, since it acts as a BIOS for the libretro core and runs J2ME jars)
>
>`freej2me-sdl.jar` -> Jar executable meant to be used in conjunction with SDL2
>
>Both the Libretro and SDL2 jar files need additional binaries to be compiled before use. Look at the additional steps below if you're going to use one of them.

**Building the SDL2 binary:**
>
>To build the SDL2 binary, run the following commands from the root directory:
> ```
> # SDL2 binary compilation
> > cd src/sdl2
> > make
> > make install
> ```
>
> SDL2 allows FreeJ2ME to run on a Raspberry Pi.

**Building the Libretro core**

> **For linux:**
>To build the libretro core, open a terminal in freej2me's folder run the following commands from there:
>```
># libretro core compilation
> > cd src/libretro
> > make
>```
>This will build `freej2me_libretro.so` on `src/libretro/`, which is the core libretro will use to interface with `freej2me-lr.jar`.
>
>Move it to your libretro frontend's `cores/` folder, with freej2me-lr.jar on `system/` and the frontend should be able to load j2me files afterwards.
>
>NOTE: The core DOES NOT WORK on containerized/sandboxed environments unless it can call a java runtime that also resides in the same sandbox or container, keep that in mind if you're running a libretro frontend through something like flatpak or snap for example.
>

> **For windows:**
>To build the libretro core for windows, first you'll need mingw, or MSYS2 64. **`This guide uses MSYS2`** as it's easier to set up and works closer to linux syntax.
>
> Download MSYS2-x86_64 and install it on your computer. By default it will create a linux-like 'home' folder on C:\msys64\home\ and will put a folder with your username in there. This is where you have to move the freej2me folder to, so: `C:\msys64\home\USERNAME\freej2mefolder` for example.
>
> With the folder placed in there you can build the core, open the MSYS2 UCRT64 terminal from your pc's start menu, and run the following commands:
>```
> # Installing 'mingw-w64' and 'make' on msys2
> > pacman -S mingw-w64-ucrt-x86_64-gcc
> > pacman -S make
>
> # libretro core compilation
> > cd freej2mefolder/src/libretro
> > make
>```
>This will build `freej2me_libretro.dll` on `freej2mefolder/src/libretro/`, which is the core libretro will use to interface with `freej2me-lr.jar`.
>
>Move it to your libretro frontend's `cores/` folder, with freej2me-lr.jar on `system/` and the frontend should be able to load j2me files afterwards.
>
>NOTE: The windows core has only been tested on Windows 10 x64.

----
**Usage (applies to AWT and SDL):**

Launching the AWT frontend (freej2me.jar) will bring up a filepicker to select the MIDlet to run.

Alternatively it can be launched from the command line: `java -jar freej2me.jar 'file:///path/to/midlet.jar' [width] [height] [scale] [flags]`
Where _width_, _height_ (dimensions of the simulated screen) and _scale_ (initial scale factor of the window) are optional arguments.

The AWT frontend additionally accepts any number of feature flags in any position after _width_ and _height_, in any order (a number in those positions is still taken as the _scale_). A later flag overrides an earlier one, so `mono color` launches in color:

* `mono` / `color` — turn monochrome mode on or off for this launch
* `nokia`, `siemens`, `moto` (or `motorola`), `sony` (or `sonyericsson`) — select the phone profile
* `white`, `green`, `blue`, `amber`, `elumin` — select the monochrome color preset
* `small`, `medium` — select the text size preset

Each flag is also written to the config file, so it persists for later runs. See the Phone profiles and Monochrome mode sections above for details.

The SDL2 frontend (freej2me-sdl.jar) accepts the same command-line arguments format, aside from the _scale_ option which is unavailable.

When running under Microsoft Windows please do note paths require an additional `/` prefixed. For example, `C:\path\to\midlet.jar` should be passed as `file:///C:\path\to\midlet.jar`

FreeJ2ME keeps savedata and config at the working directory it is run from. Currently any resolution specified at the config file takes precedence over the values passed via command-line.

---
**How to contribute as a developer:**
  1) Open an Issue
  2) Try solving that issue
  3) Post on the Issue if you have a possible solution
  4) Submit a PR implementing the solution

**If you are not a developer:**
  1) Post on discussion thread only

**Roadmap:**
  - Get as many games as possible to work well.
  - Document games that work well in the wiki
  - Reduce as many bugs as possible
