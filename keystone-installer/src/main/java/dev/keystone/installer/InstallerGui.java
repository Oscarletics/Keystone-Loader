package dev.keystone.installer;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** The installer window: header, Client/Server tabs, Java check, progress + log, success page. */
final class InstallerGui {
    private final Installer info;
    private final JFrame frame;
    private final CardLayout cards = new CardLayout();
    private final JPanel body = new JPanel(cards);

    // client tab
    private final JRadioButton official = new JRadioButton("Minecraft Launcher (official)", true);
    private final JRadioButton prism = new JRadioButton("Prism Launcher: create an instance");
    private final JRadioButton prismZip = new JRadioButton("Prism Launcher: save an instance zip to import");
    private final JTextField clientDir = new JTextField();
    private final JLabel clientDetect = new JLabel();
    private final JCheckBox profile = new JCheckBox("Create a launcher profile", true);
    private final JCheckBox clientExample = new JCheckBox("Include the example mods Glow Berries and Starloom");
    private final JCheckBox clientPyExample = new JCheckBox("Include the Python example mods Python Berries and Starloom (Python) (downloads ~200 MB on first start)");
    // server tab
    private final JTextField serverDir = new JTextField(new File(System.getProperty("user.home"), "keystone-server").getPath());
    private final JCheckBox serverExample = new JCheckBox("Include the example mods Glow Berries and Starloom");
    private final JCheckBox serverPyExample = new JCheckBox("Include the Python example mods Python Berries and Starloom (Python) (downloads ~200 MB on first start)");
    private final JTabbedPane tabs = new JTabbedPane();
    private final JComboBox<String> version;
    // footer
    private final JProgressBar progress = new JProgressBar(0, 100);
    private final JTextArea log = new JTextArea(6, 60);
    private final JButton install = new JButton("Install");
    private final JLabel javaLabel = new JLabel();
    // success page
    private final JLabel doneTitle = new JLabel();
    private final JTextArea doneSteps = new JTextArea();
    private File doneFolder;

    static void open(boolean dark) throws Exception {
        UIManager.setLookAndFeel(dark ? new FlatDarkLaf() : new FlatLightLaf());
        UIManager.put("Component.arc", 10);
        UIManager.put("Button.arc", 10);
        UIManager.put("TextComponent.arc", 8);
        UIManager.put("TabbedPane.showTabSeparators", true);
        final Installer in = new Installer(System.out);
        SwingUtilities.invokeLater(() -> new InstallerGui(in).frame.setVisible(true));
    }

    static void open() throws Exception { open(Boolean.getBoolean("keystone.installer.dark")); }

    private InstallerGui(Installer in) {
        info = in;
        version = new JComboBox<>(in.supported.toArray(new String[0]));
        frame = new JFrame("Keystone Installer");
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        Image logo = logo();
        if (logo != null) frame.setIconImage(logo);

        JPanel root = new JPanel(new BorderLayout());
        root.add(header(logo), BorderLayout.NORTH);
        body.add(form(), "form");
        body.add(success(), "done");
        root.add(body, BorderLayout.CENTER);
        frame.setContentPane(root);
        syncClient();
        tabs.setSelectedIndex(Integer.getInteger("keystone.installer.tab", 0));
        updateJava();
        frame.pack();
        frame.setMinimumSize(new Dimension(640, frame.getHeight()));
        frame.setLocationRelativeTo(null);
    }

    private static Image logo() {
        try (InputStream s = InstallerGui.class.getResourceAsStream("/keystone-install/logo.png")) { return s == null ? null : javax.imageio.ImageIO.read(s); }
        catch (IOException e) { return null; }
    }

    private JComponent header(Image logo) {
        JPanel h = new JPanel(new BorderLayout(14, 0));
        h.setBorder(new EmptyBorder(16, 20, 12, 20));
        if (logo != null) h.add(new JLabel(new ImageIcon(logo.getScaledInstance(56, 56, Image.SCALE_SMOOTH))), BorderLayout.WEST);
        JPanel t = new JPanel(new GridLayout(2, 1));
        t.setOpaque(false);
        JLabel title = new JLabel("Keystone Installer");
        title.putClientProperty("FlatLaf.styleClass", "h1");
        JLabel sub = new JLabel("Mod loader for Minecraft  ·  Keystone " + info.version);
        sub.putClientProperty("FlatLaf.styleClass", "medium");
        sub.setForeground(UIManager.getColor("Label.disabledForeground"));
        t.add(title); t.add(sub);
        h.add(t, BorderLayout.CENTER);
        JToggleButton theme = new JToggleButton(FlatLaf.isLafDark() ? "Light" : "Dark");
        theme.setToolTipText("Switch between light and dark theme");
        theme.addActionListener(e -> {
            boolean dark = !FlatLaf.isLafDark();
            try { UIManager.setLookAndFeel(dark ? new FlatDarkLaf() : new FlatLightLaf()); } catch (Exception ignored) {}
            FlatLaf.updateUI();
            theme.setText(dark ? "Light" : "Dark");
        });
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 12));
        right.setOpaque(false);
        right.add(theme);
        h.add(right, BorderLayout.EAST);
        return h;
    }

    private static JLabel section(String s) {
        JLabel l = new JLabel(s);
        l.putClientProperty("FlatLaf.styleClass", "h4");
        return l;
    }

    private JComponent form() {
        JPanel client = new JPanel(new GridBagLayout());
        client.setBorder(new EmptyBorder(12, 14, 12, 14));
        Grid g = new Grid(client);
        g.full(section("Launcher"));
        ButtonGroup bg = new ButtonGroup();
        for (JRadioButton b : new JRadioButton[]{official, prism, prismZip}) { bg.add(b); g.full(b); b.addActionListener(e -> syncClient()); }
        g.gap();
        g.full(section("Folder"));
        g.field(clientDir, browse(clientDir, () -> prismZip.isSelected()));
        clientDetect.putClientProperty("FlatLaf.styleClass", "small");
        g.full(clientDetect);
        g.gap();
        g.full(profile);
        g.full(clientExample);
        g.full(clientPyExample);
        clientDir.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { detect(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { detect(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { detect(); }
        });

        JPanel server = new JPanel(new GridBagLayout());
        server.setBorder(new EmptyBorder(12, 14, 12, 14));
        Grid s = new Grid(server);
        s.full(section("Server folder"));
        s.field(serverDir, browse(serverDir, () -> false));
        JLabel note = new JLabel("<html>Downloads the official server from Mojang (SHA-1 checked) and writes start.sh / start.bat. "
                + "On first start, accept the Minecraft EULA in eula.txt.</html>");
        note.putClientProperty("FlatLaf.styleClass", "small");
        s.full(note);
        s.gap();
        s.full(serverExample);
        s.full(serverPyExample);
        s.filler();

        tabs.addTab("Client", client);
        tabs.addTab("Server", server);
        tabs.putClientProperty("JTabbedPane.tabType", "card");
        tabs.addChangeListener(e -> updateJava());

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        top.setBorder(new EmptyBorder(0, 14, 8, 14));
        top.add(new JLabel("Minecraft version"));
        top.add(version);
        version.setToolTipText("Minecraft versions this Keystone build supports");
        version.addActionListener(e -> { info.select((String) version.getSelectedItem()); syncClient(); });

        JPanel center = new JPanel(new BorderLayout());
        center.setBorder(new EmptyBorder(0, 20, 0, 20));
        center.add(top, BorderLayout.NORTH);
        center.add(tabs, BorderLayout.CENTER);
        javaLabel.setBorder(new EmptyBorder(10, 4, 0, 4));
        center.add(javaLabel, BorderLayout.SOUTH);

        JPanel footer = new JPanel(new BorderLayout(10, 8));
        footer.setBorder(new EmptyBorder(12, 20, 16, 20));
        log.setEditable(false);
        log.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane sp = new JScrollPane(log);
        sp.setPreferredSize(new Dimension(560, 110));
        footer.add(sp, BorderLayout.CENTER);
        JPanel bar = new JPanel(new BorderLayout(10, 0));
        progress.setStringPainted(true);
        progress.setString("Ready");
        bar.add(progress, BorderLayout.CENTER);
        install.putClientProperty("JButton.buttonType", "default");
        install.setPreferredSize(new Dimension(130, 34));
        install.addActionListener(e -> runInstall());
        bar.add(install, BorderLayout.EAST);
        footer.add(bar, BorderLayout.SOUTH);

        JPanel form = new JPanel(new BorderLayout());
        form.add(center, BorderLayout.CENTER);
        form.add(footer, BorderLayout.SOUTH);
        frame.getRootPane().setDefaultButton(install);
        return form;
    }

    private JComponent success() {
        JPanel p = new JPanel(new BorderLayout(0, 14));
        p.setBorder(new EmptyBorder(28, 40, 24, 40));
        doneTitle.putClientProperty("FlatLaf.styleClass", "h2");
        doneTitle.setForeground(new Color(46, 160, 67));
        p.add(doneTitle, BorderLayout.NORTH);
        doneSteps.setEditable(false);
        doneSteps.setLineWrap(true);
        doneSteps.setWrapStyleWord(true);
        doneSteps.setOpaque(false);
        doneSteps.setFont(UIManager.getFont("Label.font").deriveFont(14f));
        JPanel mid = new JPanel(new BorderLayout(0, 12));
        mid.add(doneSteps, BorderLayout.NORTH);
        JTextArea doneLog = new JTextArea(log.getDocument());
        doneLog.setEditable(false);
        doneLog.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane ls = new JScrollPane(doneLog);
        ls.setBorder(BorderFactory.createTitledBorder("Install log"));
        mid.add(ls, BorderLayout.CENTER);
        p.add(mid, BorderLayout.CENTER);
        JPanel b = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton open = new JButton("Open folder");
        open.addActionListener(e -> { try { Desktop.getDesktop().open(doneFolder); } catch (Exception ex) { Toolkit.getDefaultToolkit().beep(); } });
        JButton again = new JButton("Install another");
        again.addActionListener(e -> { progress.setValue(0); progress.setString("Ready"); cards.show(body, "form"); });
        JButton close = new JButton("Close");
        close.putClientProperty("JButton.buttonType", "default");
        close.addActionListener(e -> System.exit(0));
        b.add(open); b.add(again); b.add(close);
        p.add(b, BorderLayout.SOUTH);
        return p;
    }

    private Runnable browse(JTextField f, java.util.function.BooleanSupplier file) { return () -> {
        JFileChooser fc = new JFileChooser(f.getText());
        fc.setFileSelectionMode(file.getAsBoolean() ? JFileChooser.FILES_ONLY : JFileChooser.DIRECTORIES_ONLY);
        if ((file.getAsBoolean() ? fc.showSaveDialog(frame) : fc.showOpenDialog(frame)) == JFileChooser.APPROVE_OPTION) f.setText(fc.getSelectedFile().getPath());
    }; }

    private void syncClient() {
        clientDir.setText(official.isSelected() ? Installer.defaultMinecraftDir().getPath()
                : prism.isSelected() ? Installer.defaultPrismDir().getPath()
                : new File(System.getProperty("user.home"), "Keystone-" + info.minecraft + "-prism.zip").getPath());
        profile.setEnabled(official.isSelected());
        updateJava();
    }

    private void detect() {
        File d = new File(clientDir.getText());
        String ok = "✔ ", no = "⚠ ";
        if (official.isSelected()) {
            boolean f = new File(d, "launcher_profiles.json").isFile();
            clientDetect.setText(f ? ok + "Minecraft Launcher folder found" : no + "No Minecraft Launcher here yet. Start the launcher once, or browse to your .minecraft folder.");
            clientDetect.setForeground(f ? new Color(46, 160, 67) : new Color(210, 140, 20));
        } else if (prism.isSelected()) {
            boolean f = new File(d, "instances").isDirectory();
            clientDetect.setText(f ? ok + "Prism Launcher data folder found" : no + "Prism Launcher not found here. Start Prism once, or browse to its data folder.");
            clientDetect.setForeground(f ? new Color(46, 160, 67) : new Color(210, 140, 20));
        } else {
            clientDetect.setText("The zip can be imported in Prism: Add Instance > Import.");
            clientDetect.setForeground(UIManager.getColor("Label.disabledForeground"));
        }
    }

    private void updateJava() {
        List<JavaFinder.Found> all = JavaFinder.find();
        JavaFinder.Found best = null;
        for (JavaFinder.Found f : all) if (f.major >= info.java()) { best = f; break; }
        boolean officialClient = tabs.getSelectedIndex() == 0 && official.isSelected();
        if (best != null) {
            javaLabel.setText("✔ Java " + best.major + " found: " + best.home);
            javaLabel.setForeground(new Color(46, 160, 67));
        } else if (officialClient) {
            javaLabel.setText("ℹ No Java " + info.java() + " found. That's fine for the Minecraft Launcher, which brings its own Java.");
            javaLabel.setForeground(UIManager.getColor("Label.disabledForeground"));
        } else {
            javaLabel.setText("<html>⚠ Java " + info.java() + " not found. Minecraft " + info.minecraft + " needs Java " + info.java() + ": install it from adoptium.net"
                    + (tabs.getSelectedIndex() == 0 ? " (or let Prism download it)." : ".") + "</html>");
            javaLabel.setForeground(new Color(210, 140, 20));
        }
    }

    private void runInstall() {
        install.setEnabled(false);
        tabs.setEnabled(false);
        log.setText("");
        progress.setIndeterminate(true);
        progress.setString("Installing…");
        final boolean isServer = tabs.getSelectedIndex() == 1;
        final File dir = new File((isServer ? serverDir : clientDir).getText());
        new SwingWorker<String, String>() {
            @Override protected String doInBackground() throws Exception {
                PrintStream ps = new PrintStream(new OutputStream() {
                    final ByteArrayOutputStream line = new ByteArrayOutputStream();
                    @Override public void write(int b) {
                        if (b == '\n') { publish(new String(line.toByteArray(), StandardCharsets.UTF_8)); line.reset(); } else line.write(b);
                    }
                }, true, "UTF-8");
                Installer i = new Installer(ps).select(info.minecraft);
                if (isServer) { i.includeExample = serverExample.isSelected(); i.includePythonExample = serverPyExample.isSelected(); i.installServer(dir, false); doneFolder = dir; return "server"; }
                i.includeExample = clientExample.isSelected();
                i.includePythonExample = clientPyExample.isSelected();
                if (official.isSelected()) { i.installOfficial(dir, profile.isSelected()); doneFolder = dir; return "official"; }
                if (prism.isSelected()) { doneFolder = i.installPrism(dir); return "prism"; }
                i.exportPrismZip(dir); doneFolder = dir.getAbsoluteFile().getParentFile(); return "zip";
            }
            @Override protected void process(List<String> lines) { for (String l : lines) log.append(l + "\n"); }
            @Override protected void done() {
                progress.setIndeterminate(false);
                install.setEnabled(true);
                tabs.setEnabled(true);
                try {
                    String kind = get();
                    progress.setValue(100);
                    progress.setString("Done");
                    showSuccess(kind, dir);
                } catch (Exception ex) {
                    Throwable c = ex.getCause() != null ? ex.getCause() : ex;
                    progress.setValue(0);
                    progress.setString("Install failed");
                    log.append("Install failed: " + c.getMessage() + "\n");
                    JOptionPane.showMessageDialog(frame, c.getMessage(), "Install failed", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void showSuccess(String kind, File dir) {
        String mc = info.minecraft;
        String steps;
        switch (kind) {
            case "official": doneTitle.setText("✔ Keystone is installed in the Minecraft Launcher");
                steps = "1. Open the Minecraft Launcher.\n2. Choose the \"Keystone " + mc + "\" installation and press Play.\n3. Put mods (.jar) in " + new File(dir, "mods")
                        + "\n4. Click \"Mods\" on the title screen to see what's loaded."; break;
            case "prism": doneTitle.setText("✔ Prism instance created");
                steps = "1. Open Prism Launcher (or press F5 if it's already open).\n2. Launch the \"Keystone " + mc + "\" instance. Prism needs Java " + info.java() + " for it.\n"
                        + "3. Put mods in the instance's mods folder (right-click > Folder).\n4. Click \"Mods\" on the title screen to see what's loaded."; break;
            case "zip": doneTitle.setText("✔ Instance zip saved");
                steps = "1. In Prism Launcher, choose Add Instance > Import.\n2. Pick " + dir + "\n3. Launch the new \"Keystone " + mc + "\" instance."; break;
            default: doneTitle.setText("✔ Keystone server ready");
                steps = "1. Start the server: " + new File(dir, "start.sh") + " (or start.bat on Windows). It needs Java " + info.java() + ".\n"
                        + "2. On first start, open eula.txt and set eula=true (https://aka.ms/MinecraftEULA), then start again.\n"
                        + "3. Put mods in " + new File(dir, "mods") + ". Players need Keystone with the same mods.";
        }
        doneSteps.setText(steps);
        cards.show(body, "done");
    }

    /** Tiny GridBag helper. */
    private static final class Grid {
        final JPanel p; final GridBagConstraints c = new GridBagConstraints();
        Grid(JPanel p) { this.p = p; c.gridx = 0; c.gridy = 0; c.anchor = GridBagConstraints.WEST; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1; c.insets = new Insets(3, 0, 3, 0); }
        void full(JComponent x) { c.gridx = 0; c.gridwidth = 2; p.add(x, c); c.gridy++; }
        void gap() { c.gridx = 0; c.gridwidth = 2; p.add(Box.createVerticalStrut(8), c); c.gridy++; }
        void field(JTextField f, Runnable browse) {
            c.gridx = 0; c.gridwidth = 1; c.insets = new Insets(3, 0, 3, 8); p.add(f, c);
            JButton b = new JButton("Browse…"); b.addActionListener(e -> browse.run());
            c.gridx = 1; c.weightx = 0; c.insets = new Insets(3, 0, 3, 0); p.add(b, c);
            c.weightx = 1; c.gridy++;
        }
        void filler() { c.gridx = 0; c.gridwidth = 2; c.weighty = 1; p.add(Box.createGlue(), c); c.gridy++; c.weighty = 0; }
    }
}
