
public class Item implements java.io.Serializable {
    private static final long serialVersionUID = 1L;


    private String title;
    private int playingTime;
    private boolean gotIt;
    private String comment;

    public Item(String title, int playingTime) {
        this.title = title;
        this.playingTime = playingTime;
        this.gotIt = false;
        this.comment = "";
    }

    public String getTitle() { return title; }
    public int getPlayingTime() { return playingTime; }
    public boolean getOwn() { return gotIt; }
    public String getComment() { return comment; }

    public void setComment(String comment) { this.comment = comment; }
    public void setOwn(boolean ownIt) { this.gotIt = ownIt; }

    public void print() {
        System.out.print("title: " + title + " (" + playingTime + " mins)");
        if (gotIt) {
            System.out.println("*");
        } else {
            System.out.println();
        }
        System.out.println("    " + comment);
    }
}
