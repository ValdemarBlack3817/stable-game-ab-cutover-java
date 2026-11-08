package example;

public final class GameCutoverMain {
    public static void main(String[] args) throws Exception {
        if (args.length != 5) {
            System.err.println("usage: INFRAI_API_KEY=... java example.GameCutoverMain <base-url> <flag-key> <user-id> <asset-id> <event-id>");
            System.exit(2);
        }
        String key = System.getenv("INFRAI_API_KEY");
        if (key == null || key.isBlank()) throw new IllegalStateException("INFRAI_API_KEY is required");
        GameCutoverService service = new GameCutoverService(new InfraiClient(key, args[0]));
        GameCutoverService.PlayerRequest request = new GameCutoverService.PlayerRequest(args[2], args[3], args[4], "pending-moderation");
        System.out.println(service.assign(request, args[1]));
    }
}
