/** A video game: an Item with a platform and a maximum number of players. */
public class VideoGame extends Item {
    private String platform;
    private int maxPlayers;

    public VideoGame(String title, String platform, int maxPlayers, int time) {
        super(title, time);
        this.platform = platform;
        this.maxPlayers = maxPlayers;
    }

    public String getPlatform() { return platform; }
    public int getMaxPlayers() { return maxPlayers; }

    @Override
    public void print() {
        super.print();
        System.out.println("    platform: " + platform + "  max players: " + maxPlayers);
    }
}
