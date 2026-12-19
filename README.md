# FoldDock

Vertikales Dock am rechten Bildschirmrand für das Galaxy Z Fold 8, nach dem Vorbild des Docks beim iPhone Duo.
Eigenständige App, die über dem eigentlichen Launcher liegt (gedacht für Smart Launcher). Entstanden aus dem
pausierten Projekt FoldLauncher.

## Funktionsweise

Ein Bedienungshilfe-Dienst (`DockService`) bekommt nur die Meldung, welche App gerade in den Vordergrund
kommt, und liest keine Bildschirminhalte. Ist es der Standard-Startbildschirm, blendet er die Leiste als
Bedienungshilfe-Overlay ein, sonst aus. Statusleiste, Edge-Panel und Tastatur ändern nichts am Zustand.
Eine eigene Overlay-Berechtigung ist dafür nicht nötig.

## Einrichten

1. APK installieren und FoldDock öffnen.
2. Weil die App nicht aus dem Play Store kommt: App-Info › ⋮ › „Eingeschränkte Einstellungen zulassen“.
3. Bedienungshilfen › Installierte Apps › FoldDock einschalten.
4. In FoldDock die Apps wählen und sortieren.

Samsungs Edge-Panel-Griff liegt standardmäßig ebenfalls rechts; bei Bedarf in den Einstellungen nach links
verschieben oder die Höhe des Docks anpassen.

## Aufbau

- `DockLogic.kt` wann das Dock sichtbar ist, aufgeklappt-Erkennung, Listen umsortieren (mit Unit-Tests)
- `DockPrefs.kt` Apps im Dock und Optionen
- `Apps.kt` App-Liste über `LauncherApps`, Icons, Starten, aktueller Standard-Startbildschirm
- `DockService.kt` Bedienungshilfe-Dienst und die Leiste selbst (klassische Views)
- `SettingsActivity.kt` Einrichtung und Einstellungen (Compose)

## Bauen

```
./gradlew testDebugUnitTest assembleDebug
```

Release wie bei FoldLauncher: bei geändertem `versionName` und gesetzten Secrets `KEYSTORE_BASE64`,
`STORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
