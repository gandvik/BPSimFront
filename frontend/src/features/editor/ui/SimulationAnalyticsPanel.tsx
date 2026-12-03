import {
  Box,
  Paper,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableRow,
  Typography,
} from '@mui/material';
import type { ReactNode } from 'react';
import {
  Bar,
  BarChart,
  CartesianGrid,
  LabelList,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';

import type { ChartPointDto, SimulationResultDto } from '@/features/simulation/services/simulationService';

interface SimulationAnalyticsPanelProps {
  result: SimulationResultDto;
}

interface ChartDataPoint extends ChartPointDto {
  label: string;
  shortLabel: string;
  chartValue: number;
}

const EMPTY_VALUE = '-';
const TIME_UNIT_STEPS = [
  { label: 'сек', seconds: 1 },
  { label: 'мин', seconds: 60 },
  { label: 'ч', seconds: 3600 },
  { label: 'д', seconds: 86400 },
  { label: 'мес', seconds: 2629800 },
  { label: 'г', seconds: 31557600 },
] as const;

type TimeUnitStep = (typeof TIME_UNIT_STEPS)[number];

const formatCompactNumber = (value: number) => {
  if (value >= 100) return value.toFixed(0);
  if (value >= 10) return value.toFixed(1);
  return value.toFixed(2).replace(/\.?0+$/, '');
};

const pickTimeUnit = (value?: number | null): TimeUnitStep => {
  if (value === undefined || value === null || Number.isNaN(value) || value < 0) {
    return TIME_UNIT_STEPS[0];
  }

  for (let index = TIME_UNIT_STEPS.length - 1; index >= 0; index -= 1) {
    const candidate = TIME_UNIT_STEPS[index];
    const scaled = value / candidate.seconds;
    if (scaled >= 1 && scaled < 1000) {
      return candidate;
    }
  }

  return value >= 1000 ? TIME_UNIT_STEPS[TIME_UNIT_STEPS.length - 1] : TIME_UNIT_STEPS[0];
};

const formatDurationInUnit = (value?: number | null, unit?: TimeUnitStep) => {
  if (value === undefined || value === null || Number.isNaN(value)) return EMPTY_VALUE;
  const resolvedUnit = unit ?? pickTimeUnit(value);
  return `${formatCompactNumber(value / resolvedUnit.seconds)} ${resolvedUnit.label}`;
};

const formatDurationRangeAdaptive = (from?: number | null, to?: number | null) => {
  if (
    from === undefined ||
    from === null ||
    Number.isNaN(from) ||
    to === undefined ||
    to === null ||
    Number.isNaN(to)
  ) {
    return EMPTY_VALUE;
  }

  const unit = pickTimeUnit(Math.max(Math.abs(from), Math.abs(to)));
  return `${formatDurationInUnit(from, unit)} - ${formatDurationInUnit(to, unit)}`;
};

const pickHistogramTimeUnit = (points: ChartPointDto[] = []): TimeUnitStep => {
  const maxBound = points.reduce((currentMax, point) => {
    const lower = point.lowerBound ?? 0;
    const upper = point.upperBound ?? 0;
    return Math.max(currentMax, Math.abs(lower), Math.abs(upper));
  }, 0);

  return pickTimeUnit(maxBound);
};

const formatDurationRangeWithUnit = (
  from?: number | null,
  to?: number | null,
  unit?: TimeUnitStep,
) => {
  if (
    from === undefined ||
    from === null ||
    Number.isNaN(from) ||
    to === undefined ||
    to === null ||
    Number.isNaN(to)
  ) {
    return EMPTY_VALUE;
  }

  const resolvedUnit = unit ?? pickTimeUnit(Math.max(Math.abs(from), Math.abs(to)));
  return `${formatDurationInUnit(from, resolvedUnit)} - ${formatDurationInUnit(to, resolvedUnit)}`;
};

const formatHistogramUnitTitle = (title: string, unit: TimeUnitStep) => `${title} (${unit.label})`;

const formatHours = (value?: number | null) => {
  if (value === undefined || value === null || Number.isNaN(value)) return EMPTY_VALUE;
  return `${(value / 3600).toFixed(2)} С‡`;
};

const formatInteger = (value?: number | null) =>
  value === undefined || value === null || Number.isNaN(value)
    ? EMPTY_VALUE
    : new Intl.NumberFormat('ru-RU', { maximumFractionDigits: 0 }).format(value);

const formatSeconds = (value?: number | null) => {
  if (value === undefined || value === null || Number.isNaN(value)) return EMPTY_VALUE;
  if (value < 60) return `${Math.round(value)} сек`;
  if (value < 3600) return `${Math.round(value / 60)} мин`;
  return `${(value / 3600).toFixed(2)} ч`;
};

const formatPercent = (value?: number | null) => {
  if (value === undefined || value === null || Number.isNaN(value)) return EMPTY_VALUE;
  return `${new Intl.NumberFormat('ru-RU', { maximumFractionDigits: 2 }).format(value)}%`;
};

const formatCurrency = (value?: number | null, currency = 'USD') => {
  if (value === undefined || value === null || Number.isNaN(value)) return EMPTY_VALUE;
  return new Intl.NumberFormat('ru-RU', {
    style: 'currency',
    currency,
    maximumFractionDigits: 2,
  }).format(value);
};

const formatDateTime = (value?: string | null) => {
  if (!value) return EMPTY_VALUE;
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString('ru-RU');
};

const truncateLabel = (value: string, maxLength = 34) =>
  value.length > maxLength ? `${value.slice(0, maxLength - 1)}...` : value;

const getPointLabel = (point: ChartPointDto) => point.name ?? point.binLabel ?? EMPTY_VALUE;
const getPointValue = (point: ChartPointDto) => Number(point.value ?? point.count ?? 0);

const toChartData = (points: ChartPointDto[] = []): ChartDataPoint[] =>
  points.map((point) => {
    const label = getPointLabel(point);
    return {
      ...point,
      label,
      shortLabel: truncateLabel(label),
      chartValue: getPointValue(point),
    };
  });

const panelSx = {
  p: 2,
  border: '1px solid',
  borderColor: 'divider',
  borderRadius: 3,
  bgcolor: 'background.paper',
};

const chartShellSx = {
  mt: 1,
  p: 1.5,
  borderRadius: 2,
  bgcolor: 'rgba(255,255,255,0.035)',
  border: '1px solid',
  borderColor: 'rgba(255,255,255,0.08)',
};

const tooltipSx = {
  background: 'rgba(10, 20, 14, 0.96)',
  border: '1px solid rgba(255,255,255,0.14)',
  borderRadius: 10,
  color: '#f7fff7',
  boxShadow: '0 16px 35px rgba(0,0,0,0.28)',
};

const AnalyticsCard = ({ title, children }: { title: string; children: ReactNode }) => (
  <Paper elevation={0} sx={panelSx}>
    <Typography variant="subtitle2" fontWeight="bold" gutterBottom>
      {title}
    </Typography>
    {children}
  </Paper>
);

const EmptyChartState = () => (
  <Box sx={{ ...chartShellSx, display: 'grid', minHeight: 180, placeItems: 'center' }}>
    <Typography variant="body2" color="text.secondary">
      Нет данных для построения диаграммы
    </Typography>
  </Box>
);

const CategoryBarChartBlock = ({
  title,
  points,
  color,
  valueFormatter = formatInteger,
  testId,
}: {
  title: string;
  points: ChartPointDto[];
  color: string;
  valueFormatter?: (value?: number | null) => string;
  testId: string;
}) => {
  const data = toChartData(points);
  const height = Math.max(220, data.length * 54 + 78);

  return (
    <AnalyticsCard title={title}>
      {data.length === 0 ? (
        <EmptyChartState />
      ) : (
        <Box data-testid={testId} sx={{ ...chartShellSx, width: '100%', height }}>
          <ResponsiveContainer width="100%" height="100%">
            <BarChart
              data={data}
              layout="vertical"
              margin={{ top: 12, right: 48, left: 18, bottom: 12 }}
              barCategoryGap="28%"
            >
              <CartesianGrid stroke="rgba(255,255,255,0.12)" strokeDasharray="4 6" horizontal={false} />
              <XAxis
                type="number"
                axisLine={{ stroke: 'rgba(255,255,255,0.18)' }}
                tickLine={false}
                tick={{ fill: 'rgba(255,255,255,0.62)', fontSize: 12 }}
                tickFormatter={(value) => valueFormatter(Number(value))}
              />
              <YAxis
                type="category"
                dataKey="shortLabel"
                width={180}
                axisLine={false}
                tickLine={false}
                tick={{ fill: 'rgba(255,255,255,0.76)', fontSize: 12 }}
              />
              <Tooltip
                cursor={{ fill: 'rgba(255,255,255,0.06)' }}
                contentStyle={tooltipSx}
                formatter={(value) => valueFormatter(Number(value))}
                labelFormatter={(_, payload) => payload?.[0]?.payload?.label ?? EMPTY_VALUE}
              />
              <Bar dataKey="chartValue" fill={color} radius={[0, 8, 8, 0]} maxBarSize={34}>
                <LabelList
                  dataKey="chartValue"
                  position="right"
                  formatter={(value: unknown) => valueFormatter(Number(value))}
                  style={{ fill: 'rgba(255,255,255,0.82)', fontSize: 12, fontWeight: 700 }}
                />
              </Bar>
            </BarChart>
          </ResponsiveContainer>
        </Box>
      )}
    </AnalyticsCard>
  );
};

const HistogramChartBlock = ({
  title,
  points,
  color,
  testId,
  valueFormatter = formatInteger,
  axisLabelFormatter = (value: string) => value,
  tooltipLabelFormatter,
}: {
  title: string;
  points: ChartPointDto[];
  color: string;
  testId: string;
  valueFormatter?: (value?: number | null) => string;
  axisLabelFormatter?: (value: string) => string;
  tooltipLabelFormatter?: (point: ChartDataPoint) => string;
}) => {
  const data = toChartData(points);
  const height = data.length > 8 ? 500 : data.length > 5 ? 440 : 360;
  const xAxisHeight = data.length > 8 ? 120 : 96;

  return (
    <AnalyticsCard title={title}>
      {data.length === 0 ? (
        <EmptyChartState />
      ) : (
        <Box data-testid={testId} sx={{ ...chartShellSx, width: '100%', height }}>
          <ResponsiveContainer width="100%" height="100%">
            <BarChart data={data} margin={{ top: 20, right: 24, left: 8, bottom: 92 }} barCategoryGap="22%">
              <CartesianGrid stroke="rgba(255,255,255,0.12)" strokeDasharray="4 6" vertical={false} />
              <XAxis
                dataKey="label"
                axisLine={{ stroke: 'rgba(255,255,255,0.18)' }}
                tickLine={false}
                tick={{ fill: 'rgba(255,255,255,0.7)', fontSize: 12 }}
                angle={-28}
                textAnchor="end"
                height={xAxisHeight}
                interval={0}
                minTickGap={8}
                tickFormatter={axisLabelFormatter}
              />
              <YAxis
                allowDecimals={false}
                axisLine={false}
                tickLine={false}
                tick={{ fill: 'rgba(255,255,255,0.62)', fontSize: 12 }}
                tickFormatter={(value) => valueFormatter(Number(value))}
              />
              <Tooltip
                cursor={{ fill: 'rgba(255,255,255,0.06)' }}
                contentStyle={tooltipSx}
                formatter={(value) => valueFormatter(Number(value))}
                labelFormatter={(_, payload) => {
                  const point = payload?.[0]?.payload as ChartDataPoint | undefined;
                  if (!point) return 'Интервал';
                  if (tooltipLabelFormatter) return tooltipLabelFormatter(point);
                  return point.label;
                }}
              />
              <Bar dataKey="chartValue" fill={color} radius={[8, 8, 0, 0]} maxBarSize={72}>
                <LabelList
                  dataKey="chartValue"
                  position="top"
                  formatter={(value: unknown) => valueFormatter(Number(value))}
                  style={{ fill: 'rgba(255,255,255,0.82)', fontSize: 12, fontWeight: 700 }}
                />
              </Bar>
            </BarChart>
          </ResponsiveContainer>
        </Box>
      )}
    </AnalyticsCard>
  );
};

const SummaryTable = ({
  result,
  currencyFormatter,
}: {
  result: SimulationResultDto;
  currencyFormatter: (value?: number | null) => string;
}) => {
  const processStats = result.processStats ?? result.process ?? {};
  const rows = [
    ['Всего записей', formatInteger(result.summary.totalRecords)],
    ['Процессов', formatInteger(result.summary.processCount ?? result.process?.processCount)],
    ['Завершено процессов', formatInteger(result.summary.completedProcessCount ?? result.process?.completedCount)],
    ['Ошибок процессов', formatInteger(result.summary.failedProcessCount ?? result.process?.failedCount)],
    ['Первое событие', formatDateTime(result.summary.firstEventAt)],
    ['Последнее завершение', formatDateTime(result.summary.lastFinishAt)],
    ['Длительность симуляции', formatDurationInUnit(result.summary.simulationTimeSec)],
    ['Нераспознанных строк', formatInteger(result.summary.unknownLines)],
    ['Средняя длительность процесса', formatDurationInUnit(processStats.avgDurationSec)],
    ['Минимальная длительность процесса', formatDurationInUnit(processStats.minDurationSec)],
    ['Максимальная длительность процесса', formatDurationInUnit(processStats.maxDurationSec)],
    ['Общая наблюдаемая стоимость', currencyFormatter(result.summary.totalObservedCost)],
    ['Минимальная стоимость процесса', currencyFormatter(processStats.minCost)],
    ['Средняя стоимость процесса', currencyFormatter(processStats.avgCost)],
    ['Максимальная стоимость процесса', currencyFormatter(processStats.maxCost)],
  ];

  return (
    <Table size="small">
      <TableBody>
        {rows.map(([label, value]) => (
          <TableRow key={label}>
            <TableCell sx={{ fontWeight: 600 }}>{label}</TableCell>
            <TableCell>{value}</TableCell>
          </TableRow>
        ))}
      </TableBody>
    </Table>
  );
};

export const SimulationAnalyticsPanel = ({ result }: SimulationAnalyticsPanelProps) => {
  const scenarioCurrency =
    result.currency && /^[A-Z]{3}$/.test(result.currency.trim().toUpperCase())
      ? result.currency.trim().toUpperCase()
      : "USD";
  const formatScenarioCurrency = (value?: number | null) => formatCurrency(value, scenarioCurrency);
  const activities = result.activities ?? [];
  const resources = result.resources ?? [];
  const charts = result.charts ?? {
    activityCounts: [],
    activityAvgDurations: [],
    resourceBlocks: [],
    processDurationHistogram: [],
    processWaitingHistogram: [],
    processCostHistogram: [],
    processCycleTimeHistogram: [],
  };
  const processDurationHistogramUnit = pickHistogramTimeUnit(charts.processDurationHistogram ?? []);
  const processWaitingHistogramUnit = pickHistogramTimeUnit(charts.processWaitingHistogram ?? []);
  const processCycleHistogramUnit = pickHistogramTimeUnit(charts.processCycleTimeHistogram ?? []);

  return (
    <Box sx={{ mt: 2, display: 'grid', gap: 2 }}>
      <AnalyticsCard title="Сводка по эксперименту">
        <SummaryTable result={result} currencyFormatter={formatScenarioCurrency} />
      </AnalyticsCard>

      <Box sx={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(360px, 1fr))', gap: 2 }}>
        <AnalyticsCard title="Статистика по активностям">
          <Box sx={{ overflow: 'auto' }}>
            <Table size="small">
              <TableHead>
                <TableRow>
                  <TableCell>Активность</TableCell>
                  <TableCell align="right">Количество</TableCell>
                  <TableCell align="right">Сред. время</TableCell>
                  <TableCell align="right">Мин. время</TableCell>
                  <TableCell align="right">Макс. время</TableCell>
                  <TableCell align="right">Сред. ожидание</TableCell>
                  <TableCell align="right">Мин. ожидание</TableCell>
                  <TableCell align="right">Макс. ожидание</TableCell>
                  <TableCell align="right">Сред. стоимость</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {activities.map((activity) => (
                  <TableRow key={activity.name}>
                    <TableCell>{activity.name}</TableCell>
                    <TableCell align="right">{formatInteger(activity.count)}</TableCell>
                    <TableCell align="right">{formatDurationInUnit(activity.avgDurationSec)}</TableCell>
                    <TableCell align="right">{formatDurationInUnit(activity.minDurationSec)}</TableCell>
                    <TableCell align="right">{formatDurationInUnit(activity.maxDurationSec)}</TableCell>
                    <TableCell align="right">{formatDurationInUnit(activity.avgWaitingSec)}</TableCell>
                    <TableCell align="right">{formatDurationInUnit(activity.minWaitingSec)}</TableCell>
                    <TableCell align="right">{formatDurationInUnit(activity.maxWaitingSec)}</TableCell>
                    <TableCell align="right">{formatScenarioCurrency(activity.avgCost)}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </Box>
        </AnalyticsCard>

        <AnalyticsCard title="Статистика по ресурсам">
          <Box sx={{ overflow: 'auto' }}>
            <Table size="small">
              <TableHead>
                <TableRow>
                  <TableCell>Ресурс</TableCell>
                  <TableCell align="right">Блокировки</TableCell>
                  <TableCell align="right">Сигналы доступности</TableCell>
                  <TableCell align="right">Работа</TableCell>
                  <TableCell align="right">Утилизация</TableCell>
                  <TableCell align="right">Стоимость</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {resources.map((resource) => (
                  <TableRow key={resource.name}>
                    <TableCell>{resource.name}</TableCell>
                    <TableCell align="right">{formatInteger(resource.blockCount)}</TableCell>
                    <TableCell align="right">{formatInteger(resource.availableCount)}</TableCell>
                    <TableCell align="right">{formatDurationInUnit(resource.observedWorkTimeSec)}</TableCell>
                    <TableCell align="right">{formatPercent(resource.utilizationPercent)}</TableCell>
                    <TableCell align="right">{formatScenarioCurrency(resource.observedCost)}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </Box>
        </AnalyticsCard>
      </Box>

      <Box sx={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(330px, 1fr))', gap: 2 }}>
        <CategoryBarChartBlock
          title="Количество выполнений активностей"
          points={charts.activityCounts ?? []}
          color="#4f9cf9"
          testId="activity-count-chart"
        />
        <CategoryBarChartBlock
          title="Средняя длительность активностей"
          points={charts.activityAvgDurations ?? []}
          color="#4ade80"
          valueFormatter={formatDurationInUnit}
          testId="activity-duration-chart"
        />
        <CategoryBarChartBlock
          title="Блокировки ресурсов"
          points={charts.resourceBlocks ?? []}
          color="#fb923c"
          testId="resource-blocks-chart"
        />
      </Box>

      <Box sx={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(520px, 1fr))', gap: 2 }}>
        <HistogramChartBlock
          title={formatHistogramUnitTitle("Гистограмма длительности процессов", processDurationHistogramUnit)}
          points={charts.processDurationHistogram ?? []}
          color="#8b5cf6"
          testId="process-duration-histogram"
          tooltipLabelFormatter={(point) => formatDurationRangeWithUnit(point.lowerBound, point.upperBound, processDurationHistogramUnit)}
          axisLabelFormatter={(value) => {
            const [from, to] = value.split('-');
            const left = Number(from);
            const right = Number(to);
            if (Number.isNaN(left) || Number.isNaN(right)) return value;
            return formatDurationRangeWithUnit(left, right, processDurationHistogramUnit);
          }}
        />
        <HistogramChartBlock
          title={formatHistogramUnitTitle("Гистограмма ожидания процессов", processWaitingHistogramUnit)}
          points={charts.processWaitingHistogram ?? []}
          color="#22c55e"
          testId="process-waiting-histogram"
          tooltipLabelFormatter={(point) => formatDurationRangeWithUnit(point.lowerBound, point.upperBound, processWaitingHistogramUnit)}
          axisLabelFormatter={(value) => {
            const [from, to] = value.split('-');
            const left = Number(from);
            const right = Number(to);
            if (Number.isNaN(left) || Number.isNaN(right)) return value;
            return formatDurationRangeWithUnit(left, right, processWaitingHistogramUnit);
          }}
        />
        <HistogramChartBlock
          title="Гистограмма стоимости процессов"
          points={charts.processCostHistogram ?? []}
          color="#f59e0b"
          testId="process-cost-histogram"
          valueFormatter={formatScenarioCurrency}
        />
        <HistogramChartBlock
          title={formatHistogramUnitTitle("Гистограмма cycle time", processCycleHistogramUnit)}
          points={charts.processCycleTimeHistogram ?? []}
          color="#38bdf8"
          testId="process-cycle-time-histogram"
          tooltipLabelFormatter={(point) => formatDurationRangeWithUnit(point.lowerBound, point.upperBound, processCycleHistogramUnit)}
          axisLabelFormatter={(value) => {
            const [from, to] = value.split('-');
            const left = Number(from);
            const right = Number(to);
            if (Number.isNaN(left) || Number.isNaN(right)) return value;
            return formatDurationRangeWithUnit(left, right, processCycleHistogramUnit);
          }}
        />
      </Box>
    </Box>
  );
};
