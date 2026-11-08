package example;

import java.io.IOException;

public final class GameCutoverService {
    private final InfraiClient infrai;

    public GameCutoverService(InfraiClient infrai) {
        this.infrai = infrai;
    }

    public Decision assign(PlayerRequest player, String flagKey) throws IOException, InterruptedException {
        String flag = infrai.get("/v1/flags/get_value/" + encode(flagKey) + "?user_id=" + encode(player.userId()));
        String user = infrai.get("/v1/auth/user/get/" + encode(player.userId()));
        boolean treatment = flag.contains("\"value\":true") || flag.contains("\"value\":\"on\"");
        return new Decision(player.userId(), treatment ? "new-events" : "incumbent-events", user.contains("\"ok\":true"));
    }

    private static String encode(String value) {
        return value.replace(" ", "%20");
    }

    public record PlayerRequest(String userId, String assetId, String liveEventId, String moderationQueue) {}
    public record Decision(String userId, String backend, boolean identityResolved) {}
}
