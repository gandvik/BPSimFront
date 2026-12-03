# LetiPracticeTask17-v2

Это актуальная объединённая версия приложения.

Состав:

- `src/main/java` - Java backend, REST API, парсинг логов, расчёт DTO и встроенный движок симуляции;
- `frontend` - React/Vite интерфейс;
- `frontend/public/heatmap` - тепловая карта BPMN;
- `examples/business-strategies` - примеры BPMN для проверки аналитики.

Запуск backend:

```cmd
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

Запуск frontend:

```cmd
cd frontend
npm install
npm run dev
```
