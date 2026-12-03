# Примеры бизнес-стратегий

В этой папке лежат BPMN-примеры для симуляции и отдельные CSV-файлы для тепловой карты. У каждого BPMN теперь есть `BPMNDiagram`, поэтому файл должен открываться в визуальном просмотрщике тепловой карты без ошибки `no diagram to display`.

CSV-файлы имеют формат:

```csv
elementid,executiontime,cost,resourceutilization
Task_Docs,390,150,48
```

Как использовать тепловую карту:

1. Откройте фронт проекта.
2. Нажмите `Тепловая карта`.
3. Нажмите `Загрузить BPMN` и выберите один из `.bpmn` файлов.
4. Нажмите `Загрузить CSV` и выберите одноимённый файл `*_heatmap.csv`.
5. Выберите метрику: время выполнения, стоимость или загрузка ресурса.
6. Нажмите `Построить карту`.

Готовые сценарии:

1. `strategy_01_fast_track.bpmn` + `strategy_01_fast_track_heatmap.csv` - быстрый кредитный поток с короткими задачами.
2. `strategy_02_manager_bottleneck.bpmn` + `strategy_02_manager_bottleneck_heatmap.csv` - узкое место на ручном согласовании.
3. `strategy_03_backoffice_overload.bpmn` + `strategy_03_backoffice_overload_heatmap.csv` - перегрузка операторов и risk engine.
4. `strategy_04_balanced_growth.bpmn` + `strategy_04_balanced_growth_heatmap.csv` - более ровный сценарий для сравнения.
5. `strategy_05_risk_heavy_review.bpmn` + `strategy_05_risk_heavy_review_heatmap.csv` - тяжёлая риск-проверка.
6. `strategy_06_ecommerce_returns.bpmn` + `strategy_06_ecommerce_returns_heatmap.csv` - возвраты в e-commerce с дорогой проверкой fraud.
7. `strategy_07_hospital_triage.bpmn` + `strategy_07_hospital_triage_heatmap.csv` - больничный триаж с узким местом в лаборатории и у врача.
8. `strategy_08_supply_chain_restock.bpmn` + `strategy_08_supply_chain_restock_heatmap.csv` - пополнение склада с контролем качества и возвратом поставщику.

Также есть базовый пример `credit_card_application.bpmn` и CSV `credit_card_application_heatmap.csv`.
