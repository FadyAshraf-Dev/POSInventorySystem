package org.example.posinventorysystem.navigation;

import javafx.collections.FXCollections;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;

import java.util.ArrayList;
import java.util.List;

/** Client-side paging for a TableView (Previous / Next buttons and the "Showing x-y of n" label). */
public final class Pager<T> {
    public static final int DEFAULT_PAGE_SIZE = 10;

    private final TableView<T> table;
    private final Label info;
    private final Button prev;
    private final Button next;
    private final String noun;
    private final int pageSize;

    private List<T> all = List.of();
    private int page;

    public Pager(TableView<T> table, Label info, Button prev, Button next, String noun) {
        this(table, info, prev, next, noun, DEFAULT_PAGE_SIZE);
    }

    public Pager(TableView<T> table, Label info, Button prev, Button next, String noun, int pageSize) {
        this.table = table;
        this.info = info;
        this.prev = prev;
        this.next = next;
        this.noun = noun;
        this.pageSize = pageSize;
        if (prev != null) prev.setOnAction(e -> go(page - 1));
        if (next != null) next.setOnAction(e -> go(page + 1));
    }

    /** Replaces the data and goes back to the first page. */
    public void setItems(List<T> items) {
        this.all = new ArrayList<>(items);
        go(0);
    }

    public List<T> items() {
        return all;
    }

    private void go(int newPage) {
        int pages = Math.max(1, (all.size() + pageSize - 1) / pageSize);
        page = Math.max(0, Math.min(newPage, pages - 1));
        int from = page * pageSize;
        int to = Math.min(all.size(), from + pageSize);
        table.setItems(FXCollections.observableArrayList(all.subList(from, to)));
        if (info != null) {
            info.setText(all.isEmpty() ? "No " + noun + "s" :
                    "Showing " + (from + 1) + "–" + to + " of " + Ui.plural(all.size(), noun));
        }
        if (prev != null) prev.setDisable(page == 0);
        if (next != null) next.setDisable(page >= pages - 1);
    }
}
