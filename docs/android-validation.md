# Android PTT validation

| Scenario | Expected result | Evidence |
|---|---|---|
| Press configured key | One press event | Event trace |
| Hold key | Session remains active while held | UI and transport timestamps |
| Release key | Capture stops and session closes | Release trace |
| Rapid repeated presses | No duplicate or orphan session | Repeated-run log |
| Permission denied | No capture starts | Permission test |
| App backgrounded | Active capture is stopped safely | Lifecycle trace |
| Audio focus lost | Capture follows documented policy | Audio focus trace |
| Transport unavailable | UI returns to idle with an error | Failure trace |

Run each scenario repeatedly on physical devices. Record model, Android version, build identifier, and date. Keep logs free of tokens, personal data, and audio payloads. A UI event is not proof that remote transport succeeded.