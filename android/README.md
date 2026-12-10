# Sudoku for Android

Sudoku as a real Android app. It runs fully offline, and settings, the game in progress and results stay on the phone.

## Install or update
GitHub builds the app every time the game or this folder changes.

1. On your phone, open **https://github.com/mtyoung99/sudoku/releases/latest**.
2. Tap **Sudoku.apk** to download it, then open it.
3. The first time, Android asks you to allow installs from your browser. Allow it, then tap **Install**.

Later builds install over the old one and keep your progress.

## How it works
The game is the web app at the top of the repo. The build copies `index.html` and `fonts/` into the app (`build/generated/web/www`), swapping the Google Fonts link for the offline copies in `fonts/` and leaving out the web page's service worker. `MainActivity.kt` shows it in a WebView and handles the back button (it closes the open screen first).

The signing key (`app/sudoku.keystore`, password `sudoku-app`) is kept in the repo so that every build can update the installed app. That's fine for a personal app. It would need to move to a private GitHub secret before publishing on the Play Store.

A small bridge (window.SudokuApp) lets the page colour the strips behind the status and navigation bars to match the chosen Style theme.
