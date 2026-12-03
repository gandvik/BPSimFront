# MCP Workflow Guide

This project already has working MCP services configured in `.codex/config.toml`:

- `filesystem`
- `memory`
- `playwright`
- `sequential-thinking`

This note explains how we use them in day-to-day work on LetiSim.

## 1. Project Memory

Use MCP memory for facts that should survive across long debugging and delivery sessions.

Recommended memory buckets:

- Reference BPMN files
- Known fixed issues
- Known open issues
- Demo smoke checks
- Important assumptions about BPSim, analytics, and heatmap sources

Current reference set:

- Old baseline BPMN:
  - `examples/business-strategies/credit_card_application.bpmn`
- Teacher BPSim baseline:
  - `examples/teacher-bpsim/credit_card_application.bpmn`
- Teacher original copy:
  - `examples/teacher-bpsim/credit_card_application_teacher_original.bpmn`
- Teacher-compatible cost demo:
  - `examples/business-strategies/credit_card_teacher_demo_costs.bpmn`

## 2. Playwright Smoke Tests

These are the three highest-value browser smoke checks before a demo.

### Smoke 1: Simulation Run

Goal:
- prove that BPMN upload, save, and simulation run still work end to end

Steps:
1. Open the frontend.
2. Upload one of the reference BPMN files.
3. Press `Run`.
4. Verify that analytics panels appear.
5. Verify that `storage/runs/{jobId}` contains:
   - `model.bpmn`
   - `events.csv`
   - `heatmap.csv`

Expected:
- no generic error toast
- analytics cards, charts, and tables are populated

### Smoke 2: Heatmap Integrity

Goal:
- prove that heatmap uses real BPMN/BPSim or event data instead of fake defaults

Steps:
1. Run a simulation successfully.
2. Open heatmap from the UI.
3. Switch between:
   - `Execution Time`
   - `Cost`
   - `Resource Utilization`
4. Compare the result with:
   - configured values in BPMN/BPSim
   - `storage/runs/{jobId}/heatmap.csv`

Expected:
- `executiontime` follows configured BPMN/BPSim duration
- `cost` follows configured BPMN/BPSim cost
- `resourceutilization` is active only when `events.csv` produced data
- elements with no metric stay in base BPMN color

### Smoke 3: Form Persistence

Goal:
- prove that edits do not disappear when switching between elements

Steps:
1. Open a task and change duration, resources, or cost.
2. Save.
3. Switch to another element and back.
4. Repeat for:
   - a resource
   - a calendar
   - a gateway

Expected:
- `Save` becomes enabled after real edits
- values remain visible after switching away and back
- no silent reset to old values

## 3. Filesystem Audits

Use filesystem MCP for quick audits instead of manual browsing.

Best uses:

- inspect example BPMN coverage
- check docs and examples after migrations
- inspect `storage/runs/*` output after smoke runs
- verify whether a bug is frontend-only, backend-only, or output-file-related

Recommended audit checklist:

1. `examples/`
   - reference BPMN files exist
   - demo files are present
2. `docs/`
   - heatmap source rules documented
   - parameter impact audit documented
3. `storage/runs/`
   - newest run has `model.bpmn`, `events.csv`, `heatmap.csv`
4. `tools/letitsim/`
   - external simulator jar exists when required

## 4. Practical Rule

Use MCP in this order:

1. `filesystem` to inspect facts
2. `memory` to preserve important project knowledge
3. `playwright` to confirm real UI behavior
4. `sequential-thinking` only when the bug chain is genuinely multi-stage

That keeps the workflow fast, factual, and repeatable.
