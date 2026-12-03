# Embedded vs letitsim-main comparison

- BPMN: `examples/business-strategies/credit_card_application.bpmn`
- Seed: `12345`
- Process instances: `100`

## What matched

- Process count: `100` vs `100`
- Completed processes: `100` vs `100`
- Task configured duration and cost:
  - `Task_Check_History`: `300` / `5`
  - `Task_Manual_Approval`: `1200` / `10`
  - `Task_Reject`: `10` / `0`

## What differs

| Metric | letitsim-main | LetiPracticeTask17-v2 | Delta | Suspected cause |
| --- | ---: | ---: | ---: | --- |
| Avg process duration | 460094.33 | 580291.35 | 120197.02 | embedded event accounting / waiting split |
| Avg process waiting | 121776.91 | 131797.66 | 10020.75 | waiting-time aggregation semantics |
| Avg process cost | 48.98 | 49.70 | 0.72 | cost aggregation rounding / resource cost accounting |
| Total observed cost | 4897.96 | 4970.22 | 72.26 | resource cost aggregation |

## Heatmap

- `executiontime`: matches configured BPMN/BPSim values
- `cost`: matches configured BPMN/BPSim values
- `resourceutilization`: differs because it is derived from each run's `events.csv`

## Notes

- The reference comparison uses a temporary compatibility copy of the same BPMN only for `letitsim-main` parsing.
- The source BPMN file is not modified.
