# Credit Card Demo BPMN Variants

These files are meant for demonstrating that process parameters really affect analytics tables, charts, histograms, and the heatmap.

## Base credit-card format

The files below are based on `credit_card_application.bpmn`: BPMN structure, task ids, and sequence flow ids stay the same; only BPSim parameters change.

| File | What changed | Expected effect |
| --- | --- | --- |
| `credit_card_demo_01_fast_auto.bpmn` | Faster tasks `90 / 240 / 5`, lower cost `3 / 8 / 0`, approve `0.90`, more resources `Clerk=4`, `Manager=2`. | Lower execution time, fewer rejects, heatmap mostly green/yellow. |
| `credit_card_demo_02_manager_bottleneck.bpmn` | Manual approval is much slower and more expensive: duration `2400`, cost `25`, approve `0.85`, only one manager. | `Task_Manual_Approval` becomes the main bottleneck by time, cost, and utilization. |
| `credit_card_demo_03_risk_heavy_rejects.bpmn` | Heavy history check: duration `1500`, cost `15`, more rejects `Flow_Reject=0.55`, `Clerk=1`, `Manager=2`. | More traffic goes through reject flow; history check dominates time and cost. |
| `credit_card_demo_04_resource_calendar_pressure.bpmn` | Both resources limited to one unit and shorter working calendars. | Waiting time and blocking grow because resource availability is tighter. |

## Teacher-compatible BPSim format

| File | What changed | Expected effect |
| --- | --- | --- |
| `credit_card_teacher_demo_costs.bpmn` | Copy of the teacher-style BPMN with non-zero BPSim configured costs: `6 / 8 / 1 / 2 / 18 / 14`. | Heatmap metric “Стоимость” becomes visibly different on the teacher-compatible BPSim format. |

The local `examples/teacher-bpsim/credit_card_application.bpmn` stays the teacher-origin reference file. If it contains configured zero cost, then a zero-cost heatmap is the correct result.

## How to demonstrate

1. Load one demo BPMN.
2. Run simulation without manual editing.
3. Compare analytics tables, charts, and histograms with the base `credit_card_application.bpmn`.
4. Open the heatmap and switch between:
   - `Время выполнения`
   - `Стоимость`
   - `Загрузка ресурсов`

Important: the heatmap does not invent values. If a metric is missing in BPMN/BPSim or events, it stays empty.
