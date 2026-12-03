package client;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.Arrays;
import java.util.Locale;

public final class UITheme {
    private UITheme() {
    }

    // --- Palet warna utama ---
    public static final Color BG = new Color(246, 248, 250);
    public static final Color SURFACE = Color.WHITE;
    public static final Color SURFACE_SUBTLE = new Color(248, 250, 252);
    public static final Color SURFACE_MUTED = new Color(241, 245, 249);

    public static final Color SIDEBAR = new Color(15, 23, 42);
    public static final Color SIDEBAR_HOVER = new Color(30, 41, 59);
    public static final Color SIDEBAR_ACTIVE = new Color(30, 41, 59);
    public static final Color SIDEBAR_DIVIDER = new Color(38, 50, 72);
    public static final Color SIDEBAR_TEXT = new Color(203, 213, 225);
    public static final Color SIDEBAR_MUTED = new Color(148, 163, 184);

    public static final Color TEXT = new Color(15, 23, 42);
    public static final Color TEXT_SECONDARY = new Color(71, 85, 105);
    public static final Color MUTED = new Color(100, 116, 139);

    public static final Color BORDER = new Color(226, 232, 240);
    public static final Color BORDER_STRONG = new Color(203, 213, 225);

    public static final Color PRIMARY = new Color(37, 99, 235);
    public static final Color PRIMARY_HOVER = new Color(29, 78, 216);
    public static final Color PRIMARY_PRESS = new Color(30, 64, 175);
    public static final Color PRIMARY_SOFT = new Color(239, 246, 255);
    public static final Color PRIMARY_BORDER = new Color(191, 219, 254);

    public static final Color SUCCESS_FG = new Color(4, 120, 87);
    public static final Color SUCCESS_BG = new Color(236, 253, 245);
    public static final Color SUCCESS_BORDER = new Color(167, 243, 208);

    public static final Color INFO_FG = new Color(29, 78, 216);
    public static final Color INFO_BG = new Color(239, 246, 255);
    public static final Color INFO_BORDER = new Color(191, 219, 254);

    public static final Color WARNING_FG = new Color(180, 83, 9);
    public static final Color WARNING_BG = new Color(255, 251, 235);
    public static final Color WARNING_BORDER = new Color(253, 230, 138);

    public static final Color ORANGE_FG = new Color(194, 65, 12);
    public static final Color ORANGE_BG = new Color(255, 247, 237);
    public static final Color ORANGE_BORDER = new Color(254, 215, 170);

    public static final Color DANGER_FG = new Color(185, 28, 28);
    public static final Color DANGER_BG = new Color(254, 242, 242);
    public static final Color DANGER_BORDER = new Color(254, 202, 202);
    public static final Color DANGER_SOLID = new Color(220, 38, 38);
    public static final Color DANGER_SOLID_HOVER = new Color(185, 28, 28);

    private static final String SANS_FAMILY = pickFontFamily("Segoe UI", "Inter", "SansSerif");
    private static final String MONO_FAMILY = pickFontFamily("Consolas", "JetBrains Mono", "Monospaced");

    private static String pickFontFamily(String... candidates) {
        String[] available = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        for (String c : candidates) {
            if (Arrays.asList(available).contains(c))
                return c;
        }
        return candidates[candidates.length - 1];
    }

    public static Font font(int style, int size) {
        return new Font(SANS_FAMILY, style, size);
    }

    public static Font mono(int style, int size) {
        return new Font(MONO_FAMILY, style, size);
    }

    public record BadgeColors(Color fg, Color bg, Color border) {
    }

    public static BadgeColors badgeForStatus(String status) {
        String s = status == null ? "" : status.trim().toUpperCase(Locale.ROOT);
        return switch (s) {
            case "SELESAI", "TERHUBUNG", "AKTIF" -> new BadgeColors(SUCCESS_FG, SUCCESS_BG, SUCCESS_BORDER);
            case "DIVERIFIKASI", "INFORMASI" -> new BadgeColors(INFO_FG, INFO_BG, INFO_BORDER);
            case "MENUNGGU", "WASPADA" -> new BadgeColors(WARNING_FG, WARNING_BG, WARNING_BORDER);
            case "SEDANG_DITANGANI", "SIAGA" -> new BadgeColors(ORANGE_FG, ORANGE_BG, ORANGE_BORDER);
            case "DITOLAK", "AWAS", "TERPUTUS" -> new BadgeColors(DANGER_FG, DANGER_BG, DANGER_BORDER);
            default -> new BadgeColors(TEXT_SECONDARY, SURFACE_MUTED, BORDER);
        };
    }

    public static String formatStatusLabel(String status) {
        if (status == null || status.isBlank())
            return "-";
        return switch (status.trim().toUpperCase(Locale.ROOT)) {
            case "MENUNGGU" -> "Menunggu";
            case "DIVERIFIKASI" -> "Diverifikasi";
            case "SEDANG_DITANGANI" -> "Sedang Ditangani";
            case "SELESAI" -> "Selesai";
            case "DITOLAK" -> "Ditolak";
            default -> status;
        };
    }

    // --- Panel dengan sudut membulat & anti-aliasing ---
    public static class RoundedPanel extends JPanel {
        private int radius;
        private Color fill;
        private Color stroke;
        private Color leftAccent;
        private int leftAccentWidth = 0;

        public RoundedPanel(int radius, Color fill, Color stroke) {
            this.radius = radius;
            this.fill = fill;
            this.stroke = stroke;
            setOpaque(false);
        }

        public void setColors(Color fill, Color stroke) {
            this.fill = fill;
            this.stroke = stroke;
            repaint();
        }

        public void setLeftAccent(Color color, int width) {
            this.leftAccent = color;
            this.leftAccentWidth = width;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            Shape clip = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1f, h - 1f, radius, radius);
            if (fill != null) {
                g2.setColor(fill);
                g2.fill(clip);
            }
            if (leftAccent != null && leftAccentWidth > 0) {
                Shape oldClip = g2.getClip();
                g2.setClip(clip);
                g2.setColor(leftAccent);
                g2.fillRect(0, 0, leftAccentWidth, h);
                g2.setClip(oldClip);
            }
            if (stroke != null) {
                g2.setColor(stroke);
                g2.setStroke(new BasicStroke(1f));
                g2.draw(clip);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    // --- Tombol kustom konsisten ---
    public enum ButtonVariant {
        PRIMARY, SECONDARY, DANGER, GHOST
    }

    public static class ActionButton extends JButton {
        private final ButtonVariant variant;
        private final int radius;
        private boolean hovered = false;
        private boolean pressed = false;

        public ActionButton(String text, ButtonVariant variant) {
            this(text, null, variant, 8);
        }

        public ActionButton(String text, Icon icon, ButtonVariant variant) {
            this(text, icon, variant, 8);
        }

        public ActionButton(String text, Icon icon, ButtonVariant variant, int radius) {
            super(text, icon);
            this.variant = variant;
            this.radius = radius;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setIconTextGap(8);
            setFont(font(Font.BOLD, 12));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(9, 16, 9, 16));
            updateForeground();

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    if (isEnabled()) {
                        hovered = true;
                        repaint();
                    }
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    pressed = false;
                    repaint();
                }

                @Override
                public void mousePressed(MouseEvent e) {
                    if (isEnabled()) {
                        pressed = true;
                        repaint();
                    }
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    pressed = false;
                    repaint();
                }
            });
        }

        private void updateForeground() {
            switch (variant) {
                case PRIMARY, DANGER -> setForeground(Color.WHITE);
                case SECONDARY -> setForeground(TEXT);
                case GHOST -> setForeground(TEXT_SECONDARY);
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            Color bg = null;
            Color border = null;

            if (!isEnabled()) {
                bg = SURFACE_MUTED;
                border = BORDER;
                setForeground(MUTED);
            } else {
                updateForeground();
                switch (variant) {
                    case PRIMARY -> bg = pressed ? PRIMARY_PRESS : (hovered ? PRIMARY_HOVER : PRIMARY);
                    case DANGER -> bg = pressed ? DANGER_SOLID_HOVER : (hovered ? DANGER_SOLID_HOVER : DANGER_SOLID);
                    case SECONDARY -> {
                        bg = pressed ? SURFACE_MUTED : (hovered ? SURFACE_SUBTLE : SURFACE);
                        border = hovered ? BORDER_STRONG : BORDER;
                    }
                    case GHOST -> bg = pressed ? SURFACE_MUTED : (hovered ? SURFACE_MUTED : null);
                }
            }

            RoundRectangle2D shape = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1f, h - 1f, radius, radius);
            if (bg != null) {
                g2.setColor(bg);
                g2.fill(shape);
            }
            if (border != null) {
                g2.setColor(border);
                g2.setStroke(new BasicStroke(1f));
                g2.draw(shape);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    // --- Tombol navigasi sidebar ---
    public static class NavButton extends JButton {
        private final VectorIcon.Kind iconKind;
        private boolean active = false;
        private boolean hovered = false;
        private int badgeCount = 0;

        public NavButton(String label, VectorIcon.Kind iconKind) {
            super(label);
            this.iconKind = iconKind;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setHorizontalAlignment(SwingConstants.LEFT);
            setFont(font(Font.PLAIN, 13));
            setForeground(SIDEBAR_TEXT);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(10, 14, 10, 14));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
            setPreferredSize(new Dimension(210, 42));
            setIconTextGap(12);
            updateIcon();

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

        public void setActive(boolean active) {
            this.active = active;
            setFont(font(active ? Font.BOLD : Font.PLAIN, 13));
            setForeground(active ? Color.WHITE : SIDEBAR_TEXT);
            updateIcon();
            repaint();
        }

        public void setBadgeCount(int count) {
            this.badgeCount = Math.max(0, count);
            repaint();
        }

        private void updateIcon() {
            setIcon(new VectorIcon(iconKind, 16, active ? Color.WHITE : SIDEBAR_MUTED));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();

            if (active || hovered) {
                g2.setColor(active ? SIDEBAR_ACTIVE : SIDEBAR_HOVER);
                g2.fill(new RoundRectangle2D.Float(0, 0, w, h, 8, 8));
            }
            if (active) {
                g2.setColor(new Color(59, 130, 246));
                g2.fill(new RoundRectangle2D.Float(0, 8, 3.5f, h - 16, 3, 3));
            }
            g2.dispose();
            super.paintComponent(g);

            if (badgeCount > 0) {
                Graphics2D gb = (Graphics2D) g.create();
                gb.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                String text = badgeCount > 99 ? "99+" : String.valueOf(badgeCount);
                gb.setFont(font(Font.BOLD, 10));
                FontMetrics fm = gb.getFontMetrics();
                int bw = Math.max(20, fm.stringWidth(text) + 12);
                int bh = 18;
                int bx = w - bw - 10;
                int by = (h - bh) / 2;
                gb.setColor(DANGER_SOLID);
                gb.fill(new RoundRectangle2D.Float(bx, by, bw, bh, bh, bh));
                gb.setColor(Color.WHITE);
                gb.drawString(text, bx + (bw - fm.stringWidth(text)) / 2,
                        by + ((bh - fm.getHeight()) / 2) + fm.getAscent());
                gb.dispose();
            }
        }
    }

    // --- Badge status / tag pill ---
    public static class BadgeLabel extends JLabel {
        private BadgeColors colors;

        public BadgeLabel(String text, BadgeColors colors) {
            super(text, SwingConstants.CENTER);
            this.colors = colors;
            setOpaque(false);
            setFont(font(Font.BOLD, 11));
            setBorder(new EmptyBorder(4, 10, 4, 10));
            updateColors(colors);
        }

        public void updateBadge(String text, BadgeColors colors) {
            setText(text);
            updateColors(colors);
            repaint();
        }

        private void updateColors(BadgeColors colors) {
            this.colors = colors;
            setForeground(colors.fg());
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            Shape pill = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1f, h - 1f, h - 1f, h - 1f);
            g2.setColor(colors.bg());
            g2.fill(pill);
            g2.setColor(colors.border());
            g2.setStroke(new BasicStroke(1f));
            g2.draw(pill);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    // --- Input teks dengan placeholder & focus border ---
    public static class StyledTextField extends JTextField {
        private final String placeholder;
        private boolean focused = false;

        public StyledTextField(String placeholder) {
            this.placeholder = placeholder;
            setOpaque(false);
            setFont(font(Font.PLAIN, 13));
            setForeground(TEXT);
            setCaretColor(PRIMARY);
            setBorder(new EmptyBorder(9, 12, 9, 12));
            setPreferredSize(new Dimension(260, 40));
            addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    focused = true;
                    repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    focused = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Shape box = new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1f, getHeight() - 1f, 8, 8);
            g2.setColor(isEnabled() ? SURFACE : SURFACE_MUTED);
            g2.fill(box);
            g2.setColor(focused ? PRIMARY : BORDER_STRONG);
            g2.setStroke(new BasicStroke(focused ? 1.5f : 1f));
            g2.draw(box);
            g2.dispose();

            super.paintComponent(g);

            if (placeholder != null && !placeholder.isEmpty() && getText().isEmpty()) {
                Graphics2D gp = (Graphics2D) g.create();
                gp.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                gp.setColor(MUTED);
                gp.setFont(getFont());
                Insets in = getInsets();
                FontMetrics fm = gp.getFontMetrics();
                int y = in.top + ((getHeight() - in.top - in.bottom - fm.getHeight()) / 2) + fm.getAscent();
                gp.drawString(placeholder, in.left, y);
                gp.dispose();
            }
        }
    }

    public static class StyledPasswordField extends JPasswordField {
        private final String placeholder;
        private boolean focused = false;

        public StyledPasswordField(String placeholder) {
            this.placeholder = placeholder;
            setOpaque(false);
            setFont(font(Font.PLAIN, 13));
            setForeground(TEXT);
            setCaretColor(PRIMARY);
            setBorder(new EmptyBorder(9, 12, 9, 12));
            setPreferredSize(new Dimension(260, 40));
            addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    focused = true;
                    repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    focused = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Shape box = new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1f, getHeight() - 1f, 8, 8);
            g2.setColor(SURFACE);
            g2.fill(box);
            g2.setColor(focused ? PRIMARY : BORDER_STRONG);
            g2.setStroke(new BasicStroke(focused ? 1.5f : 1f));
            g2.draw(box);
            g2.dispose();

            super.paintComponent(g);

            if (placeholder != null && !placeholder.isEmpty() && getPassword().length == 0) {
                Graphics2D gp = (Graphics2D) g.create();
                gp.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                gp.setColor(MUTED);
                gp.setFont(getFont());
                Insets in = getInsets();
                FontMetrics fm = gp.getFontMetrics();
                int y = in.top + ((getHeight() - in.top - in.bottom - fm.getHeight()) / 2) + fm.getAscent();
                gp.drawString(placeholder, in.left, y);
                gp.dispose();
            }
        }
    }

    public static void styleTextArea(JTextArea area, JScrollPane scroll) {
        area.setFont(font(Font.PLAIN, 13));
        area.setForeground(TEXT);
        area.setCaretColor(PRIMARY);
        area.setBackground(SURFACE);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBorder(new EmptyBorder(10, 12, 10, 12));

        Border normalBorder = new LineBorder(BORDER_STRONG, 1, false);
        Border focusBorder = new LineBorder(PRIMARY, 2, false);
        scroll.setBorder(normalBorder);
        scroll.getViewport().setBackground(SURFACE);
        styleScrollPane(scroll);
        area.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                scroll.setBorder(focusBorder);
            }

            @Override
            public void focusLost(FocusEvent e) {
                scroll.setBorder(normalBorder);
            }
        });
    }

    public static void styleComboBox(JComboBox<String> combo) {
        combo.setFont(font(Font.PLAIN, 13));
        combo.setForeground(TEXT);
        combo.setBackground(SURFACE);
        combo.setPreferredSize(new Dimension(260, 40));
        combo.setBorder(new LineBorder(BORDER_STRONG, 1, false));
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {
                JLabel l = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                l.setBorder(new EmptyBorder(6, 10, 6, 10));
                l.setFont(font(Font.PLAIN, 13));
                if (isSelected) {
                    l.setBackground(PRIMARY_SOFT);
                    l.setForeground(PRIMARY_HOVER);
                } else {
                    l.setBackground(SURFACE);
                    l.setForeground(TEXT);
                }
                return l;
            }
        });
    }

    public static void styleScrollPane(JScrollPane sp) {
        sp.getVerticalScrollBar().setUI(new ThinScrollBarUI());
        sp.getHorizontalScrollBar().setUI(new ThinScrollBarUI());
        sp.getVerticalScrollBar().setUnitIncrement(16);
        sp.getVerticalScrollBar().setPreferredSize(new Dimension(8, 0));
        sp.getHorizontalScrollBar().setPreferredSize(new Dimension(0, 8));
    }

    private static class ThinScrollBarUI extends BasicScrollBarUI {
        @Override
        protected void configureScrollBarColors() {
            thumbColor = new Color(203, 213, 225);
            trackColor = SURFACE_SUBTLE;
        }

        @Override
        protected JButton createDecreaseButton(int orientation) {
            return zeroButton();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return zeroButton();
        }

        private JButton zeroButton() {
            JButton b = new JButton();
            b.setPreferredSize(new Dimension(0, 0));
            b.setMinimumSize(new Dimension(0, 0));
            b.setMaximumSize(new Dimension(0, 0));
            return b;
        }

        @Override
        protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
            g.setColor(SURFACE_SUBTLE);
            g.fillRect(r.x, r.y, r.width, r.height);
        }

        @Override
        protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
            if (r.isEmpty() || !scrollbar.isEnabled())
                return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(isDragging || isThumbRollover() ? MUTED : thumbColor);
            g2.fill(new RoundRectangle2D.Float(r.x + 1, r.y + 1, r.width - 2, r.height - 2, 6, 6));
            g2.dispose();
        }
    }

    // --- Ikon vektor anti-aliased ---
    public static class VectorIcon implements Icon {
        public enum Kind {
            SHIELD, HOME, LIST, BELL, USERS, PLUS, SEARCH, REFRESH, LOGOUT,
            CHEVRON_RIGHT, CHECK, ALERT, INFO, USER, ARROW_LEFT, SEND, CLOCK
        }

        private final Kind kind;
        private final int size;
        private final Color color;

        public VectorIcon(Kind kind, int size, Color color) {
            this.kind = kind;
            this.size = size;
            this.color = color;
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2.translate(x, y);
            float s = size / 24f;
            g2.scale(s, s);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            switch (kind) {
                case SHIELD -> {
                    Path2D p = new Path2D.Float();
                    p.moveTo(12, 2.5);
                    p.lineTo(20, 6);
                    p.lineTo(20, 11.5);
                    p.curveTo(20, 16.5, 16.5, 20, 12, 21.5);
                    p.curveTo(7.5, 20, 4, 16.5, 4, 11.5);
                    p.lineTo(4, 6);
                    p.closePath();
                    g2.draw(p);
                    g2.draw(new Line2D.Float(8, 12.5f, 10.5f, 12.5f));
                    g2.draw(new Line2D.Float(10.5f, 12.5f, 11.8f, 9f));
                    g2.draw(new Line2D.Float(11.8f, 9f, 13.5f, 15.5f));
                    g2.draw(new Line2D.Float(13.5f, 15.5f, 14.8f, 12.5f));
                    g2.draw(new Line2D.Float(14.8f, 12.5f, 16.5f, 12.5f));
                }
                case HOME -> {
                    g2.draw(new RoundRectangle2D.Float(3.5f, 3.5f, 7, 7, 2, 2));
                    g2.draw(new RoundRectangle2D.Float(13.5f, 3.5f, 7, 7, 2, 2));
                    g2.draw(new RoundRectangle2D.Float(3.5f, 13.5f, 7, 7, 2, 2));
                    g2.draw(new RoundRectangle2D.Float(13.5f, 13.5f, 7, 7, 2, 2));
                }
                case LIST -> {
                    g2.draw(new RoundRectangle2D.Float(4, 3.5f, 16, 17, 2.5f, 2.5f));
                    g2.draw(new Line2D.Float(8, 8.5f, 16, 8.5f));
                    g2.draw(new Line2D.Float(8, 12.5f, 16, 12.5f));
                    g2.draw(new Line2D.Float(8, 16.5f, 13, 16.5f));
                }
                case BELL -> {
                    Path2D p = new Path2D.Float();
                    p.moveTo(6, 16);
                    p.lineTo(6, 10);
                    p.curveTo(6, 6.5, 8.5, 4, 12, 4);
                    p.curveTo(15.5, 4, 18, 6.5, 18, 10);
                    p.lineTo(18, 16);
                    g2.draw(p);
                    g2.draw(new Line2D.Float(4, 16, 20, 16));
                    g2.draw(new Arc2D.Float(9.5f, 16.5f, 5, 4, 180, 180, Arc2D.OPEN));
                }
                case USERS -> {
                    g2.draw(new Ellipse2D.Float(6.5f, 4.5f, 6, 6));
                    Path2D p = new Path2D.Float();
                    p.moveTo(3.5, 19);
                    p.curveTo(3.5, 15.5, 6.5, 14, 9.5, 14);
                    p.curveTo(12.5, 14, 15.5, 15.5, 15.5, 19);
                    g2.draw(p);
                    g2.draw(new Arc2D.Float(14, 5, 4.5f, 5, -70, 140, Arc2D.OPEN));
                    Path2D p2 = new Path2D.Float();
                    p2.moveTo(17.5, 14.5);
                    p2.curveTo(19.5, 15, 20.5, 16.5, 20.5, 19);
                    g2.draw(p2);
                }
                case PLUS -> {
                    g2.draw(new Line2D.Float(12, 5, 12, 19));
                    g2.draw(new Line2D.Float(5, 12, 19, 12));
                }
                case SEARCH -> {
                    g2.draw(new Ellipse2D.Float(4.5f, 4.5f, 12, 12));
                    g2.draw(new Line2D.Float(15, 15, 20, 20));
                }
                case REFRESH -> {
                    g2.draw(new Arc2D.Float(4.5f, 4.5f, 15, 15, 35, 290, Arc2D.OPEN));
                    Path2D a = new Path2D.Float();
                    a.moveTo(16, 4.5);
                    a.lineTo(19.5, 4.5);
                    a.lineTo(19.5, 8);
                    g2.draw(a);
                }
                case LOGOUT -> {
                    Path2D box = new Path2D.Float();
                    box.moveTo(10, 4);
                    box.lineTo(5.5, 4);
                    box.curveTo(4.5, 4, 4, 4.5, 4, 5.5);
                    box.lineTo(4, 18.5);
                    box.curveTo(4, 19.5, 4.5, 20, 5.5, 20);
                    box.lineTo(10, 20);
                    g2.draw(box);
                    g2.draw(new Line2D.Float(10, 12, 20, 12));
                    Path2D arr = new Path2D.Float();
                    arr.moveTo(16, 8);
                    arr.lineTo(20, 12);
                    arr.lineTo(16, 16);
                    g2.draw(arr);
                }
                case CHEVRON_RIGHT -> {
                    Path2D p = new Path2D.Float();
                    p.moveTo(9, 6);
                    p.lineTo(15, 12);
                    p.lineTo(9, 18);
                    g2.draw(p);
                }
                case ARROW_LEFT -> {
                    g2.draw(new Line2D.Float(19, 12, 5, 12));
                    Path2D p = new Path2D.Float();
                    p.moveTo(10.5, 6.5);
                    p.lineTo(5, 12);
                    p.lineTo(10.5, 17.5);
                    g2.draw(p);
                }
                case CHECK -> {
                    Path2D p = new Path2D.Float();
                    p.moveTo(5, 12.5);
                    p.lineTo(10, 17.5);
                    p.lineTo(19, 7);
                    g2.draw(p);
                }
                case ALERT -> {
                    Path2D p = new Path2D.Float();
                    p.moveTo(12, 3.5);
                    p.lineTo(21, 19.5);
                    p.lineTo(3, 19.5);
                    p.closePath();
                    g2.draw(p);
                    g2.draw(new Line2D.Float(12, 9.5f, 12, 14f));
                    g2.fill(new Ellipse2D.Float(11, 16, 2, 2));
                }
                case INFO -> {
                    g2.draw(new Ellipse2D.Float(3.5f, 3.5f, 17, 17));
                    g2.draw(new Line2D.Float(12, 11, 12, 16.5f));
                    g2.fill(new Ellipse2D.Float(11, 7.2f, 2, 2));
                }
                case USER -> {
                    g2.draw(new Ellipse2D.Float(8, 4.5f, 8, 8));
                    Path2D p = new Path2D.Float();
                    p.moveTo(4.5, 20);
                    p.curveTo(4.5, 15.8, 7.8, 14, 12, 14);
                    p.curveTo(16.2, 14, 19.5, 15.8, 19.5, 20);
                    g2.draw(p);
                }
                case SEND -> {
                    Path2D p = new Path2D.Float();
                    p.moveTo(20.5, 4);
                    p.lineTo(3.5, 11);
                    p.lineTo(10.5, 13.8);
                    p.lineTo(13.5, 20.5);
                    p.closePath();
                    g2.draw(p);
                    g2.draw(new Line2D.Float(20.5f, 4, 10.5f, 13.8f));
                }
                case CLOCK -> {
                    g2.draw(new Ellipse2D.Float(3.5f, 3.5f, 17, 17));
                    g2.draw(new Line2D.Float(12, 7.5f, 12, 12));
                    g2.draw(new Line2D.Float(12, 12, 15.5f, 14));
                }
            }
            g2.dispose();
        }
    }

    // --- Dialog kustom pengganti JOptionPane standar ---
    public static void showFeedback(Component parent, String title, String message, boolean error) {
        JDialog d = createModal(parent, title, 440);
        JPanel root = dialogSurface();
        root.setLayout(new BorderLayout(0, 16));

        JPanel body = new JPanel(new BorderLayout(14, 0));
        body.setOpaque(false);
        RoundedPanel iconBox = new RoundedPanel(10, error ? DANGER_BG : SUCCESS_BG,
                error ? DANGER_BORDER : SUCCESS_BORDER);
        iconBox.setLayout(new GridBagLayout());
        iconBox.setPreferredSize(new Dimension(42, 42));
        iconBox.add(new JLabel(new VectorIcon(error ? VectorIcon.Kind.ALERT : VectorIcon.Kind.CHECK, 20,
                error ? DANGER_FG : SUCCESS_FG)));
        JPanel iconWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        iconWrap.setOpaque(false);
        iconWrap.add(iconBox);

        JPanel textCol = new JPanel();
        textCol.setOpaque(false);
        textCol.setLayout(new BoxLayout(textCol, BoxLayout.Y_AXIS));
        JLabel t = new JLabel(title);
        t.setFont(font(Font.BOLD, 15));
        t.setForeground(TEXT);
        JTextArea msg = messageArea(message);
        textCol.add(t);
        textCol.add(Box.createVerticalStrut(6));
        textCol.add(msg);

        body.add(iconWrap, BorderLayout.WEST);
        body.add(textCol, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        footer.setOpaque(false);
        ActionButton ok = new ActionButton("Tutup", ButtonVariant.PRIMARY);
        ok.addActionListener(e -> d.dispose());
        footer.add(ok);

        root.add(body, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);
        d.setContentPane(root);
        d.getRootPane().setDefaultButton(ok);
        bindEscape(d);
        d.pack();
        d.setLocationRelativeTo(parent);
        d.setVisible(true);
    }

    public static boolean showConfirm(Component parent, String title, String message, String confirmLabel,
            boolean danger) {
        final boolean[] accepted = { false };
        JDialog d = createModal(parent, title, 450);
        JPanel root = dialogSurface();
        root.setLayout(new BorderLayout(0, 18));

        JPanel body = new JPanel(new BorderLayout(14, 0));
        body.setOpaque(false);
        RoundedPanel iconBox = new RoundedPanel(10, danger ? WARNING_BG : PRIMARY_SOFT,
                danger ? WARNING_BORDER : PRIMARY_BORDER);
        iconBox.setLayout(new GridBagLayout());
        iconBox.setPreferredSize(new Dimension(42, 42));
        iconBox.add(new JLabel(new VectorIcon(danger ? VectorIcon.Kind.ALERT : VectorIcon.Kind.INFO, 20,
                danger ? WARNING_FG : PRIMARY)));
        JPanel iconWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        iconWrap.setOpaque(false);
        iconWrap.add(iconBox);

        JPanel textCol = new JPanel();
        textCol.setOpaque(false);
        textCol.setLayout(new BoxLayout(textCol, BoxLayout.Y_AXIS));
        JLabel t = new JLabel(title);
        t.setFont(font(Font.BOLD, 15));
        t.setForeground(TEXT);
        JTextArea msg = messageArea(message);
        textCol.add(t);
        textCol.add(Box.createVerticalStrut(6));
        textCol.add(msg);

        body.add(iconWrap, BorderLayout.WEST);
        body.add(textCol, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        footer.setOpaque(false);
        ActionButton cancel = new ActionButton("Batal", ButtonVariant.SECONDARY);
        cancel.addActionListener(e -> d.dispose());
        ActionButton confirm = new ActionButton(confirmLabel, danger ? ButtonVariant.DANGER : ButtonVariant.PRIMARY);
        confirm.addActionListener(e -> {
            accepted[0] = true;
            d.dispose();
        });
        footer.add(cancel);
        footer.add(confirm);

        root.add(body, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);
        d.setContentPane(root);
        d.getRootPane().setDefaultButton(confirm);
        bindEscape(d);
        d.pack();
        d.setLocationRelativeTo(parent);
        d.setVisible(true);
        return accepted[0];
    }

    public static void showAlertPopup(Component parent, String title, String message, String level) {
        JDialog d = createModal(parent, title, 480);
        BadgeColors bc = badgeForStatus(level);
        RoundedPanel root = new RoundedPanel(12, SURFACE, BORDER);
        root.setLeftAccent(bc.fg(), 5);
        root.setBorder(new EmptyBorder(20, 24, 18, 22));
        root.setLayout(new BorderLayout(0, 14));

        JPanel head = new JPanel(new BorderLayout(10, 0));
        head.setOpaque(false);
        JPanel titleLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        titleLeft.setOpaque(false);
        titleLeft.add(new JLabel(new VectorIcon(VectorIcon.Kind.BELL, 18, bc.fg())));
        JLabel t = new JLabel(title);
        t.setFont(font(Font.BOLD, 15));
        t.setForeground(TEXT);
        titleLeft.add(t);
        head.add(titleLeft, BorderLayout.WEST);
        if (level != null && !level.isBlank()) {
            head.add(new BadgeLabel(level, bc), BorderLayout.EAST);
        }

        JTextArea msg = messageArea(message);
        msg.setFont(font(Font.PLAIN, 13));
        msg.setForeground(TEXT);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        footer.setOpaque(false);
        ActionButton ok = new ActionButton("Saya Mengerti", ButtonVariant.PRIMARY);
        ok.addActionListener(e -> d.dispose());
        footer.add(ok);

        root.add(head, BorderLayout.NORTH);
        root.add(msg, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);
        d.setContentPane(root);
        d.getRootPane().setDefaultButton(ok);
        bindEscape(d);
        d.pack();
        d.setLocationRelativeTo(parent);
        d.setVisible(true);
    }

    public static String showStatusPicker(Component parent, String reportId, String currentStatus) {
        final String[] selected = { null };
        final String[] current = { currentStatus == null ? "MENUNGGU" : currentStatus };
        String[] statuses = { "MENUNGGU", "DIVERIFIKASI", "SEDANG_DITANGANI", "SELESAI", "DITOLAK" };

        JDialog d = createModal(parent, "Perbarui Status Laporan", 430);
        JPanel root = dialogSurface();
        root.setLayout(new BorderLayout(0, 16));

        JPanel head = new JPanel();
        head.setOpaque(false);
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        JLabel t = new JLabel("Perbarui Status " + reportId);
        t.setFont(font(Font.BOLD, 16));
        t.setForeground(TEXT);
        JLabel sub = new JLabel("Pilih status penanganan terbaru untuk laporan ini.");
        sub.setFont(font(Font.PLAIN, 12));
        sub.setForeground(MUTED);
        head.add(t);
        head.add(Box.createVerticalStrut(4));
        head.add(sub);

        JPanel options = new JPanel();
        options.setOpaque(false);
        options.setLayout(new BoxLayout(options, BoxLayout.Y_AXIS));

        RoundedPanel[] rows = new RoundedPanel[statuses.length];
        for (int i = 0; i < statuses.length; i++) {
            String st = statuses[i];
            BadgeColors bc = badgeForStatus(st);
            RoundedPanel row = new RoundedPanel(8, SURFACE, BORDER);
            row.setLayout(new BorderLayout(10, 0));
            row.setBorder(new EmptyBorder(10, 12, 10, 12));
            row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));

            BadgeLabel pill = new BadgeLabel(formatStatusLabel(st), bc);
            JLabel code = new JLabel(st);
            code.setFont(mono(Font.PLAIN, 11));
            code.setForeground(MUTED);

            row.add(pill, BorderLayout.WEST);
            row.add(code, BorderLayout.EAST);
            rows[i] = row;

            row.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    current[0] = st;
                    refreshStatusRows(rows, statuses, current[0]);
                }
            });
            options.add(row);
            if (i < statuses.length - 1)
                options.add(Box.createVerticalStrut(8));
        }
        refreshStatusRows(rows, statuses, current[0]);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        footer.setOpaque(false);
        ActionButton cancel = new ActionButton("Batal", ButtonVariant.SECONDARY);
        cancel.addActionListener(e -> d.dispose());
        ActionButton save = new ActionButton("Simpan Perubahan", ButtonVariant.PRIMARY);
        save.addActionListener(e -> {
            selected[0] = current[0];
            d.dispose();
        });
        footer.add(cancel);
        footer.add(save);

        root.add(head, BorderLayout.NORTH);
        root.add(options, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);
        d.setContentPane(root);
        d.getRootPane().setDefaultButton(save);
        bindEscape(d);
        d.pack();
        d.setLocationRelativeTo(parent);
        d.setVisible(true);
        return selected[0];
    }

    private static void refreshStatusRows(RoundedPanel[] rows, String[] statuses, String active) {
        for (int i = 0; i < rows.length; i++) {
            boolean isSel = statuses[i].equals(active);
            rows[i].setColors(isSel ? PRIMARY_SOFT : SURFACE, isSel ? PRIMARY : BORDER);
        }
    }

    private static JDialog createModal(Component parent, String title, int width) {
        Window owner = parent instanceof Window ? (Window) parent : SwingUtilities.getWindowAncestor(parent);
        JDialog d = new JDialog(owner, title, Dialog.ModalityType.APPLICATION_MODAL);
        d.setResizable(false);
        d.setMinimumSize(new Dimension(width, 100));
        return d;
    }

    private static JPanel dialogSurface() {
        JPanel p = new JPanel();
        p.setBackground(SURFACE);
        p.setBorder(new EmptyBorder(22, 24, 18, 24));
        return p;
    }

    private static JTextArea messageArea(String message) {
        JTextArea area = new JTextArea(message);
        area.setEditable(false);
        area.setOpaque(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(font(Font.PLAIN, 13));
        area.setForeground(TEXT_SECONDARY);
        area.setBorder(null);
        area.setColumns(32);
        return area;
    }

    private static void bindEscape(JDialog d) {
        d.getRootPane().registerKeyboardAction(e -> d.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
    }
}
