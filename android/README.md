# Media Archive Android App

原生 Android App，沿用 Taiwanese-songs Android 專案的 Kotlin + Jetpack Compose + WebView 架構。

## 專案資訊

- Application ID：`com.embassysubtle1g.mediaarchive`
- Minimum SDK：26
- Compile / Target SDK：36
- Kotlin + Jetpack Compose
- 網站入口：`https://embassysubtle1g.github.io/media-archive/?app=android`

## 實作方式

Android App 使用與 Taiwanese-songs 相同的 MainActivity/WebView 實作，載入 Media Archive 網站，網站端仍使用自己的前端與 Apps Script API。Android 原生層負責 WebView、Cookie、全螢幕媒體播放、返回鍵及外部連結處理。

## 開發

使用 Android Studio 開啟本目錄（`android/`）即可載入 Gradle 專案。
目前未加入 Gradle Wrapper 執行檔；第一次建置前需使用 Android Studio 安裝相容的 Gradle 與 Android SDK。
