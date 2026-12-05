package client;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import client.UITheme.ActionButton;
import client.UITheme.BadgeColors;
import client.UITheme.BadgeLabel;
import client.UITheme.ButtonVariant;
import client.UITheme.NavButton;
import client.UITheme.RoundedPanel;
import client.UITheme.StyledPasswordField;
import client.UITheme.StyledTextField;
import client.UITheme.VectorIcon;

import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import data.LocalStorage;
import java.nio.charset.StandardCharsets;

import static client.UITheme.*;

/**
 * Antarmuka desktop Java Swing untuk masyarakat dan petugas BPBD.
 */
public class BencanaGUI extends JFrame {
    private static final String HOST = "192.168.1.9";
    private static final int TCP_PORT = 5000;

    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "gui-network-worker");
        t.setDaemon(true);
        return t;
    });

    private NetworkClient network;
    private UDPAlertReceiver udpReceiver;
    private Thread udpThread;
    private int udpPort = 0;

    private String role = "";
    private String username = "";

    // Navigasi & layout utama
    private JPanel content;
    private CardLayout contentCards;
    private final Map<String, NavButton> navButtons = new LinkedHashMap<>();
    private final Map<String, String> pageTitles = new LinkedHashMap<>();
    private String currentPage = "home";
    private JLabel topbarTitleLabel;
    private BadgeLabel connectionBadge;
    private JLabel statusBar;

    // Welcome & login
    private CardLayout authCards;
    private JPanel authPanel;
    private JLabel welcomeErrorLabel;
    private JLabel loginErrorLabel;
    private StyledTextField loginUserField;
    private StyledPasswordField loginPassField;
    private ActionButton loginSubmitBtn;

    // Data laporan petugas
    private record ReportRow(String id, String reporter, String type, String location,
            String description, String status, String time) {
    }

    private final List<ReportRow> allReports = new ArrayList<>();
    private final List<ReportRow> filteredReports = new ArrayList<>();
    private DefaultTableModel reportModel;
    private JTable reportTable;
    private StyledTextField reportSearchField;
    private JComboBox<String> reportStatusFilter;
    private JLabel detailIdLabel;
    private BadgeLabel detailStatusBadge;
    private JLabel detailMetaLabel;
    private JTextArea detailDescArea;
    private ActionButton detailUpdateBtn;
    private ReportRow selectedReport;

    // KPI & ringkasan petugas
    private JLabel kpiTotalLabel;
    private JLabel kpiPendingLabel;
    private JLabel kpiProgressLabel;
    private JLabel kpiActiveLabel;
    private JPanel recentReportsList;
    private JLabel clientTotalLabel;
    private JLabel clientCitizenLabel;
    private JLabel clientOfficerLabel;

    // Form kirim peringatan petugas
    private JComboBox<String> alertTypeCombo;
    private JComboBox<String> alertLevelCombo;
    private StyledTextField alertLocationField;
    private JTextArea alertMessageArea;
    private RoundedPanel alertPreviewCard;
    private BadgeLabel alertPreviewBadge;
    private JLabel alertPreviewMeta;
    private JTextArea alertPreviewBody;

    // Masyarakat: kirim laporan, cek status, riwayat peringatan
    private StyledTextField nameField;
    private JComboBox<String> typeCombo;
    private StyledTextField locationField;
    private JTextArea descriptionArea;
    private JLabel submitErrorLabel;
    private final List<String> sessionReportIds = new ArrayList<>();
    private JPanel homeRecentIdsWrap;
    private JPanel homeRecentIdsRow;
    private JPanel statusChipsRow;
    private JLabel citizenAlertSummaryLabel;
    private JLabel citizenUdpInfoLabel;

    private StyledTextField statusIdField;
    private JPanel statusResultHost;
    private JPanel alertFeedPanel;
    private JPanel activeAlertsPanel;
    private JLabel alertCountLabel;
    private ActionButton clearAlertsBtn;
    private int totalAlertsReceived = 0;
    private int unreadAlerts = 0;

    private BencanaGUI() {
        super("SIGAP — Sistem Informasi Gerak Cepat Pelaporan Bencana Berbasis Jaringan Menggunakan Java");
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(1040, 680));
        setSize(1220, 780);
        setLocationRelativeTo(null);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                exitApplication();
            }
        });
        showWelcome();
    }

    // ==================== WELCOME & LOGIN ====================

    private void showWelcome() {
        JPanel page = new JPanel(new GridBagLayout());
        page.setBackground(BG);

        RoundedPanel shell = new RoundedPanel(14, SURFACE, BORDER);
        shell.setLayout(new BorderLayout());
        shell.setPreferredSize(new Dimension(860, 510));

        // Panel kiri: identitas ringkas
        JPanel hero = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(SIDEBAR);
                g2.fillRoundRect(0, 0, getWidth() + 14, getHeight(), 14, 14);
                g2.dispose();
            }
        };
        hero.setOpaque(false);
        hero.setPreferredSize(new Dimension(350, 510));
        hero.setLayout(new BoxLayout(hero, BoxLayout.Y_AXIS));
        hero.setBorder(new EmptyBorder(38, 36, 32, 36));

        JPanel brandRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        brandRow.setOpaque(false);
        brandRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        RoundedPanel logoBadge = new RoundedPanel(10, new Color(30, 41, 59), new Color(51, 65, 85));
        logoBadge.setPreferredSize(new Dimension(40, 40));
        logoBadge.setLayout(new GridBagLayout());
        logoBadge.add(new JLabel(new VectorIcon(VectorIcon.Kind.SHIELD, 20, new Color(96, 165, 250))));

        JPanel brandText = new JPanel();
        brandText.setOpaque(false);
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
        JLabel brandName = new JLabel("SIGAP");
        brandName.setForeground(Color.WHITE);
        brandName.setFont(font(Font.BOLD, 20));
        JLabel brandSub = new JLabel("Sistem Informasi Gerak Cepat Pelaporan Bencana");
        brandSub.setForeground(SIDEBAR_MUTED);
        brandSub.setFont(font(Font.PLAIN, 11));
        brandText.add(brandName);
        brandText.add(brandSub);
        brandRow.add(logoBadge);
        brandRow.add(brandText);

        JLabel heroTitle = new JLabel("<html>Pelaporan kejadian<br>dan peringatan dini<br>dalam satu portal.</html>");
        heroTitle.setForeground(Color.WHITE);
        heroTitle.setFont(font(Font.BOLD, 24));
        heroTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel heroDesc = new JLabel(
                "<html>Masyarakat dapat melaporkan kejadian di sekitar dan menerima peringatan aktif. Petugas BPBD mengelola verifikasi serta distribusi informasi darurat.</html>");
        heroDesc.setForeground(SIDEBAR_MUTED);
        heroDesc.setFont(font(Font.PLAIN, 12));
        heroDesc.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel serverInfo = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        serverInfo.setOpaque(false);
        serverInfo.setAlignmentX(Component.LEFT_ALIGNMENT);
        serverInfo.setBorder(new CompoundBorder(
                new MatteBorder(1, 0, 0, 0, SIDEBAR_DIVIDER),
                new EmptyBorder(16, 0, 0, 0)));
        JLabel endpoint = new JLabel("Server tujuan: " + HOST + ":" + TCP_PORT);
        endpoint.setForeground(SIDEBAR_MUTED);
        endpoint.setFont(mono(Font.PLAIN, 11));
        serverInfo.add(endpoint);

        hero.add(brandRow);
        hero.add(Box.createVerticalGlue());
        hero.add(heroTitle);
        hero.add(Box.createVerticalStrut(14));
        hero.add(heroDesc);
        hero.add(Box.createVerticalGlue());
        hero.add(serverInfo);

        // Panel kanan: pilihan peran & form login inline
        authCards = new CardLayout();
        authPanel = new JPanel(authCards);
        authPanel.setOpaque(false);
        authPanel.add(buildRoleChooserCard(), "roles");
        authPanel.add(buildOfficerLoginCard(), "login");

        shell.add(hero, BorderLayout.WEST);
        shell.add(authPanel, BorderLayout.CENTER);

        page.add(shell);
        setContentPane(page);
        revalidate();
        repaint();
    }

    private JPanel buildRoleChooserCard() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(new EmptyBorder(42, 42, 36, 42));

        JLabel title = new JLabel("Masuk ke Aplikasi");
        title.setFont(font(Font.BOLD, 22));
        title.setForeground(TEXT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel sub = new JLabel("Pilih akses sesuai peran Anda untuk terhubung ke server.");
        sub.setFont(font(Font.PLAIN, 13));
        sub.setForeground(MUTED);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);

        welcomeErrorLabel = inlineAlertLabel();
        welcomeErrorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel citizenCard = roleOptionCard(
                "Masyarakat",
                "Kirim laporan bencana, cek progres status, dan terima peringatan dini.",
                VectorIcon.Kind.USER,
                () -> connectAs("MASYARAKAT"));

        JPanel officerCard = roleOptionCard(
                "Petugas BPBD",
                "Verifikasi laporan masuk, perbarui status, dan kirim peringatan ke warga.",
                VectorIcon.Kind.SHIELD,
                () -> connectAs("PETUGAS"));

        p.add(title);
        p.add(Box.createVerticalStrut(6));
        p.add(sub);
        p.add(Box.createVerticalStrut(18));
        p.add(welcomeErrorLabel);
        p.add(Box.createVerticalStrut(10));
        p.add(citizenCard);
        p.add(Box.createVerticalStrut(14));
        p.add(officerCard);
        p.add(Box.createVerticalGlue());
        return p;
    }

    private JPanel roleOptionCard(String title, String desc, VectorIcon.Kind iconKind, Runnable onClick) {
        RoundedPanel card = new RoundedPanel(10, SURFACE, BORDER);
        card.setLayout(new BorderLayout(14, 0));
        card.setBorder(new EmptyBorder(16, 18, 16, 18));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 96));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        RoundedPanel iconBox = new RoundedPanel(8, PRIMARY_SOFT, PRIMARY_BORDER);
        iconBox.setPreferredSize(new Dimension(40, 40));
        iconBox.setLayout(new GridBagLayout());
        iconBox.add(new JLabel(new VectorIcon(iconKind, 18, PRIMARY)));
        JPanel iconWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 4));
        iconWrap.setOpaque(false);
        iconWrap.add(iconBox);

        JPanel textCol = new JPanel();
        textCol.setOpaque(false);
        textCol.setLayout(new BoxLayout(textCol, BoxLayout.Y_AXIS));
        JLabel t = new JLabel(title);
        t.setFont(font(Font.BOLD, 14));
        t.setForeground(TEXT);
        JLabel d = new JLabel("<html>" + desc + "</html>");
        d.setFont(font(Font.PLAIN, 12));
        d.setForeground(MUTED);
        textCol.add(t);
        textCol.add(Box.createVerticalStrut(4));
        textCol.add(d);

        JLabel arrow = new JLabel(new VectorIcon(VectorIcon.Kind.CHEVRON_RIGHT, 18, MUTED));

        card.add(iconWrap, BorderLayout.WEST);
        card.add(textCol, BorderLayout.CENTER);
        card.add(arrow, BorderLayout.EAST);

        card.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                card.setColors(PRIMARY_SOFT, PRIMARY);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                card.setColors(SURFACE, BORDER);
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                onClick.run();
            }
        });
        return card;
    }

    private JPanel buildOfficerLoginCard() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(new EmptyBorder(34, 42, 36, 42));

        ActionButton backBtn = new ActionButton("Ganti peran",
                new VectorIcon(VectorIcon.Kind.ARROW_LEFT, 14, TEXT_SECONDARY), ButtonVariant.GHOST);
        backBtn.setBorder(new EmptyBorder(6, 10, 6, 12));
        backBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        backBtn.addActionListener(e -> {
            closeNetworkSilently();
            role = "";
            hideInlineError(loginErrorLabel);
            authCards.show(authPanel, "roles");
        });

        JLabel title = new JLabel("Login Petugas BPBD");
        title.setFont(font(Font.BOLD, 22));
        title.setForeground(TEXT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel sub = new JLabel("Masukkan username dan password akun petugas.");
        sub.setFont(font(Font.PLAIN, 13));
        sub.setForeground(MUTED);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);

        loginErrorLabel = inlineAlertLabel();
        loginErrorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel uLabel = fieldLabel("Username");
        uLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        loginUserField = new StyledTextField("Masukkan username");
        loginUserField.setText("admin");
        loginUserField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        loginUserField.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel pLabel = fieldLabel("Password");
        pLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        loginPassField = new StyledPasswordField("Masukkan password");
        loginPassField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        loginPassField.setAlignmentX(Component.LEFT_ALIGNMENT);

        loginSubmitBtn = new ActionButton("Masuk ke Panel", ButtonVariant.PRIMARY);
        loginSubmitBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        loginSubmitBtn.setAlignmentX(Component.LEFT_ALIGNMENT);

        ActionListener submitLogin = e -> performOfficerLogin();
        loginSubmitBtn.addActionListener(submitLogin);
        loginPassField.addActionListener(submitLogin);
        loginUserField.addActionListener(e -> loginPassField.requestFocusInWindow());

        p.add(backBtn);
        p.add(Box.createVerticalStrut(18));
        p.add(title);
        p.add(Box.createVerticalStrut(6));
        p.add(sub);
        p.add(Box.createVerticalStrut(14));
        p.add(loginErrorLabel);
        p.add(Box.createVerticalStrut(10));
        p.add(uLabel);
        p.add(Box.createVerticalStrut(6));
        p.add(loginUserField);
        p.add(Box.createVerticalStrut(14));
        p.add(pLabel);
        p.add(Box.createVerticalStrut(6));
        p.add(loginPassField);
        p.add(Box.createVerticalStrut(22));
        p.add(loginSubmitBtn);
        p.add(Box.createVerticalGlue());
        return p;
    }

    private void connectAs(String selectedRole) {
        hideInlineError(welcomeErrorLabel);
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        worker.submit(() -> {
            try {
                NetworkClient nc = new NetworkClient(HOST, TCP_PORT);
                nc.request("ROLE|" + selectedRole);
                SwingUtilities.invokeLater(() -> {
                    setCursor(Cursor.getDefaultCursor());
                    network = nc;
                    role = selectedRole;
                    if (selectedRole.equals("PETUGAS")) {
                        hideInlineError(loginErrorLabel);
                        loginPassField.setText("");
                        authCards.show(authPanel, "login");
                        loginPassField.requestFocusInWindow();
                    } else {
                        startUdpReceiver();
                        showDashboard();
                        setStatus("Terhubung sebagai masyarakat. Penerima peringatan UDP aktif.", true);
                    }
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    setCursor(Cursor.getDefaultCursor());
                    showInlineError(welcomeErrorLabel,
                            "Gagal terhubung ke server (" + HOST + ":" + TCP_PORT + "). Pastikan BencanaServer aktif.");
                });
            }
        });
    }

    private void performOfficerLogin() {
        String u = loginUserField.getText().trim();
        String p = new String(loginPassField.getPassword());
        if (u.isEmpty() || p.isEmpty()) {
            showInlineError(loginErrorLabel, "Username dan password wajib diisi.");
            return;
        }
        hideInlineError(loginErrorLabel);
        loginSubmitBtn.setEnabled(false);
        loginSubmitBtn.setText("Memverifikasi...");

        worker.submit(() -> {
            try {
                if (network == null) {
                    NetworkClient nc = new NetworkClient(HOST, TCP_PORT);
                    nc.request("ROLE|PETUGAS");
                    network = nc;
                    role = "PETUGAS";
                }
                network.request("LOGIN|" + u + "|" + NetworkClient.encode(p));
                SwingUtilities.invokeLater(() -> {
                    loginSubmitBtn.setEnabled(true);
                    loginSubmitBtn.setText("Masuk ke Panel");
                    username = u;
                    showDashboard();
                    setStatus("Login berhasil sebagai " + u + ".", true);
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    loginSubmitBtn.setEnabled(true);
                    loginSubmitBtn.setText("Masuk ke Panel");
                    showInlineError(loginErrorLabel, ex.getMessage());
                    loginPassField.selectAll();
                    loginPassField.requestFocusInWindow();
                });
            }
        });
    }

    private void startUdpReceiver() {
        try {
            udpReceiver = new UDPAlertReceiver(message -> SwingUtilities.invokeLater(() -> onAlertReceived(message)));
            udpThread = new Thread(udpReceiver, "udp-alert-listener");
            udpThread.setDaemon(true);
            udpThread.start();
            udpPort = udpReceiver.getPort();
            worker.submit(() -> {
                try {
                    network.request("REGISTER_UDP|" + udpPort);
                    SwingUtilities.invokeLater(() -> {
                        if (citizenUdpInfoLabel != null) {
                            citizenUdpInfoLabel.setText("Penerima UDP aktif pada port " + udpPort
                                    + ". Peringatan dari BPBD akan tampil otomatis.");
                        }
                    });
                } catch (Exception ex) {
                    SwingUtilities
                            .invokeLater(() -> setStatus("Pendaftaran penerima UDP gagal: " + ex.getMessage(), false));
                }
            });
        } catch (Exception ex) {
            showFeedback(this, "Peringatan UDP", "Gagal mengaktifkan penerima UDP: " + ex.getMessage(), true);
        }
    }

    // ==================== SHELL DASHBOARD ====================

    private void showDashboard() {
        // navButtons.clear();
        // pageTitles.clear();
        totalAlertsReceived = 0;
        unreadAlerts = 0;
        // sessionReportIds.clear();
        // allReports.clear();
        // filteredReports.clear();
        selectedReport = null;

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(BG);

        JPanel main = new JPanel(new BorderLayout());
        main.setBackground(BG);

        contentCards = new CardLayout();
        content = new JPanel(contentCards);
        content.setBackground(BG);

        if (role.equals("PETUGAS")) {
            pageTitles.put("home", "Ringkasan Sistem");
            pageTitles.put("reports", "Daftar Laporan Bencana");
            pageTitles.put("alert", "Kirim Peringatan Dini");
            pageTitles.put("clients", "Client Aktif");

            content.add(buildOfficerHome(), "home");
            content.add(buildReportsPage(), "reports");
            content.add(buildAlertPage(), "alert");
            content.add(buildClientsPage(), "clients");
        } else {
            pageTitles.put("home", "Beranda Masyarakat");
            pageTitles.put("submit", "Kirim Laporan Bencana");
            pageTitles.put("status", "Cek Status Laporan");
            pageTitles.put("alerts", "Riwayat Peringatan Dini");

            // Muat riwayat ID laporan dari penyimpanan lokal
            loadSavedReportIds();

            content.add(buildCitizenHome(), "home");
            content.add(buildSubmitPage(), "submit");
            content.add(buildStatusPage(), "status");
            content.add(buildCitizenAlertsPage(), "alerts");

            // Perbarui tampilan riwayat laporan
            updateSessionReportChips();
            // loadDashboardAlerts();
        }

        root.add(buildSidebar(), BorderLayout.WEST);
        main.add(buildTopbar(), BorderLayout.NORTH);
        main.add(content, BorderLayout.CENTER);
        main.add(buildStatusbar(), BorderLayout.SOUTH);
        root.add(main, BorderLayout.CENTER);

        setContentPane(root);
        navigateTo("home");

        if (role.equals("PETUGAS")) {
            refreshReports();
            refreshCounts();
        }
        revalidate();
        repaint();
    }

    private JPanel buildSidebar() {
        JPanel side = new JPanel();
        side.setBackground(SIDEBAR);
        side.setPreferredSize(new Dimension(244, 0));
        side.setBorder(new EmptyBorder(22, 14, 18, 14));
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));

        JPanel brandRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        brandRow.setOpaque(false);
        brandRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        RoundedPanel logoBadge = new RoundedPanel(8, new Color(30, 41, 59), new Color(51, 65, 85));
        logoBadge.setPreferredSize(new Dimension(34, 34));
        logoBadge.setLayout(new GridBagLayout());
        logoBadge.add(new JLabel(new VectorIcon(VectorIcon.Kind.SHIELD, 17, new Color(96, 165, 250))));

        JPanel bt = new JPanel();
        bt.setOpaque(false);
        bt.setLayout(new BoxLayout(bt, BoxLayout.Y_AXIS));
        JLabel logo = new JLabel("SIGAP");
        logo.setForeground(Color.WHITE);
        logo.setFont(font(Font.BOLD, 17));
        JLabel portal = new JLabel(role.equals("PETUGAS") ? "Portal Petugas" : "Portal Masyarakat");
        portal.setForeground(SIDEBAR_MUTED);
        portal.setFont(font(Font.PLAIN, 11));
        bt.add(logo);
        bt.add(portal);
        brandRow.add(logoBadge);
        brandRow.add(bt);

        side.add(brandRow);
        side.add(Box.createVerticalStrut(20));

        JSeparator sep = new JSeparator();
        sep.setForeground(SIDEBAR_DIVIDER);
        sep.setBackground(SIDEBAR_DIVIDER);
        sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        side.add(sep);
        side.add(Box.createVerticalStrut(18));

        JLabel section = new JLabel("NAVIGASI");
        section.setForeground(SIDEBAR_MUTED);
        section.setFont(font(Font.BOLD, 10));
        section.setBorder(new EmptyBorder(0, 10, 8, 0));
        section.setAlignmentX(Component.LEFT_ALIGNMENT);
        side.add(section);

        if (role.equals("PETUGAS")) {
            addNavItem(side, "Ringkasan", VectorIcon.Kind.HOME, "home");
            addNavItem(side, "Daftar Laporan", VectorIcon.Kind.LIST, "reports");
            addNavItem(side, "Kirim Peringatan", VectorIcon.Kind.BELL, "alert");
            addNavItem(side, "Client Aktif", VectorIcon.Kind.USERS, "clients");
        } else {
            addNavItem(side, "Beranda", VectorIcon.Kind.HOME, "home");
            addNavItem(side, "Kirim Laporan", VectorIcon.Kind.PLUS, "submit");
            addNavItem(side, "Cek Status", VectorIcon.Kind.SEARCH, "status");
            addNavItem(side, "Peringatan Dini", VectorIcon.Kind.BELL, "alerts");
        }

        side.add(Box.createVerticalGlue());

        RoundedPanel profileCard = new RoundedPanel(10, new Color(24, 34, 54), SIDEBAR_DIVIDER);
        profileCard.setLayout(new BorderLayout(10, 0));
        profileCard.setBorder(new EmptyBorder(10, 12, 10, 12));
        profileCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));
        profileCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        RoundedPanel avatar = new RoundedPanel(8, PRIMARY, null);
        avatar.setPreferredSize(new Dimension(34, 34));
        avatar.setLayout(new GridBagLayout());
        JLabel avText = new JLabel(role.equals("PETUGAS") ? "P" : "M");
        avText.setForeground(Color.WHITE);
        avText.setFont(font(Font.BOLD, 14));
        avatar.add(avText);

        JPanel names = new JPanel();
        names.setOpaque(false);
        names.setLayout(new BoxLayout(names, BoxLayout.Y_AXIS));
        JLabel nm = new JLabel(role.equals("PETUGAS") ? username : "Masyarakat");
        nm.setForeground(Color.WHITE);
        nm.setFont(font(Font.BOLD, 12));
        JLabel rl = new JLabel(role.equals("PETUGAS") ? "Petugas BPBD" : "Akses Publik");
        rl.setForeground(SIDEBAR_MUTED);
        rl.setFont(font(Font.PLAIN, 10));
        names.add(nm);
        names.add(rl);

        profileCard.add(avatar, BorderLayout.WEST);
        profileCard.add(names, BorderLayout.CENTER);
        side.add(profileCard);
        side.add(Box.createVerticalStrut(10));

        JButton logout = new JButton(role.equals("PETUGAS") ? "Logout" : "Keluar Sesi",
                new VectorIcon(VectorIcon.Kind.LOGOUT, 15, SIDEBAR_TEXT)) {
            private boolean hovered = false;
            {
                setContentAreaFilled(false);
                setBorderPainted(false);
                setFocusPainted(false);
                setOpaque(false);
                setHorizontalAlignment(SwingConstants.LEFT);
                setIconTextGap(10);
                setFont(font(Font.BOLD, 12));
                setForeground(SIDEBAR_TEXT);
                setBorder(new EmptyBorder(10, 14, 10, 14));
                setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
                setAlignmentX(Component.LEFT_ALIGNMENT);
                setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseEntered(MouseEvent e) {
                        hovered = true;
                        repaint();
                    }

                    @Override
                    public void mouseExited(MouseEvent e) {
                        hovered = false;
                        repaint();
                    }
                });
            }

            @Override
            protected void paintComponent(Graphics g) {
                if (hovered) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(SIDEBAR_HOVER);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };
        logout.addActionListener(e -> disconnectAndWelcome());
        side.add(logout);
        return side;
    }

    private void addNavItem(JPanel side, String label, VectorIcon.Kind icon, String key) {
        NavButton btn = new NavButton(label, icon);
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.addActionListener(e -> navigateTo(key));
        navButtons.put(key, btn);
        side.add(btn);
        side.add(Box.createVerticalStrut(4));
    }

    private void navigateTo(String key) {
        currentPage = key;
        contentCards.show(content, key);
        navButtons.forEach((k, btn) -> btn.setActive(k.equals(key)));
        if (topbarTitleLabel != null) {
            topbarTitleLabel.setText(pageTitles.getOrDefault(key, "SIGAP"));
        }
        if (key.equals("alerts")) {
            unreadAlerts = 0;
            NavButton alertBtn = navButtons.get("alerts");
            if (alertBtn != null)
                alertBtn.setBadgeCount(0);
        }
        if (key.equals("reports"))
            refreshReports();
        if (key.equals("clients"))
            refreshCounts();
        if (key.equals("home") && role.equals("PETUGAS")) {
            refreshReports();
            refreshCounts();
        }
    }

    private JPanel buildTopbar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(SURFACE);
        bar.setBorder(new CompoundBorder(
                new MatteBorder(0, 0, 1, 0, BORDER),
                new EmptyBorder(14, 28, 14, 28)));

        topbarTitleLabel = new JLabel("Ringkasan");
        topbarTitleLabel.setFont(font(Font.BOLD, 17));
        topbarTitleLabel.setForeground(TEXT);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setOpaque(false);
        connectionBadge = new BadgeLabel("Terhubung", badgeForStatus("TERHUBUNG"));
        BadgeLabel roleBadge = new BadgeLabel(
                role.equals("PETUGAS") ? "Petugas BPBD" : "Masyarakat",
                new BadgeColors(TEXT_SECONDARY, SURFACE_MUTED, BORDER));
        right.add(connectionBadge);
        right.add(roleBadge);

        bar.add(topbarTitleLabel, BorderLayout.WEST);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private JPanel buildStatusbar() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(SURFACE);
        p.setBorder(new CompoundBorder(
                new MatteBorder(1, 0, 0, 0, BORDER),
                new EmptyBorder(7, 24, 7, 24)));
        statusBar = new JLabel("Siap");
        statusBar.setForeground(MUTED);
        statusBar.setFont(font(Font.PLAIN, 11));

        String endpoint = HOST + ":" + TCP_PORT + (udpPort > 0 ? "  •  UDP :" + udpPort : "");
        JLabel tech = new JLabel(endpoint);
        tech.setForeground(MUTED);
        tech.setFont(mono(Font.PLAIN, 11));
        p.add(statusBar, BorderLayout.WEST);
        p.add(tech, BorderLayout.EAST);
        return p;
    }

    private JPanel pageShell(String subtitle, JComponent headerAction) {
        JPanel p = new JPanel(new BorderLayout(0, 18));
        p.setBackground(BG);
        p.setBorder(new EmptyBorder(22, 28, 22, 28));
        JPanel top = new JPanel(new BorderLayout(12, 0));
        top.setOpaque(false);
        JLabel s = new JLabel(subtitle);
        s.setFont(font(Font.PLAIN, 13));
        s.setForeground(MUTED);
        top.add(s, BorderLayout.WEST);
        if (headerAction != null)
            top.add(headerAction, BorderLayout.EAST);
        p.add(top, BorderLayout.NORTH);
        return p;
    }

    // ==================== HALAMAN PETUGAS ====================

    private JPanel buildOfficerHome() {
        ActionButton refreshAll = new ActionButton("Perbarui Data",
                new VectorIcon(VectorIcon.Kind.REFRESH, 14, TEXT), ButtonVariant.SECONDARY);
        refreshAll.addActionListener(e -> {
            refreshReports();
            refreshCounts();
        });

        JPanel p = pageShell("Pantau laporan masyarakat yang masuk dan status koneksi aktif.", refreshAll);
        JPanel body = new JPanel(new BorderLayout(0, 18));
        body.setOpaque(false);

        JPanel kpis = new JPanel(new GridLayout(1, 4, 14, 0));
        kpis.setOpaque(false);
        kpiTotalLabel = new JLabel("0");
        kpiPendingLabel = new JLabel("0");
        kpiProgressLabel = new JLabel("0");
        kpiActiveLabel = new JLabel("0");
        kpis.add(statCard("TOTAL LAPORAN", kpiTotalLabel, VectorIcon.Kind.LIST, PRIMARY, PRIMARY_SOFT, PRIMARY_BORDER));
        kpis.add(statCard("MENUNGGU", kpiPendingLabel, VectorIcon.Kind.CLOCK, WARNING_FG, WARNING_BG, WARNING_BORDER));
        kpis.add(statCard("DITANGANI", kpiProgressLabel, VectorIcon.Kind.ALERT, ORANGE_FG, ORANGE_BG, ORANGE_BORDER));
        kpis.add(statCard("CLIENT AKTIF", kpiActiveLabel, VectorIcon.Kind.USERS, SUCCESS_FG, SUCCESS_BG,
                SUCCESS_BORDER));
        body.add(kpis, BorderLayout.NORTH);

        JPanel split = new JPanel(new BorderLayout(16, 0));
        split.setOpaque(false);

        RoundedPanel recentCard = new RoundedPanel(12, SURFACE, BORDER);
        recentCard.setLayout(new BorderLayout(0, 12));
        recentCard.setBorder(new EmptyBorder(18, 20, 18, 20));
        JPanel rcHead = new JPanel(new BorderLayout());
        rcHead.setOpaque(false);
        JLabel rcTitle = new JLabel("Laporan Terbaru");
        rcTitle.setFont(font(Font.BOLD, 15));
        rcTitle.setForeground(TEXT);
        ActionButton viewAll = new ActionButton("Lihat Semua",
                new VectorIcon(VectorIcon.Kind.CHEVRON_RIGHT, 14, TEXT_SECONDARY), ButtonVariant.GHOST);
        viewAll.setHorizontalTextPosition(SwingConstants.LEFT);
        viewAll.addActionListener(e -> navigateTo("reports"));
        rcHead.add(rcTitle, BorderLayout.WEST);
        rcHead.add(viewAll, BorderLayout.EAST);

        recentReportsList = new JPanel();
        recentReportsList.setOpaque(false);
        recentReportsList.setLayout(new BoxLayout(recentReportsList, BoxLayout.Y_AXIS));
        JScrollPane rcScroll = new JScrollPane(recentReportsList);
        rcScroll.setBorder(null);
        rcScroll.getViewport().setBackground(SURFACE);
        styleScrollPane(rcScroll);

        recentCard.add(rcHead, BorderLayout.NORTH);
        recentCard.add(rcScroll, BorderLayout.CENTER);

        RoundedPanel quickCard = new RoundedPanel(12, SURFACE, BORDER);
        quickCard.setPreferredSize(new Dimension(280, 0));
        quickCard.setLayout(new BoxLayout(quickCard, BoxLayout.Y_AXIS));
        quickCard.setBorder(new EmptyBorder(18, 18, 18, 18));

        JLabel qTitle = new JLabel("Aksi Cepat");
        qTitle.setFont(font(Font.BOLD, 15));
        qTitle.setForeground(TEXT);
        qTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel qSub = new JLabel("Akses langsung ke tugas utama petugas.");
        qSub.setFont(font(Font.PLAIN, 12));
        qSub.setForeground(MUTED);
        qSub.setAlignmentX(Component.LEFT_ALIGNMENT);

        quickCard.add(qTitle);
        quickCard.add(Box.createVerticalStrut(4));
        quickCard.add(qSub);
        quickCard.add(Box.createVerticalStrut(16));
        quickCard.add(quickActionRow("Kelola Laporan", "Verifikasi & ubah status", VectorIcon.Kind.LIST,
                () -> navigateTo("reports")));
        quickCard.add(Box.createVerticalStrut(10));
        quickCard.add(quickActionRow("Kirim Peringatan", "Sebarkan via UDP Unicast", VectorIcon.Kind.BELL,
                () -> navigateTo("alert")));
        quickCard.add(Box.createVerticalStrut(10));
        quickCard.add(quickActionRow("Client Aktif", "Pantau pengguna terhubung", VectorIcon.Kind.USERS,
                () -> navigateTo("clients")));
        quickCard.add(Box.createVerticalGlue());

        split.add(recentCard, BorderLayout.CENTER);
        split.add(quickCard, BorderLayout.EAST);
        body.add(split, BorderLayout.CENTER);

        p.add(body, BorderLayout.CENTER);
        return p;
    }

    private JPanel quickActionRow(String title, String sub, VectorIcon.Kind icon, Runnable action) {
        RoundedPanel row = new RoundedPanel(8, SURFACE_SUBTLE, BORDER);
        row.setLayout(new BorderLayout(10, 0));
        row.setBorder(new EmptyBorder(11, 12, 11, 12));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JLabel ic = new JLabel(new VectorIcon(icon, 16, PRIMARY));
        JPanel txt = new JPanel();
        txt.setOpaque(false);
        txt.setLayout(new BoxLayout(txt, BoxLayout.Y_AXIS));
        JLabel t = new JLabel(title);
        t.setFont(font(Font.BOLD, 13));
        t.setForeground(TEXT);
        JLabel d = new JLabel(sub);
        d.setFont(font(Font.PLAIN, 11));
        d.setForeground(MUTED);
        txt.add(t);
        txt.add(d);

        row.add(ic, BorderLayout.WEST);
        row.add(txt, BorderLayout.CENTER);
        row.add(new JLabel(new VectorIcon(VectorIcon.Kind.CHEVRON_RIGHT, 14, MUTED)), BorderLayout.EAST);

        row.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                row.setColors(PRIMARY_SOFT, PRIMARY);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                row.setColors(SURFACE_SUBTLE, BORDER);
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                action.run();
            }
        });
        return row;
    }

    private JPanel buildReportsPage() {
        JPanel p = pageShell("Klik baris laporan untuk melihat keterangan lengkap atau memperbarui status.", null);

        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setOpaque(false);

        // Toolbar filter
        RoundedPanel toolbar = new RoundedPanel(10, SURFACE, BORDER);
        toolbar.setLayout(new BorderLayout(12, 0));
        toolbar.setBorder(new EmptyBorder(12, 14, 12, 14));

        reportSearchField = new StyledTextField("Cari ID, nama pelapor, jenis, atau lokasi...");
        reportSearchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                applyReportFilters();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applyReportFilters();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applyReportFilters();
            }
        });

        JPanel rightTools = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightTools.setOpaque(false);
        reportStatusFilter = new JComboBox<>(
                new String[] { "Semua Status", "MENUNGGU", "DIVERIFIKASI", "SEDANG_DITANGANI", "SELESAI", "DITOLAK" });
        styleComboBox(reportStatusFilter);
        reportStatusFilter.setPreferredSize(new Dimension(180, 40));
        reportStatusFilter.addActionListener(e -> applyReportFilters());

        ActionButton refresh = new ActionButton("Perbarui",
                new VectorIcon(VectorIcon.Kind.REFRESH, 14, TEXT), ButtonVariant.SECONDARY);
        refresh.setPreferredSize(new Dimension(115, 40));
        refresh.addActionListener(e -> refreshReports());

        rightTools.add(reportStatusFilter);
        rightTools.add(refresh);
        toolbar.add(reportSearchField, BorderLayout.CENTER);
        toolbar.add(rightTools, BorderLayout.EAST);

        // Tabel laporan
        RoundedPanel tableCard = new RoundedPanel(12, SURFACE, BORDER);
        tableCard.setLayout(new BorderLayout());
        tableCard.setBorder(new EmptyBorder(6, 6, 6, 6));

        String[] cols = { "ID", "Pelapor", "Jenis Bencana", "Lokasi", "Status", "Waktu" };
        reportModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        reportTable = new JTable(reportModel);
        styleTable(reportTable);
        reportTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        reportTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting())
                updateDetailPanelFromSelection();
        });
        reportTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && reportTable.getSelectedRow() >= 0) {
                    updateSelectedReport();
                }
            }
        });

        JScrollPane scroll = new JScrollPane(reportTable);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(SURFACE);
        styleScrollPane(scroll);
        tableCard.add(scroll, BorderLayout.CENTER);

        // Panel detail laporan terpilih
        RoundedPanel detailCard = new RoundedPanel(12, SURFACE, BORDER);
        detailCard.setLayout(new BorderLayout(16, 10));
        detailCard.setBorder(new EmptyBorder(16, 20, 16, 20));
        detailCard.setPreferredSize(new Dimension(0, 165));

        JPanel detailTop = new JPanel(new BorderLayout(10, 0));
        detailTop.setOpaque(false);
        JPanel idGroup = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        idGroup.setOpaque(false);
        detailIdLabel = new JLabel("Pilih laporan pada tabel");
        detailIdLabel.setFont(font(Font.BOLD, 15));
        detailIdLabel.setForeground(TEXT);
        detailStatusBadge = new BadgeLabel("—", badgeForStatus(""));
        detailStatusBadge.setVisible(false);
        idGroup.add(detailIdLabel);
        idGroup.add(detailStatusBadge);

        detailUpdateBtn = new ActionButton("Ubah Status", ButtonVariant.PRIMARY);
        detailUpdateBtn.setEnabled(false);
        detailUpdateBtn.addActionListener(e -> updateSelectedReport());
        detailTop.add(idGroup, BorderLayout.WEST);
        detailTop.add(detailUpdateBtn, BorderLayout.EAST);

        JPanel detailContent = new JPanel(new BorderLayout(0, 6));
        detailContent.setOpaque(false);
        detailMetaLabel = new JLabel("Belum ada laporan yang dipilih.");
        detailMetaLabel.setFont(font(Font.PLAIN, 12));
        detailMetaLabel.setForeground(MUTED);

        detailDescArea = new JTextArea();
        detailDescArea.setEditable(false);
        detailDescArea.setOpaque(false);
        detailDescArea.setLineWrap(true);
        detailDescArea.setWrapStyleWord(true);
        detailDescArea.setFont(font(Font.PLAIN, 13));
        detailDescArea.setForeground(TEXT_SECONDARY);
        JScrollPane descScroll = new JScrollPane(detailDescArea);
        descScroll.setBorder(null);
        descScroll.setOpaque(false);
        descScroll.getViewport().setOpaque(false);
        styleScrollPane(descScroll);

        detailContent.add(detailMetaLabel, BorderLayout.NORTH);
        detailContent.add(descScroll, BorderLayout.CENTER);

        detailCard.add(detailTop, BorderLayout.NORTH);
        detailCard.add(detailContent, BorderLayout.CENTER);

        body.add(toolbar, BorderLayout.NORTH);
        body.add(tableCard, BorderLayout.CENTER);
        body.add(detailCard, BorderLayout.SOUTH);

        p.add(body, BorderLayout.CENTER);
        return p;
    }

    private JPanel buildAlertPage() {
        JPanel p = pageShell("Sebarkan peringatan darurat ke seluruh masyarakat yang terhubung melalui UDP Unicast.",
                null);

        JPanel split = new JPanel(new GridBagLayout());
        split.setOpaque(false);
        GridBagConstraints sc = new GridBagConstraints();
        sc.fill = GridBagConstraints.BOTH;
        sc.weighty = 1;

        // Kolom kiri: Form peringatan
        RoundedPanel form = new RoundedPanel(12, SURFACE, BORDER);
        form.setLayout(new GridBagLayout());
        form.setBorder(new EmptyBorder(22, 24, 22, 24));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 0, 6, 0);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        c.gridx = 0;

        alertTypeCombo = new JComboBox<>(new String[] { "Banjir", "Gempa bumi", "Tanah longsor", "Kebakaran",
                "Angin kencang", "Peringatan umum" });
        styleComboBox(alertTypeCombo);
        alertLevelCombo = new JComboBox<>(new String[] { "INFORMASI", "WASPADA", "SIAGA", "AWAS" });
        styleComboBox(alertLevelCombo);
        alertLocationField = new StyledTextField("Contoh: Kec. Coblong, Kota Bandung");
        alertMessageArea = new JTextArea(5, 28);
        JScrollPane sp = new JScrollPane(alertMessageArea);
        styleTextArea(alertMessageArea, sp);

        int y = 0;
        form.add(fieldLabel("Jenis Bencana"), row(c, y++));
        form.add(alertTypeCombo, row(c, y++));
        form.add(fieldLabel("Tingkat Peringatan"), row(c, y++));
        form.add(alertLevelCombo, row(c, y++));
        form.add(fieldLabel("Lokasi Terdampak"), row(c, y++));
        form.add(alertLocationField, row(c, y++));
        form.add(fieldLabel("Pesan / Imbauan kepada Masyarakat"), row(c, y++));

        c.gridy = y++;
        c.weighty = 1;
        c.fill = GridBagConstraints.BOTH;
        form.add(sp, c);

        c.gridy = y;
        c.weighty = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(12, 0, 0, 0);
        JPanel actions = new JPanel(new BorderLayout());
        actions.setOpaque(false);
        JLabel note = new JLabel("Dikirim satu per satu ke penerima UDP terdaftar.");
        note.setFont(font(Font.PLAIN, 11));
        note.setForeground(MUTED);
        ActionButton send = new ActionButton("Kirim Peringatan UDP",
                new VectorIcon(VectorIcon.Kind.SEND, 14, Color.WHITE), ButtonVariant.PRIMARY);
        send.addActionListener(e -> sendAlert());
        actions.add(note, BorderLayout.WEST);
        actions.add(send, BorderLayout.EAST);
        form.add(actions, c);

        // Kolom kanan: Pratinjau live
        JPanel previewWrap = new JPanel(new BorderLayout(0, 12));
        previewWrap.setOpaque(false);
        previewWrap.setBorder(new EmptyBorder(0, 18, 0, 0));

        RoundedPanel previewBox = new RoundedPanel(12, SURFACE, BORDER);
        previewBox.setLayout(new BorderLayout(0, 14));
        previewBox.setBorder(new EmptyBorder(20, 22, 20, 22));
        JLabel pTitle = new JLabel("Pratinjau Tampilan Warga");
        pTitle.setFont(font(Font.BOLD, 14));
        pTitle.setForeground(TEXT);

        alertPreviewCard = new RoundedPanel(10, SURFACE_SUBTLE, BORDER);
        alertPreviewCard.setLeftAccent(INFO_FG, 4);
        alertPreviewCard.setLayout(new BorderLayout(0, 10));
        alertPreviewCard.setBorder(new EmptyBorder(14, 18, 14, 16));

        JPanel prevHead = new JPanel(new BorderLayout());
        prevHead.setOpaque(false);
        JLabel prevTitle = new JLabel("PERINGATAN BENCANA BPBD");
        prevTitle.setFont(font(Font.BOLD, 12));
        prevTitle.setForeground(TEXT);
        alertPreviewBadge = new BadgeLabel("INFORMASI", badgeForStatus("INFORMASI"));
        prevHead.add(prevTitle, BorderLayout.WEST);
        prevHead.add(alertPreviewBadge, BorderLayout.EAST);

        alertPreviewMeta = new JLabel("Banjir  •  Lokasi belum diisi");
        alertPreviewMeta.setFont(font(Font.BOLD, 12));
        alertPreviewMeta.setForeground(TEXT_SECONDARY);

        alertPreviewBody = new JTextArea("Isi pesan imbauan akan tampil di sini saat Anda mengetik.");
        alertPreviewBody.setEditable(false);
        alertPreviewBody.setOpaque(false);
        alertPreviewBody.setLineWrap(true);
        alertPreviewBody.setWrapStyleWord(true);
        alertPreviewBody.setFont(font(Font.PLAIN, 12));
        alertPreviewBody.setForeground(MUTED);

        JPanel prevContent = new JPanel(new BorderLayout(0, 6));
        prevContent.setOpaque(false);
        prevContent.add(alertPreviewMeta, BorderLayout.NORTH);
        prevContent.add(alertPreviewBody, BorderLayout.CENTER);

        alertPreviewCard.add(prevHead, BorderLayout.NORTH);
        alertPreviewCard.add(prevContent, BorderLayout.CENTER);

        JLabel pFoot = new JLabel(
                "<html>Peringatan akan muncul secara instan sebagai notifikasi pada aplikasi masyarakat yang sedang terhubung.</html>");
        pFoot.setFont(font(Font.PLAIN, 12));
        pFoot.setForeground(MUTED);

        previewBox.add(pTitle, BorderLayout.NORTH);
        previewBox.add(alertPreviewCard, BorderLayout.CENTER);
        previewBox.add(pFoot, BorderLayout.SOUTH);

        previewWrap.add(previewBox, BorderLayout.NORTH);

        // Live preview listeners
        Runnable syncPreview = this::updateAlertPreview;
        alertTypeCombo.addActionListener(e -> syncPreview.run());
        alertLevelCombo.addActionListener(e -> syncPreview.run());
        DocumentListener dl = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                syncPreview.run();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                syncPreview.run();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                syncPreview.run();
            }
        };
        alertLocationField.getDocument().addDocumentListener(dl);
        alertMessageArea.getDocument().addDocumentListener(dl);
        updateAlertPreview();

        sc.gridx = 0;
        sc.weightx = 0.58;
        split.add(form, sc);
        sc.gridx = 1;
        sc.weightx = 0.42;
        split.add(previewWrap, sc);
        p.add(split, BorderLayout.CENTER);
        return p;
    }

    private void updateAlertPreview() {
        String jenis = String.valueOf(alertTypeCombo.getSelectedItem());
        String level = String.valueOf(alertLevelCombo.getSelectedItem());
        String lokasi = alertLocationField.getText().trim();
        String pesan = alertMessageArea.getText().trim();
        BadgeColors bc = badgeForStatus(level);

        alertPreviewCard.setLeftAccent(bc.fg(), 4);
        alertPreviewBadge.updateBadge(level, bc);
        alertPreviewMeta.setText(jenis + "  •  " + (lokasi.isEmpty() ? "Lokasi belum diisi" : lokasi));
        alertPreviewBody.setText(pesan.isEmpty() ? "Isi pesan imbauan akan tampil di sini saat Anda mengetik." : pesan);
        alertPreviewBody.setForeground(pesan.isEmpty() ? MUTED : TEXT);
    }

    private JPanel buildClientsPage() {
        ActionButton refresh = new ActionButton("Perbarui Jumlah",
                new VectorIcon(VectorIcon.Kind.REFRESH, 14, TEXT), ButtonVariant.SECONDARY);
        refresh.addActionListener(e -> refreshCounts());

        JPanel p = pageShell("Statistik koneksi TCP dan penerima peringatan UDP yang aktif di server.", refresh);
        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        JPanel cards = new JPanel(new GridLayout(1, 3, 14, 0));
        cards.setOpaque(false);
        cards.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));
        cards.setAlignmentX(Component.LEFT_ALIGNMENT);

        clientTotalLabel = new JLabel("0");
        clientCitizenLabel = new JLabel("0");
        clientOfficerLabel = new JLabel("0");

        cards.add(statCard("TOTAL CLIENT AKTIF", clientTotalLabel, VectorIcon.Kind.USERS, PRIMARY, PRIMARY_SOFT,
                PRIMARY_BORDER));
        cards.add(statCard("MASYARAKAT (UDP)", clientCitizenLabel, VectorIcon.Kind.BELL, SUCCESS_FG, SUCCESS_BG,
                SUCCESS_BORDER));
        cards.add(statCard("PETUGAS BPBD", clientOfficerLabel, VectorIcon.Kind.SHIELD, TEXT_SECONDARY, SURFACE_MUTED,
                BORDER));

        RoundedPanel infoCard = new RoundedPanel(12, SURFACE, BORDER);
        infoCard.setLayout(new BorderLayout(14, 0));
        infoCard.setBorder(new EmptyBorder(18, 20, 18, 20));
        infoCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 105));
        infoCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        RoundedPanel ic = new RoundedPanel(8, PRIMARY_SOFT, PRIMARY_BORDER);
        ic.setPreferredSize(new Dimension(38, 38));
        ic.setLayout(new GridBagLayout());
        ic.add(new JLabel(new VectorIcon(VectorIcon.Kind.INFO, 18, PRIMARY)));
        JPanel icWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 2));
        icWrap.setOpaque(false);
        icWrap.add(ic);

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel h = new JLabel("Pelacakan Koneksi Server");
        h.setFont(font(Font.BOLD, 14));
        h.setForeground(TEXT);
        JLabel d = new JLabel(
                "<html>Jumlah client diperbarui langsung dari server. Koneksi yang terputus atau logout akan otomatis dihapus dari daftar penerima peringatan UDP.</html>");
        d.setFont(font(Font.PLAIN, 12));
        d.setForeground(MUTED);
        text.add(h);
        text.add(Box.createVerticalStrut(4));
        text.add(d);

        infoCard.add(icWrap, BorderLayout.WEST);
        infoCard.add(text, BorderLayout.CENTER);

        body.add(cards);
        body.add(Box.createVerticalStrut(16));
        body.add(infoCard);
        body.add(Box.createVerticalGlue());

        p.add(body, BorderLayout.CENTER);
        return p;
    }

    // ==================== HALAMAN MASYARAKAT ====================

    private void loadDashboardAlerts() {
        if (activeAlertsPanel == null) {
            return;
        }

        activeAlertsPanel.removeAll();

        String data = LocalStorage.load("peringatan.txt");

        if (data.trim().isEmpty()) {
            JLabel empty = new JLabel("Belum ada peringatan bencana.");
            empty.setFont(font(Font.PLAIN, 12));
            empty.setForeground(MUTED);

            activeAlertsPanel.add(empty);
        } else {
            String[] records = data.split("\\R");

            int count = 0;

            for (int i = records.length - 1; i >= 0; i--) {
                String record = records[i].trim();

                if (record.isEmpty()) {
                    continue;
                }

                try {
                    String message = new String(
                        Base64.getDecoder().decode(record),
                        StandardCharsets.UTF_8
                    );

                    Map<String, String> parsed = parseKeyValues(message);

                    String level = parsed.getOrDefault(
                        "Tingkat", "INFORMASI"
                    ).toUpperCase(Locale.ROOT);

                    RoundedPanel card = buildAlertFeedCard(
                        "Riwayat tersimpan",
                        level,
                        parsed,
                        message
                    );

                    activeAlertsPanel.add(card);
                    activeAlertsPanel.add(Box.createVerticalStrut(8));

                    count++;

                    // Batasi tampilan dashboard menjadi 3 peringatan terbaru
                    if (count >= 3) {
                        break;
                    }

                } catch (IllegalArgumentException e) {
                    System.out.println("Gagal membaca peringatan dashboard.");
                }
            }

            if (count == 0) {
                activeAlertsPanel.add(new JLabel("Belum ada peringatan bencana."));
            }
        }

        activeAlertsPanel.revalidate();
        activeAlertsPanel.repaint();
    }

    private JPanel buildCitizenHome() {
        JPanel p = pageShell("Laporkan kejadian darurat dan pantau peringatan resmi dari BPBD.", null);
        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        // Banner utama bersih
        RoundedPanel banner = new RoundedPanel(12, SIDEBAR, null);
        banner.setLayout(new BorderLayout(20, 0));
        banner.setBorder(new EmptyBorder(24, 28, 24, 28));
        banner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 124));
        banner.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel bText = new JPanel();
        bText.setOpaque(false);
        bText.setLayout(new BoxLayout(bText, BoxLayout.Y_AXIS));
        JLabel bTitle = new JLabel("Ada kejadian darurat di sekitar Anda?");
        bTitle.setForeground(Color.WHITE);
        bTitle.setFont(font(Font.BOLD, 19));
        JLabel bSub = new JLabel(
                "Kirim laporan disertai lokasi dan keterangan agar petugas dapat segera menindaklanjuti.");
        bSub.setForeground(SIDEBAR_MUTED);
        bSub.setFont(font(Font.PLAIN, 12));
        bText.add(bTitle);
        bText.add(Box.createVerticalStrut(6));
        bText.add(bSub);

        ActionButton createBtn = new ActionButton("Buat Laporan",
                new VectorIcon(VectorIcon.Kind.PLUS, 15, Color.WHITE), ButtonVariant.PRIMARY);
        createBtn.addActionListener(e -> navigateTo("submit"));
        JPanel btnWrap = new JPanel(new GridBagLayout());
        btnWrap.setOpaque(false);
        btnWrap.add(createBtn);

        banner.add(bText, BorderLayout.CENTER);
        banner.add(btnWrap, BorderLayout.EAST);

        // Dua kartu aksi
        JPanel tiles = new JPanel(new GridLayout(1, 2, 16, 0));
        tiles.setOpaque(false);
        tiles.setMaximumSize(new Dimension(Integer.MAX_VALUE, 108));
        tiles.setAlignmentX(Component.LEFT_ALIGNMENT);
        tiles.add(actionTile("Kirim Laporan Bencana", "Isi formulir kejadian untuk mendapatkan ID pelacakan.",
                VectorIcon.Kind.PLUS, () -> navigateTo("submit")));
        tiles.add(actionTile("Cek Status Laporan", "Masukkan ID laporan untuk melihat tahap penanganan.",
                VectorIcon.Kind.SEARCH, () -> navigateTo("status")));

        // Status penerima UDP
        RoundedPanel udpCard = new RoundedPanel(12, SURFACE, BORDER);
        udpCard.setLayout(new BorderLayout(14, 0));
        udpCard.setBorder(new EmptyBorder(16, 20, 16, 20));
        udpCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 84));
        udpCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        RoundedPanel bellBox = new RoundedPanel(8, SUCCESS_BG, SUCCESS_BORDER);
        bellBox.setPreferredSize(new Dimension(40, 40));
        bellBox.setLayout(new GridBagLayout());
        bellBox.add(new JLabel(new VectorIcon(VectorIcon.Kind.BELL, 18, SUCCESS_FG)));

        JPanel udpText = new JPanel();
        udpText.setOpaque(false);
        udpText.setLayout(new BoxLayout(udpText, BoxLayout.Y_AXIS));
        citizenAlertSummaryLabel = new JLabel("Penerima Peringatan Dini Aktif");
        citizenAlertSummaryLabel.setFont(font(Font.BOLD, 14));
        citizenAlertSummaryLabel.setForeground(TEXT);
        citizenUdpInfoLabel = new JLabel("Menyiapkan penerima UDP...");
        citizenUdpInfoLabel.setFont(font(Font.PLAIN, 12));
        citizenUdpInfoLabel.setForeground(MUTED);
        udpText.add(citizenAlertSummaryLabel);
        udpText.add(Box.createVerticalStrut(3));
        udpText.add(citizenUdpInfoLabel);

        ActionButton viewAlerts = new ActionButton("Lihat Riwayat", ButtonVariant.SECONDARY);
        viewAlerts.addActionListener(e -> navigateTo("alerts"));
        JPanel vaWrap = new JPanel(new GridBagLayout());
        vaWrap.setOpaque(false);
        vaWrap.add(viewAlerts);

        udpCard.add(bellBox, BorderLayout.WEST);
        udpCard.add(udpText, BorderLayout.CENTER);
        udpCard.add(vaWrap, BorderLayout.EAST);

        // Laporan sesi ini (muncul jika warga sudah mengirim laporan)
        homeRecentIdsWrap = new RoundedPanel(12, SURFACE, BORDER);
        homeRecentIdsWrap.setLayout(new BorderLayout(10, 8));
        homeRecentIdsWrap.setBorder(new EmptyBorder(14, 20, 14, 20));
        homeRecentIdsWrap.setMaximumSize(new Dimension(Integer.MAX_VALUE, 300));
        homeRecentIdsWrap.setVisible(true);

        // JLabel recTitle = new JLabel("Bencana yang sedang terjadi!!!");
        // recTitle.setFont(font(Font.BOLD, 12));
        // recTitle.setForeground(TEXT_SECONDARY);

        // activeAlertsPanel = new JPanel();
        // activeAlertsPanel.setLayout(new BoxLayout(activeAlertsPanel, BoxLayout.Y_AXIS));
        // activeAlertsPanel.setOpaque(false);

        // homeRecentIdsWrap.add(recTitle, BorderLayout.NORTH);
        // homeRecentIdsWrap.add(activeAlertsPanel, BorderLayout.CENTER);

        body.add(banner);
        body.add(Box.createVerticalStrut(16));
        body.add(tiles);
        body.add(Box.createVerticalStrut(16));
        body.add(udpCard);
        body.add(Box.createVerticalStrut(16));
        // body.add(homeRecentIdsWrap);
        // body.add(Box.createVerticalGlue());

        p.add(body, BorderLayout.CENTER);
        return p;
    }

    private JPanel buildSubmitPage() {
        JPanel p = pageShell("Lengkapi data kejadian dengan jelas agar petugas dapat merespons cepat.", null);

        JPanel centerWrap = new JPanel(new BorderLayout());
        centerWrap.setOpaque(false);

        RoundedPanel form = new RoundedPanel(12, SURFACE, BORDER);
        form.setLayout(new GridBagLayout());
        form.setBorder(new EmptyBorder(24, 28, 24, 28));
        form.setMaximumSize(new Dimension(760, Integer.MAX_VALUE));

        nameField = new StyledTextField("Contoh: Budi Santoso");
        typeCombo = new JComboBox<>(new String[] {
                "Banjir", "Gempa bumi", "Tanah longsor", "Kebakaran",
                "Angin kencang / puting beliung", "Pohon tumbang", "Lainnya"
        });
        styleComboBox(typeCombo);
        locationField = new StyledTextField("Contoh: Jl. Dago No. 42, Kec. Coblong");
        descriptionArea = new JTextArea(5, 30);
        JScrollPane descScroll = new JScrollPane(descriptionArea);
        styleTextArea(descriptionArea, descScroll);

        submitErrorLabel = inlineAlertLabel();

        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(5, 0, 5, 0);

        // Baris 0: error inline
        c.gridx = 0;
        c.gridy = 0;
        c.gridwidth = 2;
        c.weightx = 1;
        form.add(submitErrorLabel, c);

        // Baris 1-2: Nama + Jenis (2 kolom)
        c.gridwidth = 1;
        c.weightx = 0.52;
        c.insets = new Insets(6, 0, 4, 12);
        c.gridx = 0;
        c.gridy = 1;
        form.add(fieldLabel("Nama Pelapor"), c);
        c.gridx = 0;
        c.gridy = 2;
        form.add(nameField, c);

        c.weightx = 0.48;
        c.insets = new Insets(6, 12, 4, 0);
        c.gridx = 1;
        c.gridy = 1;
        form.add(fieldLabel("Jenis Bencana"), c);
        c.gridx = 1;
        c.gridy = 2;
        form.add(typeCombo, c);

        // Baris 3-4: Lokasi (full width)
        c.gridwidth = 2;
        c.weightx = 1;
        c.insets = new Insets(10, 0, 4, 0);
        c.gridx = 0;
        c.gridy = 3;
        form.add(fieldLabel("Lokasi Kejadian"), c);
        c.gridx = 0;
        c.gridy = 4;
        form.add(locationField, c);

        // Baris 5-6: Keterangan
        c.gridx = 0;
        c.gridy = 5;
        form.add(fieldLabel("Keterangan Kejadian"), c);
        c.gridx = 0;
        c.gridy = 6;
        c.weighty = 1;
        c.fill = GridBagConstraints.BOTH;
        form.add(descScroll, c);

        // Baris 7: Footer aksi
        c.gridy = 7;
        c.weighty = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(14, 0, 0, 0);
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        JLabel note = new JLabel("ID laporan dibuat otomatis setelah pengiriman berhasil.");
        note.setFont(font(Font.PLAIN, 11));
        note.setForeground(MUTED);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btns.setOpaque(false);
        ActionButton clear = new ActionButton("Bersihkan", ButtonVariant.SECONDARY);
        clear.addActionListener(e -> {
            nameField.setText("");
            locationField.setText("");
            descriptionArea.setText("");
            hideInlineError(submitErrorLabel);
        });
        ActionButton submit = new ActionButton("Kirim Laporan",
                new VectorIcon(VectorIcon.Kind.SEND, 14, Color.WHITE), ButtonVariant.PRIMARY);
        submit.addActionListener(e -> submitReport());
        btns.add(clear);
        btns.add(submit);

        footer.add(note, BorderLayout.WEST);
        footer.add(btns, BorderLayout.EAST);
        form.add(footer, c);

        centerWrap.add(form, BorderLayout.NORTH);
        p.add(centerWrap, BorderLayout.CENTER);
        return p;
    }

    private JPanel buildStatusPage() {
        JPanel p = pageShell("Masukkan kode laporan yang diberikan (misalnya SIG-K8MP-7X2A) untuk melihat detail dan status terkini.", null);
        JPanel body = new JPanel(new BorderLayout(0, 16));
        body.setOpaque(false);

        RoundedPanel searchCard = new RoundedPanel(12, SURFACE, BORDER);
        searchCard.setLayout(new BorderLayout(12, 10));
        searchCard.setBorder(new EmptyBorder(18, 20, 18, 20));

        JPanel inputRow = new JPanel(new BorderLayout(12, 0));
        inputRow.setOpaque(false);
        statusIdField = new StyledTextField("Masukkan ID laporan, contoh: RPT001");
        statusIdField.addActionListener(e -> checkStatus());
        ActionButton checkBtn = new ActionButton("Cari Status",
                new VectorIcon(VectorIcon.Kind.SEARCH, 14, Color.WHITE), ButtonVariant.PRIMARY);
        checkBtn.setPreferredSize(new Dimension(130, 40));
        checkBtn.addActionListener(e -> checkStatus());
        inputRow.add(statusIdField, BorderLayout.CENTER);
        inputRow.add(checkBtn, BorderLayout.EAST);

        statusChipsRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        statusChipsRow.setOpaque(false);
        statusChipsRow.setVisible(false);

        searchCard.add(fieldLabel("ID Laporan"), BorderLayout.NORTH);
        searchCard.add(inputRow, BorderLayout.CENTER);
        searchCard.add(statusChipsRow, BorderLayout.SOUTH);

        statusResultHost = new JPanel(new BorderLayout());
        statusResultHost.setOpaque(false);
        showStatusEmptyState("Masukkan ID laporan pada kolom di atas untuk memeriksa status.");

        body.add(searchCard, BorderLayout.NORTH);
        body.add(statusResultHost, BorderLayout.CENTER);
        p.add(body, BorderLayout.CENTER);
        return p;
    }

    private void showStatusEmptyState(String message) {
        statusResultHost.removeAll();
        RoundedPanel empty = new RoundedPanel(12, SURFACE, BORDER);
        empty.setLayout(new GridBagLayout());
        JPanel inner = new JPanel();
        inner.setOpaque(false);
        inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));

        JLabel ic = new JLabel(new VectorIcon(VectorIcon.Kind.SEARCH, 28, BORDER_STRONG));
        ic.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel txt = new JLabel(message);
        txt.setFont(font(Font.PLAIN, 13));
        txt.setForeground(MUTED);
        txt.setAlignmentX(Component.CENTER_ALIGNMENT);
        inner.add(ic);
        inner.add(Box.createVerticalStrut(10));
        inner.add(txt);
        empty.add(inner);
        statusResultHost.add(empty, BorderLayout.CENTER);
        statusResultHost.revalidate();
        statusResultHost.repaint();
    }

    private void renderStatusResult(String raw) {
        Map<String, String> map = parseKeyValues(raw);
        if (!map.containsKey("ID")) {
            showStatusEmptyState(raw);
            return;
        }

        statusResultHost.removeAll();
        RoundedPanel card = new RoundedPanel(12, SURFACE, BORDER);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(22, 24, 22, 24));

        // Header: ID + Waktu + Badge Status
        JPanel head = new JPanel(new BorderLayout(12, 0));
        head.setOpaque(false);
        head.setAlignmentX(Component.LEFT_ALIGNMENT);
        head.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setOpaque(false);
        JLabel idLbl = new JLabel(map.get("ID"));
        idLbl.setFont(mono(Font.BOLD, 18));
        idLbl.setForeground(TEXT);
        JLabel timeLbl = new JLabel("•  " + map.getOrDefault("Waktu", "-"));
        timeLbl.setFont(font(Font.PLAIN, 12));
        timeLbl.setForeground(MUTED);
        left.add(idLbl);
        left.add(timeLbl);

        String status = map.getOrDefault("Status", "MENUNGGU");
        BadgeLabel badge = new BadgeLabel(formatStatusLabel(status), badgeForStatus(status));
        head.add(left, BorderLayout.WEST);
        head.add(badge, BorderLayout.EAST);

        // Progress stepper
        JPanel stepper = buildStatusStepper(status);
        stepper.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Detail grid
        RoundedPanel infoGrid = new RoundedPanel(10, SURFACE_SUBTLE, BORDER);
        infoGrid.setLayout(new GridBagLayout());
        infoGrid.setBorder(new EmptyBorder(16, 18, 16, 18));
        infoGrid.setAlignmentX(Component.LEFT_ALIGNMENT);
        GridBagConstraints g = new GridBagConstraints();
        g.anchor = GridBagConstraints.NORTHWEST;
        g.insets = new Insets(5, 0, 5, 16);

        addMetaRow(infoGrid, g, 0, "Pelapor", map.getOrDefault("Pelapor", "-"));
        addMetaRow(infoGrid, g, 1, "Jenis Bencana", map.getOrDefault("Jenis bencana", "-"));
        addMetaRow(infoGrid, g, 2, "Lokasi", map.getOrDefault("Lokasi", "-"));
        addMetaRow(infoGrid, g, 3, "Keterangan", map.getOrDefault("Keterangan", "-"));

        card.add(head);
        card.add(Box.createVerticalStrut(18));
        card.add(stepper);
        card.add(Box.createVerticalStrut(18));
        card.add(infoGrid);

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.add(card, BorderLayout.NORTH);
        statusResultHost.add(wrap, BorderLayout.CENTER);
        statusResultHost.revalidate();
        statusResultHost.repaint();
    }

    private JPanel buildStatusStepper(String status) {
        String s = status.trim().toUpperCase(Locale.ROOT);
        if (s.equals("DITOLAK")) {
            RoundedPanel rej = new RoundedPanel(8, DANGER_BG, DANGER_BORDER);
            rej.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 8));
            rej.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
            rej.add(new JLabel(new VectorIcon(VectorIcon.Kind.ALERT, 16, DANGER_FG)));
            JLabel lbl = new JLabel("Laporan ditolak oleh petugas BPBD.");
            lbl.setFont(font(Font.BOLD, 12));
            lbl.setForeground(DANGER_FG);
            rej.add(lbl);
            return rej;
        }

        String[] steps = { "MENUNGGU", "DIVERIFIKASI", "SEDANG_DITANGANI", "SELESAI" };
        int activeIdx = 0;
        for (int i = 0; i < steps.length; i++) {
            if (steps[i].equals(s)) {
                activeIdx = i;
                break;
            }
        }

        JPanel bar = new JPanel(new GridLayout(1, 4, 10, 0));
        bar.setOpaque(false);
        bar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
        for (int i = 0; i < steps.length; i++) {
            boolean passed = i <= activeIdx;
            Color bg = passed ? (i == activeIdx ? PRIMARY_SOFT : SUCCESS_BG) : SURFACE_SUBTLE;
            Color br = passed ? (i == activeIdx ? PRIMARY_BORDER : SUCCESS_BORDER) : BORDER;
            Color fg = passed ? (i == activeIdx ? PRIMARY_HOVER : SUCCESS_FG) : MUTED;

            RoundedPanel step = new RoundedPanel(8, bg, br);
            step.setLayout(new BorderLayout(6, 0));
            step.setBorder(new EmptyBorder(8, 10, 8, 10));
            JLabel num = new JLabel((i + 1) + ". " + formatStatusLabel(steps[i]));
            num.setFont(font(passed ? Font.BOLD : Font.PLAIN, 12));
            num.setForeground(fg);
            step.add(num, BorderLayout.CENTER);
            bar.add(step);
        }
        return bar;
    }

    private void addMetaRow(JPanel panel, GridBagConstraints g, int row, String label, String value) {
        g.gridy = row;
        g.gridx = 0;
        g.weightx = 0;
        g.fill = GridBagConstraints.NONE;
        JLabel l = new JLabel(label);
        l.setFont(font(Font.BOLD, 12));
        l.setForeground(MUTED);
        l.setPreferredSize(new Dimension(120, 20));
        panel.add(l, g);

        g.gridx = 1;
        g.weightx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        JTextArea v = new JTextArea(value);
        v.setEditable(false);
        v.setOpaque(false);
        v.setLineWrap(true);
        v.setWrapStyleWord(true);
        v.setFont(font(Font.PLAIN, 13));
        v.setForeground(TEXT);
        v.setBorder(null);
        panel.add(v, g);
    }

    private JPanel buildCitizenAlertsPage() {
        JPanel topRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        topRight.setOpaque(false);
        alertCountLabel = new JLabel("0 peringatan");
        alertCountLabel.setFont(font(Font.BOLD, 12));
        alertCountLabel.setForeground(TEXT_SECONDARY);
        clearAlertsBtn = new ActionButton("Bersihkan Riwayat", ButtonVariant.SECONDARY);
        clearAlertsBtn.setEnabled(false);
        clearAlertsBtn.addActionListener(e -> clearAlertFeed());
        topRight.add(alertCountLabel);
        topRight.add(clearAlertsBtn);

        JPanel p = pageShell("Peringatan darurat yang diterima selama aplikasi terhubung ke server.", topRight);

        alertFeedPanel = new JPanel();
        alertFeedPanel.setBackground(BG);
        alertFeedPanel.setLayout(
            new BoxLayout(alertFeedPanel, BoxLayout.Y_AXIS)
        );

        loadSavedAlertFeed();

        JScrollPane scroll = new JScrollPane(alertFeedPanel);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(BG);
        styleScrollPane(scroll);
        p.add(scroll, BorderLayout.CENTER);
        return p;
    }

    private void showEmptyAlertFeed() {
        alertFeedPanel.removeAll();
        RoundedPanel empty = new RoundedPanel(12, SURFACE, BORDER);
        empty.setLayout(new GridBagLayout());
        empty.setMaximumSize(new Dimension(Integer.MAX_VALUE, 260));
        empty.setPreferredSize(new Dimension(400, 240));

        JPanel inner = new JPanel();
        inner.setOpaque(false);
        inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));
        JLabel ic = new JLabel(new VectorIcon(VectorIcon.Kind.BELL, 30, BORDER_STRONG));
        ic.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel t = new JLabel("Belum ada peringatan yang diterima");
        t.setFont(font(Font.BOLD, 14));
        t.setForeground(TEXT);
        t.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel s = new JLabel("Biarkan aplikasi tetap terbuka agar dapat menerima siaran UDP dari BPBD.");
        s.setFont(font(Font.PLAIN, 12));
        s.setForeground(MUTED);
        s.setAlignmentX(Component.CENTER_ALIGNMENT);
        inner.add(ic);
        inner.add(Box.createVerticalStrut(10));
        inner.add(t);
        inner.add(Box.createVerticalStrut(4));
        inner.add(s);
        empty.add(inner);
        alertFeedPanel.add(empty);
        alertFeedPanel.revalidate();
        alertFeedPanel.repaint();
    }

    private void clearAlertFeed() {
        totalAlertsReceived = 0;
        unreadAlerts = 0;
        if (alertCountLabel != null)
            alertCountLabel.setText("0 peringatan");
        if (clearAlertsBtn != null)
            clearAlertsBtn.setEnabled(false);
        NavButton b = navButtons.get("alerts");
        if (b != null)
            b.setBadgeCount(0);
        showEmptyAlertFeed();
    }

    // ==================== KOMPONEN UI BERSAMA ====================

    private GridBagConstraints row(GridBagConstraints base, int y) {
        base.gridy = y;
        base.weighty = 0;
        base.fill = GridBagConstraints.HORIZONTAL;
        return base;
    }

    private JLabel fieldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(TEXT_SECONDARY);
        l.setFont(font(Font.BOLD, 12));
        return l;
    }

    private JLabel inlineAlertLabel() {
        JLabel l = new JLabel();
        l.setOpaque(true);
        l.setBackground(DANGER_BG);
        l.setForeground(DANGER_FG);
        l.setFont(font(Font.PLAIN, 12));
        l.setBorder(new CompoundBorder(new LineBorder(DANGER_BORDER, 1), new EmptyBorder(8, 12, 8, 12)));
        l.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
        l.setVisible(false);
        return l;
    }

    private void showInlineError(JLabel lbl, String msg) {
        lbl.setText("<html>" + msg + "</html>");
        lbl.setVisible(true);
        lbl.revalidate();
    }

    private void hideInlineError(JLabel lbl) {
        lbl.setVisible(false);
    }

    private JPanel statCard(String title, JLabel value, VectorIcon.Kind icon, Color fg, Color bg, Color border) {
        RoundedPanel p = new RoundedPanel(12, SURFACE, BORDER);
        p.setLayout(new BorderLayout(10, 8));
        p.setBorder(new EmptyBorder(16, 18, 16, 18));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel t = new JLabel(title);
        t.setForeground(MUTED);
        t.setFont(font(Font.BOLD, 10));

        RoundedPanel badge = new RoundedPanel(8, bg, border);
        badge.setPreferredSize(new Dimension(30, 30));
        badge.setLayout(new GridBagLayout());
        badge.add(new JLabel(new VectorIcon(icon, 15, fg)));

        top.add(t, BorderLayout.WEST);
        top.add(badge, BorderLayout.EAST);

        value.setForeground(TEXT);
        value.setFont(font(Font.BOLD, 28));
        p.add(top, BorderLayout.NORTH);
        p.add(value, BorderLayout.CENTER);
        return p;
    }

    private JPanel actionTile(String title, String sub, VectorIcon.Kind icon, Runnable action) {
        RoundedPanel p = new RoundedPanel(12, SURFACE, BORDER);
        p.setLayout(new BorderLayout(14, 0));
        p.setBorder(new EmptyBorder(18, 20, 18, 20));
        p.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        RoundedPanel ic = new RoundedPanel(8, PRIMARY_SOFT, PRIMARY_BORDER);
        ic.setPreferredSize(new Dimension(40, 40));
        ic.setLayout(new GridBagLayout());
        ic.add(new JLabel(new VectorIcon(icon, 18, PRIMARY)));
        JPanel icWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 2));
        icWrap.setOpaque(false);
        icWrap.add(ic);

        JPanel words = new JPanel();
        words.setOpaque(false);
        words.setLayout(new BoxLayout(words, BoxLayout.Y_AXIS));
        JLabel t = new JLabel(title);
        t.setForeground(TEXT);
        t.setFont(font(Font.BOLD, 14));
        JLabel d = new JLabel("<html>" + sub + "</html>");
        d.setForeground(MUTED);
        d.setFont(font(Font.PLAIN, 12));
        words.add(t);
        words.add(Box.createVerticalStrut(4));
        words.add(d);

        p.add(icWrap, BorderLayout.WEST);
        p.add(words, BorderLayout.CENTER);
        p.add(new JLabel(new VectorIcon(VectorIcon.Kind.CHEVRON_RIGHT, 16, MUTED)), BorderLayout.EAST);

        p.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                p.setColors(PRIMARY_SOFT, PRIMARY);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                p.setColors(SURFACE, BORDER);
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                action.run();
            }
        });
        return p;
    }

    private void styleTable(JTable table) {
        table.setRowHeight(42);
        table.setFont(font(Font.PLAIN, 13));
        table.setForeground(TEXT);
        table.setBackground(SURFACE);
        table.setGridColor(new Color(241, 245, 249));
        table.setSelectionBackground(PRIMARY_SOFT);
        table.setSelectionForeground(TEXT);
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setFillsViewportHeight(true);

        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setPreferredSize(new Dimension(0, 38));
        table.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val, boolean sel, boolean foc, int r,
                    int c) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, val, sel, foc, r, c);
                l.setBackground(SURFACE_SUBTLE);
                l.setForeground(MUTED);
                l.setFont(font(Font.BOLD, 11));
                l.setHorizontalAlignment(c == 4 ? SwingConstants.CENTER : SwingConstants.LEFT);
                l.setBorder(new CompoundBorder(
                        new MatteBorder(0, 0, 1, 0, BORDER),
                        new EmptyBorder(0, 12, 0, 12)));
                return l;
            }
        });

        DefaultTableCellRenderer cellRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val, boolean sel, boolean foc, int r,
                    int c) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, val, sel, foc, r, c);
                l.setBorder(new EmptyBorder(0, 12, 0, 12));
                l.setBackground(sel ? PRIMARY_SOFT : (r % 2 == 1 ? new Color(250, 251, 253) : SURFACE));
                l.setForeground(c == 0 ? PRIMARY_HOVER : TEXT);
                l.setFont(c == 0 ? mono(Font.BOLD, 12) : font(Font.PLAIN, 13));
                return l;
            }
        };

        for (int i = 0; i < 6; i++) {
            if (i == 4) {
                table.getColumnModel().getColumn(i).setCellRenderer(new StatusPillCellRenderer());
            } else {
                table.getColumnModel().getColumn(i).setCellRenderer(cellRenderer);
            }
        }
        table.getColumnModel().getColumn(0).setPreferredWidth(85);
        table.getColumnModel().getColumn(0).setMaxWidth(105);
        table.getColumnModel().getColumn(4).setPreferredWidth(145);
        table.getColumnModel().getColumn(5).setPreferredWidth(145);
    }

    private static class StatusPillCellRenderer extends DefaultTableCellRenderer {
        private final JPanel container = new JPanel(new GridBagLayout());
        private final BadgeLabel pill = new BadgeLabel("", badgeForStatus(""));

        @Override
        public Component getTableCellRendererComponent(JTable t, Object val, boolean sel, boolean foc, int r, int c) {
            String raw = String.valueOf(val);
            pill.updateBadge(formatStatusLabel(raw), badgeForStatus(raw));
            container.removeAll();
            container.add(pill);
            container.setBackground(sel ? PRIMARY_SOFT : (r % 2 == 1 ? new Color(250, 251, 253) : SURFACE));
            return container;
        }
    }

    // ==================== AKSI JARINGAN & LOGIKA ====================

    private void loadSavedReportIds() {

        String data = LocalStorage.load("laporan_id.txt");

        if (data.trim().isEmpty()) {
            return;
        }

        String[] ids = data.split("\\R");

        for (String id : ids) {
            id = id.trim();

            if (!id.isEmpty() && !sessionReportIds.contains(id)) {
                sessionReportIds.add(id);
            }
        }
    }

    private void submitReport() {
        String nama = nameField.getText().trim();
        String jenis = String.valueOf(typeCombo.getSelectedItem());
        String lokasi = locationField.getText().trim();
        String ket = descriptionArea.getText().trim();

        if (nama.isEmpty() || lokasi.isEmpty() || ket.isEmpty()) {
            showInlineError(submitErrorLabel, "Nama pelapor, lokasi kejadian, dan keterangan wajib diisi.");
            return;
        }
        hideInlineError(submitErrorLabel);

        String cmd = "SUBMIT|" + NetworkClient.encode(nama) + "|" + NetworkClient.encode(jenis)
                + "|" + NetworkClient.encode(lokasi) + "|" + NetworkClient.encode(ket);
        runRequest("Mengirim laporan...", () -> network.request(cmd), result -> {
            Matcher idMatch = Pattern.compile("ID laporan Anda: (SIG-[A-Z0-9]{4}-[A-Z0-9]{4}|RPT\\d+)").matcher(result);
            String createdId = null;
            if (idMatch.find()) {
                createdId = idMatch.group(1);
                if (!sessionReportIds.contains(createdId)) {
                    sessionReportIds.add(0, createdId);

                    // Simpan ID laporan ke file lokal client
                    LocalStorage.save("laporan_id.txt", createdId + "\n");
                }

                updateSessionReportChips();
                if (statusIdField != null)
                    statusIdField.setText(createdId);
            }
            nameField.setText("");
            locationField.setText("");
            descriptionArea.setText("");
            showFeedback(this, "Laporan Terkirim", result, false);
            if (createdId != null) {
                navigateTo("status");
                checkStatus();
            }
        });
    }

    private void updateSessionReportChips() {
        if (statusChipsRow != null) {
            statusChipsRow.removeAll();

            if (!sessionReportIds.isEmpty()) {
                JLabel lbl = new JLabel("Sesi ini:");
                lbl.setFont(font(Font.PLAIN, 11));
                lbl.setForeground(MUTED);

                statusChipsRow.add(lbl);

                for (String id : sessionReportIds) {
                    statusChipsRow.add(reportIdChip(id));
                }
            }

            statusChipsRow.setVisible(!sessionReportIds.isEmpty());
            statusChipsRow.revalidate();
            statusChipsRow.repaint();
        }
    }

    private JButton reportIdChip(String id) {
        ActionButton chip = new ActionButton(id, ButtonVariant.SECONDARY);
        chip.setFont(mono(Font.BOLD, 11));
        chip.setBorder(new EmptyBorder(4, 10, 4, 10));
        chip.addActionListener(e -> {
            if (statusIdField != null)
                statusIdField.setText(id);
            navigateTo("status");
            checkStatus();
        });
        return chip;
    }

    private void checkStatus() {
        String id = statusIdField.getText().trim();
        if (id.isEmpty()) {
            showFeedback(this, "ID Diperlukan", "Masukkan ID laporan terlebih dahulu.", true);
            return;
        }
        runRequest("Memeriksa status laporan...", () -> network.request("STATUS|" + id), this::renderStatusResult);
    }

    private void refreshReports() {
        if (network == null || !role.equals("PETUGAS"))
            return;
        runRequest("Memuat daftar laporan...", () -> network.request("LIST"), this::populateReports);
    }

    private void populateReports(String data) {
        allReports.clear();
        if (!data.startsWith("Belum ada laporan")) {
            String[] blocks = data.split("\\n\\n-+\\n\\n");
            for (String block : blocks) {
                Map<String, String> values = parseKeyValues(block);
                if (values.containsKey("ID")) {
                    allReports.add(new ReportRow(
                            values.get("ID"),
                            values.getOrDefault("Pelapor", "-"),
                            values.getOrDefault("Jenis bencana", "-"),
                            values.getOrDefault("Lokasi", "-"),
                            values.getOrDefault("Keterangan", "-"),
                            values.getOrDefault("Status", "MENUNGGU"),
                            values.getOrDefault("Waktu", "-")));
                }
            }
        }

        int total = allReports.size();
        long pending = allReports.stream().filter(r -> r.status().equalsIgnoreCase("MENUNGGU")).count();
        long progress = allReports.stream().filter(
                r -> r.status().equalsIgnoreCase("DIVERIFIKASI") || r.status().equalsIgnoreCase("SEDANG_DITANGANI"))
                .count();

        if (kpiTotalLabel != null)
            kpiTotalLabel.setText(String.valueOf(total));
        if (kpiPendingLabel != null)
            kpiPendingLabel.setText(String.valueOf(pending));
        if (kpiProgressLabel != null)
            kpiProgressLabel.setText(String.valueOf(progress));

        rebuildRecentReportsPreview();
        applyReportFilters();
        setStatus("Daftar laporan diperbarui: " + total + " laporan.", true);
    }

    private void rebuildRecentReportsPreview() {
        if (recentReportsList == null)
            return;
        recentReportsList.removeAll();
        if (allReports.isEmpty()) {
            JLabel empty = new JLabel("Belum ada laporan yang masuk.");
            empty.setFont(font(Font.PLAIN, 13));
            empty.setForeground(MUTED);
            empty.setBorder(new EmptyBorder(18, 4, 18, 4));
            recentReportsList.add(empty);
        } else {
            int start = Math.max(0, allReports.size() - 5);
            for (int i = allReports.size() - 1; i >= start; i--) {
                ReportRow r = allReports.get(i);
                RoundedPanel row = new RoundedPanel(8, SURFACE_SUBTLE, BORDER);
                row.setLayout(new BorderLayout(12, 0));
                row.setBorder(new EmptyBorder(10, 14, 10, 14));
                row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
                row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

                JPanel left = new JPanel();
                left.setOpaque(false);
                left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
                JLabel top = new JLabel(r.id() + "  •  " + r.type());
                top.setFont(font(Font.BOLD, 13));
                top.setForeground(TEXT);
                JLabel bot = new JLabel(r.reporter() + "  —  " + r.location());
                bot.setFont(font(Font.PLAIN, 11));
                bot.setForeground(MUTED);
                left.add(top);
                left.add(bot);

                BadgeLabel badge = new BadgeLabel(formatStatusLabel(r.status()), badgeForStatus(r.status()));
                JPanel bWrap = new JPanel(new GridBagLayout());
                bWrap.setOpaque(false);
                bWrap.add(badge);

                row.add(left, BorderLayout.CENTER);
                row.add(bWrap, BorderLayout.EAST);
                row.addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseEntered(MouseEvent e) {
                        row.setColors(PRIMARY_SOFT, PRIMARY);
                    }

                    @Override
                    public void mouseExited(MouseEvent e) {
                        row.setColors(SURFACE_SUBTLE, BORDER);
                    }

                    @Override
                    public void mouseClicked(MouseEvent e) {
                        navigateTo("reports");
                    }
                });
                recentReportsList.add(row);
                if (i > start)
                    recentReportsList.add(Box.createVerticalStrut(8));
            }
        }
        recentReportsList.revalidate();
        recentReportsList.repaint();
    }

    private void applyReportFilters() {
        if (reportModel == null)
            return;
        String query = reportSearchField == null ? "" : reportSearchField.getText().trim().toLowerCase(Locale.ROOT);
        String statusFilter = reportStatusFilter == null ? "Semua Status"
                : String.valueOf(reportStatusFilter.getSelectedItem());

        filteredReports.clear();
        reportModel.setRowCount(0);
        for (ReportRow r : allReports) {
            boolean matchesStatus = statusFilter.equals("Semua Status") || r.status().equalsIgnoreCase(statusFilter);
            boolean matchesQuery = query.isEmpty()
                    || r.id().toLowerCase(Locale.ROOT).contains(query)
                    || r.reporter().toLowerCase(Locale.ROOT).contains(query)
                    || r.type().toLowerCase(Locale.ROOT).contains(query)
                    || r.location().toLowerCase(Locale.ROOT).contains(query);
            if (matchesStatus && matchesQuery) {
                filteredReports.add(r);
                reportModel.addRow(new Object[] { r.id(), r.reporter(), r.type(), r.location(), r.status(), r.time() });
            }
        }
        updateDetailPanelFromSelection();
    }

    private void updateDetailPanelFromSelection() {
        if (reportTable == null)
            return;
        int row = reportTable.getSelectedRow();
        if (row < 0 || row >= filteredReports.size()) {
            selectedReport = null;
            detailIdLabel.setText("Pilih laporan pada tabel");
            detailStatusBadge.setVisible(false);
            detailMetaLabel.setText("Klik salah satu baris untuk melihat rincian keterangan dan memperbarui status.");
            detailDescArea.setText("");
            detailUpdateBtn.setEnabled(false);
            return;
        }
        selectedReport = filteredReports.get(row);
        detailIdLabel.setText(selectedReport.id() + "  —  " + selectedReport.type());
        detailStatusBadge.updateBadge(formatStatusLabel(selectedReport.status()),
                badgeForStatus(selectedReport.status()));
        detailStatusBadge.setVisible(true);
        detailMetaLabel.setText("Pelapor: " + selectedReport.reporter() + "   •   Lokasi: " + selectedReport.location()
                + "   •   Waktu: " + selectedReport.time());
        detailDescArea.setText(selectedReport.description());
        detailDescArea.setCaretPosition(0);
        detailUpdateBtn.setEnabled(true);
    }

    private void updateSelectedReport() {
        if (selectedReport == null) {
            showFeedback(this, "Pilih Laporan", "Pilih laporan pada tabel terlebih dahulu.", true);
            return;
        }
        String newStatus = showStatusPicker(this, selectedReport.id(), selectedReport.status());
        if (newStatus == null || newStatus.equals(selectedReport.status()))
            return;
        String id = selectedReport.id();
        runRequest("Memperbarui status...", () -> network.request("UPDATE|" + id + "|" + newStatus), result -> {
            showFeedback(this, "Status Diperbarui", result, false);
            refreshReports();
        });
    }

    private void sendAlert() {
        String jenis = String.valueOf(alertTypeCombo.getSelectedItem());
        String level = String.valueOf(alertLevelCombo.getSelectedItem());
        String lokasi = alertLocationField.getText().trim();
        String pesan = alertMessageArea.getText().trim();

        if (lokasi.isEmpty() || pesan.isEmpty()) {
            showFeedback(this, "Data Belum Lengkap", "Lokasi terdampak dan pesan peringatan wajib diisi.", true);
            return;
        }

        boolean ok = showConfirm(this, "Konfirmasi Pengiriman Peringatan",
                "Kirim peringatan tingkat " + level + " untuk " + jenis + " di " + lokasi
                        + " kepada seluruh masyarakat yang sedang terhubung?",
                "Kirim Sekarang", level.equals("AWAS") || level.equals("SIAGA"));
        if (!ok)
            return;

        String full = "Jenis bencana : " + jenis + "\nLokasi        : " + lokasi
                + "\nTingkat       : " + level + "\nPesan         : " + pesan;
        runRequest("Mengirim peringatan UDP...", () -> network.request("ALERT|" + NetworkClient.encode(full)),
                result -> {
                    showFeedback(this, "Peringatan Terkirim", result, false);
                    alertMessageArea.setText("");
                });
    }

    private void refreshCounts() {
        if (network == null || !role.equals("PETUGAS"))
            return;
        runRequest("Mengambil jumlah client...", () -> network.request("COUNT"), result -> {
            int total = 0;
            int citizen = 0;
            Matcher mTotal = Pattern.compile("Jumlah client aktif: (\\d+)").matcher(result);
            if (mTotal.find())
                total = Integer.parseInt(mTotal.group(1));
            Matcher mCitizen = Pattern.compile("Masyarakat aktif: (\\d+)").matcher(result);
            if (mCitizen.find())
                citizen = Integer.parseInt(mCitizen.group(1));
            int officer = Math.max(0, total - citizen);

            if (kpiActiveLabel != null)
                kpiActiveLabel.setText(String.valueOf(total));
            if (clientTotalLabel != null)
                clientTotalLabel.setText(String.valueOf(total));
            if (clientCitizenLabel != null)
                clientCitizenLabel.setText(String.valueOf(citizen));
            if (clientOfficerLabel != null)
                clientOfficerLabel.setText(String.valueOf(officer));
            setStatus("Client aktif: " + total + " (" + citizen + " masyarakat, " + officer + " petugas).", true);
        });
    }

    private void loadSavedAlertFeed() {

        String data = LocalStorage.load("peringatan.txt");

        if (data.trim().isEmpty()) {
            totalAlertsReceived = 0;
            showEmptyAlertFeed();
            return;
        }

        alertFeedPanel.removeAll();
        totalAlertsReceived = 0;

        String[] records = data.split("\\R");

        for (String record : records) {

            if (record.trim().isEmpty()) {
                continue;
            }

            try {
                String message = new String(
                    Base64.getDecoder().decode(record.trim()),
                    StandardCharsets.UTF_8
                );

                Map<String, String> parsed = parseKeyValues(message);

                String level = parsed.getOrDefault(
                    "Tingkat", "INFORMASI"
                ).toUpperCase(Locale.ROOT);

                totalAlertsReceived++;

                RoundedPanel card = buildAlertFeedCard(
                    "Riwayat tersimpan",
                    level,
                    parsed,
                    message
                );

                alertFeedPanel.add(card, 0);
                alertFeedPanel.add(
                    Box.createVerticalStrut(12), 1
                );

            } catch (IllegalArgumentException e) {
                System.out.println(
                    "Gagal membaca salah satu riwayat peringatan."
                );
            }
        }

        if (totalAlertsReceived == 0) {
            showEmptyAlertFeed();
        }

        if (alertCountLabel != null) {
            alertCountLabel.setText(
                totalAlertsReceived + " peringatan"
            );
        }

        if (clearAlertsBtn != null) {
            clearAlertsBtn.setEnabled(totalAlertsReceived > 0);
        }

        alertFeedPanel.revalidate();
        alertFeedPanel.repaint();
    }
    
    private void onAlertReceived(String message) {

        // Simpan pesan dalam format Base64 agar satu pesan
        // yang terdiri dari beberapa baris tetap menjadi satu record.
        String encoded = Base64.getEncoder().encodeToString(
            message.getBytes(StandardCharsets.UTF_8)
        );

        LocalStorage.save("peringatan.txt", encoded + "\n");
        loadDashboardAlerts();

        totalAlertsReceived++;

        String time = java.time.LocalTime.now()
                .withNano(0).toString();

        Map<String, String> parsed = parseKeyValues(message);
        String level = parsed.getOrDefault(
            "Tingkat", "INFORMASI"
        ).toUpperCase(Locale.ROOT);

        if (alertFeedPanel != null) {
            if (totalAlertsReceived == 1)
                alertFeedPanel.removeAll();
            RoundedPanel card = buildAlertFeedCard(time, level, parsed, message);
            alertFeedPanel.add(card, 0);
            alertFeedPanel.add(Box.createVerticalStrut(12), 1);
            alertFeedPanel.revalidate();
            alertFeedPanel.repaint();
        }
        if (alertCountLabel != null)
            alertCountLabel.setText(totalAlertsReceived + " peringatan");
        if (clearAlertsBtn != null)
            clearAlertsBtn.setEnabled(true);
        if (citizenAlertSummaryLabel != null) {
            citizenAlertSummaryLabel.setText("Penerima Peringatan Aktif (" + totalAlertsReceived + " diterima)");
        }
        if (!"alerts".equals(currentPage)) {
            unreadAlerts++;
            NavButton b = navButtons.get("alerts");
            if (b != null)
                b.setBadgeCount(unreadAlerts);
        }

        Toolkit.getDefaultToolkit().beep();
        setStatus("Peringatan bencana baru (" + level + ") diterima pukul " + time + ".", false);
        if (isShowing()) {
            showAlertPopup(this, "Peringatan Bencana Diterima", message, level);
        }
    }

    private RoundedPanel buildAlertFeedCard(String time, String level, Map<String, String> parsed, String raw) {
        BadgeColors bc = badgeForStatus(level);
        RoundedPanel card = new RoundedPanel(10, SURFACE, BORDER);
        card.setLeftAccent(bc.fg(), 4);
        card.setLayout(new BorderLayout(0, 8));
        card.setBorder(new EmptyBorder(16, 20, 16, 18));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 180));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        String jenis = parsed.getOrDefault("Jenis bencana", "Peringatan Bencana");
        String lokasi = parsed.getOrDefault("Lokasi", "");
        JLabel title = new JLabel(jenis + (lokasi.isEmpty() ? "" : "  •  " + lokasi));
        title.setFont(font(Font.BOLD, 14));
        title.setForeground(TEXT);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        JLabel tLbl = new JLabel(time);
        tLbl.setFont(mono(Font.PLAIN, 11));
        tLbl.setForeground(MUTED);
        right.add(tLbl);
        right.add(new BadgeLabel(level, bc));

        head.add(title, BorderLayout.WEST);
        head.add(right, BorderLayout.EAST);

        String bodyText = parsed.containsKey("Pesan") ? parsed.get("Pesan") : raw;
        JTextArea body = new JTextArea(bodyText);
        body.setEditable(false);
        body.setOpaque(false);
        body.setLineWrap(true);
        body.setWrapStyleWord(true);
        body.setFont(font(Font.PLAIN, 13));
        body.setForeground(TEXT_SECONDARY);
        body.setBorder(null);

        card.add(head, BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private Map<String, String> parseKeyValues(String block) {
        Map<String, String> values = new LinkedHashMap<>();
        if (block == null)
            return values;
        for (String line : block.split("\\R")) {
            int ix = line.indexOf(':');
            if (ix > 0) {
                values.put(line.substring(0, ix).trim(), line.substring(ix + 1).trim());
            }
        }
        return values;
    }

    private interface Request {
        String run() throws Exception;
    }

    private void runRequest(String busy, Request request, java.util.function.Consumer<String> success) {
        setBusy(true, busy);
        worker.submit(() -> {
            try {
                String result = request.run();
                SwingUtilities.invokeLater(() -> {
                    setBusy(false, "Siap");
                    success.accept(result);
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    setBusy(false, "Permintaan gagal");
                    showFeedback(this, "Terjadi Kesalahan", ex.getMessage(), true);
                });
            }
        });
    }

    private void setBusy(boolean busy, String message) {
        if (statusBar != null)
            statusBar.setText(message);
        if (connectionBadge != null) {
            if (busy) {
                connectionBadge.updateBadge("Memproses...", badgeForStatus("MENUNGGU"));
            } else {
                connectionBadge.updateBadge("Terhubung", badgeForStatus("TERHUBUNG"));
            }
        }
    }

    private void setStatus(String message, boolean good) {
        if (statusBar != null)
            statusBar.setText(message);
        if (connectionBadge != null) {
            connectionBadge.updateBadge(good ? "Terhubung" : "Peringatan Baru",
                    badgeForStatus(good ? "TERHUBUNG" : "SIAGA"));
        }
    }

    private void closeNetworkSilently() {
        if (udpReceiver != null) {
            udpReceiver.close();
            udpReceiver = null;
        }
        udpPort = 0;
        if (network != null) {
            NetworkClient closing = network;
            network = null;
            worker.submit(() -> {
                try {
                    closing.request("EXIT");
                } catch (Exception ignored) {
                }
                closing.close();
            });
        }
    }

    private void disconnectAndWelcome() {
        closeNetworkSilently();
        role = "";
        username = "";
        showWelcome();
    }

    private void exitApplication() {
        if (udpReceiver != null)
            udpReceiver.close();
        if (network != null) {
            try {
                network.request("EXIT");
            } catch (Exception ignored) {
            }
            network.close();
        }
        worker.shutdownNow();
        dispose();
        System.exit(0);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }
            new BencanaGUI().setVisible(true);
        });
    }
}
