# SC-LAB-12-DOME
# DoME - Lab 12, Tasks 1 to 5

| File | Role |
|------|------|
| `Item.java` | Superclass: title, playing time, got-it flag, comment, `print()` |
| `CD.java` | Subclass: artist, number of tracks |
| `Video.java` | Subclass: director |
| `VideoGame.java` | Subclass: platform, max players |
| `Database.java` | Holds all items in one `ArrayList<Item>` |
| `Main.java` | Console demo of Tasks 1, 2, 3 and 4 (each task prints a heading) |
| `DoMEGui.java` | Swing GUI: add, search, filter, comment on and remove items |

## Open in Eclipse
1. Unzip.
2. **File -> Import -> General -> Existing Projects into Workspace** -> select the `DoME_Tasks1-5` folder -> Finish.
3. Right-click `Main.java` -> **Run As -> Java Application** (console), or `DoMEGui.java` for the GUI.

Requires Java 8 or newer.

## Task 5 additions
- `Database.search(text)` returns a `List<Item>`; `removeItem(Item)`; `saveToFile` / `loadFromFile` (the list is written with `ObjectOutputStream`).
- `Item` implements `Serializable`, so CDs, videos and games keep their real class when saved.
- The GUI has **Save** and **Load** buttons under the table; `Main.java` prints a "TASK 5" section (search, remove, save, load).
