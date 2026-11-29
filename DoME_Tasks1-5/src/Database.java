import java.io.*;
import java.util.ArrayList;
import java.util.List;
public class Database {
    private ArrayList<Item> items = new ArrayList<>();
    public void addItem(Item item) { items.add(item); }
    public ArrayList<Item> getItems() { return items; }
    public int getNumberOfItems() { return items.size(); }
    public boolean removeItem(Item item) { return items.remove(item); }
    public void list() {
        for (Item item : items) {
            item.print(); 
            System.out.println();
        }
    }

    public void listByType(Class<? extends Item> type) {
        for (Item item : items) {
            if (type.isInstance(item)) { item.print(); System.out.println(); }
        }
    }
    public List<Item> search(String text) {
        String t = text.toLowerCase();
        List<Item> found = new ArrayList<>();
        for (Item item : items) {
            boolean match = item.getTitle().toLowerCase().contains(t)
                    || item.getComment().toLowerCase().contains(t);
            if (item instanceof CD) match |= ((CD) item).getArtist().toLowerCase().contains(t);
            if (item instanceof Video) match |= ((Video) item).getDirector().toLowerCase().contains(t);
            if (item instanceof VideoGame) match |= ((VideoGame) item).getPlatform().toLowerCase().contains(t);
            if (match) found.add(item);
        }
        return found;
    }
    public void saveToFile(String fileName) throws IOException {
        ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(fileName));
        try {
            out.writeObject(items);
        } finally {
            out.close();
        }
    }
    @SuppressWarnings("unchecked")
    public void loadFromFile(String fileName) throws IOException, ClassNotFoundException {
        ObjectInputStream in = new ObjectInputStream(new FileInputStream(fileName));
        try {
            items = (ArrayList<Item>) in.readObject();
        } finally {
            in.close();
        }
    }
}
