# AutoService — аттестация 2

Консольная система управления автосервисом. Java 21, Maven, Domain, CLI, InMemory и PostgreSQL через JDBC. Spring будет подключён на следующем этапе.

## Запуск в IntelliJ IDEA (PostgreSQL)

1. Установить и запустить сервер PostgreSQL (pgAdmin — клиент, а не сервер).
2. В pgAdmin подключиться к локальному серверу и создать пустую базу `autoservice`: Databases → Create → Database. Либо выполнить `CREATE DATABASE autoservice;` в Query Tool другой базы.
3. Открыть `pom.xml` в IDEA как Maven-проект, выбрать JDK 21, обновить Maven.
4. Открыть Run → Edit Configurations → конфигурацию `ru.autoservice.Main` (тип Application). В Environment variables указать `DB_URL=jdbc:postgresql://localhost:5432/autoservice`, `DB_USER=postgres`, `DB_PASSWORD` = пароль своего пользователя PostgreSQL. Не публиковать пароль в Git.
5. Запустить Main без Program arguments. Таблицы создаются автоматически при первом запуске. Пользователю БД нужны права на создание таблиц в выбранной схеме и работу с ними.

При запуске без аргументов используется PostgreSQL; с аргументом `--memory` — InMemory без подключения к БД. Данные разных режимов независимы. Автоматического переноса старых данных из памяти нет.

## Запуск из PowerShell

```powershell
$env:DB_URL = 'jdbc:postgresql://localhost:5432/autoservice'
$env:DB_USER = 'postgres'
# Пароль вводится без отображения и не сохраняется в исходниках:
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'PostgreSQL password' -AsSecureString)).Password
mvn compile exec:java
```

После работы можно удалить переменную `Remove-Item Env:DB_PASSWORD`. Для запуска без БД: `mvn compile exec:java '-Dexec.args=--memory'`.

Обычный JAR не содержит JDBC-драйвер; используйте IDEA или Maven Exec (они подключают зависимости). `mvn clean verify` запускает тесты и сборку.

## Структура

- `domain` — модели клиентов, автомобилей и заказов; переходы статусов.
- `repository/Repository.java` — общий контракт обоих хранилищ.
- `inmemory` — прежняя реализация через LinkedHashMap.
- `jdbc/Database.java` — параметры подключения, DriverManager и создание схемы.
- `jdbc/JdbcRepository.java` — общие JDBC-операции; открытие и закрытие ресурсов через try-with-resources.
- `jdbc/Jdbc*Repository.java` — SQL-константы, параметры PreparedStatement и преобразование ResultSet в сущности.
- `service` — бизнес-правила без изменений относительно аттестации 1.
- `validation` — проверка обязательных строк.
- `cli` — три провайдера команд, регистрация списков, динамический help, ввод и вывод.
- `Main` — выбор хранилища и связывание компонентов.
- `src/main/resources/db/schema.sql` — SQL-схема.

## База данных

`customers` (1) → (N) `vehicles` (1) → (N) `repair_orders`.

BIGSERIAL создаёт последовательности. `nextId()` вызывает PostgreSQL `nextval()` вместо локального счётчика; идентификаторы не повторяются после перезапуска, но могут иметь пропуски. `save()` выполняет INSERT ... ON CONFLICT (id) DO UPDATE — вставляет новую запись или обновляет существующую.

Уникальный госномер, внешние ключи, допустимые статусы, неотрицательная стоимость и частичный уникальный индекс для активных заказов защищают данные на уровне БД. Остальные бизнес-правила остаются в сервисах.

Скрипт `schema.sql` выполняется при старте в транзакции. CREATE IF NOT EXISTS не удаляет данные и позволяет повторять запуск. Это простая инициализация схемы, не система версионируемых миграций (Flyway не используется). При изменении схемы потребуется отдельная миграция. Разбиение по точке с запятой подходит для данного простого DDL-скрипта, не для произвольных SQL-функций.

Проект рассчитан на одну консольную сессию. Для будущего многопользовательского веб-приложения потребуются транзакции на уровне бизнес-операций и защита конкурентных изменений.

## Проверка вручную

В чистой БД введите в Run команды (после каждой строки Enter):

```text
customer-add
Иван Петров
+79991234567
vehicle-add
1
BMW
E46 320d
2003
А123АА136
repair-create
1
Замена масла
8500,50
repair-start
1
repair-complete
1
revenue
exit
```

Используйте фактические ID из вывода, если БД не пустая. После повторного запуска `customer-list`, `vehicle-list`, `repair-list` должны показать прежние записи, а `revenue` — прежнюю выручку. В pgAdmin Query Tool базы autoservice:

```sql
SELECT id, name, phone FROM customers ORDER BY id;
SELECT id, customer_id, brand, model, year, plate FROM vehicles ORDER BY id;
SELECT id, vehicle_id, description, cost, repair_date, status FROM repair_orders ORDER BY id;
```

Проверьте, что нельзя повторно добавить тот же госномер, открыть два активных заказа, завершить ещё не начатый ремонт или удалить машину с историей заказов. В режиме `--memory` данные после выхода пропадают, как на первой аттестации.

## Тесты

`mvn clean verify` запускает прежние тесты и тесты CLI. Интеграционный `JdbcRepositoryTest` пропускается, если `TEST_DB_URL` не задан. Для проверки JDBC создайте отдельную пустую базу `autoservice_test` (не используйте рабочую базу). В PowerShell:

```powershell
$env:TEST_DB_URL = 'jdbc:postgresql://localhost:5432/autoservice_test'
$env:TEST_DB_USER = $env:DB_USER
$env:TEST_DB_PASSWORD = $env:DB_PASSWORD
mvn clean verify
```

Укажите TEST_DB_USER и TEST_DB_PASSWORD вручную, если DB_USER и DB_PASSWORD ранее не заданы. Тест проверяет сохранение и чтение, повторную инициализацию, последовательности, обновление, удаление и ограничения. Тест очищает созданные им строки, но не удаляет схему. GitHub Actions запускает PostgreSQL 16 для тестов автоматически; пароль в workflow относится только к временной тестовой БД.

## Что объяснить на защите

- JDBC — API Java для работы с реляционными БД, pgJDBC — драйвер PostgreSQL.
- Connection — соединение с БД, PreparedStatement — запрос с параметрами, ResultSet — строки результата.
- Репозиторий преобразует данные между Java и таблицами; бизнес-логика не зависит от способа хранения.
- Первичный ключ идентифицирует строку, внешний ключ связывает записи, UNIQUE запрещает дубликаты.
- SQL-константы отделены от методов. Секреты передаются через переменные окружения.
- Списки Command содержат описание и действие; провайдеры регистрируются группами, help строится из реестра.
- Dockerfile не добавлен: локальный PostgreSQL достаточен для требований, а в CI тестовая БД запускается как сервис.
