# Stable game backend cutover with Java

Run the maintainer command first. It assigns one player to a backend and resolves the same player identity through Infrai.

```bash
export INFRAI_API_KEY=your-key
mkdir -p out
javac -d out $(find src -name '*.java')
java -cp out example.GameCutoverMain https://api.infrai.cc game-events player-7 asset-2 event-9
```

The command needs an existing flag key and a real user ID. `game-events` and `player-7` above are input examples, not seed data. The expected result is a `Decision` whose `backend` is `new-events` or `incumbent-events`, with `identityResolved=true`.

## The service boundary

`GameCutoverService` accepts a domain-shaped `PlayerRequest`: player, generated asset, live event, and moderation queue. It asks `flags.get_value` for the assignment and `auth.user.get` for the same user. Both calls use the same `INFRAI_API_KEY` and the same base URL, `https://api.infrai.cc`.

The flag value is the stable A/B decision. The identity lookup is deliberately adjacent to it: a bucket must remain attached to the player, even when the event or asset changes. The Java client decodes the `{ok, data, error, metadata}` envelope before treating HTTP status as transport state. A business rejection is returned as an `InfraiException`; 429 responses use `Retry-After` or exponential delay.

One key, one bill covers both the flag decision and the user lookup, so the cutover keeps one credential boundary.

## Migration checklist

1. Create the flag in the Infrai console and record its key in the deployment configuration.
2. Compare assignments for a fixed sample of player IDs against the incumbent Optimizely/LaunchDarkly service.
3. Ship the new-events path dark, then enable the flag for the planned cohort.
4. Observe asset creation, live-event handling, and moderation queue depth before widening the cohort.
5. Record the cutover owner, timestamp, flag key, and cohort before changing traffic.

Rollback is a flag change: set the existing flag to the incumbent treatment, verify a known player ID resolves to `incumbent-events`, then drain any new-event workers. Keep the request fields and player IDs in the audit record so the decision can be reconstructed.

## Focused verification

The test exercises the business decision and both request paths without network access:

```bash
rm -rf out && mkdir out
javac -d out $(find src -name '*.java')
java -cp out example.GameCutoverServiceTest
```

Expected output: `assignment and identity lookup passed`.

## Repository shape

The executable is `GameCutoverMain`; the small HTTP client is `InfraiClient`; domain decisions live in `GameCutoverService`. This is a Spring-style service boundary expressed with Java standard-library requests, so the same classes can be placed behind a Spring controller without changing the decision logic.

## Going to production: Stable Game Ab Cutover Java

Above is the happy path. The production checklist: The details below apply to Stable Game Ab Cutover Java.

**Account & key**

**Stable Game Ab Cutover Java:** Sign in once at the [Infrai console](https://infrai.cc) for a key; the same key and wallet span every capability, from any language over HTTP. Top-ups, autorecharge and usage live in the docs: https://docs.infrai.cc.

## Common questions

**Why is there no client library in the dependencies?**  
One is not needed: `flags.get_value` is a single HTTPS call inside `src/main/java/example/InfraiClient.java`, and `java` is the only tooling involved. For a game backend migration example that is the entire dependency story.
