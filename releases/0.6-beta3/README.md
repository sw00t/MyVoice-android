# MyVoice 0.6 Beta 3 · test build

In MyVoice, set **New paragraph after silence** to 2, 3 or 5 seconds. Turn on **Only break after sentence punctuation** to keep a mid-sentence pause in the same paragraph. This option applies to new recordings in both the recorder and the voice keyboard. It starts off.

The app checks the end of the existing transcript when the next words arrive. A period, question mark or exclamation mark before a closing quote or bracket counts. The app does not rewrite the transcript. Missing punctuation can prevent a wanted break, and a period after an abbreviation can cause an unwanted one.

## Device checks

Use disposable text, leave Auto-stop off and try a three-second paragraph setting.

1. With the new switch on, pause for four seconds after a complete sentence. Check for a single blank line if the transcript ends in punctuation.
2. Pause for four seconds after an unfinished phrase. Check that it continues on the same line if the transcript has no sentence-ending punctuation.
3. Turn the switch off. The same long pause should start a paragraph even without punctuation. With the paragraph setting Off, neither type of pause should add one.
4. Repeat through FUTO Keyboard. Check that silence alone does not insert text and that tapping pause still starts the countdown after transcription finishes.
5. Cancel the countdown, resume, then insert manually. Check for a single insertion and return to FUTO.

## Privacy and performance review

The unsigned APK passed the permission and component audit and 16 KB alignment check. Its only requested permission is microphone access. The added preference stores one boolean. Only the manifest and compiled Android code differed inside the two unsigned packages. The native libraries are byte-identical. The unsigned APK is 393 bytes smaller.

Paragraph formatting runs on the existing transcript tail of at most 300 characters. It adds no model invocation. Host tests covered 60 minutes of simulated audio segmentation in 343 clips, buffer wiping, idle release, password fields, keyboard switching and countdown cancellation. Simulation excludes microphone capture and speech inference.

Before a stable release, verify the signed package and run a sustained on-device dictation session. Check peak memory, battery drain, time to finish queued speech, interruptions, draft disposal and whether any clips are lost. The automated audit is limited to selected checks and does not certify all native dependency behavior.

Unsigned APK SHA-256 `1ce2cdeb3b5de20cd2c46691e95179ab3d556b9ebe8760d16064b7c33f03dc8e`

[Local signing script for this build](sign.sh)
