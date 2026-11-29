public class Main {
    public static void main(String[] args) {
      
        System.out.println("=== TASK 1 ===");
        Database db = new Database();
        CD cd1 = new CD("Abbey Road", "The Beatles", 17, 47);
        CD cd2 = new CD("Thriller", "Michael Jackson", 9, 42);
        Video v1 = new Video("Inception", "Christopher Nolan", 148);
        Video v2 = new Video("Interstellar", "Christopher Nolan", 169);
        db.addItem(cd1); db.addItem(cd2); db.addItem(v1); db.addItem(v2);
        db.list();

        // TASK 2: change a CD after adding it to the database
        System.out.println("=== TASK 2 ===");
        CD cd3 = new CD("Back in Black", "AC/DC", 10, 42);
        db.addItem(cd3);
        cd3.setComment("Classic rock album");   // same object the database holds
        db.list();

        // TASK 3: inherited methods are callable on a subclass object
        System.out.println("=== TASK 3 ===");
        CD cd4 = new CD("Nevermind", "Nirvana", 12, 49);
        cd4.setComment("Inherited from Item");
        cd4.setOwn(true);
        System.out.println(cd4.getTitle() + " | " + cd4.getComment() + " | own=" + cd4.getOwn());
        cd4.print();

        // TASK 4: video games
        System.out.println("=== TASK 4 ===");
        VideoGame g1 = new VideoGame("FIFA 23", "PlayStation", 4, 600);
        VideoGame g2 = new VideoGame("Mario Kart", "Switch", 4, 300);
        g1.setComment("Great multiplayer"); g1.setOwn(true);
        db.addItem(g1); db.addItem(g2);
        db.listByType(VideoGame.class);

        // TASK 5: search, remove, save and load
        System.out.println("=== TASK 5 ===");
        System.out.println("--- search 'nolan' ---");
        for (Item item : db.search("nolan")) { item.print(); System.out.println(); }

        System.out.println("--- remove Thriller ---");
        System.out.println("items before: " + db.getNumberOfItems());
        db.removeItem(cd2);
        System.out.println("items after : " + db.getNumberOfItems());

        System.out.println("--- save and load ---");
        try {
            db.saveToFile("dome-database.dat");
            Database copy = new Database();
            copy.loadFromFile("dome-database.dat");
            System.out.println("saved " + db.getNumberOfItems() + " items, loaded " + copy.getNumberOfItems() + " items");
            copy.listByType(VideoGame.class);
        } catch (Exception e) {
            System.out.println("Problem: " + e.getMessage());
        }
    }
}
