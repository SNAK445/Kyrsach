# Заметки и календарь

Курсовая работа: приложение на Java для хранения заметок по дням с определением
статуса дня (праздник, выходной, рабочий) для РФ. REST API + окно JavaFX,
база данных H2, библиотека IsDayOff (сервис isdayoff.ru), сборка Gradle.

## Требования
Java (JDK) 21 или новее. Установка Gradle не нужна.

## Запуск готового jar-файла (Windows)
1. Скачайте `Kyrsach-1.0-all.jar` в разделе Releases этого репозитория.
2. В консоли:
   java -jar Kyrsach-1.0-all.jar
   Только REST API без окна: java -jar Kyrsach-1.0-all.jar --no-gui

## Запуск из исходников (любая ОС)
    gradlew.bat run        (Windows)
    ./gradlew run          (Linux, macOS)
    gradlew.bat test       запуск тестов
    gradlew.bat javadoc    документация: build/docs/javadoc/index.html
    gradlew.bat shadowJar  сборка jar: build/libs/Kyrsach-1.0-all.jar

Если в пути к папке с проектом есть русские буквы, Gradle может не запустить
тесты: переместите проект в папку вроде C:\Projects\.

## REST API (порт 8080)
    curl "http://localhost:8080/api/notes?date=2026-11-04"
    curl -X POST http://localhost:8080/api/notes -H "Content-Type: application/json" -d "{\"date\":\"2026-11-04\",\"content\":\"Тест\"}"
    curl -X DELETE http://localhost:8080/api/notes/1
    curl -X DELETE "http://localhost:8080/api/notes?date=2026-11-04"

Данные хранятся в каталоге `data`, журнал работы в `logs/app.log`.