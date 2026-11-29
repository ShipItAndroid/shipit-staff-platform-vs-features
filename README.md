# Orders: platform guardrails vs feature code

Demo for the Ship It Android video "Staff-Level Android: Owning the
Platform, Not Features". It is one screen that loads an order history
file. It shows a bug every feature team writes at some point, and two
guardrails a platform owner can put in place so the bug never ships.

## What breaks

`OrderHistoryLoader.load()` in the **broken** flavor is a `suspend`
function that calls `file.readText()` and parses 300,000 CSV rows. The
`suspend` keyword does not move work off the main thread. The screen
calls it from `rememberCoroutineScope()`, which runs on the main
thread, so the read and the parse block the UI:

- the spinner stops turning
- "Longest frame" jumps (measured live with `withFrameNanos`)
- the result reads `Parsed on thread: main`

## The guardrails (platform layer, shared by both flavors)

1. **Runtime: StrictMode.** `platform/Guardrails.kt` installs a
   `StrictMode.ThreadPolicy` with `detectDiskReads()`,
   `detectDiskWrites()` and `penaltyListener(...)`. Every violation is
   shown in the "Platform guardrails" card, along with the nearest app
   stack frame (for example `OrderHistoryLoader.kt:12`). Tap
   **Turn guardrails off** to see the same freeze with nobody
   reporting it.
2. **Build time: a custom lint rule.** The `:lint-rules` module
   contains `FeatureDiskIoDetector` (issue id `FeatureDiskIo`, severity
   error). It flags `kotlin.io` file reads (`readText`, `readBytes`,
   `readLines`) anywhere outside `dev.shipit.demo.platform`. The app
   pulls it in with `lintChecks(project(":lint-rules"))`.

## The fix

The **fixed** flavor's `OrderHistoryLoader` calls
`PlatformFiles.read(file) { ... }`. `PlatformFiles` lives in the
platform package and owns the `withContext(Dispatchers.IO)` decision,
so feature code never has to pick a dispatcher. The spinner keeps
turning, the result shows a `DefaultDispatcher-worker` thread, and the
guardrail card stays at "No violations reported".

## Build and run

```sh
./gradlew assembleBrokenDebug assembleFixedDebug
adb install -r app/build/outputs/apk/broken/debug/app-broken-debug.apk
adb install -r app/build/outputs/apk/fixed/debug/app-fixed-debug.apk
```

Application IDs: `dev.shipit.staffplatformvsfeatures.broken` and
`dev.shipit.staffplatformvsfeatures.fixed`. On first launch the app
writes its sample file in the background. The load button reads
"Preparing sample data" until that finishes.

## Reproduce the build-time guardrail

```sh
./gradlew :app:lintBrokenDebug   # fails: FeatureDiskIo error
./gradlew :app:lintFixedDebug    # passes
```

The broken flavor's failure looks like this:

```
OrderHistoryLoader.kt:12: Error: Feature code reads files directly.
Use PlatformFiles. [FeatureDiskIo from shipit-guardrails]
        val text = file.readText()
                   ~~~~~~~~~~~~~~~
```

`assemble*` tasks do not run lint, so both APKs still build. That is
intentional, because the capture stage needs both. In a real CI setup
the lint task is the gate.

## Layout

```
app/src/main/.../platform/   Guardrails, GuardrailLog, PlatformFiles, SampleData
app/src/main/.../feature/    OrderHistoryScreen, OrderTotals (shared)
app/src/broken/.../feature/  OrderHistoryLoader, reads directly
app/src/fixed/.../feature/   OrderHistoryLoader, goes through PlatformFiles
lint-rules/                  FeatureDiskIoDetector + registry
```

## Notes

- The freeze length depends on the device. The app measures it live
  and the repo claims no number.
- StrictMode reports what it sees. If the framework trips the policy
  during startup on some device, that entry shows up too, tagged with
  its nearest app frame. Use **Clear log** before a capture.
