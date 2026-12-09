package org.example;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Окно программы (JavaFX): выбор даты, статус дня, список заметок и кнопки.
 */
public class NotesWindow extends Application {

    private static final Logger log = LogManager.getLogger(NotesWindow.class);

    private static NoteService noteService;
    private static CalendarService calendarService;
    private static Runnable onClose;

    private final DatePicker datePicker = new DatePicker(LocalDate.now());
    private final Label statusLabel = new Label();
    private final ListView<String> notesList = new ListView<>();
    private final TextField noteField = new TextField();
    private List<Note> shownNotes = new ArrayList<>();

    /**
     * Открывает окно. Метод работает, пока окно не закроют.
     *
     * @param notes    сервис заметок
     * @param calendar сервис календаря
     * @param close    что сделать при закрытии окна (остановить сервер)
     * @param args     аргументы командной строки
     */
    public static void open(NoteService notes, CalendarService calendar, Runnable close, String[] args) {
        noteService = notes;
        calendarService = calendar;
        onClose = close;
        launch(args);
    }

    /**
     * Создаёт окно и показывает его.
     *
     * @param stage главное окно JavaFX
     */
    @Override
    public void start(Stage stage) {
        BorderPane root = new BorderPane();
        root.setTop(createTop());
        root.setCenter(notesList);
        root.setBottom(createBottom());
        BorderPane.setMargin(notesList, new Insets(0, 10, 0, 10));
        stage.setTitle("Заметки и календарь");
        stage.setScene(new Scene(root, 640, 480));
        stage.show();
        refresh();
    }

    /**
     * Вызывается при закрытии окна.
     */
    @Override
    public void stop() {
        log.info("Окно закрыто");
        onClose.run();
    }

    /**
     * Создаёт верхнюю часть окна: выбор даты и статус дня.
     *
     * @return панель
     */
    private VBox createTop() {
        datePicker.setOnAction(e -> refresh());
        statusLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");
        VBox top = new VBox(8, new HBox(8, new Label("Дата:"), datePicker), statusLabel);
        top.setPadding(new Insets(10));
        return top;
    }

    /**
     * Создаёт нижнюю часть окна: поле для текста и кнопки.
     *
     * @return панель
     */
    private VBox createBottom() {
        noteField.setPromptText("Текст новой заметки");
        HBox.setHgrow(noteField, Priority.ALWAYS);
        Button addButton = new Button("Добавить");
        addButton.setOnAction(e -> onAdd());
        Button deleteButton = new Button("Удалить выбранную");
        deleteButton.setOnAction(e -> onDelete());
        Button clearButton = new Button("Очистить день");
        clearButton.setOnAction(e -> onClear());
        VBox bottom = new VBox(8, new HBox(8, noteField, addButton), new HBox(8, deleteButton, clearButton));
        bottom.setPadding(new Insets(10));
        return bottom;
    }

    /**
     * Загружает статус и заметки выбранного дня. Работает в отдельном потоке,
     * чтобы окно не зависало, пока идёт запрос к isdayoff.ru.
     */
    private void refresh() {
        LocalDate date = datePicker.getValue();
        if (date == null) {
            return;
        }
        Thread thread = new Thread(() -> {
            try {
                String status = calendarService.getStatus(date);
                List<Note> notes = noteService.getNotes(date);
                Platform.runLater(() -> showDay(status, notes));
            } catch (NoteException e) {
                Platform.runLater(() -> showMessage(e.getMessage()));
            }
        });
        thread.setDaemon(true);
        thread.start();
    }

    /**
     * Показывает в окне статус дня и заметки с номерами.
     *
     * @param status текст статуса дня
     * @param notes  заметки дня
     */
    private void showDay(String status, List<Note> notes) {
        shownNotes = notes;
        statusLabel.setText(status);
        notesList.getItems().clear();
        for (int i = 0; i < notes.size(); i++) {
            Note note = notes.get(i);
            notesList.getItems().add((i + 1) + ". " + note.text() + "   [id " + note.id() + "]");
        }
    }

    /**
     * Кнопка "Добавить".
     */
    private void onAdd() {
        try {
            noteService.addNote(datePicker.getValue(), noteField.getText());
            noteField.clear();
            refresh();
        } catch (NoteException e) {
            showMessage(e.getMessage());
        }
    }

    /**
     * Кнопка "Удалить выбранную".
     */
    private void onDelete() {
        int index = notesList.getSelectionModel().getSelectedIndex();
        if (index < 0) {
            showMessage("Выберите заметку в списке");
            return;
        }
        try {
            noteService.deleteNote(shownNotes.get(index).id());
            refresh();
        } catch (NoteException e) {
            showMessage(e.getMessage());
        }
    }

    /**
     * Кнопка "Очистить день".
     */
    private void onClear() {
        try {
            noteService.clearDay(datePicker.getValue());
            refresh();
        } catch (NoteException e) {
            showMessage(e.getMessage());
        }
    }

    /**
     * Показывает окно с сообщением.
     *
     * @param message текст сообщения
     */
    private void showMessage(String message) {
        new Alert(Alert.AlertType.INFORMATION, message).showAndWait();
    }
}
