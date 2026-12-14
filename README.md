# AutoService — аттестация 3

Учебная система управления автосервисом. Java 21, Maven, Spring Boot 3.5.16, Spring MVC, REST API, JDBC, PostgreSQL, HTML/CSS/JavaScript и JUnit. Проект продолжает принятую ветку `task2` (коммит `1376134845f21873b4cec0862acf0fe0ae6ca528`). CLI, доменные модели, интерфейс Repository и SQL-схема сохранены.

## Запуск в IntelliJ IDEA

1. Открыть существующий проект через `pom.xml`, выбрать JDK 21 и Reload All Maven Projects.
2. Запустить PostgreSQL. Использовать прежнюю базу `autoservice` из второй аттестации; заново создавать её или удалять данные не требуется. Если базы ещё нет, создать её в pgAdmin. При запуске приложение самостоятельно создаст отсутствующие таблицы.
3. Создать конфигурацию запуска класса `ru.autoservice.AutoServiceApplication` (не `Main`). В Run → Edit Configurations → Environment variables задать:
   - `DB_URL=jdbc:postgresql://localhost:5432/autoservice`
   - `DB_USER=postgres`
   - `DB_PASSWORD` — реальный пароль PostgreSQL (не сохранять в Git).
4. Запустить `AutoServiceApplication`. Открыть `http://localhost:8080/` в браузере.

Для демонстрации без PostgreSQL запустить тот же класс с Program arguments `--spring.profiles.active=memory`. Данные будут временными. В режиме PostgreSQL таблицы и данные совместимы со второй аттестацией.

## Запуск из PowerShell

```powershell
$env:DB_URL = 'jdbc:postgresql://localhost:5432/autoservice'
$env:DB_USER = 'postgres'
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'PostgreSQL password' -AsSecureString)).Password
mvn spring-boot:run
```

Для режима InMemory:

```powershell
mvn spring-boot:run '-Dspring-boot.run.profiles=memory'
```

После `mvn clean package` веб-приложение запускается также командой `java -jar target/autoservice-3.0-SNAPSHOT.jar` (с теми же переменными окружения). Для тестового запуска JAR без базы добавить `--spring.profiles.active=memory`.

Консольный режим запускается через `Main.java` в IDEA или `mvn compile exec:java` с теми же переменными окружения. Для CLI InMemory используйте `mvn compile exec:java '-Dexec.args=--memory'`. Команда `help` выводит список доступных команд. Если CLI и веб-приложение используют одну базу, запускайте их по очереди.

## Архитектура

```text
CLI (Main)                      Браузер (HTML/JS)
    |                                   |
    |                         Spring MVC Controllers
    |                                   |
    +-------------- Service ------------+
                       |
                 Repository<T>
                  /          \
         InMemoryRepository   JdbcRepository
                                  |
                               PostgreSQL
```

- `AutoServiceApplication` — запуск Spring Boot и встроенного Tomcat.
- `config/ApplicationConfig` — конфигурация Spring Beans. Профиль `memory` выбирает InMemory; по умолчанию Spring создаёт JDBC-репозитории, вызывает `Database.initialize()` и внедряет репозитории в сервисы через конструкторы.
- `web/controller` — три контроллера; методы принимают HTTP-запросы и делегируют работу сервисам. SQL и бизнес-правил в контроллерах нет.
- `web/dto` — входные данные HTTP-запросов. ID и начальный статус генерируются сервером, а не принимаются от пользователя. Bean Validation проверяет обязательные числовые поля и статус, сервисы проверяют предметные правила.
- `web/ApiExceptionHandler` — централизованное преобразование исключений в HTTP-ответы. Не выдаёт подробности SQL-ошибок пользователю.
- `resources/static` — HTML, CSS и JS, отдельно от Java. JavaScript отправляет запросы через fetch; Jackson преобразует Java records в JSON.
- `resources/application.properties`, `resources/db/defaults.properties` — настройки. Пароль передаётся через окружение. `DB_URL` и `DB_USER` по умолчанию берутся из общего файла настроек, в том числе для CLI.
- `domain`, `repository`, `jdbc`, `inmemory`, `service`, `cli` — знакомые компоненты предыдущих аттестаций.

## REST API

| Метод | URL | Действие | Успех |
|---|---|---|---|
| GET | /api/customers | Список клиентов | 200 |
| GET | /api/customers/{id} | Клиент | 200 |
| POST | /api/customers | Добавление | 201 |
| GET | /api/vehicles | Список автомобилей | 200 |
| GET | /api/vehicles/{id} | Автомобиль | 200 |
| POST | /api/vehicles | Добавление | 201 |
| DELETE | /api/vehicles/{id} | Удаление без истории | 204 |
| GET | /api/vehicles/{id}/history | История ремонта | 200 |
| GET | /api/repairs | Список заказов | 200 |
| GET | /api/repairs/{id} | Заказ | 200 |
| POST | /api/repairs | Создание заказа | 201 |
| PATCH | /api/repairs/{id}/status | Смена статуса | 200 |
| GET | /api/repairs/revenue | Выручка | 200 |

Примеры тел запросов (Content-Type: application/json):

```json
{"name":"Иван Петров","phone":"+79991234567"}
```

```json
{"customerId":1,"brand":"BMW","model":"E46","year":2003,"plate":"А123АА136"}
```

```json
{"vehicleId":1,"description":"Замена масла","cost":8500.50}
```

```json
{"status":"IN_PROGRESS"}
```

Используйте фактические ID из ответов. Разрешённые переходы: CREATED → IN_PROGRESS или CANCELLED; IN_PROGRESS → COMPLETED или CANCELLED. Ошибки: 400 (входные данные), 404 (запись отсутствует), 409 (конфликт бизнес-правил или ограничений БД), 500 (ошибка БД).

В ответах с заказами поле `active` показывает, активен ли заказ, а `allowedStatuses` содержит допустимые следующие статусы. Интерфейс использует эти поля для счётчика и кнопок управления заказами.

## Демонстрация преподавателю

1. Открыть браузер. Добавить клиента и автомобиль, создать заказ на замену масла.
2. Нажать «Начать», затем «Завершить». Выручка увеличится; в истории авто появится завершённый заказ.
3. Попробовать создать два активных заказа на одно авто или удалить авто с историей. Сервер отклонит операцию и вернёт сообщение.
4. Перезапустить приложение с PostgreSQL: записи и выручка сохранятся.
5. Открыть `http://localhost:8080/api/vehicles` и показать JSON. Объяснить цепочку: HTTP → DispatcherServlet → Controller → Service → Repository → PostgreSQL → JSON.
6. В pgAdmin показать `SELECT * FROM customers;`, `SELECT * FROM vehicles;`, `SELECT * FROM repair_orders;`.

## Изменение интерфейса без пересборки JAR

По умолчанию UI находится в `src/main/resources/static`. Чтобы обслуживать UI из внешней папки, скопируйте туда все три файла (`index.html`, `style.css`, `app.js`) и задайте при запуске `AUTOSERVICE_UI_LOCATION=file:./ui/` (папка `ui` относительно рабочей директории). Можно также указать абсолютный путь вида `file:/C:/projects/autoservice-ui/`.

После первоначальной настройки изменения файлов подхватываются при следующем обновлении страницы без пересборки и перезапуска Java. Для смены самого расположения папки потребуется перезапуск. Не вставляйте HTML в Java-строки. Встроенный UI используется по умолчанию.

## Параллельные запросы и границы решения

В отличие от однопоточного CLI, Tomcat обрабатывает запросы параллельно. Изменяющие методы сервисов и операции InMemory синхронизированы; создание ремонта дополнительно использует монитор VehicleService, чтобы не пересекаться с удалением машины. Это защищает бизнес-операции в одном экземпляре приложения, но не заменяет распределённые транзакции при нескольких экземплярах сервера. База по-прежнему контролирует уникальность госномеров, внешние ключи и единственный активный заказ на автомобиль. JDBC-соединения создаются на каждую операцию, не используется пул соединений или ORM. Для масштабирования нужны транзакции и блокировки/условные обновления в БД.

Проект учебный и по умолчанию слушает только `127.0.0.1`. Авторизации нет; не открывайте приложение в публичную сеть с реальными клиентскими данными. Spring Security, JPA, Hibernate, Dockerfile и отдельный фронтенд-фреймворк не добавлены — они не нужны для текущего задания.

## Тесты

```powershell
mvn clean verify
```

Существующие тесты сохранены. `AutoServiceApiTest` использует Spring Boot, MockMvc и профиль memory: проверяет HTTP-статусы, JSON, бизнес-правила и статические ресурсы. `JdbcRepositoryTest` требует отдельную тестовую базу `autoservice_test`; запускается при заданном `TEST_DB_URL`.

```powershell
$env:TEST_DB_URL = 'jdbc:postgresql://localhost:5432/autoservice_test'
$env:TEST_DB_USER = $env:DB_USER
$env:TEST_DB_PASSWORD = $env:DB_PASSWORD
mvn clean verify
```

GitHub Actions уже настроен на JDK 21 и временный PostgreSQL. Не используйте рабочую базу для интеграционных тестов. Всего 23 метода с @Test (5 новых); один JDBC-тест пропускается без TEST_DB_URL.

## Замечания преподавателя, учтённые в третьей аттестации

- Service-center PR #4: пакеты для веб-компонентов, не смешивать HTML и Java, понятные названия методов. Контроллеры в `web/controller`, UI — отдельные ресурсы с возможностью внешнего размещения.
- Shelter PR #2: конфигурация отдельно, не хардкодить значения окружения. Общие настройки БД в properties, пароль только из окружения.
- Plants PR #3: SQL-запросы в отдельных полях, явные импорты. JDBC-константы сохранены.
- AutoService PR #1: описания команд у провайдеров, динамический help. Сохранили реализацию второй аттестации.
- Habit-tracker PR #3: текстовых замечаний нет; в качестве архитектурного ориентира используется Spring, REST, отдельный статический UI и тесты. У нас обычный Spring MVC, а не реактивный WebFlux: JDBC блокирующий, поэтому реактивный стек не нужен.

## Что объяснить на защите

- `@SpringBootApplication` запускает конфигурацию и поиск компонентов; `@Bean` регистрирует объект в Spring; `@Profile` выбирает хранилище; DI передаёт зависимости через конструкторы.
- `@RestController` возвращает данные, а не HTML; `@RequestMapping` определяет базовый путь; `@GetMapping`, `@PostMapping`, `@PatchMapping`, `@DeleteMapping` сопоставляют HTTP-методы.
- `@RequestBody` преобразует JSON в DTO, `@PathVariable` считывает ID из URL, `@Valid` проверяет DTO, `@RestControllerAdvice` обрабатывает исключения.
- DispatcherServlet получает запрос и передаёт его нужному контроллеру. Spring MVC работает поверх Servlet API; Tomcat — контейнер сервлетов.
- Старый сервис не знает, откуда поступил вызов, из консоли или по HTTP. Репозиторий не знает о контроллере. Это разделение ответственности.
