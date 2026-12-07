package org.example.posinventorysystem.navigation;

import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.shape.SVGPath;
import org.example.posinventorysystem.app.AppContext;
import org.example.posinventorysystem.navigation.Navigator;
import org.example.posinventorysystem.repo.RepositoryException;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Function;

/** Small helpers shared by every controller: formatting, dialogs, table cells and badges. */
public final class Ui {
    public static final String ICON_VIEW = "M2 12s4-7 10-7 10 7 10 7-4 7-10 7S2 12 2 12zM12 15a3 3 0 100-6 3 3 0 000 6z";
    public static final String ICON_EDIT = "M4 20h4L19 9l-4-4L4 16z";
    public static final String ICON_DELETE = "M4 7h16M10 11v6M14 11v6M6 7l1 13h10l1-13M9 7V4h6v3";
    public static final String ICON_ADD = "M12 5v14M5 12h14";
    public static final String ICON_RETURN = "M9 14L4 9l5-5M4 9h10a6 6 0 010 12h-3";
    public static final String ICON_REFUND = "M12 3v18M17 7H9.5a3.5 3.5 0 000 7h5a3.5 3.5 0 010 7H7";
    public static final String ICON_KEY = "M21 2l-2 2m-7.6 7.6a5.5 5.5 0 11-7.8 7.8 5.5 5.5 0 017.8-7.8zm0 0L15.5 7.5m0 0l3 3L22 7l-3-3m-3.5 3.5L19 4";
    public static final String ICON_POWER = "M12 3v9M6.4 6.4a8 8 0 1011.2 0";

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private Ui() { }

    // ---- formatting --------------------------------------------------------------------------

    public static String money(BigDecimal v) {
        DecimalFormat f = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.US));
        return f.format(v == null ? BigDecimal.ZERO : v);
    }

    /** "EGP 1,234.00" (currency comes from the store settings). */
    public static String moneyC(BigDecimal v) {
        return AppContext.get().currency() + " " + money(v);
    }

    public static String dateTime(LocalDateTime t) {
        return t == null ? "-" : t.format(DATE_TIME);
    }

    public static String orDash(String s) {
        return (s == null || s.isBlank()) ? "-" : s;
    }

    public static String capitalize(String s) {
        if (s == null || s.isBlank()) return "-";
        return s.substring(0, 1).toUpperCase() + s.substring(1).toLowerCase();
    }

    public static String plural(long n, String singular) {
        return n + " " + singular + (n == 1 ? "" : "s");
    }

    // ---- parsing user input --------------------------------------------------------------------

    /** Empty text = zero. Throws IllegalArgumentException with a user-friendly message on bad input. */
    public static BigDecimal parseMoney(String text, String fieldName) {
        if (text == null || text.isBlank()) return BigDecimal.ZERO;
        try {
            return new BigDecimal(text.trim().replace(",", ""));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(fieldName + " must be a number.");
        }
    }

    public static int parseInt(String text, String fieldName) {
        try {
            return Integer.parseInt(text == null ? "" : text.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(fieldName + " must be a whole number.");
        }
    }

    // ---- messages ------------------------------------------------------------------------------

    /** Turns any exception into a sentence for the user (business errors are already worded for users). */
    public static String message(Throwable t) {
        Throwable root = t;
        while (root.getCause() != null && root.getCause() != root) root = root.getCause();
        if (t instanceof RepositoryException) {
            String m = root.getMessage();
            return "Database error: " + (m == null ? t.getMessage() : m);
        }
        String m = t.getMessage();
        return (m == null || m.isBlank()) ? t.getClass().getSimpleName() : m;
    }

    public static void error(Throwable t) {
        if (!(t instanceof RuntimeException) || t instanceof NullPointerException) t.printStackTrace();
        error(message(t));
    }

    public static void error(String message) {
        alert(Alert.AlertType.ERROR, "Error", message);
    }

    public static void info(String title, String message) {
        alert(Alert.AlertType.INFORMATION, title, message);
    }

    private static void alert(Alert.AlertType type, String title, String message) {
        Alert a = new Alert(type);
        a.initOwner(Navigator.stage());
        a.setTitle(title);
        a.setHeaderText(null);
        a.setContentText(message);
        a.getDialogPane().setMinWidth(380);
        a.showAndWait();
    }

    public static boolean confirm(String title, String message) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.YES, ButtonType.NO);
        a.initOwner(Navigator.stage());
        a.setTitle(title);
        a.setHeaderText(null);
        a.getDialogPane().setMinWidth(380);
        return a.showAndWait().orElse(ButtonType.NO) == ButtonType.YES;
    }

    public static Optional<String> prompt(String title, String header, String label) {
        TextInputDialog d = new TextInputDialog();
        d.initOwner(Navigator.stage());
        d.setTitle(title);
        d.setHeaderText(header);
        d.setContentText(label);
        d.getDialogPane().setMinWidth(420);
        return d.showAndWait().map(String::trim).filter(s -> !s.isEmpty());
    }

    // ---- node helpers --------------------------------------------------------------------------

    public static void show(Node n, boolean visible) {
        if (n == null) return;
        n.setVisible(visible);
        n.setManaged(visible);
    }

    public static void showMessage(Label label, String text) {
        if (label == null) return;
        boolean has = text != null && !text.isBlank();
        label.setText(has ? text : "");
        show(label, has);
    }

    public static void setInvalid(Control c, boolean invalid) {
        if (c == null) return;
        c.getStyleClass().remove("field-invalid");
        if (invalid) c.getStyleClass().add("field-invalid");
    }

    public static Label badge(String text, String styleClass) {
        Label l = new Label(text);
        l.getStyleClass().add(styleClass);
        return l;
    }

    public static Button iconButton(String svg, String iconStyle, String tooltip, Runnable action) {
        SVGPath icon = new SVGPath();
        icon.setContent(svg);
        icon.getStyleClass().add(iconStyle);
        Button b = new Button();
        b.getStyleClass().add("icon-button");
        b.setGraphic(icon);
        b.setPrefSize(32, 32);
        if (tooltip != null) b.setTooltip(new Tooltip(tooltip));
        b.setOnAction(e -> action.run());
        return b;
    }

    public static Button viewButton(Runnable r) { return iconButton(ICON_VIEW, "icon-gray", "View", r); }
    public static Button editButton(Runnable r) { return iconButton(ICON_EDIT, "icon-gray", "Edit", r); }
    public static Button deleteButton(Runnable r) { return iconButton(ICON_DELETE, "icon-red", "Delete", r); }
    public static Button addButton(Runnable r) { return iconButton(ICON_ADD, "icon-gray", "Add", r); }

    // ---- table helpers -------------------------------------------------------------------------

    public static <S> void textColumn(TableColumn<S, String> col, Function<S, String> getter) {
        col.setCellValueFactory(c -> new javafx.beans.property.ReadOnlyStringWrapper(nz(getter.apply(c.getValue()))));
    }

    /** Right-aligned text column (numbers / money). */
    public static <S> void numberColumn(TableColumn<S, String> col, Function<S, String> getter) {
        textColumn(col, getter);
        col.setCellFactory(c -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
                setAlignment(Pos.CENTER_RIGHT);
            }
        });
    }

    /** A column whose cells show a coloured badge. Pass the text and the style class (badge-green, badge-red...). */
    public static <S> void badgeColumn(TableColumn<S, S> col, Function<S, String> text, Function<S, String> styleClass) {
        col.setCellValueFactory(c -> new javafx.beans.property.ReadOnlyObjectWrapper<>(c.getValue()));
        col.setCellFactory(c -> new TableCell<>() {
            @Override protected void updateItem(S item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }
                setGraphic(badge(text.apply(item), styleClass.apply(item)));
                setAlignment(Pos.CENTER_LEFT);
            }
        });
    }

    /** A column of action buttons: the function returns the buttons to show for each row. */
    public static <S> void actionsColumn(TableColumn<S, S> col, Function<S, List<Node>> buttons) {
        col.setCellValueFactory(c -> new javafx.beans.property.ReadOnlyObjectWrapper<>(c.getValue()));
        col.setCellFactory(c -> new TableCell<>() {
            @Override protected void updateItem(S item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }
                HBox box = new HBox(4);
                box.setAlignment(Pos.CENTER_LEFT);
                box.getChildren().addAll(buttons.apply(item));
                setGraphic(box);
            }
        });
    }

    /**
     * A column whose cells hold an always-visible TextField (quantity, discount, unit cost...).
     * The text is handed to {@code setter} when the user presses Enter or leaves the field.
     */
    public static <S> void inputColumn(TableColumn<S, String> col, Function<S, String> getter,
                                       java.util.function.BiConsumer<S, String> setter) {
        col.setCellValueFactory(c -> new javafx.beans.property.ReadOnlyStringWrapper(nz(getter.apply(c.getValue()))));
        col.setCellFactory(c -> new TableCell<>() {
            private final TextField field = new TextField();
            private boolean committing;
            {
                field.setAlignment(Pos.CENTER_RIGHT);
                field.getStyleClass().add("form-field");
                field.setStyle("-fx-pref-height: 30; -fx-padding: 0 8;");
                field.setMaxWidth(100);
                field.setOnAction(e -> commit());
                field.focusedProperty().addListener((o, was, focused) -> { if (!focused) commit(); });
            }
            private void commit() {
                if (committing || getTableRow() == null || getTableRow().getItem() == null) return;
                S row = getTableRow().getItem();
                if (field.getText().equals(getter.apply(row))) return;
                committing = true;
                try { setter.accept(row, field.getText()); } finally { committing = false; }
            }
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getTableRow() == null || getTableRow().getItem() == null) {
                    setGraphic(null);
                    return;
                }
                field.setText(getter.apply(getTableRow().getItem()));
                setGraphic(field);
                setAlignment(Pos.CENTER_RIGHT);
            }
        });
    }

    /** "out" | "low" | "in" - the stock rule used by Products, Inventory and the dashboard. */
    public static String stockLevel(org.example.posinventorysystem.model.Product p) {
        int q = p.getQuantityInStock() == null ? 0 : p.getQuantityInStock();
        int r = p.getReorderLevel() == null ? 0 : p.getReorderLevel();
        return q == 0 ? "out" : (q <= r ? "low" : "in");
    }

    public static String stockText(org.example.posinventorysystem.model.Product p) {
        return switch (stockLevel(p)) { case "out" -> "Out of stock"; case "low" -> "Low stock"; default -> "In stock"; };
    }

    public static String stockBadge(org.example.posinventorysystem.model.Product p) {
        return switch (stockLevel(p)) { case "out" -> "badge-red"; case "low" -> "badge-amber"; default -> "badge-green"; };
    }

    /** Fills a ComboBox with a first "All ..." entry followed by the given values. Selects the first entry. */
    @SafeVarargs
    public static <T> void fillFilter(ComboBox<T> combo, T all, List<? extends T>... lists) {
        ObservableList<T> items = javafx.collections.FXCollections.observableArrayList();
        items.add(all);
        for (List<? extends T> l : lists) items.addAll(l);
        combo.setItems(items);
        combo.getSelectionModel().select(0);
    }

    /** Closes the window (dialog) that contains the node. */
    public static void closeWindow(Node node) {
        if (node != null && node.getScene() != null && node.getScene().getWindow() != null) {
            node.getScene().getWindow().hide();
        }
    }

    /** ComboBox helper: shows each item with the given text. Also converts back by lookup in the combo items. */
    public static <T> javafx.util.StringConverter<T> converter(Function<T, String> text) {
        return new javafx.util.StringConverter<>() {
            @Override public String toString(T o) { return o == null ? "" : text.apply(o); }
            @Override public T fromString(String s) { return null; }
        };
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}
