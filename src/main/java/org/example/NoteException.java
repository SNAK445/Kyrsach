package org.example;

/**
 * Ошибка приложения. Код ошибки совпадает с кодом ответа HTTP:
 * 400 - неверные данные, 404 - заметка не найдена, 500 - ошибка базы данных.
 */
public class NoteException extends RuntimeException {

    private final int code;

    /**
     * Создаёт ошибку с кодом и сообщением.
     *
     * @param code    код ошибки
     * @param message сообщение для пользователя
     */
    public NoteException(int code, String message) {
        super(message);
        this.code = code;
    }

    /**
     * Создаёт ошибку с кодом, сообщением и причиной.
     *
     * @param code    код ошибки
     * @param message сообщение для пользователя
     * @param cause   исходная ошибка
     */
    public NoteException(int code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
    }

    /**
     * Возвращает код ошибки.
     *
     * @return код ошибки
     */
    public int getCode() {
        return code;
    }
}
