package io.github.textmacro.ui;

import io.github.textmacro.automation.AutomationEngine;
import io.github.textmacro.automation.MessageSender;
import io.github.textmacro.automation.ClipboardRobotSender;
import io.github.textmacro.automation.TypingSender;
import io.github.textmacro.config.SettingsStore;
import io.github.textmacro.model.AppSettings;
import io.github.textmacro.model.MacroEntry;
import io.github.textmacro.model.SendMode;
import io.github.textmacro.model.SendPlan;
import io.github.textmacro.model.SendingMode;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.WindowConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.text.AbstractDocument;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Toolkit;
import java.awt.datatransfer.DataFlavor;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

public final class MainFrame extends JFrame {
    private static final Color BACKGROUND = new Color(0xF4F5F7);
    private static final Color SURFACE = Color.WHITE;
    private static final Color BORDER = new Color(0xD7DBE0);
    private static final Color TEXT = new Color(0x1F2933);
    private static final Color MUTED = new Color(0x64707D);
    private static final Color PRIMARY = new Color(0x246BCE);
    private static final Color SUCCESS = new Color(0x18864B);
    private static final Color DANGER = new Color(0xC9362B);
    private static final Color WARNING = new Color(0xB26400);

    private final SettingsStore settingsStore;
    private final AppSettings settings;
    private final AutomationEngine engine;
    private final MessageSender sender;

    private UiLanguage language;
    private boolean hotkeysAvailable;
    private Runnable closeAction = this::dispose;
    private String pendingAutomationError;

    private final JLabel titleLabel = new JLabel();
    private final JLabel statusLabel = new JLabel("", SwingConstants.CENTER);
    private final JLabel hotkeyHintLabel = new JLabel();
    private final JButton settingsButton = new JButton();
    private final JButton antiSpamButton = new JButton();

    private final JToggleButton fixedModeButton = new JToggleButton();
    private final JToggleButton randomModeButton = new JToggleButton();
    private final java.awt.CardLayout contentLayout = new java.awt.CardLayout();
    private final JPanel contentCards = new JPanel(contentLayout);

    private final JLabel fixedTitleLabel = new JLabel();
    private final JLabel characterCountLabel = new JLabel();
    private final JTextArea fixedArea = new JTextArea();

    private final JLabel randomTitleLabel = new JLabel();
    private final JLabel randomSummaryLabel = new JLabel();
    private final JLabel randomRuleLabel = new JLabel();
    private final JButton addButton = new JButton();
    private final JButton deleteButton = new JButton();
    private final JButton pasteButton = new JButton();
    private final JButton importButton = new JButton();
    private final JButton exportButton = new JButton();
    private final RandomListTableModel tableModel;
    private final JTable randomTable;

    private final JLabel intervalLabel = new JLabel();
    private final JLabel millisecondsLabel = new JLabel();
    private final JLabel sentCountLabel = new JLabel();
    private final JCheckBox minimizeCheckBox = new JCheckBox();
    private final JSpinner intervalSpinner;
    private final JButton startButton = new JButton();
    private final JButton stopButton = new JButton();
    private final AtomicLong latestSentCount = new AtomicLong();
    private final Timer sentCountTimer;

    public MainFrame(SettingsStore settingsStore, AppSettings settings, AutomationEngine engine) {
        this(settingsStore, settings, engine, null);
    }

    public MainFrame(SettingsStore settingsStore, AppSettings settings, AutomationEngine engine, MessageSender sender) {
        super();
        this.settingsStore = Objects.requireNonNull(settingsStore, "settingsStore");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.engine = Objects.requireNonNull(engine, "engine");
        this.sender = sender;
        language = UiLanguage.fromCode(settings.uiLanguage());

        tableModel = new RandomListTableModel(
                settings.entries(),
                language,
                this::updateRandomSummary,
                this::showContentLimitStatus
        );
        randomTable = new JTable(tableModel);
        intervalSpinner = new JSpinner(new javax.swing.SpinnerNumberModel(
                settings.intervalMillis(),
                AppSettings.MIN_INTERVAL_MILLIS,
                AppSettings.MAX_INTERVAL_MILLIS,
                1L
        ));
        sentCountTimer = new Timer(100, event -> sentCountLabel.setText(
                I18n.text(language, "sent.count", latestSentCount.get())
        ));
        sentCountTimer.setCoalesce(true);

        buildWindow();
        bindActions();
        loadValues();
        applyLanguage();
        installEngineListener();
    }

    private void buildWindow() {
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(680, 500));
        setPreferredSize(new Dimension(760, 580));
        setLayout(new BorderLayout());
        getContentPane().setBackground(BACKGROUND);

        add(buildHeader(), BorderLayout.NORTH);
        add(buildContent(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);

        pack();
        setLocationRelativeTo(null);
        setIconImages(List.of());
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(0, 8));
        header.setBackground(SURFACE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER),
                BorderFactory.createEmptyBorder(10, 12, 9, 12)
        ));

        JPanel topRow = new JPanel(new BorderLayout(12, 0));
        topRow.setOpaque(false);
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 18f));
        titleLabel.setForeground(TEXT);
        topRow.add(titleLabel, BorderLayout.WEST);

        JPanel topActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        topActions.setOpaque(false);
        statusLabel.setOpaque(true);
        statusLabel.setPreferredSize(new Dimension(132, 28));
        statusLabel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(3, 10, 3, 10)
        ));
        styleCompactButton(settingsButton);
        styleCompactButton(antiSpamButton);
        topActions.add(statusLabel);
        topActions.add(antiSpamButton);
        topActions.add(settingsButton);
        topRow.add(topActions, BorderLayout.EAST);

        JPanel modeRow = new JPanel(new BorderLayout(12, 0));
        modeRow.setOpaque(false);
        JPanel modes = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        modes.setOpaque(false);
        ButtonGroup modeGroup = new ButtonGroup();
        modeGroup.add(fixedModeButton);
        modeGroup.add(randomModeButton);
        styleModeButton(fixedModeButton);
        styleModeButton(randomModeButton);
        modes.add(fixedModeButton);
        modes.add(randomModeButton);
        modeRow.add(modes, BorderLayout.WEST);

        hotkeyHintLabel.setForeground(MUTED);
        hotkeyHintLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        modeRow.add(hotkeyHintLabel, BorderLayout.EAST);

        header.add(topRow, BorderLayout.NORTH);
        header.add(modeRow, BorderLayout.SOUTH);
        return header;
    }

    private JPanel buildContent() {
        contentCards.setBackground(BACKGROUND);
        contentCards.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        contentCards.add(buildFixedPanel(), SendMode.FIXED.name());
        contentCards.add(buildRandomPanel(), SendMode.RANDOM.name());
        return contentCards;
    }

    private JPanel buildFixedPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBackground(BACKGROUND);

        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        styleSectionTitle(fixedTitleLabel);
        characterCountLabel.setForeground(MUTED);
        heading.add(fixedTitleLabel, BorderLayout.WEST);
        heading.add(characterCountLabel, BorderLayout.EAST);

        fixedArea.setLineWrap(true);
        fixedArea.setWrapStyleWord(true);
        fixedArea.setFont(fixedArea.getFont().deriveFont(14f));
        fixedArea.setMargin(new Insets(10, 10, 10, 10));
        ((AbstractDocument) fixedArea.getDocument()).setDocumentFilter(
                new LengthDocumentFilter(
                        AppSettings.MAX_FIXED_TEXT_CHARS,
                        this::showContentLimitStatus
                )
        );
        JScrollPane scrollPane = new JScrollPane(fixedArea);
        scrollPane.setBorder(BorderFactory.createLineBorder(BORDER));

        panel.add(heading, BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildRandomPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBackground(BACKGROUND);

        JPanel header = new JPanel(new BorderLayout(8, 6));
        header.setOpaque(false);
        styleSectionTitle(randomTitleLabel);
        header.add(randomTitleLabel, BorderLayout.WEST);

        JPanel tools = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        tools.setOpaque(false);
        styleToolbarButton(addButton);
        styleToolbarButton(deleteButton);
        styleToolbarButton(pasteButton);
        styleToolbarButton(importButton);
        styleToolbarButton(exportButton);
        tools.add(addButton);
        tools.add(deleteButton);
        tools.add(pasteButton);
        tools.add(importButton);
        tools.add(exportButton);
        header.add(tools, BorderLayout.EAST);

        JPanel summary = new JPanel(new BorderLayout());
        summary.setOpaque(false);
        randomSummaryLabel.setForeground(MUTED);
        randomRuleLabel.setForeground(MUTED);
        summary.add(randomSummaryLabel, BorderLayout.WEST);
        summary.add(randomRuleLabel, BorderLayout.EAST);
        header.add(summary, BorderLayout.SOUTH);

        randomTable.setRowHeight(30);
        randomTable.setShowVerticalLines(false);
        randomTable.setGridColor(BORDER);
        randomTable.setFillsViewportHeight(true);
        randomTable.setSelectionBackground(new Color(0xDCE9FA));
        randomTable.setSelectionForeground(TEXT);
        configureTableColumns();

        JScrollPane scrollPane = new JScrollPane(randomTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(BORDER));
        scrollPane.getViewport().setBackground(SURFACE);

        panel.add(header, BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new GridBagLayout());
        footer.setBackground(SURFACE);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)
        ));

        JPanel options = new JPanel();
        options.setOpaque(false);
        options.setLayout(new BoxLayout(options, BoxLayout.Y_AXIS));

        JPanel intervalRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        intervalRow.setOpaque(false);
        intervalLabel.setForeground(TEXT);
        intervalSpinner.setPreferredSize(new Dimension(118, 32));
        intervalSpinner.setEditor(new JSpinner.NumberEditor(intervalSpinner, "#"));
        intervalRow.add(intervalLabel);
        intervalRow.add(intervalSpinner);
        intervalRow.add(millisecondsLabel);
        options.add(intervalRow);
        options.add(Box.createVerticalStrut(5));
        minimizeCheckBox.setOpaque(false);
        minimizeCheckBox.setForeground(MUTED);
        minimizeCheckBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        options.add(minimizeCheckBox);

        sentCountLabel.setForeground(MUTED);
        sentCountLabel.setHorizontalAlignment(SwingConstants.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        stylePrimaryButton(startButton, PRIMARY);
        stylePrimaryButton(stopButton, DANGER);
        actions.add(stopButton);
        actions.add(startButton);

        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.weightx = 1.0;
        constraints.anchor = GridBagConstraints.WEST;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        footer.add(options, constraints);

        constraints.gridx = 1;
        constraints.weightx = 0.4;
        constraints.anchor = GridBagConstraints.CENTER;
        constraints.insets = new Insets(0, 12, 0, 12);
        footer.add(sentCountLabel, constraints);

        constraints.gridx = 2;
        constraints.weightx = 0.0;
        constraints.anchor = GridBagConstraints.EAST;
        constraints.insets = new Insets(0, 0, 0, 0);
        footer.add(actions, constraints);
        return footer;
    }

    private void bindActions() {
        fixedModeButton.addActionListener(event -> showMode(SendMode.FIXED));
        randomModeButton.addActionListener(event -> showMode(SendMode.RANDOM));

        fixedArea.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                updateCharacterCount();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                updateCharacterCount();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                updateCharacterCount();
            }
        });

        addButton.addActionListener(event -> addEntry());
        deleteButton.addActionListener(event -> deleteSelectedEntries());
        pasteButton.addActionListener(event -> pasteLines());
        importButton.addActionListener(event -> importList());
        exportButton.addActionListener(event -> exportList());
        settingsButton.addActionListener(event -> showSettingsDialog());
        antiSpamButton.addActionListener(event -> showAntiSpamDialog(null));

        startButton.addActionListener(event -> startFromButton());
        stopButton.addActionListener(event -> engine.stop());

        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent event) {
                sentCountTimer.stop();
                collectSettings();
                saveSettings(false);
                closeAction.run();
            }
        });
    }

    private void loadValues() {
        fixedArea.setText(settings.fixedText());
        intervalSpinner.setValue(settings.intervalMillis());
        minimizeCheckBox.setSelected(settings.minimizeOnStart());
        if (settings.mode() == SendMode.RANDOM) {
            randomModeButton.setSelected(true);
            showMode(SendMode.RANDOM);
        } else {
            fixedModeButton.setSelected(true);
            showMode(SendMode.FIXED);
        }
        stopButton.setEnabled(false);
        updateCharacterCount();
        updateRandomSummary();
    }

    private void installEngineListener() {
        engine.setListener(new AutomationEngine.Listener() {
            @Override
            public void onStateChanged(AutomationEngine.State state) {
                runOnEdt(() -> applyEngineState(state));
            }

            @Override
            public void onCountdown(int secondsRemaining) {
                runOnEdt(() -> showStatus(
                        I18n.text(language, "status.countdown", secondsRemaining),
                        PRIMARY,
                        new Color(0xE8F1FC)
                ));
            }

            @Override
            public void onMessageSent(long sentCount, String text) {
                latestSentCount.lazySet(sentCount);
            }

            @Override
            public void onError(Throwable error) {
                runOnEdt(() -> pendingAutomationError = I18n.text(
                        language,
                        "error.automation",
                        readableMessage(error)
                ));
            }
        });
    }

    public void requestStartFromHotkey() {
        runOnEdt(() -> {
            SendPlan plan = createPlan(false);
            if (plan == null) {
                Toolkit.getDefaultToolkit().beep();
                return;
            }
            saveSettings(false);
            int countdown = isActive() ? 3 : 0;
            if (countdown > 0 && minimizeCheckBox.isSelected()) {
                setState(Frame.ICONIFIED);
            }
            engine.start(plan, countdown);
        });
    }

    public void requestStopFromHotkey() {
        engine.stop();
    }

    public void setHotkeysAvailable(boolean available) {
        runOnEdt(() -> {
            hotkeysAvailable = available;
            hotkeyHintLabel.setForeground(available ? MUTED : WARNING);
            hotkeyHintLabel.setToolTipText(available
                    ? I18n.text(language, "settings.hotkeys.available")
                    : I18n.text(language, "settings.hotkeys.unavailable"));
        });
    }

    public void setCloseAction(Runnable closeAction) {
        this.closeAction = Objects.requireNonNull(closeAction, "closeAction");
    }

    public AppSettings getCurrentSettings() {
        collectSettings();
        return settings;
    }

    private void startFromButton() {
        SendPlan plan = createPlan(true);
        if (plan == null || !confirmStart()) {
            return;
        }
        saveSettings(false);
        if (minimizeCheckBox.isSelected()) {
            setState(Frame.ICONIFIED);
        }
        engine.start(plan, 3);
    }

    private SendPlan createPlan(boolean showDialog) {
        collectSettings();
        try {
            return SendPlan.from(settings);
        } catch (IllegalArgumentException exception) {
            String key = "random.tooFew".equals(exception.getMessage())
                    ? "validation.random"
                    : "validation.fixed";
            String message = I18n.text(language, key);
            showStatus(message, DANGER, new Color(0xFDEDEC));
            statusLabel.setToolTipText(message);
            if (showDialog) {
                JOptionPane.showMessageDialog(
                        this,
                        message,
                        I18n.text(language, "error.title"),
                        JOptionPane.WARNING_MESSAGE
                );
            }
            return null;
        }
    }

    private boolean confirmStart() {
        if (!settings.showStartWarning()) {
            return true;
        }

        JPanel panel = new JPanel(new BorderLayout(0, 10));
        JTextArea message = new JTextArea(I18n.text(language, "confirm.message"));
        message.setEditable(false);
        message.setOpaque(false);
        message.setLineWrap(true);
        message.setWrapStyleWord(true);
        message.setColumns(42);
        message.setRows(3);
        JCheckBox dontShowAgain = new JCheckBox(I18n.text(language, "confirm.dontShow"));
        panel.add(message, BorderLayout.CENTER);
        panel.add(dontShowAgain, BorderLayout.SOUTH);

        int result = JOptionPane.showConfirmDialog(
                this,
                panel,
                I18n.text(language, "confirm.title"),
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (result == JOptionPane.OK_OPTION && dontShowAgain.isSelected()) {
            settings.setShowStartWarning(false);
        }
        return result == JOptionPane.OK_OPTION;
    }

    private void applyEngineState(AutomationEngine.State state) {
        boolean active = state != AutomationEngine.State.STOPPED;
        setEditingEnabled(!active);
        startButton.setEnabled(!active);
        stopButton.setEnabled(active);

        if (state == AutomationEngine.State.STOPPED) {
            sentCountTimer.stop();
            latestSentCount.set(engine.sentCount());
            sentCountLabel.setText(I18n.text(language, "sent.count", latestSentCount.get()));
            if (pendingAutomationError != null) {
                showStatus(I18n.text(language, "status.error"), DANGER, new Color(0xFDEDEC));
                statusLabel.setToolTipText(pendingAutomationError);
                Toolkit.getDefaultToolkit().beep();
                pendingAutomationError = null;
            } else {
                showStatus(I18n.text(language, "status.stopped"), MUTED, new Color(0xEEF0F2));
            }
        } else if (state == AutomationEngine.State.RUNNING) {
            latestSentCount.set(engine.sentCount());
            sentCountLabel.setText(I18n.text(language, "sent.count", latestSentCount.get()));
            if (!sentCountTimer.isRunning()) {
                sentCountTimer.start();
            }
            showStatus(I18n.text(language, "status.running"), SUCCESS, new Color(0xE7F4EC));
        } else {
            sentCountTimer.stop();
            latestSentCount.set(0L);
            sentCountLabel.setText(I18n.text(language, "sent.count", 0));
        }
    }

    private void setEditingEnabled(boolean enabled) {
        fixedModeButton.setEnabled(enabled);
        randomModeButton.setEnabled(enabled);
        fixedArea.setEnabled(enabled);
        randomTable.setEnabled(enabled);
        addButton.setEnabled(enabled);
        deleteButton.setEnabled(enabled);
        pasteButton.setEnabled(enabled);
        importButton.setEnabled(enabled);
        exportButton.setEnabled(enabled);
        intervalSpinner.setEnabled(enabled);
        minimizeCheckBox.setEnabled(enabled);
        settingsButton.setEnabled(enabled);
        antiSpamButton.setEnabled(enabled);
    }

    private void collectSettings() {
        if (randomTable.isEditing()) {
            randomTable.getCellEditor().stopCellEditing();
        }
        settings.setMode(randomModeButton.isSelected() ? SendMode.RANDOM : SendMode.FIXED);
        settings.setFixedText(fixedArea.getText());
        settings.setEntries(tableModel.entries());
        settings.setIntervalMillis(((Number) intervalSpinner.getValue()).longValue());
        settings.setMinimizeOnStart(minimizeCheckBox.isSelected());
        settings.setUiLanguage(language.code());
    }

    private void saveSettings(boolean showError) {
        collectSettings();
        try {
            settingsStore.save(settings);
        } catch (IOException exception) {
            if (showError) {
                showError(I18n.text(language, "error.save", readableMessage(exception)));
            }
        }
    }

    private void showMode(SendMode mode) {
        contentLayout.show(contentCards, mode.name());
        if (mode == SendMode.FIXED) {
            fixedModeButton.setSelected(true);
        } else {
            randomModeButton.setSelected(true);
        }
    }

    private void addEntry() {
        JTextField field = new JTextField();
        field.setPreferredSize(new Dimension(420, 32));
        int result = JOptionPane.showConfirmDialog(
                this,
                field,
                I18n.text(language, "add.title"),
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );
        if (result == JOptionPane.OK_OPTION) {
            RandomListTableModel.AddResult addResult = tableModel.add(field.getText());
            if (addResult.added() > 0) {
                int row = tableModel.getRowCount() - 1;
                randomTable.setRowSelectionInterval(row, row);
                randomTable.scrollRectToVisible(randomTable.getCellRect(row, 0, true));
            }
        }
    }

    private void deleteSelectedEntries() {
        int[] selectedRows = randomTable.getSelectedRows();
        if (selectedRows.length == 0) {
            return;
        }
        int result = JOptionPane.showConfirmDialog(
                this,
                I18n.text(language, "delete.confirm", selectedRows.length),
                I18n.text(language, "delete.title"),
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (result == JOptionPane.OK_OPTION) {
            tableModel.removeRows(selectedRows);
        }
    }

    private void pasteLines() {
        try {
            Object data = Toolkit.getDefaultToolkit()
                    .getSystemClipboard()
                    .getData(DataFlavor.stringFlavor);
            RandomListTableModel.AddResult result =
                    tableModel.addMultilineText(String.valueOf(data));
            if (result.added() == 0 && !result.limitReached()) {
                showTransientStatus(I18n.text(language, "paste.empty"));
            } else if (result.added() > 0 && !result.limitReached()) {
                showTransientStatus(I18n.text(language, "import.done", result.added()));
            }
        } catch (Exception exception) {
            showError(I18n.text(language, "error.readClipboard"));
        }
    }

    private void importList() {
        JFileChooser chooser = createTextFileChooser(I18n.text(language, "import.title"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path path = chooser.getSelectedFile().toPath();
        try {
            if (Files.size(path) > AppSettings.MAX_IMPORT_FILE_BYTES) {
                showError(I18n.text(language, "file.tooLarge"));
                return;
            }
            try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                RandomListTableModel.AddResult result = tableModel.addFromReader(reader);
                if (!result.limitReached()) {
                    showTransientStatus(I18n.text(language, "import.done", result.added()));
                }
            }
        } catch (IOException exception) {
            showError(I18n.text(language, "error.import", readableMessage(exception)));
        }
    }

    private void exportList() {
        JFileChooser chooser = createTextFileChooser(I18n.text(language, "export.title"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        Path path = chooser.getSelectedFile().toPath();
        if (!path.getFileName().toString().toLowerCase().endsWith(".txt")) {
            path = path.resolveSibling(path.getFileName() + ".txt");
        }
        List<String> lines = tableModel.entries().stream()
                .map(MacroEntry::text)
                .filter(text -> !text.isBlank())
                .collect(Collectors.toList());
        try {
            Files.write(
                    path,
                    lines,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING
            );
            showTransientStatus(I18n.text(language, "export.done", lines.size()));
        } catch (IOException exception) {
            showError(I18n.text(language, "error.export", readableMessage(exception)));
        }
    }

    private JFileChooser createTextFileChooser(String title) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle(title);
        chooser.setAcceptAllFileFilterUsed(false);
        chooser.setFileFilter(new FileNameExtensionFilter(I18n.text(language, "file.filter"), "txt"));
        chooser.setSelectedFile(new File("messages.txt"));
        return chooser;
    }

    private void showSettingsDialog() {
        JDialog dialog = new JDialog(this, true);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        dialog.setResizable(false);

        JPanel content = new JPanel(new GridBagLayout());
        content.setBorder(BorderFactory.createEmptyBorder(16, 16, 12, 16));
        content.setBackground(SURFACE);

        JLabel languageLabel = new JLabel();
        JComboBox<UiLanguage> languageBox = new JComboBox<>(UiLanguage.values());
        languageBox.setSelectedItem(language);
        JCheckBox restoreClipboardBox = new JCheckBox();
        restoreClipboardBox.setOpaque(false);
        restoreClipboardBox.setSelected(settings.restoreClipboard());
        JLabel hotkeysTitle = new JLabel();
        JLabel hotkeysValue = new JLabel();

        // 反反刷屏器设置
        JButton antiSpamButton = new JButton();

        // 发送方式设置
        JLabel sendingModeLabel = new JLabel();
        JComboBox<SendingMode> sendingModeBox = new JComboBox<>(SendingMode.values());
        sendingModeBox.setSelectedItem(settings.sendingMode());

        JButton closeButton = new JButton();

        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.anchor = GridBagConstraints.WEST;
        constraints.insets = new Insets(5, 0, 8, 16);
        content.add(languageLabel, constraints);

        constraints.gridx = 1;
        constraints.weightx = 1.0;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(5, 0, 8, 0);
        content.add(languageBox, constraints);

        constraints.gridx = 0;
        constraints.gridy = 1;
        constraints.gridwidth = 2;
        constraints.insets = new Insets(8, 0, 8, 0);
        content.add(restoreClipboardBox, constraints);

        constraints.gridy = 2;
        constraints.gridwidth = 1;
        constraints.weightx = 0.0;
        constraints.fill = GridBagConstraints.NONE;
        constraints.insets = new Insets(8, 0, 8, 16);
        content.add(hotkeysTitle, constraints);

        constraints.gridx = 1;
        constraints.weightx = 1.0;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(8, 0, 8, 0);
        content.add(hotkeysValue, constraints);

        // 添加反反刷屏器按钮
        constraints.gridx = 0;
        constraints.gridy = 3;
        constraints.gridwidth = 2;
        constraints.weightx = 1.0;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(8, 0, 8, 0);
        styleCompactButton(antiSpamButton);
        antiSpamButton.setPreferredSize(new Dimension(200, 32));
        content.add(antiSpamButton, constraints);

        // 添加发送方式选项
        constraints.gridx = 0;
        constraints.gridy = 4;
        constraints.gridwidth = 1;
        constraints.weightx = 0.0;
        constraints.fill = GridBagConstraints.NONE;
        constraints.insets = new Insets(8, 0, 8, 16);
        content.add(sendingModeLabel, constraints);

        constraints.gridx = 1;
        constraints.weightx = 1.0;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(8, 0, 8, 0);
        content.add(sendingModeBox, constraints);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        buttons.setOpaque(false);
        styleCompactButton(closeButton);
        buttons.add(closeButton);
        constraints.gridx = 0;
        constraints.gridy = 5;
        constraints.gridwidth = 2;
        constraints.weightx = 1.0;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(18, 0, 0, 0);
        content.add(buttons, constraints);

        Runnable refreshDialogLanguage = () -> {
            dialog.setTitle(I18n.text(language, "settings.title"));
            languageLabel.setText(I18n.text(language, "settings.language"));
            restoreClipboardBox.setText(I18n.text(language, "settings.restoreClipboard"));
            hotkeysTitle.setText(I18n.text(language, "settings.hotkeys"));
            hotkeysValue.setText(I18n.text(
                    language,
                    hotkeysAvailable ? "settings.hotkeys.available" : "settings.hotkeys.unavailable"
            ));
            hotkeysValue.setForeground(hotkeysAvailable ? SUCCESS : WARNING);
            antiSpamButton.setText(I18n.text(language, "antispam.title") + "...");
            sendingModeLabel.setText(I18n.text(language, "sendingMode.title"));
            closeButton.setText(I18n.text(language, "close"));
        };

        languageBox.addActionListener(event -> {
            language = (UiLanguage) languageBox.getSelectedItem();
            settings.setUiLanguage(language.code());
            applyLanguage();
            refreshDialogLanguage.run();
        });
        restoreClipboardBox.addActionListener(event ->
                settings.setRestoreClipboard(restoreClipboardBox.isSelected()));
        sendingModeBox.addActionListener(event ->
                settings.setSendingMode((SendingMode) sendingModeBox.getSelectedItem()));
        antiSpamButton.addActionListener(event -> showAntiSpamDialog(dialog));
        closeButton.addActionListener(event -> {
            settings.setRestoreClipboard(restoreClipboardBox.isSelected());
            settings.setSendingMode((SendingMode) sendingModeBox.getSelectedItem());
            saveSettings(true);
            dialog.dispose();
        });

        refreshDialogLanguage.run();
        dialog.setContentPane(content);
        dialog.pack();
        dialog.setMinimumSize(new Dimension(430, dialog.getHeight()));
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void showAntiSpamDialog(JDialog parent) {
        JDialog dialog = new JDialog(parent, true);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        dialog.setResizable(false);

        JPanel content = new JPanel(new GridBagLayout());
        content.setBorder(BorderFactory.createEmptyBorder(16, 16, 12, 16));
        content.setBackground(SURFACE);

        var antiSpam = settings.antiSpamSettings();

        JCheckBox digitBypassBox = new JCheckBox();
        digitBypassBox.setOpaque(false);
        digitBypassBox.setSelected(antiSpam.isDigitBypass());

        JCheckBox toTraditionalBox = new JCheckBox();
        toTraditionalBox.setOpaque(false);
        toTraditionalBox.setSelected(antiSpam.isToTraditionalChinese());

        JCheckBox englishCircledBox = new JCheckBox();
        englishCircledBox.setOpaque(false);
        englishCircledBox.setSelected(antiSpam.isEnglishToCircled());

        JCheckBox starSeparatorBox = new JCheckBox();
        starSeparatorBox.setOpaque(false);
        starSeparatorBox.setSelected(antiSpam.isStarSeparator());

        JCheckBox randomSuffixBox = new JCheckBox();
        randomSuffixBox.setOpaque(false);
        randomSuffixBox.setSelected(antiSpam.isRandomSuffix());

        JLabel suffixLengthLabel = new JLabel();
        JSpinner suffixLengthSpinner = new JSpinner(new javax.swing.SpinnerNumberModel(
                antiSpam.getRandomSuffixLength(), 1, 100, 1
        ));
        suffixLengthSpinner.setPreferredSize(new Dimension(80, 28));

        JCheckBox suffixAffectedByDigitBox = new JCheckBox();
        suffixAffectedByDigitBox.setOpaque(false);
        suffixAffectedByDigitBox.setSelected(antiSpam.isRandomSuffixAffectedByDigit());

        JCheckBox suffixAffectedByEnglishBox = new JCheckBox();
        suffixAffectedByEnglishBox.setOpaque(false);
        suffixAffectedByEnglishBox.setSelected(antiSpam.isRandomSuffixAffectedByEnglish());

        JButton saveButton = new JButton();
        JButton cancelButton = new JButton();

        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.gridwidth = 2;
        constraints.anchor = GridBagConstraints.WEST;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(5, 0, 5, 0);

        content.add(digitBypassBox, constraints);

        constraints.gridy = 1;
        content.add(toTraditionalBox, constraints);

        constraints.gridy = 2;
        content.add(englishCircledBox, constraints);

        constraints.gridy = 3;
        content.add(starSeparatorBox, constraints);

        constraints.gridy = 4;
        content.add(randomSuffixBox, constraints);

        constraints.gridy = 5;
        constraints.gridwidth = 1;
        constraints.weightx = 0.0;
        constraints.fill = GridBagConstraints.NONE;
        constraints.insets = new Insets(5, 20, 5, 10);
        content.add(suffixLengthLabel, constraints);

        constraints.gridx = 1;
        constraints.weightx = 1.0;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(5, 0, 5, 0);
        content.add(suffixLengthSpinner, constraints);

        constraints.gridx = 0;
        constraints.gridy = 6;
        constraints.gridwidth = 2;
        constraints.insets = new Insets(5, 20, 5, 0);
        content.add(suffixAffectedByDigitBox, constraints);

        constraints.gridy = 7;
        content.add(suffixAffectedByEnglishBox, constraints);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        styleCompactButton(saveButton);
        styleCompactButton(cancelButton);
        buttons.add(cancelButton);
        buttons.add(saveButton);

        constraints.gridx = 0;
        constraints.gridy = 8;
        constraints.gridwidth = 2;
        constraints.weightx = 1.0;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(18, 0, 0, 0);
        content.add(buttons, constraints);

        Runnable refreshLanguage = () -> {
            dialog.setTitle(I18n.text(language, "antispam.title"));
            digitBypassBox.setText(I18n.text(language, "antispam.digitBypass"));
            toTraditionalBox.setText(I18n.text(language, "antispam.toTraditional"));
            englishCircledBox.setText(I18n.text(language, "antispam.englishCircled"));
            starSeparatorBox.setText(I18n.text(language, "antispam.starSeparator"));
            randomSuffixBox.setText(I18n.text(language, "antispam.randomSuffix"));
            suffixLengthLabel.setText(I18n.text(language, "antispam.suffixLength"));
            suffixAffectedByDigitBox.setText(I18n.text(language, "antispam.suffixAffectedByDigit"));
            suffixAffectedByEnglishBox.setText(I18n.text(language, "antispam.suffixAffectedByEnglish"));
            saveButton.setText(I18n.text(language, "start"));
            cancelButton.setText(I18n.text(language, "close"));
        };

        saveButton.addActionListener(event -> {
            antiSpam.setDigitBypass(digitBypassBox.isSelected());
            antiSpam.setToTraditionalChinese(toTraditionalBox.isSelected());
            antiSpam.setEnglishToCircled(englishCircledBox.isSelected());
            antiSpam.setStarSeparator(starSeparatorBox.isSelected());
            antiSpam.setRandomSuffix(randomSuffixBox.isSelected());
            antiSpam.setRandomSuffixLength(((Number) suffixLengthSpinner.getValue()).intValue());
            antiSpam.setRandomSuffixAffectedByDigit(suffixAffectedByDigitBox.isSelected());
            antiSpam.setRandomSuffixAffectedByEnglish(suffixAffectedByEnglishBox.isSelected());

            if (sender != null) {
                if (sender instanceof ClipboardRobotSender clipboardSender) {
                    clipboardSender.setAntiSpamSettings(antiSpam);
                } else if (sender instanceof TypingSender typingSender) {
                    typingSender.setAntiSpamSettings(antiSpam);
                }
            }
            saveSettings(true);
            dialog.dispose();
        });

        cancelButton.addActionListener(event -> dialog.dispose());

        refreshLanguage.run();
        dialog.setContentPane(content);
        dialog.pack();
        dialog.setMinimumSize(new Dimension(380, dialog.getHeight()));
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
    }

    private void applyLanguage() {
        setTitle(I18n.text(language, "app.title"));
        titleLabel.setText(I18n.text(language, "app.title"));
        fixedModeButton.setText(I18n.text(language, "mode.fixed"));
        randomModeButton.setText(I18n.text(language, "mode.random"));
        hotkeyHintLabel.setText(I18n.text(language, "hotkeys"));
        settingsButton.setText(I18n.text(language, "settings"));
        antiSpamButton.setText("🛡");

        fixedTitleLabel.setText(I18n.text(language, "fixed.title"));
        fixedArea.setToolTipText(I18n.text(language, "fixed.tip"));
        randomTitleLabel.setText(I18n.text(language, "random.title"));
        addButton.setText(I18n.text(language, "random.add"));
        deleteButton.setText(I18n.text(language, "random.delete"));
        pasteButton.setText(I18n.text(language, "random.paste"));
        importButton.setText(I18n.text(language, "random.import"));
        exportButton.setText(I18n.text(language, "random.export"));
        randomRuleLabel.setText(I18n.text(language, "random.rule"));

        intervalLabel.setText(I18n.text(language, "interval"));
        millisecondsLabel.setText(I18n.text(language, "milliseconds"));
        intervalSpinner.setToolTipText(I18n.text(language, "interval.tip"));
        minimizeCheckBox.setText(I18n.text(language, "minimize"));
        startButton.setText(I18n.text(language, "start"));
        stopButton.setText(I18n.text(language, "stop"));

        tableModel.setLanguage(language);
        configureTableColumns();
        updateCharacterCount();
        updateRandomSummary();
        sentCountLabel.setText(I18n.text(language, "sent.count", engine.sentCount()));
        applyEngineState(engine.state());
        setHotkeysAvailable(hotkeysAvailable);
    }

    private void updateCharacterCount() {
        characterCountLabel.setText(I18n.text(language, "fixed.characters", fixedArea.getText().length()));
    }

    private void updateRandomSummary() {
        if (randomSummaryLabel != null) {
            randomSummaryLabel.setText(I18n.text(
                    language,
                    "random.summary",
                    tableModel.enabledCount(),
                    tableModel.getRowCount()
            ));
        }
    }

    private void configureTableColumns() {
        if (randomTable.getColumnModel().getColumnCount() < 3) {
            return;
        }
        randomTable.getColumnModel().getColumn(0).setMinWidth(60);
        randomTable.getColumnModel().getColumn(0).setMaxWidth(80);
        randomTable.getColumnModel().getColumn(1).setMinWidth(48);
        randomTable.getColumnModel().getColumn(1).setMaxWidth(64);
    }

    private void showStatus(String text, Color foreground, Color background) {
        statusLabel.setText(text);
        statusLabel.setForeground(foreground);
        statusLabel.setBackground(background);
        statusLabel.setToolTipText(null);
    }

    private void showContentLimitStatus() {
        Toolkit.getDefaultToolkit().beep();
        showTransientStatus(I18n.text(language, "content.limit.short"));
        statusLabel.setToolTipText(I18n.text(language, "content.limit"));
    }

    private void showTransientStatus(String text) {
        if (engine.state() != AutomationEngine.State.STOPPED) {
            return;
        }
        showStatus(text, PRIMARY, new Color(0xE8F1FC));
        Timer timer = new Timer(2_000, event -> {
            if (engine.state() == AutomationEngine.State.STOPPED) {
                showStatus(I18n.text(language, "status.stopped"), MUTED, new Color(0xEEF0F2));
            }
        });
        timer.setRepeats(false);
        timer.start();
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(
                this,
                message,
                I18n.text(language, "error.title"),
                JOptionPane.ERROR_MESSAGE
        );
    }

    private void styleModeButton(JToggleButton button) {
        button.setPreferredSize(new Dimension(120, 32));
        button.setFocusPainted(false);
        button.putClientProperty("JButton.buttonType", "toolBarButton");
    }

    private void styleCompactButton(JButton button) {
        button.setPreferredSize(new Dimension(106, 30));
        button.setFocusPainted(false);
    }

    private void styleToolbarButton(JButton button) {
        button.setFocusPainted(false);
        button.setMargin(new Insets(5, 8, 5, 8));
    }

    private void stylePrimaryButton(JButton button, Color color) {
        button.setPreferredSize(new Dimension(108, 36));
        button.setBackground(color);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.putClientProperty("JButton.buttonType", "roundRect");
        button.putClientProperty("JButton.arc", 6);
    }

    private void styleSectionTitle(JLabel label) {
        label.setFont(label.getFont().deriveFont(Font.BOLD, 15f));
        label.setForeground(TEXT);
    }

    private String readableMessage(Throwable error) {
        String message = error.getMessage();
        return message == null || message.isBlank()
                ? error.getClass().getSimpleName()
                : message;
    }

    private void runOnEdt(Runnable action) {
        if (SwingUtilities.isEventDispatchThread()) {
            action.run();
        } else {
            SwingUtilities.invokeLater(action);
        }
    }
}
