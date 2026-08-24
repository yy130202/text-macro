package io.github.textmacro.ui;

import io.github.textmacro.model.AppSettings;
import io.github.textmacro.model.MacroEntry;

import javax.swing.table.AbstractTableModel;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;

public final class RandomListTableModel extends AbstractTableModel {
    public record AddResult(int added, boolean limitReached) {
    }

    private final List<MacroEntry> entries = new ArrayList<>();
    private final Runnable changeCallback;
    private final Runnable limitCallback;
    private UiLanguage language;
    private int totalCharacters;

    public RandomListTableModel(
            List<MacroEntry> initialEntries,
            UiLanguage language,
            Runnable changeCallback,
            Runnable limitCallback
    ) {
        this.language = language;
        this.changeCallback = changeCallback;
        this.limitCallback = limitCallback;
        for (MacroEntry entry : initialEntries) {
            if (!canAdd(entry.text())) {
                break;
            }
            entries.add(entry);
            totalCharacters += entry.text().length();
        }
    }

    @Override
    public int getRowCount() {
        return entries.size();
    }

    @Override
    public int getColumnCount() {
        return 3;
    }

    @Override
    public String getColumnName(int column) {
        return switch (column) {
            case 0 -> I18n.text(language, "random.enabled");
            case 1 -> I18n.text(language, "random.index");
            case 2 -> I18n.text(language, "random.content");
            default -> "";
        };
    }

    @Override
    public Class<?> getColumnClass(int columnIndex) {
        return columnIndex == 0 ? Boolean.class : columnIndex == 1 ? Integer.class : String.class;
    }

    @Override
    public boolean isCellEditable(int rowIndex, int columnIndex) {
        return columnIndex == 0 || columnIndex == 2;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        MacroEntry entry = entries.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> entry.enabled();
            case 1 -> rowIndex + 1;
            case 2 -> entry.text();
            default -> null;
        };
    }

    @Override
    public void setValueAt(Object value, int rowIndex, int columnIndex) {
        MacroEntry current = entries.get(rowIndex);
        if (columnIndex == 0) {
            entries.set(rowIndex, current.withEnabled(Boolean.TRUE.equals(value)));
        } else if (columnIndex == 2) {
            String text = String.valueOf(value);
            int updatedTotal = totalCharacters - current.text().length() + text.length();
            if (text.length() > AppSettings.MAX_RANDOM_ENTRY_CHARS
                    || updatedTotal > AppSettings.MAX_RANDOM_TOTAL_CHARS) {
                limitCallback.run();
                return;
            }
            entries.set(rowIndex, current.withText(text));
            totalCharacters = updatedTotal;
        } else {
            return;
        }
        fireTableCellUpdated(rowIndex, columnIndex);
        changeCallback.run();
    }

    public void setLanguage(UiLanguage language) {
        this.language = language;
        fireTableStructureChanged();
    }

    public AddResult add(String text) {
        if (text == null || text.isBlank()) {
            return new AddResult(0, false);
        }
        String normalized = text.strip();
        if (!canAdd(normalized)) {
            limitCallback.run();
            return new AddResult(0, true);
        }
        int row = entries.size();
        entries.add(new MacroEntry(true, normalized));
        totalCharacters += normalized.length();
        fireTableRowsInserted(row, row);
        changeCallback.run();
        return new AddResult(1, false);
    }

    public AddResult addLines(Iterable<String> lines) {
        int before = entries.size();
        boolean limitReached = false;
        for (String line : lines) {
            if (line == null || line.isBlank()) {
                continue;
            }
            String normalized = line.strip();
            if (!canAdd(normalized)) {
                limitReached = true;
                break;
            }
            entries.add(new MacroEntry(true, normalized));
            totalCharacters += normalized.length();
        }
        int added = entries.size() - before;
        if (added > 0) {
            fireTableRowsInserted(before, entries.size() - 1);
            changeCallback.run();
        }
        if (limitReached) {
            limitCallback.run();
        }
        return new AddResult(added, limitReached);
    }

    public AddResult addFromReader(BufferedReader reader) throws IOException {
        int before = entries.size();
        boolean limitReached = false;
        String line;
        while ((line = reader.readLine()) != null) {
            if (line.isBlank()) {
                continue;
            }
            String normalized = line.strip();
            if (!canAdd(normalized)) {
                limitReached = true;
                break;
            }
            entries.add(new MacroEntry(true, normalized));
            totalCharacters += normalized.length();
        }
        int added = entries.size() - before;
        if (added > 0) {
            fireTableRowsInserted(before, entries.size() - 1);
            changeCallback.run();
        }
        if (limitReached) {
            limitCallback.run();
        }
        return new AddResult(added, limitReached);
    }

    public AddResult addMultilineText(String text) {
        try (BufferedReader reader = new BufferedReader(new StringReader(text))) {
            return addFromReader(reader);
        } catch (IOException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    public void removeRows(int[] selectedRows) {
        if (selectedRows.length == 0) {
            return;
        }
        Arrays.stream(selectedRows)
                .boxed()
                .sorted(Comparator.reverseOrder())
                .forEach(index -> {
                    MacroEntry removed = entries.remove((int) index);
                    totalCharacters -= removed.text().length();
                });
        fireTableDataChanged();
        changeCallback.run();
    }

    public List<MacroEntry> entries() {
        return List.copyOf(entries);
    }

    public int enabledCount() {
        return (int) entries.stream().filter(MacroEntry::enabled).count();
    }

    public int distinctEnabledCount() {
        LinkedHashSet<String> distinct = new LinkedHashSet<>();
        entries.stream()
                .filter(MacroEntry::enabled)
                .map(MacroEntry::text)
                .filter(text -> !text.isBlank())
                .forEach(distinct::add);
        return distinct.size();
    }

    public int totalCharacters() {
        return totalCharacters;
    }

    private boolean canAdd(String text) {
        return entries.size() < AppSettings.MAX_RANDOM_ENTRIES
                && text.length() <= AppSettings.MAX_RANDOM_ENTRY_CHARS
                && totalCharacters + text.length() <= AppSettings.MAX_RANDOM_TOTAL_CHARS;
    }
}
