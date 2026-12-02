# Galaxy XR modules for AZJ2

KernelSU GXR modules for Samsung Galaxy XR SM-I610 running
`UML2.260301.001.I610UES3AZJ2` (Android 14). Maintained by
[booinspace](https://github.com/booinspace).

These are module ZIPs installed after temporary root is active. The separate
[Galaxy XR root project](https://github.com/booinspace/galaxyxr-root) supplies
DirtyFrag, KernelSU GXR and root instructions.

Download the 14 enabled ZIPs and matching Manager APK from the
[30 November AZJ2 release](https://github.com/booinspace/galaxyxr-modules/releases/tag/azj2-modules-2026.11.30).
Verify the ZIPs against its `SHA256SUMS`. The older KernelSU GXR Manager still
installs these ZIPs, but leaves their checkboxes off. Install the Manager APK
from that release to have new modules enabled after installation. Temporary
root through DirtyFrag is still required after a full power cycle.
Saved Workspaces adds native Recents layouts and smooth **Follow me**, including
head roll for lying on your side. Switching Follow me off keeps the final position
and angle. Both roll directions and stopping while tilted are confirmed on AZJ2;
read the [install and workspace guide](modules/saved-workspaces/README.md).
Built packages and checksums are published through GitHub Releases. This
repository tracks source, documentation, tests and build scripts.
Window Controls 0.1.82 adds ambient light around the focused app in Home Space
passthrough. Adjust the glow and toggle the app audio mixer from **Action**.
Settings apply live after the updated module starts. [Download Window Controls 0.1.82](https://github.com/booinspace/galaxyxr-modules/releases/tag/window-controls-v0.1.82-azj2).

Window Controls now includes **hand positional rotation**: grab a window to
move it and turn your hand to rotate it in pitch, yaw and roll. Action opens
settings for curvature, borderless windows, rotation and rotation while
grabbing. Grab rotation is off by default; the sliders remain available.
The movement outline, resize corners and resize motion follow the rotated
window. The maximum movement distance is ten times the stock limit; the
near limit stays unchanged. The user confirmed extended reach and correct
outward/inward resizing while tilted on AZJ2. See
[feature settings and wrist grabs](docs/CURVATURE.md#feature-settings-and-wrist-grabs).

Updates stop the existing runtime cleanly before replacing the package.
Enable the new version and use one GXR Soft restart. The user confirmed the
0.1.30 update and automatic activation with Home and window features working
before opening Action. ADB verified the automatic-start version and live
process identity.
Updating from 0.1.24 or earlier can still require one final full reboot because
the old package's shutdown guard runs before replacement.

The combined build includes [boundary alignment](docs/BOUNDARY-ALIGNMENT.md)
by default. It uses the window's actual transform and keeps stock move events
and resize input intact.

Version **0.1.30** also raises Home's pin limit to 50. It keeps the
five-column tiles and panel size, adding vertical scrolling above 10 apps.
See the [Home pins guide](docs/HOME-PINS.md).
Candidate 0.1.63 clips scrolling app rows inside their existing area so they
cannot draw over the system toolbar. Icon sizes stay unchanged; headset
validation of this layout fix is pending.
Window Controls starts after restart coordination and runtime readiness checks,
with no fixed SystemUI-age delay. The restart hook queues startup automatically;
same-boot crash quarantine remains active.

| Module | What it does | Creator and source | Guide |
| --- | --- | --- | --- |
| Quick Settings pinch (experimental, integrated into Window Controls) | Left thumb–index hold toggles the native Quick Settings panel; optional immediate trigger, tracking/release guards and saved settings; confirmed working on AZJ2 | [booinspace](https://github.com/booinspace), using AZJ2's native Quick Settings action | [Use, limitations and build](modules/quick-settings-gesture/README.md) |
| App audio mixer (experimental, integrated into Window Controls) | Native volume-panel sliders, saved levels, bypass, reset and simultaneous media playback; AudioTrack/MediaPlayer only; confirmed working on AZJ2 | [booinspace](https://github.com/booinspace), using Android playback and VolumeShaper APIs | [Use, limitations and build](modules/audio-mixer/README.md) |
| Passthrough blend (experimental, integrated into Window Controls) | Native Quick Settings slider blends the selected Home environment with camera passthrough; Home only; installation confirmed, blend visuals pending | [booinspace](https://github.com/booinspace), using AZJ2's native mixed-reality state manager | [Use and build](modules/quick-settings-gesture/README.md#passthrough-blend) |
| SystemUI Optimization (experimental AZJ2 port) | Removes duplicate swapchain waits, corrects depth selection and coalesces hidden-panel updates; exact AZJ2 library gates; activation and stock restoration verified, performance unmeasured | [4uva4ek](https://github.com/4uva4ek/galaxyxr-modules/releases/tag/systemui-optimization%2Fv0.4.0); AZJ2 port by [booinspace](https://github.com/booinspace) | [Comparison, install and build](modules/systemui-optimization/README.md) |
| OpenXR QUALITY (experimental AZJ2 port) | Holds the head-tracking QUALITY camera request during visible OpenXR sessions, with thermal and cleanup guards; device activation untested | [4uva4ek](https://github.com/4uva4ek/galaxyxr-modules/tree/9f096dfc79e72f180410bcfa5ba32b566734f62b/modules/openxr-quality); AZJ2 port by [booinspace](https://github.com/booinspace) | [Install, build and validate](modules/openxr-quality/README.md) |
| Wi-Fi ADB | Authenticated ADB TCP on port 5555; unchanged upstream 1.0.2 packaged for this collection and confirmed working on AZJ2 | [4uva4ek](https://github.com/4uva4ek/galaxyxr-modules/tree/9f096dfc79e72f180410bcfa5ba32b566734f62b/modules/wifi-adb); pinned packaging by [booinspace](https://github.com/booinspace) | [Install, connect and build](modules/wifi-adb/README.md) |
| Window controls | Curvature, white-rim removal, pill auto-hide, wrist rotation, aligned move/resize boundaries, 10× movement distance, sliders, 50 Home pins, and movable/resizable app pins, including eligible preinstalled apps, over immersive apps with gaze fading and continued VR input | Curvature by [BlueScorpioVR](https://github.com/BlueScorpioVR/galaxyxr-modules); AZJ2 integration, borderless, rotation, app pins, Home pins and recovery by [booinspace](https://github.com/booinspace); ART/CMC patch by [pandasauce](https://github.com/frida-packages/frida-java-bridge/pull/410); dispatch patch based on [Kolektori's work](https://github.com/frida-packages/frida-java-bridge/pull/401) | [Install, use, build and recover](docs/CURVATURE.md) |
| Saved Workspaces (experimental) | Standalone native Recents workspace previews; restores facing-relative app layouts, sizes, rotation, curvature and pins; optional smooth Follow me with head roll; pauses outgoing media | [booinspace](https://github.com/booinspace), using the Window Controls adapter | [Workspace guide](modules/saved-workspaces/README.md) |
| Wear-aware display blanking | Development 0.2.0: panel off after 60 seconds without eyes while worn; 16 ms eye polling while blanked; keeps removal sleep | [booinspace](https://github.com/booinspace), using the stock AZJ2 wear, eye and display APIs | [Wear/display guide](modules/wear-dim/README.md) |
| Mic gain boost | Action UI with live 0–40 step gain control, global or Virtual Desktop-only scope, and a local 10-second recording/playback test | [BreadDoesStuff](https://github.com/BreadDoesStuff/galaxy-xr-modules); AZJ2 port and Action UI by [booinspace](https://github.com/booinspace) | [Mic guide](modules/mic-gain-boost/README.md) |
| Passthrough anywhere | Toggles camera passthrough in an immersive app with a double-tap | [BreadDoesStuff](https://github.com/BreadDoesStuff/galaxy-xr-modules); AZJ2 port by [booinspace](https://github.com/booinspace) | [Passthrough guide](modules/passthrough-anywhere/README.md) |
| No low-light toast | Suppresses the low-light signal while retaining the dim-light pipeline | [BreadDoesStuff](https://github.com/BreadDoesStuff/galaxy-xr-modules); AZJ2 port by [booinspace](https://github.com/booinspace) | [Low-light guide](modules/no-lowlight-toast/README.md) |
| QuestLHSync alignment (experimental) | Aligns PC SteamVR Lighthouse devices with Galaxy XR over Virtual Desktop; does not inject native Home Space controllers | [stearnsbq](https://github.com/stearnsbq/questlhsync-galaxy-xr) and [CreoleVR](https://github.com/CreoleVR/QuestLHSync); AZJ2 build/lifecycle by [booinspace](https://github.com/booinspace) | [Lighthouse guide](modules/questlhsync/README.md) |
| Framebuffer10 (experimental) | Requests 10-bit SDR output with locally generated compositor shader corrections | [4uva4ek](https://github.com/4uva4ek/galaxyxr-modules/tree/main/modules/framebuffer10); AZJ2 port by [booinspace](https://github.com/booinspace) | [Colour output guide](modules/framebuffer10/README.md) |
| MV-HEVC eye fix (experimental) | Corrects left-primary spatial-video eye order in Gallery XR; does not change gaze tracking | [AngelDark92](https://github.com/AngelDark92), via [4uva4ek's repository](https://github.com/4uva4ek/galaxyxr-modules/tree/main/modules/mvhevc-eye-fix); AZJ2 lifecycle by [booinspace](https://github.com/booinspace) | [Video guide](modules/mvhevc-eye-fix/README.md) |
| Root face tracking (experimental) | Vendor perception relay for per-eye gaze, pupils, face and tongue; separate Windows receiver | [compdoge](https://github.com/compdoge/gxr-root-ft); AZJ2 trace isolation and lifecycle by [booinspace](https://github.com/booinspace) | [Headset guide](modules/root-face-tracking/README.md), [PC receivers](companions/face-tracking/README.md) |
| Virtual Desktop gaze fix (Windows companion) | VRCFaceTracking DLL correcting avatar gaze when the head rolls; install on the PC | [SinonVT](https://github.com/SinonVT/GalaxyXR-EyeTracking-Fix-Virtual-Desktop) and [guygodin](https://github.com/guygodin/VirtualDesktop.VRCFaceTracking); numeric fix/build by [booinspace](https://github.com/booinspace) | [PC install guide](companions/vd-eye-fix/README.md) |

The three new experimental headset ports have AZJ2 identity and host checks,
but have not been activated or tested on the headset. Install and test one at
a time; their guides distinguish build evidence from live behavior. The
Windows gaze fix passes 1,050 direction/roll/scale checks and invalid-input
checks, but still needs a live VRCFaceTracking test. These builds are separate
from the previously published release linked above.

The [OpenXR QUALITY investigation](docs/LIGHTHOUSE-AND-QUALITY.md#openxr-quality)
explains its conditional 60 FPS camera request. The [AZJ2 port](modules/openxr-quality/README.md)
rebuilds the controller for the reviewed framework policy and keeps the vendor,
thermal and recovery checks. Live activation and any tracking improvement remain
unverified. No native Home Space Lighthouse bridge is included.

The Window Controls runtime stayed enabled and resumed automatically after two
consecutive GXR Soft restarts on the AZJ2 headset. The second device test
confirmed curvature, rotation, rim/pill hiding, dragging and app input. The
90-second startup gate is a workaround; the native startup crash that prompted
it has not been fully diagnosed. Extended idle/wake stability remains
unverified. The user has also tested all three BreadDoesStuff ports and
the earlier wear-aware dimming on AZJ2 and reports them working. The new
0.2.0 panel-blanking behavior and live/global mic controls require device
validation. The 16 ms eye-poll interval is not a measured display wake latency.

The experimental [wear-aware display module](modules/wear-dim/README.md) is a
standalone process. The [firmware hold guide](docs/FIRMWARE-HOLD.md)
records the reversible OTA-agent block applied to keep the headset on AZJ2.

## Window controls

Opt-in [immersive app pins](docs/IMMERSIVE-PINS.md), by booinspace,
adds a native overlay launcher and eye-driven fading to the combined runtime.
The user confirmed that 0.1.54 supports wrist rotation on ordinary windows before
opening their menus, rapid menu dismissal, and returning from Steam Link to pin
another app. Pinned apps support gaze fading, dragging, rotation and resizing,
with VRChat joystick forwarding while looking at the pin. Exported logs match
the live SystemUI identity and contain no fatal error or quarantine. The user
also confirmed that 0.1.56 removes the remaining immersive-view dimming while
retaining pin fading and joystick input.
Versions 0.1.39 and 0.1.40 contain a native brightness-helper lifetime bug and
must stay disabled. The current candidate retains native code/storage through
teardown and keeps VR focus separate from pin-pointer input. Version 0.1.56
also suppresses the renderer's separate fullscreen scrim while only owned pins
are visible over an immersive app. It keeps pin gaze fading and input routing
unchanged and reports the scrim's original alpha in diagnostics. The matching
device export records 3,784 suppressed positive-alpha scrim frames and no fatal
error. Extended idle/wake remains unverified.

Install the combined Window Controls ZIP through **KernelSU GXR → Modules →
Install from storage**. Keep separate Borderless and any previously installed
standalone Rotation module off.
The combined module owns all window features through one injector, Java
bridge, menu layout and rollback supervisor.

After enabling it, use one **KernelSU GXR Soft restart**. The module starts
automatically after cleanup hooks and a single-use handoff authorize the new
SystemUI process. Keep the module enabled for later Soft restarts. Startup
waits for a **90-second SystemUI process age** in the confirmed 0.1.56 build;
that ZIP has no additional Borderless delay. After it reaches RUNNING,
fully close and reopen an app window. The delay does not retrofit an already
restored window. The rim and resting pill hide; pointing at the top reveals
the pill and retains dragging. The app's top menu contains Curve/Flatten,
curvature strength, Pitch, Yaw, Roll and Reset rotation.

The confirmed package is `gxr-window-curvature-0.1.56-azj2-startup-test-disabled.zip`.
The separate 0.1.57 experiment removes the fixed age delay while retaining
readiness, firmware, identity and quarantine checks. Its automatic RUNNING report
matched the new live SystemUI before Action, at approximately 43 seconds of
process age, and the user confirmed working window controls. Cold-boot and
repeated early-start stability remain unverified; see the
[startup experiment](docs/CURVATURE.md#zero-age-startup-experiment).

Version 0.1.60 retains that startup path and addresses Android focus staying
on a pin after interaction. It returns focus to the unique visible immersive
task while retaining the pin's pointer path. It also hides system hand outlines
in immersive view until a pin needs interaction. The user confirmed both fixes
working on AZJ2. See [pin focus and hands](docs/IMMERSIVE-PINS.md#android-focus-and-hand-outlines).
The build includes an ART/CMC bridge patch and checks the exact ART library hash before
attachment.
Recovery is built in: after a cold boot, module startup preserves diagnostics
and acknowledges the previous boot's session automatically. **Action** starts
the enabled module if needed and exports logs. Same-boot quarantine stays
blocked unless a clean planned restart explicitly authorizes the replacement
SystemUI process. The module never enables its own checkbox.
See the [window guide](docs/CURVATURE.md) for setup, limits and recovery.

## Build and source

- [Install from the KernelSU GXR catalogue](docs/MODULE-CATALOGUE.md)

The module builders share [gxr_build.py](scripts/gxr_build.py) for packaging,
installer validation and common compiler helpers. See [building and checks](docs/BUILDING.md).
Rotation is included in Window Controls; there is no separate Rotation package.

- [OpenXR QUALITY AZJ2 build](scripts/build-openxr-quality-azj2.py)
- [Unmodified upstream Wi-Fi ADB packaging](scripts/build-wifi-adb-azj2.py)
- [Combined window build](scripts/build-window-curvature-azj2.py)
- [Shared borderless agent](scripts/curvature-borderless-agent.mjs)
- [Rotation helper source](modules/window-controls/android/local/gxr/rotation/)
- [Bread ports and host checks](docs/BREAD-AZJ2.md)
- [QuestLHSync AZJ2 build](scripts/build-questlhsync-azj2.py)
- [Framebuffer10 AZJ2 build](scripts/build-framebuffer10-azj2.py)
- [MV-HEVC AZJ2 packaging](scripts/build-mvhevc-azj2.py)
- [Root face tracking AZJ2 build](scripts/build-root-face-tracking-azj2.py)
- [Windows face tracking receiver installer](companions/face-tracking/README.md)
- [One-click Steam Link APK builder for Windows](companions/steamlink/README.md)
- [Virtual Desktop Windows companion build](scripts/build-vd-eye-fix.ps1)
- [Sources, credits and licensing](docs/SOURCES.md)

Build scripts write generated packages to the ignored local `releases/`
directory. Package-validation tests require those outputs: build the relevant
module first, or download its ZIP from GitHub Releases into that directory.

Use the combined window package for the supported curvature/borderless/rotation
setup. New locally built module ZIPs request an enabled checkbox through the
updated KernelSU GXR Manager (`gxr-v1.0.16-azj2-local4`). Install that Manager
first; older Manager builds still install these ZIPs disabled. A single Soft
restart then starts the enabled modules. Firmware and payload checks remain in
place, and a runtime failure can still switch its module off for recovery.
A full reboot clears live in-process hooks; installed module files can remain.
