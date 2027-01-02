# PTT state machine

## States
- Idle: no active capture or transmission.
- Requesting: a press has been received and transport is being prepared.
- Transmitting: transport readiness has been confirmed.
- Releasing: capture is stopping and pending data is being flushed.
- Recovering: an error occurred and resources are being cleaned up.

## Transition contract
Idle → Requesting on a valid press with microphone permission. Requesting → Transmitting only after transport readiness. Requesting → Recovering on permission denial, timeout, or transport failure. Transmitting → Releasing on key-up, cancellation, or lifecycle interruption. Releasing and Recovering return to Idle after cleanup.

## Invariants
- One physical press creates at most one active session.
- Release and cancellation are idempotent.
- The UI must not claim transmission before transport confirmation.
- Capture stops when the activity loses permission to transmit.
- Every error path returns the control to a recoverable state.

## Test cases
Check quick taps, long holds, rapid repeated presses, key-up outside the app, permission denial, audio focus loss, network loss, and backgrounding. Record expected and observed results separately.