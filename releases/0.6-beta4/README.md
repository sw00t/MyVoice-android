# MyVoice 0.6 Beta 4 · paragraph handling

When **Only break after sentence punctuation** is on, the recorder and voice keyboard now keep the same paragraph after three dots (...), spaced dots (. . .) or a single ellipsis (…). This also applies inside closing quotes and brackets. Dictated punctuation stays visible. The change affects paragraph placement only.

A single period still counts as a sentence ending. If speech recognition supplies a period during an unfinished thought, a long pause can still start a new paragraph. With the switch off, the silence interval alone determines breaks.

## Test on Android

Set **New paragraph after silence** to 3 seconds, enable **Only break after sentence punctuation** and leave Auto-stop off.

1. Say “I was thinking about”, wait four seconds, then say “taking the train.” If the first part ends in dots or no punctuation, both parts should stay together.
2. Finish a sentence, wait four seconds, then begin another. A sentence ending with a single period, question mark or exclamation mark should produce one paragraph break.
3. Repeat through FUTO Keyboard. Check that a spoken pause leaves the draft open. Tap the pause button and check the countdown, insertion and return.

See the [initial paragraph tests and review](../0.6-beta3/README.md) for the original option and its limitations.

Unsigned APK SHA-256 `e23e8811c6a50ffb2bb1b6382273ead9cb8b5a04798cf4ecbe411702b6c786d5`

[Local signing script for this build](sign.sh)
