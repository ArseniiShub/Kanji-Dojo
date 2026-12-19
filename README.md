<div align="center">

  <img src="preview_assets/inkscape_icon.svg" height=120 style="border-radius: 20px;">

  # Kanji Dojo
  ![Version Badge](https://img.shields.io/badge/version-v2.2.12-blue?style=for-the-badge&labelColor=ffffff&color=ff5555)

</div>

## Table of Contents
- [About this app](#about-this-app)
- [Screenshots](#screenshots)
- [Downloads and Installation](#downloads)
- [Contributions](#contributions)
- [Technical Details](#technical-details)
- [Credits](#credits)

## About this app
Practice writing Japanese letters, learn their meanings and related words

This is a personal fork of [Kanji Dojo](https://github.com/syt0r/Kanji-Dojo), kept F-Droid-only on mobile (the iOS and Google Play targets are removed) with a restored Linux desktop app that mirrors the phone layout. It adds vocab-deck editing with in-deck search, a Similar meanings section on the word info screen with curated sense groups plus a mechanical Homophones section, and curated dictionary data: sense display order, register marks, kanji-spelling restrictions and example sentences.

### Features
- Memorize how to write and read kana and kanji
- Follow JLPT levels or school grades
- Create your own decks to study, more than 6000 characters in total are available
- Use SRS reviewing system to avoid forgetting learned information
- Search letters and words with built-in dictionary
- Study words with flashcards
- Available modes to write words and pick correct letter readings
- Works offline

Dictionary-data curation and the asset build pipeline live in this repo (`curation/`, `scripts/`, `data/`); the upstream data and parser repository is [Kanji-Dojo-Data](https://github.com/syt0r/Kanji-Dojo-Data).

## Screenshots
<p float="left">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" height="400"/>
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" height="400"/>
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" height="400"/>
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" height="400"/>
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5.png" height="400"/>
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/6.png" height="400"/>
</p>

## Downloads
### Android
Tagged releases (`v*.*`) are built by GitHub Actions and attached to this repository's [GitHub Releases](https://github.com/ArseniiShub/Kanji-Dojo/releases) page as APK assets.

You can also build the `fdroid` flavor from source:

```
./gradlew assembleFdroidRelease
```

The fork uses its own application ID (`io.github.arseniishub.kanjidojo`), so it can be installed alongside the original F-Droid build.

The original app is available in [F-Droid](https://f-droid.org/en/packages/ua.syt0r.kanji.fdroid/) and in the [upstream GitHub Releases](https://github.com/syt0r/Kanji-Dojo/releases/latest).

### Desktop (Linux)
The desktop app keeps the phone-style portrait layout (Compact window size class):

```
./gradlew :desktopApp:run                             # run from source
./gradlew :desktopApp:packageDistributionForCurrentOS # build a distributable package
```

## Contributions
- Pull-Requests are welcome!
- Before making PR create and discuss your issue
- Use proper code formatting

### Technical details
Used Libraries: `Compose Multiplatform`, `Kotlin Coroutines`, `Koin`, `SqlDelight`

### Credits
* **KanjiVG**</br>
  Provides writing strokes, radicals information </br>
  License: Creative Commons Attribution-Share Alike 3.0</br>
  Link: https://kanjivg.tagaini.net/
* **Kanji Dic**</br>
  Provides characters info, such as meanings, readings and classifications </br>
  License: Creative Commons Attribution-Share Alike 3.0</br>
  Link: http://www.edrdg.org/wiki/index.php/KANJIDIC_Project
* **Tanos by Jonathan Waller**</br>
  Provides JLPT classification for kanji </br>
  License: Creative Commons BY</br>
  Link: http://www.tanos.co.uk/jlpt/
* **JMDict**</br>
  Japanese-Multilingual dictionary, provides expressions </br>
  License: Creative Commons Attribution-Share Alike 4.0</br>
  Link: https://www.edrdg.org/jmdict/j_jmdict.html
* **JmdictFurigana**</br>
  Open-source furigana resource to complement the EDICT/Jmdict and ENAMDICT/Jmnedict dictionary files </br>
  License: Creative Commons Attribution-Share Alike 4.0</br>
  Link: https://github.com/Doublevil/JmdictFurigana
* **Frequency list by Leeds university**</br>
  Words ranking by frequency of usage in internet </br>
  License: Creative Commons BY</br>
  Link: http://corpus.leeds.ac.uk/list.html
* **yomichan-jlpt-vocab**</br>
  This meta dictionary adds JLPT-level tags to words in Yomichan. Provides associations between JLPT words from Tanos and JMDict</br>
  License: Creative Commons Attribution-Share Alike 4.0</br>
  Link: https://github.com/stephenmk/yomichan-jlpt-vocab</br>

### License
> (c) 2022-2023 Yaroslav Shuliak
> 
> (c) 2026 ArseniiShub (fork modifications)
> 
> This is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.
> 
> This software is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.
> 
> You should have received a copy of the GNU General Public License along with this app. If not, see https://www.gnu.org/licenses/.
