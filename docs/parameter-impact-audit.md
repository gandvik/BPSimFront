# Parameter Impact Audit

This matrix documents which editable parameters affect simulator output, analytics, and heatmap in the BPSim-only pipeline.

| Area | Parameter | Payload path | Runnable BPMN/BPSim target | Expected effect |
| --- | --- | --- | --- | --- |
| Task | Name | `tasks[].name` | BPMN task label | Display label only; does not change timing or cost metrics. |
| Task | Duration/distribution | `tasks[].timeParameters.duration` | BPSim `ElementParameters -> TimeParameters -> Duration` | Changes activity duration tables/charts and heatmap execution time. |
| Task | Fixed/unit cost | `tasks[].costParameters` | BPSim `ElementParameters -> CostParameters` | Changes configured task cost and heatmap cost. |
| Task | Assigned resources | `tasks[].resourceParameters.resourceAssignmentExpression` | BPSim `ElementParameters -> ResourceParameters -> ResourceAssignmentExpression` | Changes resource blocking, utilization, and task waiting behavior. |
| Gateway | Flow probabilities | `gateways[].flows[].probability` | BPSim `ElementParameters -> ControlParameters -> Probability` | Changes branch counts and downstream activity statistics. |
| Resource | Name | `resources[].name` | BPSim `ResourceParameters -> ResourceName` | Changes resource names in analytics tables/charts. |
| Resource | Quantity | `resources[].resourceParameters.quantity` | BPSim `ResourceParameters -> Quantity/Amount` | Changes resource availability, blocking, and utilization. |
| Resource | Cost per hour | `resources[].costParameters.unitCost` | BPSim `ResourceParameters -> CostPerHour` | Available to simulator/resource costing; does not change strict heatmap cost unless task cost changes. |
| Resource | Working calendar | `resources[].resourceParameters.availability` | BPSim `ResourceParameters -> CalendarRef` | Changes resource availability windows and resulting delays/blocking. |
| Calendar | Working hours | `calendars[].timeSegments` | BPSim `CalendarParameters -> AvailableTime -> TimeTable -> TimeSegment` | Changes availability of resources linked to that calendar. |
| Calendar | Exceptions | `calendars[].holidays` | BPSim calendar exception payload | Stored in BPSim and affects availability after save/reload. |
| Global | Run count | `scenario.runCount` | BPSim `ScenarioParameters -> ProcessInstances` | Changes total simulated instances and counts. |
| Global | Start time | `scenario.startTime` | BPSim `ScenarioParameters -> StartDateTime` | Changes simulation start timestamp. |
| Global | Currency | `scenario.baseCurrency` | BPSim `ScenarioParameters -> BaseCurrency` | Changes currency metadata. |
| Global | Time unit / warmup / result interval / seed | `scenario.*` | BPSim `ScenarioParameters` | Controls simulator runtime configuration and reproducibility. |

Validation coverage:

- `BPMN2XmlParserTest` verifies direct BPSim parsing of task durations, resources, calendars, and gateway probabilities.
- `HeatmapCsvServiceTest` verifies strict BPMN/BPSim heatmap values and empty metric cells when configured values are absent.
- `SimulationIntegrationServiceTest` verifies runnable BPMN save/run behavior and deterministic embedded simulation output.
