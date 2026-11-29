
public class CD extends Item {
    private String artist;
    private int numberOfTracks;

    public CD(String title, String artist, int tracks, int time) {
        super(title, time);
        this.artist = artist;
        this.numberOfTracks = tracks;
    }

    public String getArtist() { return artist; }
    public int getNumberOfTracks() { return numberOfTracks; }

    @Override
    public void print() {
        super.print();
        System.out.println("    artist: " + artist + "  tracks: " + numberOfTracks);
    }
}
