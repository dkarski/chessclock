# Board and timing

Home replaces the starter header with a central control strip so both players
have equal space. During play only pause remains. Fixed-width digits keep the
colon still. The display waits for the next visible second boundary instead of
polling every frame. This is the exception to the static E Ink screen rule.

Each face observes every new pressed pointer, including a second finger
while the first stays down. A contact uses Compose uptimeMillis (Android event
time), on the same monotonic scale as SystemClock.uptimeMillis. Read current
match state inside dispatch, since several contacts can precede recomposition.
Re-evaluate equal timestamps against the same snapshot. No grace interval.

The visible flag is a projection. Android does not guarantee that all earlier
touches have reached the app by the time the timer wakes. An earlier valid
press delivered after a redraw can therefore correct a transient flag while
the match is still open. No irreversible sound is fired from rendering.
There is no way here to recover dropped input, determine physical contact
before OS registration, or replay older events across a reset. Distinct
contacts in the same millisecond cannot be ordered reliably.
