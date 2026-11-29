
public class Video extends Item {
    private String director;

    public Video(String title, String director, int time) {
        super(title, time);
        this.director = director;
    }

    public String getDirector() { return director; }

    @Override
    public void print() {
        super.print();
        System.out.println("    director: " + director);
    }
}
