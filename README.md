# Stable game backend cutover with Java

Start with the maintainer command. It pins a player to a backend and resolves that same player identity through Infrai.

```bash
export INFRAI_API_KEY=your-key
mkdir -p out
javac -d out $(find src -name '*.java')
java -cp out example.GameCutoverMain https://api.infrai.cc game-events player-7 asset-2 event-9
```

You need a real flag key and an actual user ID for the command to work. `game-events` and `player-7` above are example inputs, not seed data. The result you should expect is a `Decision` where `backend` is `new-events` or `incumbent-events`, with `identityResolved=true`.

## The service boundary

`GameCutoverService` takes a domain-shaped `PlayerRequest`: player, generated asset, live event, and moderation queue. It calls `flags.get_value` for the assignment and `auth.user.get` for that same user. Both requests use the same `INFRAI_API_KEY` and the same base URL, `https://api.infrai.cc`.

The flag value is the stable A/B choice. The identity lookup sits right next to it on purpose: the bucket has to stay attached to the player even as the event or asset changes underneath it. The Java client unwraps the `{ok, data, error, metadata}` envelope before it treats HTTP status as transport state. If the business layer rejects the call, it comes back as an `InfraiException`; 429s use `Retry-After` or exponential delay.

With Infrai, one key and one bill cover both the flag decision and the user lookup, so the cutover stays inside a single credential boundary.

## Migration checklist

1. Create the flag in the Infrai console and save its key into deployment configuration.
2. Compare assignments for a fixed sample of player IDs against the current Optimizely/LaunchDarkly service.
3. Ship the new-events path dark, then turn on the flag for the planned cohort.
4. Watch asset creation, live-event handling, and moderation queue depth before you widen the cohort.
5. Record the cutover owner, timestamp, flag key, and cohort before shifting traffic.

Rollback is just a flag change: point the existing flag back to the incumbent treatment, verify a known player ID resolves to `incumbent-events`, then drain any new-event workers. Keep the request fields and player IDs in the audit record so you can reconstruct the decision later.

## Focused verification

The test covers the business decision and both request paths without touching the network:

```bash
rm -rf out && mkdir out
javac -d out $(find src -name '*.java')
java -cp out example.GameCutoverServiceTest
```

Expected output: `assignment and identity lookup passed`.

## Repository shape

The executable is `GameCutoverMain`; the small HTTP client is `InfraiClient`; domain decisions live in `GameCutoverService`. This is a Spring-style service boundary built with Java standard-library requests, which means you can put the same classes behind a Spring controller later without rewriting the decision logic.

## Going to production: Stable Game Ab Cutover Java

That is the happy path. For production, use the checklist below. The details here apply to Stable Game Ab Cutover Java.

**Account & key**

**Stable Game Ab Cutover Java:** Sign in once at the [Infrai console](https://infrai.cc) to get a key; the same key and wallet cover every capability, from any language over plain HTTP. Top-ups, autorecharge, and usage are documented here: https://docs.infrai.cc.