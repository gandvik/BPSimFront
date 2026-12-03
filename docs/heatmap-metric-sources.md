# Heatmap Metric Sources

This note documents the allowed sources for heatmap values in the BPSim-only flow.

## Configured metrics

These metrics are model configuration, not simulation outcomes.

- `executiontime`
  - source: BPMN/BPSim `Duration`
- `cost`
  - source: BPSim `FixedCost`
  - fallback: BPSim `UnitCost`

Important rules:

- generated runnable defaults such as `60` and `0` are not shown as real user data;
- random seed may affect simulation outcomes, but must not change configured `executiontime` or `cost`;
- if BPMN/BPSim has no configured value, the heatmap cell stays empty.

## Post-simulation metric

- `resourceutilization`
  - source: explicit BPMN/BPSim `ResourceUtilization` / `ResourceUtilisation`
  - fallback: calculated from `events.csv` after simulation

If no value exists in BPMN and no simulation events are available, the metric stays empty and the heatmap element keeps the base BPMN color.

## Files to use for verification

- Old BPMN/BPSim baseline:
  - `examples/business-strategies/credit_card_application.bpmn`
- Teacher BPSim example:
  - `examples/teacher-bpsim/credit_card_application.bpmn`
  - or `examples/teacher-bpsim/credit_card_application_teacher_original.bpmn`
- Teacher-compatible cost demo:
  - `examples/business-strategies/credit_card_teacher_demo_costs.bpmn`

## Expected verification flow

1. Read configured duration/cost from BPMN/BPSim.
2. Run simulation.
3. Compare `storage/runs/{jobId}/heatmap.csv` with the configured values.
4. Open heatmap UI and confirm:
   - `executiontime` matches BPMN/BPSim;
   - `cost` matches BPMN/BPSim;
   - `resourceutilization` is active only when BPMN or `events.csv` provides data.
