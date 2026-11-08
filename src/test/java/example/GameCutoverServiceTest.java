package example;

import java.io.IOException;

public final class GameCutoverServiceTest {
    public static void main(String[] args) throws Exception {
        FakeClient fake = new FakeClient();
        GameCutoverService service = new GameCutoverService(fake);
        GameCutoverService.Decision result = service.assign(
                new GameCutoverService.PlayerRequest("player-7", "asset-2", "event-9", "queue-a"), "game-events");
        if (!result.backend().equals("new-events") || !result.identityResolved()) throw new AssertionError(result);
        if (!fake.paths.equals("/v1/flags/get_value/game-events?user_id=player-7,/v1/auth/user/get/player-7")) throw new AssertionError(fake.paths);
        System.out.println("assignment and identity lookup passed");
    }

    private static final class FakeClient extends InfraiClient {
        private String paths = "";
        FakeClient() { super("test", "http://test"); }
        @Override public String get(String path) throws IOException {
            if (!paths.isEmpty()) paths += ",";
            paths += path;
            return path.startsWith("/v1/flags") ? "{\"ok\":true,\"data\":{\"value\":true},\"error\":null,\"metadata\":{}}" : "{\"ok\":true,\"data\":{},\"error\":null,\"metadata\":{}}";
        }
    }
}
