package org.example;
import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.prefs.Preferences;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame window = new JFrame("Simon Says");
            window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            window.setResizable(false);
            window.add(new GamePanel());
            window.pack();
            window.setLocationRelativeTo(null);
            window.setVisible(true);
        });
    }
}

class GamePanel extends JPanel {
    private static final int START_SCREEN = 0;
    private static final int SHOW_SEQUENCE = 1;
    private static final int YOUR_TURN = 2;
    private static final int GAME_OVER = 3;

    private static final String[] ACTIONS =
            {"W", "S", "A", "D", "SPACE"};

    private static final Color[] COLORS = {
            new Color(67, 160, 255),
            new Color(255, 91, 91),
            new Color(91, 210, 139),
            new Color(255, 190, 75),
            new Color(180, 120, 255)
    };

    private static final String[] LABELS = {
            "UP (W)", "DOWN (S)", "LEFT (A)",
            "RIGHT (D)", "SPACE"
    };

    private final List<Integer> sequence = new ArrayList<>();
    private final Random random =
            new Random();

    private final Preferences preferences =
            Preferences.userNodeForPackage(GamePanel.class);

    private final Timer actionTimer;
    private final Timer flashTimer;


    private final boolean[] held = new boolean[ACTIONS.length];
    private int pressedAction = -1;
    private int state = START_SCREEN;
    private int lives = 3;
    private int round = 1;
    private int score = 0;
    private int bestScore = 0;

    private int sequenceIndex = 0;
    private int playerIndex = 0;
    private int activeAction = -1;

    private int animationSpeed = 520;
    private int pauseLength = 260;

    private String message = "PRESS ENTER TO START";

    GamePanel() {
        setPreferredSize(new Dimension(850, 620));
        setBackground(new Color(15, 19, 34));
        setFocusable(true);

        bestScore = preferences.getInt("bestScore", 0);
        actionTimer = new Timer(500, e -> advanceSequence());
        actionTimer.setRepeats(false);

        flashTimer = new Timer(160, e -> {
            pressedAction = -1;
            repaint();
        });
        flashTimer.setRepeats(false);

        setupKeys();
    }

    private void setupKeys() {
        bindKey("W", 0);
        bindKey("UP", 0);
        bindKey("S", 1);
        bindKey("DOWN", 1);
        bindKey("A", 2);
        bindKey("LEFT", 2);
        bindKey("D", 3);
        bindKey("RIGHT", 3);
        bindKey("SPACE", 4);

        getInputMap(WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("ENTER"), "enter");

        getActionMap().put("enter", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (state == START_SCREEN || state == GAME_OVER) {
                    startGame();
                }
            }
        });
    }

    private void bindKey(String key, int action) {
        String pressName = "press-" + key;
        String releaseName = "release-" + key;

        InputMap inputs = getInputMap(WHEN_IN_FOCUSED_WINDOW);
        inputs.put(KeyStroke.getKeyStroke("pressed " + key), pressName);
        inputs.put(KeyStroke.getKeyStroke("released " + key), releaseName);

        getActionMap().put(pressName, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (held[action]) {
                    return;
                }
                held[action] = true;

                if (state == YOUR_TURN) {
                    pressedAction = action;
                    flashTimer.restart();
                    acceptPlayerAction(action);
                }
            }
        });

        getActionMap().put(releaseName, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                held[action] = false;
            }
        });
    }

    private void updateSpeed() {
        animationSpeed = Math.max(180, 520 - (round - 1) * 35);
        pauseLength = Math.max(70, 260 - (round - 1) * 18);
    }

    private void startGame() {
        actionTimer.stop();

        sequence.clear();

        lives = 3;
        round = 1;
        score = 0;

        playerIndex = 0;
        activeAction = -1;

        addNextAction();
        beginShowingSequence();
    }

    private void addNextAction() {
        sequence.add(random.nextInt(ACTIONS.length));
    }

    private void beginShowingSequence() {
        state = SHOW_SEQUENCE;

        playerIndex = 0;
        sequenceIndex = 0;
        activeAction = -1;

        message = "WATCH THE SEQUENCE";

        updateSpeed();

        repaint();

        actionTimer.setInitialDelay(450);
        actionTimer.setDelay(450);
        actionTimer.start();
    }

    private void advanceSequence() {
        if (state != SHOW_SEQUENCE) {
            return;
        }

        if (activeAction == -1) {

            if (sequenceIndex >= sequence.size()) {
                beginPlayerTurn();
                return;
            }

            activeAction = sequence.get(sequenceIndex);
            repaint();

            actionTimer.setInitialDelay(animationSpeed);
            actionTimer.setDelay(animationSpeed);
            actionTimer.start();

        } else {

            activeAction = -1;
            sequenceIndex++;

            if (sequenceIndex >= sequence.size()) {
                beginPlayerTurn();
                return;
            }

            repaint();

            actionTimer.setInitialDelay(pauseLength);
            actionTimer.setDelay(pauseLength);
            actionTimer.start();
        }
    }

    private void beginPlayerTurn() {
        state = YOUR_TURN;
        playerIndex = 0;
        message = "YOUR TURN - REPEAT THE SEQUENCE";
        repaint();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        Window window = SwingUtilities.getWindowAncestor(this);
        if (window != null) {
            window.addWindowFocusListener(new java.awt.event.WindowAdapter() {
                @Override
                public void windowLostFocus(java.awt.event.WindowEvent e) {
                    java.util.Arrays.fill(held, false);
                }
            });
        }
    }

    private void acceptPlayerAction(int action) {
        if (state != YOUR_TURN) {
            return;
        }

        if (sequence.get(playerIndex) == action) {

            playerIndex++;

            if (playerIndex == sequence.size()) {

                score += sequence.size() * 10;
                score += round * 10;

                if (score > bestScore) {
                    bestScore = score;
                    preferences.putInt("bestScore", bestScore);
                }

                round++;
                addNextAction();
                updateSpeed();

                message = "CORRECT! GET READY...";

                state = SHOW_SEQUENCE;
                activeAction = -1;
                sequenceIndex = 0;

                repaint();

                actionTimer.setInitialDelay(700);
                actionTimer.setDelay(700);
                actionTimer.start();

            } else {
                message = "GOOD! KEEP GOING";
            }

        } else {

            lives--;

            if (lives <= 0) {

                state = GAME_OVER;
                message = "GAME OVER";

            } else {
                state = SHOW_SEQUENCE;

                activeAction = -1;
                playerIndex = 0;
                sequenceIndex = 0;

                message = "NOT QUITE! WATCH AGAIN";

                actionTimer.setInitialDelay(900);
                actionTimer.setDelay(900);
                actionTimer.start();
            }
        }

        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);

        Graphics2D g = (Graphics2D) graphics.create();

        g.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON
        );
        drawTopBar(g);
        drawTitle(g);
        drawControls(g);
        drawMessage(g);


        if (state == START_SCREEN) {
            drawStartScreen(g);
        }

        if (state == GAME_OVER) {
            drawGameOver(g);
        }

        g.dispose();
    }

    private void drawTopBar(Graphics2D g) {
        g.setColor(new Color(25, 31, 52));
        g.fillRoundRect(25, 20, 800, 65, 18, 18);

        g.setFont(new Font("SansSerif", Font.BOLD, 23));
        g.setColor(new Color(255, 105, 125));

        String hearts =
                "♥ ".repeat(lives) + "♡ ".repeat(3 - lives);

        g.drawString(hearts, 45, 61);

        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 17));

        g.drawString("ROUND " + round, 300, 58);
        g.drawString("SCORE " + score, 445, 58);
        g.drawString("BEST " + bestScore, 625, 58);
    }

    private void drawTitle(Graphics2D g) {
        g.setFont(new Font("SansSerif", Font.BOLD, 38));
        g.setColor(new Color(238, 242, 255));

        drawCentered(g, "SIMON SAYS", 135);

        g.setFont(new Font("SansSerif", Font.PLAIN, 14));
        g.setColor(new Color(151, 164, 194));

        drawCentered(
                g,
                "MEMORIZE THE PATTERN. REPEAT IT. SURVIVE.",
                160
        );
    }

    private void drawControls(Graphics2D g) {



        int[][] positions = {
                {345, 185},
                {345, 385},
                {210, 285},
                {480, 285},
                {345, 285}
        };

        int[] sizes = {125, 125, 125, 125, 125};

        for (int i = 0; i < positions.length; i++) {

            boolean lit = activeAction == i || pressedAction == i;
            Color base = COLORS[i];

            g.setColor(
                    lit ? Color.WHITE :
                            new Color(
                                    base.getRed(),
                                    base.getGreen(),
                                    base.getBlue(),
                                    190
                            )
            );

            g.fillRoundRect(
                    positions[i][0],
                    positions[i][1],
                    sizes[i],
                    90,
                    22,
                    22
            );

            g.setColor(new Color(15, 19, 34));

            g.setFont(new Font(
                    "SansSerif",
                    Font.BOLD,
                    i == 4 ? 16 : 19
            ));

            drawCenteredAt(
                    g,
                    LABELS[i],
                    positions[i][0] + 62,
                    positions[i][1] + 53
            );

            if (lit) {
                g.setColor(new Color(255, 255, 255, 90));
                g.setStroke(new BasicStroke(5));

                g.drawRoundRect(
                        positions[i][0] - 2,
                        positions[i][1] - 2,
                        129,
                        94,
                        24,
                        24
                );
            }
        }
    }

    private void drawMessage(Graphics2D g) {
        g.setFont(new Font("SansSerif", Font.BOLD, 18));
        g.setColor(new Color(222, 229, 248));

        drawCentered(g, message, 510);

        if (state == YOUR_TURN) {

            g.setFont(new Font("SansSerif", Font.PLAIN, 14));
            g.setColor(new Color(151, 164, 194));

            drawCentered(
                    g,
                    "INPUT " + playerIndex + " / " + sequence.size(),
                    540
            );
        }
    }

    private void drawStartScreen(Graphics2D g) {
        g.setColor(new Color(10, 14, 27, 225));
        g.fillRoundRect(190, 190, 470, 270, 25, 25);

        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 25));

        drawCentered(g, "READY TO PLAY?", 270);

        g.setFont(new Font("SansSerif", Font.PLAIN, 17));

        drawCentered(g, "Use W / S / A / D and SPACE", 320);
        drawCentered(
                g,
                "Watch each action, then repeat the pattern.",
                350
        );

        g.setColor(new Color(255, 205, 100));
        g.setFont(new Font("SansSerif", Font.BOLD, 19));

        drawCentered(g, "PRESS ENTER TO START", 410);
    }

    private void drawGameOver(Graphics2D g) {
        g.setColor(new Color(8, 11, 22, 235));
        g.fillRoundRect(190, 190, 470, 270, 25, 25);

        g.setColor(new Color(255, 105, 125));
        g.setFont(new Font("SansSerif", Font.BOLD, 38));

        drawCentered(g, "GAME OVER", 270);

        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 22));

        drawCentered(g, "FINAL SCORE: " + score, 325);

        g.setFont(new Font("SansSerif", Font.PLAIN, 17));

        drawCentered(g, "BEST SCORE: " + bestScore, 360);

        g.setColor(new Color(255, 205, 100));
        g.setFont(new Font("SansSerif", Font.BOLD, 19));

        drawCentered(g, "PRESS ENTER TO RESTART", 415);
    }

    private void drawCentered(Graphics2D g, String text, int y) {
        FontMetrics fm = g.getFontMetrics();

        g.drawString(
                text,
                (getWidth() - fm.stringWidth(text)) / 2,
                y
        );
    }

    private void drawCenteredAt(
            Graphics2D g,
            String text,
            int centerX,
            int y
    ) {
        FontMetrics fm = g.getFontMetrics();

        g.drawString(
                text,
                centerX - fm.stringWidth(text) / 2,
                y
        );
    }
}