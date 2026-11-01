package dev.keystone.installer;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.*;

/** The installer window. */
final class InstallerGui {
    private InstallerGui() {}

    static void open() throws Exception {
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) {}
        if (UIManager.getLookAndFeel().getClass().getName().contains("Metal"))
            for (UIManager.LookAndFeelInfo i : UIManager.getInstalledLookAndFeels()) if (i.getName().equals("Nimbus")) UIManager.setLookAndFeel(i.getClassName());
        final Installer in = new Installer(System.out);
        SwingUtilities.invokeLater(() -> build(in));
    }

    private static void build(Installer in) {
        JFrame f = new JFrame("Keystone Installer " + in.version);
        f.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        JPanel root = new JPanel(new GridBagLayout());
        root.setBorder(new EmptyBorder(16, 20, 16, 20));
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0; g.gridy = 0; g.gridwidth = 3; g.anchor = GridBagConstraints.WEST; g.fill = GridBagConstraints.HORIZONTAL; g.insets = new Insets(4, 0, 4, 0);

        JLabel title = new JLabel("Keystone " + in.version);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 22f));
        root.add(title, g);
        g.gridy++;
        root.add(new JLabel("Mod loader for Minecraft " + in.minecraft + ". Needs Java 25 to play."), g);

        g.gridy++; g.insets = new Insets(14, 0, 4, 0);
        JLabel tl = new JLabel("Install for");
        tl.setFont(tl.getFont().deriveFont(Font.BOLD));
        root.add(tl, g);
        g.insets = new Insets(2, 0, 2, 0);
        JRadioButton official = new JRadioButton("Minecraft Launcher (official)", true);
        JRadioButton prism = new JRadioButton("Prism Launcher: create an instance");
        JRadioButton zip = new JRadioButton("Prism Launcher: save an instance zip to import");
        JRadioButton server = new JRadioButton("Dedicated server (downloads the server from Mojang)");
        ButtonGroup bg = new ButtonGroup();
        for (JRadioButton b : new JRadioButton[]{official, prism, zip, server}) { bg.add(b); g.gridy++; root.add(b, g); }

        g.gridy++; g.insets = new Insets(12, 0, 4, 0);
        JLabel dl = new JLabel("Folder");
        dl.setFont(dl.getFont().deriveFont(Font.BOLD));
        root.add(dl, g);
        g.gridy++; g.gridwidth = 2; g.weightx = 1; g.insets = new Insets(2, 0, 2, 6);
        JTextField dir = new JTextField(Installer.defaultMinecraftDir().getPath(), 34);
        root.add(dir, g);
        g.gridx = 2; g.gridwidth = 1; g.weightx = 0; g.insets = new Insets(2, 0, 2, 0);
        JButton browse = new JButton("Browse...");
        root.add(browse, g);
        g.gridx = 0; g.gridwidth = 3;
        g.gridy++;
        JCheckBox profile = new JCheckBox("Create a launcher profile", true);
        root.add(profile, g);

        Runnable sync = () -> {
            dir.setText(official.isSelected() ? Installer.defaultMinecraftDir().getPath()
                    : prism.isSelected() ? Installer.defaultPrismDir().getPath()
                    : server.isSelected() ? new File(System.getProperty("user.home"), "keystone-server").getPath()
                    : new File(System.getProperty("user.home"), "Keystone-" + in.minecraft + "-prism.zip").getPath());
            profile.setEnabled(official.isSelected());
        };
        official.addActionListener(e -> sync.run()); prism.addActionListener(e -> sync.run()); zip.addActionListener(e -> sync.run()); server.addActionListener(e -> sync.run());
        browse.addActionListener(e -> {
            JFileChooser fc = new JFileChooser(dir.getText());
            fc.setFileSelectionMode(zip.isSelected() ? JFileChooser.FILES_ONLY : JFileChooser.DIRECTORIES_ONLY);
            if ((zip.isSelected() ? fc.showSaveDialog(f) : fc.showOpenDialog(f)) == JFileChooser.APPROVE_OPTION) dir.setText(fc.getSelectedFile().getPath());
        });

        g.gridy++; g.insets = new Insets(16, 0, 4, 0); g.fill = GridBagConstraints.NONE; g.anchor = GridBagConstraints.CENTER;
        JButton install = new JButton("Install");
        install.setFont(install.getFont().deriveFont(Font.BOLD, 14f));
        install.setPreferredSize(new Dimension(160, 34));
        root.add(install, g);
        g.gridy++; g.fill = GridBagConstraints.HORIZONTAL; g.insets = new Insets(4, 0, 0, 0);
        JLabel status = new JLabel(" ");
        root.add(status, g);

        install.addActionListener(e -> {
            install.setEnabled(false);
            status.setForeground(Color.DARK_GRAY);
            status.setText("Installing...");
            new SwingWorker<String, Void>() {
                @Override protected String doInBackground() throws Exception {
                    ByteArrayOutputStream buf = new ByteArrayOutputStream();
                    Installer i = new Installer(new PrintStream(buf, true, "UTF-8"));
                    File d = new File(dir.getText());
                    if (official.isSelected()) i.installOfficial(d, profile.isSelected());
                    else if (prism.isSelected()) i.installPrism(d);
                    else if (server.isSelected()) { d.mkdirs(); i.installServer(d, false); }
                    else i.exportPrismZip(d);
                    String[] lines = buf.toString("UTF-8").trim().split("\n");
                    return lines[lines.length - 1];
                }
                @Override protected void done() {
                    install.setEnabled(true);
                    try { String msg = get(); status.setForeground(new Color(0, 120, 0)); status.setText("<html><body style='width:400px'>" + msg + "</body></html>"); }
                    catch (Exception ex) {
                        Throwable c = ex.getCause() != null ? ex.getCause() : ex;
                        status.setForeground(new Color(170, 0, 0)); status.setText("<html><body style='width:400px'>Install failed: " + c.getMessage() + "</body></html>");
                    }
                    f.pack();
                }
            }.execute();
        });

        f.setContentPane(root);
        f.pack();
        f.setMinimumSize(new Dimension(520, f.getHeight()));
        f.setLocationRelativeTo(null);
        f.setVisible(true);
    }
}
