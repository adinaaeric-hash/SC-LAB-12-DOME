import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.io.File;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Arc2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * DoME - Database of Multimedia Entertainment (Swing GUI).
 *
 * Type colours:
 *   CD         = aqua/silver  (the sheen of a compact disc)
 *   Video      = cinema red   (DVD / film)
 *   Video Game = emerald      (game-case green)
 */
public class DoMEGui extends JFrame {

    // ---------- palette ----------
    static final Color BG        = new Color(0x0F1117);
    static final Color PANEL     = new Color(0x1A1D26);
    static final Color ALT_ROW   = new Color(0x1E212B);
    static final Color PANEL_HI  = new Color(0x262A37);
    static final Color FIELD_BG  = new Color(0x141720);
    static final Color LINE      = new Color(0x2E3342);
    static final Color TEXT      = new Color(0xE8EAF0);
    static final Color MUTED     = new Color(0x8C93A6);
    static final Color SELECTED  = new Color(0x2A3550);

    static final Color CD_COL    = new Color(0x5CC8E8);  // aqua
    static final Color VIDEO_COL = new Color(0xE5484D);  // cinema red
    static final Color GAME_COL  = new Color(0x3DD68C);  // emerald
    static final Color ALL_COL   = new Color(0xC8CED8);  // silver
    static final Color OWNED_COL = new Color(0xF5C451);  // gold

    static Color accent = CD_COL;                        // follows selected type

    static final Font BASE = new Font("Segoe UI", Font.PLAIN, 13);
    static Font f(int style, float size) { return BASE.deriveFont(style, size); }

    // ---------- helpers ----------
    static void aa(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }
    static Color alpha(Color c, int a) { return new Color(c.getRed(), c.getGreen(), c.getBlue(), a); }
    static Color mix(Color a, Color b, float t) {
        return new Color(
                (int) (a.getRed() + (b.getRed() - a.getRed()) * t),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }
    static Color typeColor(String type) {
        if ("CD".equals(type)) return CD_COL;
        if ("Video".equals(type)) return VIDEO_COL;
        if ("Video Game".equals(type)) return GAME_COL;
        return ALL_COL;
    }
    static String fit(String s, FontMetrics fm, int avail) {
        if (fm.stringWidth(s) <= avail) return s;
        String e = "…";
        while (s.length() > 1 && fm.stringWidth(s + e) > avail) s = s.substring(0, s.length() - 1);
        return s + e;
    }

    // ---------- data ----------
    private final Database db = new Database();
    private final List<Item> shown = new ArrayList<>();
    private String currentType = "CD";
    private String filter = "All";

    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Type", "Title", "Details", "Length", "Owned", "Comment"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);

    private final Field titleF = new Field();
    private final Field timeF = new Field();
    private final Field commentF = new Field();
    private final Field artistF = new Field();
    private final Field tracksF = new Field();
    private final Field directorF = new Field();
    private final Field platformF = new Field();
    private final Field playersF = new Field();
    private final Field searchF = new Field();
    private final JCheckBox ownBox = new JCheckBox("I own a copy (got it)");

    private final CardLayout cards = new CardLayout();
    private final JPanel cardPanel = new JPanel(cards) {
        // size to the visible card only, so short cards leave no empty gap
        @Override public Dimension getPreferredSize() {
            for (Component c : getComponents()) if (c.isVisible()) return c.getPreferredSize();
            return super.getPreferredSize();
        }
        @Override public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }
    };

    private final JLabel lblShown = new JLabel();
    private final JLabel lblCd = new JLabel();
    private final JLabel lblVideo = new JLabel();
    private final JLabel lblGame = new JLabel();
    private final JLabel lblOwned = new JLabel();

    // ================= constructor =================
    public DoMEGui() {
        super("DoME — Database of Multimedia Entertainment");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);   // lets LabApp open several windows
        installTheme();

        BufferedImage icon = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D ig = icon.createGraphics();
        aa(ig);
        paintDisc(ig, 2, 2, 60);
        ig.dispose();
        setIconImage(icon);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(BG);
        root.add(buildHeader(), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(18, 0));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(12, 14, 14, 14));
        body.add(buildForm(), BorderLayout.WEST);
        body.add(buildTableCard(), BorderLayout.CENTER);
        root.add(body, BorderLayout.CENTER);
        setContentPane(root);

        loadSamples();
        refresh();
        // Fit inside the usable screen area (excludes the taskbar, respects DPI scaling)
        Rectangle usable = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int w = Math.min(1180, usable.width - 20);
        int h = Math.min(720, usable.height - 20);
        setSize(w, h);
        setMinimumSize(new Dimension(Math.min(860, w), Math.min(460, h)));
        setLocation(usable.x + (usable.width - w) / 2, usable.y + (usable.height - h) / 2);
    }

    private void installTheme() {
        UIManager.put("OptionPane.background", PANEL);
        UIManager.put("Panel.background", PANEL);
        UIManager.put("OptionPane.messageForeground", TEXT);
        UIManager.put("OptionPane.messageFont", f(Font.PLAIN, 13));
        UIManager.put("OptionPane.buttonFont", f(Font.BOLD, 12));
        UIManager.put("Button.background", PANEL_HI);
        UIManager.put("Button.foreground", TEXT);
    }

    // ================= header =================
    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setColor(new Color(0x13151D));
                g.fillRect(0, 0, getWidth(), getHeight());
                g.setPaint(new LinearGradientPaint(0, 0, getWidth(), 0,
                        new float[]{0f, 0.5f, 1f}, new Color[]{CD_COL, VIDEO_COL, GAME_COL}));
                g.fillRect(0, getHeight() - 3, getWidth(), 3);
                g.dispose();
            }
        };
        header.setBorder(new EmptyBorder(8, 24, 11, 24));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        left.setOpaque(false);
        DiscLogo logo = new DiscLogo();
        left.add(logo);

        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("DoME");
        title.setFont(f(Font.BOLD, 28));
        title.setForeground(TEXT);
        JLabel sub = new JLabel("Database of Multimedia Entertainment");
        sub.setFont(f(Font.PLAIN, 12));
        sub.setForeground(MUTED);
        texts.add(title);
        texts.add(sub);
        left.add(texts);
        header.add(left, BorderLayout.WEST);

        String legend = "<html><span style='color:#5CC8E8'>● CD</span> &nbsp;&nbsp; "
                + "<span style='color:#E5484D'>● Video</span> &nbsp;&nbsp; "
                + "<span style='color:#3DD68C'>● Video Game</span></html>";
        JLabel lg = new JLabel(legend);
        lg.setFont(f(Font.BOLD, 12));
        header.add(lg, BorderLayout.EAST);
        return header;
    }

    // ================= form =================
    private JPanel buildForm() {
        ScrollCard form = new ScrollCard();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBorder(new EmptyBorder(10, 14, 10, 14));

        form.add(sectionTitle("NEW ITEM"));

        JPanel chips = new JPanel(new GridLayout(1, 3, 8, 0));
        chips.setOpaque(false);
        chips.setAlignmentX(Component.LEFT_ALIGNMENT);
        chips.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        ButtonGroup grp = new ButtonGroup();
        String[] types = {"CD", "Video", "Video Game"};
        for (String t : types) {
            Chip c = new Chip(t, typeColor(t));
            c.setSelected(t.equals(currentType));
            c.addActionListener(e -> setType(t));
            grp.add(c);
            chips.add(c);
        }
        form.add(chips);
        form.add(Box.createVerticalStrut(8));

        form.add(labeled("Title", titleF));
        form.add(labeled("Playing time (minutes)", timeF));

        cardPanel.setOpaque(false);
        cardPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        cardPanel.add(typeCard(labeled("Artist", artistF), labeled("Number of tracks", tracksF)), "CD");
        cardPanel.add(typeCard(labeled("Director", directorF)), "Video");
        cardPanel.add(typeCard(labeled("Platform", platformF), labeled("Max players", playersF)), "Video Game");
        form.add(cardPanel);

        form.add(labeled("Comment", commentF));

        ownBox.setIcon(new CheckIcon());
        ownBox.setOpaque(false);
        ownBox.setForeground(TEXT);
        ownBox.setFont(f(Font.PLAIN, 13));
        ownBox.setFocusPainted(false);
        ownBox.setIconTextGap(10);
        ownBox.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        ownBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(ownBox);
        form.add(Box.createVerticalStrut(10));

        Btn add = new Btn("Add to collection", 0);
        add.addActionListener(e -> addItem());
        add.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(add);
        form.add(Box.createVerticalStrut(8));

        JPanel row = new JPanel(new GridLayout(1, 3, 6, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        Btn upd = new Btn("Update", 1);
        upd.addActionListener(e -> updateSelected());
        Btn rem = new Btn("Remove", 2);
        rem.addActionListener(e -> removeSelected());
        Btn clear = new Btn("Clear", 1);
        clear.addActionListener(e -> clearForm());
        row.add(upd);
        row.add(rem);
        row.add(clear);
        form.add(row);
        form.add(Box.createVerticalGlue());

        JScrollPane sp = new JScrollPane(form, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setBorder(null);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.getVerticalScrollBar().setUI(new SlimScrollUI());
        sp.getVerticalScrollBar().setPreferredSize(new Dimension(8, 0));
        sp.getVerticalScrollBar().setOpaque(false);
        sp.setPreferredSize(new Dimension(350, 0));
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.add(sp, BorderLayout.CENTER);
        wrap.setPreferredSize(new Dimension(350, 0));
        return wrap;
    }

    private JLabel sectionTitle(String s) {
        JLabel l = new JLabel(s);
        l.setFont(f(Font.BOLD, 11));
        l.setForeground(MUTED);
        l.setBorder(new EmptyBorder(0, 0, 6, 0));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private JPanel labeled(String label, JComponent c) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        JLabel l = new JLabel(label.toUpperCase());
        l.setFont(f(Font.BOLD, 10));
        l.setForeground(MUTED);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(l);
        p.add(Box.createVerticalStrut(2));
        p.add(c);
        p.setBorder(new EmptyBorder(0, 0, 6, 0));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        return p;
    }

    private JPanel typeCard(JComponent... parts) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        for (JComponent c : parts) p.add(c);
        return p;
    }

    // ================= table card =================
    private JPanel buildTableCard() {
        Card card = new Card();
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(new EmptyBorder(14, 14, 10, 14));

        // toolbar
        JPanel bar = new JPanel(new BorderLayout(12, 0));
        bar.setOpaque(false);
        searchF.placeholder = "Search title, artist, director, comment…";
        searchF.setPreferredSize(new Dimension(300, 38));
        bar.add(searchF, BorderLayout.WEST);

        JPanel chips = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        chips.setOpaque(false);
        ButtonGroup grp = new ButtonGroup();
        for (String t : new String[]{"All", "CD", "Video", "Video Game"}) {
            Chip c = new Chip(t, typeColor(t));
            c.setSelected(t.equals("All"));
            c.addActionListener(e -> { filter = t; refresh(); });
            grp.add(c);
            chips.add(c);
        }
        bar.add(chips, BorderLayout.EAST);
        card.add(bar, BorderLayout.NORTH);

        // table
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setRowHeight(40);
        table.setBackground(PANEL);
        table.setFillsViewportHeight(true);
        table.setFocusable(false);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setDefaultRenderer(Object.class, new CellRenderer());
        int[] widths = {185, 150, 290, 110, 100, 180};
        for (int i = 0; i < widths.length; i++) table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) loadSelectedIntoForm();
        });

        JTableHeader hd = table.getTableHeader();
        hd.setReorderingAllowed(false);
        hd.setPreferredSize(new Dimension(0, 34));
        hd.setBackground(new Color(0x161922));
        hd.setDefaultRenderer((t, v, s, foc, r, c) -> {
            JLabel l = new JLabel(String.valueOf(v).toUpperCase());
            l.setOpaque(true);
            l.setBackground(new Color(0x161922));
            l.setForeground(MUTED);
            l.setFont(f(Font.BOLD, 11));
            l.setBorder(BorderFactory.createCompoundBorder(
                    new MatteBorder(0, 0, 1, 0, LINE), new EmptyBorder(0, c == 0 ? 18 : 10, 0, 10)));
            return l;
        });

        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createLineBorder(LINE));
        sp.getViewport().setBackground(PANEL);
        sp.getVerticalScrollBar().setUI(new SlimScrollUI());
        sp.getVerticalScrollBar().setPreferredSize(new Dimension(10, 0));
        sp.getVerticalScrollBar().setUnitIncrement(16);
        JPanel corner = new JPanel();
        corner.setBackground(new Color(0x161922));
        sp.setCorner(JScrollPane.UPPER_RIGHT_CORNER, corner);
        card.add(sp, BorderLayout.CENTER);

        // stats
        JPanel stats = new JPanel(new FlowLayout(FlowLayout.LEFT, 20, 4));
        stats.setOpaque(false);
        lblShown.setForeground(MUTED);
        lblCd.setForeground(CD_COL);
        lblVideo.setForeground(VIDEO_COL);
        lblGame.setForeground(GAME_COL);
        lblOwned.setForeground(OWNED_COL);
        for (JLabel l : new JLabel[]{lblShown, lblCd, lblVideo, lblGame, lblOwned}) {
            l.setFont(f(Font.BOLD, 12));
            stats.add(l);
        }
        JPanel statsBar = new JPanel(new BorderLayout());
        statsBar.setOpaque(false);
        statsBar.add(stats, BorderLayout.WEST);
        JPanel fileBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        fileBtns.setOpaque(false);
        Btn save = new Btn("Save", 1);
        save.setPreferredSize(new Dimension(84, 32));
        save.addActionListener(e -> chooseAndSave());
        Btn load = new Btn("Load", 1);
        load.setPreferredSize(new Dimension(84, 32));
        load.addActionListener(e -> chooseAndLoad());
        fileBtns.add(save);
        fileBtns.add(load);
        statsBar.add(fileBtns, BorderLayout.EAST);
        card.add(statsBar, BorderLayout.SOUTH);

        searchF.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { refresh(); }
            public void removeUpdate(DocumentEvent e) { refresh(); }
            public void changedUpdate(DocumentEvent e) { refresh(); }
        });
        return card;
    }

    // ================= actions =================
    private void setType(String t) {
        currentType = t;
        accent = typeColor(t);
        cards.show(cardPanel, t);
        cardPanel.revalidate();
        getContentPane().repaint();
    }

    private void addItem() {
        String title = titleF.getText().trim();
        if (title.isEmpty()) { error("Please enter a title."); return; }
        int time;
        try {
            time = Integer.parseInt(timeF.getText().trim());
            if (time < 0) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            error("Playing time must be a whole number of minutes."); return;
        }

        Item item;
        try {
            switch (currentType) {
                case "CD": {
                    String artist = artistF.getText().trim();
                    if (artist.isEmpty()) { error("Please enter the artist."); return; }
                    item = new CD(title, artist, Integer.parseInt(tracksF.getText().trim()), time);
                    break;
                }
                case "Video": {
                    String director = directorF.getText().trim();
                    if (director.isEmpty()) { error("Please enter the director."); return; }
                    item = new Video(title, director, time);
                    break;
                }
                default: {
                    String platform = platformF.getText().trim();
                    if (platform.isEmpty()) { error("Please enter the platform."); return; }
                    item = new VideoGame(title, platform, Integer.parseInt(playersF.getText().trim()), time);
                }
            }
        } catch (NumberFormatException ex) {
            error("Tracks / max players must be whole numbers."); return;
        }
        item.setComment(commentF.getText().trim());
        item.setOwn(ownBox.isSelected());
        db.addItem(item);
        clearForm();
        refresh();
    }

    private void updateSelected() {
        Item item = selectedItem();
        if (item == null) { error("Select a row in the table first."); return; }
        item.setComment(commentF.getText().trim());
        item.setOwn(ownBox.isSelected());
        int row = table.getSelectedRow();
        refresh();
        if (row >= 0 && row < table.getRowCount()) table.setRowSelectionInterval(row, row);
    }

    private void removeSelected() {
        Item item = selectedItem();
        if (item == null) { error("Select a row in the table first."); return; }
        int ok = JOptionPane.showConfirmDialog(this, "Remove \"" + item.getTitle() + "\"?",
                "Confirm", JOptionPane.YES_NO_OPTION);
        if (ok == JOptionPane.YES_OPTION) {
            db.removeItem(item);
            refresh();
        }
    }

    // ---- Task 5: save and load the database in a file ----
    private void chooseAndSave() {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File("dome-database.dat"));
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) saveTo(fc.getSelectedFile());
    }

    private void chooseAndLoad() {
        JFileChooser fc = new JFileChooser();
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) loadFrom(fc.getSelectedFile());
    }

    void saveTo(File file) {
        try {
            db.saveToFile(file.getPath());
            JOptionPane.showMessageDialog(this, db.getNumberOfItems() + " items saved.", "Saved",
                    JOptionPane.INFORMATION_MESSAGE);
            db.getItems().clear();   // after saving, the list is emptied; use Load to bring it back
            clearForm();
            refresh();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Couldn't save", JOptionPane.ERROR_MESSAGE);
        }
    }

    void loadFrom(File file) {
        try {
            db.loadFromFile(file.getPath());
            clearForm();
            refresh();
            JOptionPane.showMessageDialog(this, db.getNumberOfItems() + " items loaded.", "Loaded",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Couldn't load", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadSelectedIntoForm() {
        Item item = selectedItem();
        if (item == null) return;
        commentF.setText(item.getComment());
        ownBox.setSelected(item.getOwn());
    }

    private void clearForm() {
        for (Field f : new Field[]{titleF, timeF, commentF, artistF, tracksF, directorF, platformF, playersF})
            f.setText("");
        ownBox.setSelected(false);
        table.clearSelection();
    }

    private Item selectedItem() {
        int row = table.getSelectedRow();
        return (row >= 0 && row < shown.size()) ? shown.get(row) : null;
    }

    private void refresh() {
        model.setRowCount(0);
        shown.clear();
        String text = searchF.getText().trim().toLowerCase();
        int cd = 0, vid = 0, game = 0, owned = 0;

        for (Item item : db.getItems()) {
            String type = typeName(item);
            if (type.equals("CD")) cd++; else if (type.equals("Video")) vid++; else game++;
            if (item.getOwn()) owned++;

            if (!"All".equals(filter) && !type.equals(filter)) continue;
            String details = details(item);
            String hay = (item.getTitle() + " " + details + " " + item.getComment()).toLowerCase();
            if (!text.isEmpty() && !hay.contains(text)) continue;

            shown.add(item);
            model.addRow(new Object[]{type, item.getTitle(), details, item.getPlayingTime(),
                    item.getOwn() ? "Yes" : "No", item.getComment()});
        }
        lblShown.setText(shown.size() + " shown");
        lblCd.setText("● " + cd + " CDs");
        lblVideo.setText("● " + vid + " Videos");
        lblGame.setText("● " + game + " Games");
        lblOwned.setText("● " + owned + " owned");
    }

    private String typeName(Item i) {
        if (i instanceof CD) return "CD";
        if (i instanceof Video) return "Video";
        return "Video Game";
    }

    private String details(Item i) {
        if (i instanceof CD) {
            CD c = (CD) i;
            return c.getArtist() + "  ·  " + c.getNumberOfTracks() + " tracks";
        }
        if (i instanceof Video) return "Directed by " + ((Video) i).getDirector();
        VideoGame v = (VideoGame) i;
        return v.getPlatform() + "  ·  up to " + v.getMaxPlayers() + " players";
    }

    private void error(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Check your input", JOptionPane.WARNING_MESSAGE);
    }

    private void loadSamples() {
        CD c = new CD("Abbey Road", "The Beatles", 17, 47);
        c.setOwn(true); c.setComment("Classic");
        db.addItem(c);
        db.addItem(new CD("Thriller", "Michael Jackson", 9, 42));
        Video v = new Video("Inception", "Christopher Nolan", 148);
        v.setComment("Mind-bending");
        db.addItem(v);
        db.addItem(new Video("Interstellar", "Christopher Nolan", 169));
        VideoGame g = new VideoGame("Mario Kart", "Switch", 4, 300);
        g.setOwn(true); g.setComment("Great with friends");
        db.addItem(g);
        db.addItem(new VideoGame("FIFA 23", "PlayStation", 4, 600));
    }

    // ================= custom components =================

    /** Draws a CD with a rainbow sheen. */
    static void paintDisc(Graphics2D g, int x, int y, int s) {
        Ellipse2D outer = new Ellipse2D.Float(x, y, s, s);
        float hs = s * 0.16f;
        Ellipse2D hole = new Ellipse2D.Float(x + (s - hs) / 2f, y + (s - hs) / 2f, hs, hs);
        Area disc = new Area(outer);
        disc.subtract(new Area(hole));

        g.setPaint(new RadialGradientPaint(new java.awt.geom.Point2D.Float(x + s / 2f, y + s / 2f), s / 2f,
                new float[]{0f, 1f}, new Color[]{new Color(0xF4F6FA), new Color(0x98A1B1)}));
        g.fill(disc);

        Shape oldClip = g.getClip();
        g.setClip(disc);
        for (int a = 0; a < 360; a += 5) {
            float hue = ((a % 180) / 180f) * 0.85f;
            double lobe = Math.max(0, Math.cos(Math.toRadians((a - 40) * 2)));
            Color c = Color.getHSBColor(hue, 0.6f, 1f);
            g.setColor(alpha(c, (int) (120 * lobe)));
            g.fill(new Arc2D.Float(x - 1, y - 1, s + 2, s + 2, a, 5.5f, Arc2D.PIE));
        }
        g.setClip(oldClip);

        // clear plastic hub ring
        float hub = s * 0.36f;
        Area ring = new Area(new Ellipse2D.Float(x + (s - hub) / 2f, y + (s - hub) / 2f, hub, hub));
        ring.subtract(new Area(hole));
        g.setColor(new Color(255, 255, 255, 90));
        g.fill(ring);

        g.setStroke(new BasicStroke(1.2f));
        g.setColor(new Color(0x6F7889));
        g.draw(outer);
        g.draw(hole);
        g.setColor(new Color(255, 255, 255, 120));
        g.draw(new Ellipse2D.Float(x + (s - hub) / 2f, y + (s - hub) / 2f, hub, hub));
    }

    static class DiscLogo extends JComponent {
        DiscLogo() { setPreferredSize(new Dimension(50, 50)); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            aa(g);
            int s = Math.min(getWidth(), getHeight()) - 4;
            paintDisc(g, (getWidth() - s) / 2, (getHeight() - s) / 2, s);
            g.dispose();
        }
    }

    /** Rounded dark card. */
    static class Card extends JPanel {
        Card() { setOpaque(false); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            aa(g);
            g.setColor(PANEL);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
            g.setColor(LINE);
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
            g.dispose();
            super.paintComponent(g0);
        }
    }

    /** Card that scrolls when the window is short and stretches when it is tall. */
    static class ScrollCard extends Card implements Scrollable {
        public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 16; }
        public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return 80; }
        public boolean getScrollableTracksViewportWidth() { return true; }
        public boolean getScrollableTracksViewportHeight() {
            return getParent() instanceof JViewport
                    && ((JViewport) getParent()).getHeight() > getPreferredSize().height;
        }
    }

    /** Rounded text field with focus ring in the current type colour. */
    static class Field extends JTextField {
        String placeholder = "";
        Field() {
            setOpaque(false);
            setForeground(TEXT);
            setCaretColor(TEXT);
            setFont(f(Font.PLAIN, 13));
            setBorder(new EmptyBorder(8, 12, 8, 12));
            setPreferredSize(new Dimension(200, 32));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
            addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { repaint(); }
                @Override public void focusLost(FocusEvent e) { repaint(); }
            });
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            aa(g);
            g.setColor(FIELD_BG);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            g.setColor(hasFocus() ? accent : LINE);
            g.setStroke(new BasicStroke(hasFocus() ? 1.6f : 1f));
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            g.dispose();
            super.paintComponent(g0);
            if (getText().isEmpty() && !placeholder.isEmpty() && !hasFocus()) {
                Graphics2D p = (Graphics2D) g0.create();
                aa(p);
                p.setColor(alpha(MUTED, 170));
                p.setFont(getFont());
                FontMetrics fm = p.getFontMetrics();
                p.drawString(placeholder, getInsets().left, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
                p.dispose();
            }
        }
    }

    /** Pill-shaped toggle used for type selection and filtering. */
    static class Chip extends JToggleButton {
        final Color col;
        Chip(String text, Color col) {
            super(text);
            this.col = col;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setFont(f(Font.BOLD, 12));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }
        @Override public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(getFont());
            return new Dimension(fm.stringWidth(getText()) + 42, 34);
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            aa(g);
            int w = getWidth(), h = getHeight();
            boolean sel = isSelected();
            boolean hot = getModel().isRollover();
            g.setColor(sel ? alpha(col, 50) : (hot ? new Color(0x2E3345) : PANEL_HI));
            g.fillRoundRect(0, 0, w - 1, h - 1, h, h);
            g.setColor(sel ? col : LINE);
            g.setStroke(new BasicStroke(sel ? 1.6f : 1f));
            g.drawRoundRect(0, 0, w - 1, h - 1, h, h);

            g.setFont(getFont());
            FontMetrics fm = g.getFontMetrics();
            int tw = fm.stringWidth(getText());
            int dot = 9, gap = 7;
            int x = (w - (dot + gap + tw)) / 2;
            g.setColor(col);
            if (sel) g.fillOval(x, (h - dot) / 2, dot, dot);
            else g.drawOval(x, (h - dot) / 2, dot, dot);
            g.setColor(sel ? col : MUTED);
            g.drawString(getText(), x + dot + gap, (h + fm.getAscent() - fm.getDescent()) / 2);
            g.dispose();
        }
    }

    /** Rounded button: 0 = primary (type colour), 1 = secondary, 2 = danger. */
    static class Btn extends JButton {
        final int style;
        Btn(String text, int style) {
            super(text);
            this.style = style;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setFont(f(Font.BOLD, 13));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(100, 40));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            aa(g);
            int w = getWidth(), h = getHeight();
            boolean hot = getModel().isRollover(), down = getModel().isPressed();
            Color textCol;
            if (style == 0) {
                Color top = mix(accent, Color.WHITE, hot ? 0.30f : 0.18f);
                Color bot = down ? mix(accent, Color.BLACK, 0.2f) : accent;
                g.setPaint(new GradientPaint(0, 0, top, 0, h, bot));
                g.fillRoundRect(0, 0, w - 1, h - 1, 14, 14);
                textCol = BG;
            } else if (style == 1) {
                g.setColor(hot ? new Color(0x30354A) : PANEL_HI);
                g.fillRoundRect(0, 0, w - 1, h - 1, 14, 14);
                g.setColor(LINE);
                g.drawRoundRect(0, 0, w - 1, h - 1, 14, 14);
                textCol = TEXT;
            } else {
                g.setColor(alpha(VIDEO_COL, hot ? 70 : 32));
                g.fillRoundRect(0, 0, w - 1, h - 1, 14, 14);
                g.setColor(alpha(VIDEO_COL, 200));
                g.drawRoundRect(0, 0, w - 1, h - 1, 14, 14);
                textCol = new Color(0xFF8A8E);
            }
            g.setFont(getFont());
            FontMetrics fm = g.getFontMetrics();
            g.setColor(textCol);
            g.drawString(getText(), (w - fm.stringWidth(getText())) / 2,
                    (h + fm.getAscent() - fm.getDescent()) / 2);
            g.dispose();
        }
    }

    static class CheckIcon implements Icon {
        public void paintIcon(Component c, Graphics g0, int x, int y) {
            Graphics2D g = (Graphics2D) g0.create();
            aa(g);
            boolean sel = ((AbstractButton) c).isSelected();
            if (sel) {
                g.setColor(accent);
                g.fillRoundRect(x, y, 18, 18, 6, 6);
                g.setColor(BG);
                g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawPolyline(new int[]{x + 4, x + 8, x + 14}, new int[]{y + 9, y + 13, y + 5}, 3);
            } else {
                g.setColor(FIELD_BG);
                g.fillRoundRect(x, y, 18, 18, 6, 6);
                g.setColor(LINE);
                g.drawRoundRect(x, y, 17, 17, 6, 6);
            }
            g.dispose();
        }
        public int getIconWidth() { return 18; }
        public int getIconHeight() { return 18; }
    }

    /** Paints every table cell by hand so rows look like a media shelf. */
    static class CellRenderer extends JComponent implements TableCellRenderer {
        int col, row;
        Object val;
        boolean sel;
        String type;

        public Component getTableCellRendererComponent(JTable t, Object v, boolean s,
                                                       boolean focus, int r, int c) {
            val = v; sel = s; row = r; col = c;
            type = String.valueOf(t.getValueAt(r, 0));
            return this;
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            aa(g);
            int w = getWidth(), h = getHeight();
            Color bgc = sel ? SELECTED : (row % 2 == 0 ? PANEL : ALT_ROW);
            g.setColor(bgc);
            g.fillRect(0, 0, w, h);
            Color tc = typeColor(type);
            String s = String.valueOf(val);

            if (col == 0) {
                g.setColor(alpha(tc, sel ? 255 : 190));
                g.fillRoundRect(0, 8, 4, h - 16, 4, 4);

                g.setFont(f(Font.BOLD, 12));
                FontMetrics fm = g.getFontMetrics();
                int ph = 26, pw = fm.stringWidth(s) + 44, px = 16, py = (h - ph) / 2;
                g.setColor(alpha(tc, 45));
                g.fillRoundRect(px, py, pw, ph, ph, ph);
                g.setColor(alpha(tc, 170));
                g.drawRoundRect(px, py, pw, ph, ph, ph);
                int d = 14, dx = px + 10, dy = py + (ph - d) / 2;
                g.setColor(tc);
                g.fillOval(dx, dy, d, d);
                g.setColor(bgc);
                g.fillOval(dx + 5, dy + 5, 4, 4);
                g.setColor(tc);
                g.drawString(s, dx + d + 8, (h + fm.getAscent() - fm.getDescent()) / 2);
            } else if (col == 4) {
                boolean yes = "Yes".equals(s);
                int dd = 10, x = 12, y = (h - dd) / 2;
                if (yes) {
                    g.setColor(OWNED_COL);
                    g.fillOval(x, y, dd, dd);
                    g.setFont(f(Font.BOLD, 12));
                    FontMetrics fm = g.getFontMetrics();
                    g.drawString("Owned", x + dd + 8, (h + fm.getAscent() - fm.getDescent()) / 2);
                } else {
                    g.setColor(alpha(MUTED, 130));
                    g.drawOval(x, y, dd, dd);
                    g.setFont(f(Font.PLAIN, 12));
                    FontMetrics fm = g.getFontMetrics();
                    g.drawString("Wishlist", x + dd + 8, (h + fm.getAscent() - fm.getDescent()) / 2);
                }
            } else {
                Font font;
                Color color;
                String text = s;
                switch (col) {
                    case 1:  font = f(Font.BOLD, 14);   color = TEXT;  break;
                    case 3:  font = f(Font.PLAIN, 13);  color = MUTED; text = s + " min"; break;
                    case 5:  font = f(Font.ITALIC, 13); color = MUTED; if (s.isEmpty()) text = "—"; break;
                    default: font = f(Font.PLAIN, 13);  color = new Color(0xB6BCCB);
                }
                g.setFont(font);
                FontMetrics fm = g.getFontMetrics();
                g.setColor(color);
                g.drawString(fit(text, fm, w - 20), 10, (h + fm.getAscent() - fm.getDescent()) / 2);
            }
            g.dispose();
        }
    }

    static class SlimScrollUI extends javax.swing.plaf.basic.BasicScrollBarUI {
        @Override protected void configureScrollBarColors() {
            thumbColor = new Color(0x3A4054);
            trackColor = PANEL;
        }
        @Override protected JButton createDecreaseButton(int o) { return zero(); }
        @Override protected JButton createIncreaseButton(int o) { return zero(); }
        private JButton zero() {
            JButton b = new JButton();
            b.setPreferredSize(new Dimension(0, 0));
            b.setMinimumSize(new Dimension(0, 0));
            b.setMaximumSize(new Dimension(0, 0));
            return b;
        }
        @Override protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
            Graphics2D g2 = (Graphics2D) g.create();
            aa(g2);
            g2.setColor(thumbColor);
            g2.fillRoundRect(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 8, 8);
            g2.dispose();
        }
        @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
            g.setColor(trackColor);
            g.fillRect(r.x, r.y, r.width, r.height);
        }
    }

    // ================= main =================
    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        SwingUtilities.invokeLater(() -> new DoMEGui().setVisible(true));
    }
}