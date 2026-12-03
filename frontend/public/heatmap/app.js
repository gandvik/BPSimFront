const METRIC_CONFIG = {
  executionTime: { unit: 'сек', label: 'Время выполнения' },
  cost: { unit: 'у.е.', label: 'Стоимость' },
  resourceUtilization: { unit: '%', label: 'Загрузка ресурсов' },
};

const METRIC_ORDER = ['executionTime', 'cost', 'resourceUtilization'];
const MIN_ZOOM = 0.25;
const MAX_ZOOM = 4;
const WHEEL_ZOOM_STEP = 1.12;
const NO_DATA_FILL = '#f8fafc';
const NO_DATA_STROKE = '#1f2937';
const HEATMAP_STROKE = 'rgba(15,23,42,0.55)';

let viewer = null;
let metricsData = [];
let importedMetricsData = [];
let bpmnElementIds = [];
let tooltipsReady = false;

const metricSelect = document.getElementById('metric-select');
const legendContainer = document.getElementById('legend-container');
const tooltip = document.getElementById('tooltip');
const canvasContainer = document.getElementById('canvas');
const toolbar = document.querySelector('.toolbar');

canvasContainer?.addEventListener('wheel', handleCanvasWheel, { passive: false });

metricSelect?.addEventListener('change', () => {
  if (viewer && metricsData.length) {
    renderHeatmap();
  }
});

void loadAutomaticHeatmap();

async function loadAutomaticHeatmap() {
  const params = new URLSearchParams(window.location.search);
  const jobId = params.get('jobId');
  const apiBase = params.get('apiBase') || 'http://localhost:8080/api';

  if (!jobId) {
    setLoadStatus('Откройте тепловую карту из результата симуляции.', true);
    return;
  }

  setLoadStatus('Загружаем данные тепловой карты из симуляции...');

  try {
    const response = await fetch(`${apiBase.replace(/\/$/, '')}/simulations/${encodeURIComponent(jobId)}/heatmap-data`);
    if (!response.ok) {
      const errorText = await readErrorMessage(response);
      throw new Error(errorText || `HTTP ${response.status}`);
    }

    const data = await response.json();
    applyCsv(data.csv);
    await renderBpmn(data.bpmnXml);
    updateMetricAvailability();
    renderHeatmap();
  } catch (error) {
    setLoadStatus(`Не удалось загрузить автоматическую карту: ${error.message}`, true);
  }
}

async function readErrorMessage(response) {
  const copy = response.clone();
  try {
    const data = await copy.json();
    return data.detailedMessage || data.message || data.error || data.title;
  } catch (_) {
    return response.text();
  }
}

async function renderBpmn(xml) {
  if (!viewer) {
    viewer = new BpmnJS({ container: '#canvas' });
  }

  await viewer.importXML(xml);
  canvasContainer.querySelector('.empty-state')?.remove();
  await waitForPaint();

  const registry = viewer.get('elementRegistry');
  bpmnElementIds = registry
    .getAll()
    .filter((element) => isHeatmapTarget(element))
    .map((element) => element.id);

  syncMetricsWithCurrentDiagram();
  fitDiagramToCanvas();
  setupTooltips();
}

function applyCsv(text) {
  importedMetricsData = parseCsv(text)
    .map((row) => createMetricDto(row.elementid, row.executiontime, row.cost, row.resourceutilization));
  syncMetricsWithCurrentDiagram();
}

function syncMetricsWithCurrentDiagram() {
  metricsData = bpmnElementIds.length === 0
    ? [...importedMetricsData]
    : importedMetricsData.filter((dto) => bpmnElementIds.includes(dto.elementId));
}

function updateMetricAvailability() {
  if (!metricSelect) return;

  const availableMetrics = new Set(METRIC_ORDER.filter((metric) => hasMetricValues(metric)));

  Array.from(metricSelect.options).forEach((option) => {
    const metric = option.value;
    const available = availableMetrics.has(metric);
    option.disabled = !available;
    option.textContent = available
      ? METRIC_CONFIG[metric]?.label ?? option.textContent
      : `${METRIC_CONFIG[metric]?.label ?? option.textContent} (нет данных)`;
  });

  if (!availableMetrics.has(metricSelect.value)) {
    metricSelect.value = METRIC_ORDER.find((metric) => availableMetrics.has(metric)) || 'executionTime';
  }

  const unavailableLabels = METRIC_ORDER
    .filter((metric) => !availableMetrics.has(metric))
    .map((metric) => METRIC_CONFIG[metric].label);

  setMetricNotice(unavailableLabels.length
    ? `Нет данных для: ${unavailableLabels.join(', ')}. Эти метрики не раскрашиваются.`
    : '');
}

function hasMetricValues(metric) {
  return metricsData.some((item) => Number.isFinite(item.metrics[metric]));
}

function waitForPaint() {
  return new Promise((resolve) => {
    requestAnimationFrame(() => requestAnimationFrame(resolve));
  });
}

function fitDiagramToCanvas() {
  const canvas = viewer.get('canvas');
  canvas.resized();
  canvas.zoom('fit-viewport');
}

function handleCanvasWheel(event) {
  event.preventDefault();
  if (!viewer) return;

  const canvas = viewer.get('canvas');
  const currentZoom = Number(canvas.zoom());
  const viewbox = canvas.viewbox();
  if (!Number.isFinite(currentZoom) || currentZoom <= 0 || !viewbox) return;

  const bounds = canvasContainer.getBoundingClientRect();
  const localX = event.clientX - bounds.left;
  const localY = event.clientY - bounds.top;
  if (!Number.isFinite(localX) || !Number.isFinite(localY)) return;

  const nextZoom = clamp(
    currentZoom * (event.deltaY < 0 ? WHEEL_ZOOM_STEP : 1 / WHEEL_ZOOM_STEP),
    MIN_ZOOM,
    MAX_ZOOM,
  );

  canvas.zoom(nextZoom, {
    x: viewbox.x + localX / currentZoom,
    y: viewbox.y + localY / currentZoom,
  });
}

function parseCsv(text) {
  const lines = text.split(/\r\n|\n/).filter((line) => line.trim());
  if (lines.length < 1) {
    throw new Error('CSV пуст или без заголовка');
  }

  const headers = lines[0].split(',').map((header) => header.trim().toLowerCase());
  const required = ['elementid', 'executiontime', 'cost', 'resourceutilization'];
  const missing = required.filter((key) => !headers.includes(key));
  if (missing.length) {
    throw new Error(`Нет колонок: ${missing.join(', ')}`);
  }

  return lines.slice(1).map((line) => {
    const values = line.split(',').map((value) => value.trim());
    return headers.reduce((row, header, index) => {
      row[header] = values[index] ?? '';
      return row;
    }, {});
  });
}

function createMetricDto(id, time, cost, util) {
  return {
    elementId: id,
    metrics: {
      executionTime: parseMetricValue(time),
      cost: parseMetricValue(cost),
      resourceUtilization: parseMetricValue(util),
    },
  };
}

function parseMetricValue(value) {
  if (value == null || String(value).trim() === '') {
    return null;
  }

  const parsed = Number(String(value).trim().replace(',', '.'));
  return Number.isFinite(parsed) ? parsed : null;
}

function renderHeatmap() {
  if (!viewer) {
    setLoadStatus('BPMN/XML не загружен.', true);
    return;
  }

  if (!metricsData.length) {
    setLoadStatus('Нет CSV-метрик для элементов текущей диаграммы.', true);
    return;
  }

  const metric = metricSelect?.value || 'executionTime';
  const registry = viewer.get('elementRegistry');
  const metricsMap = new Map(metricsData.map((item) => [item.elementId, item.metrics[metric]]));
  const range = getMetricRange(metric);

  if (!range) {
    registry.forEach((element) => {
      if (isHeatmapTarget(element)) {
        paintElement(element, null);
      }
    });
    legendContainer.style.display = 'none';
    setLoadStatus('');
    setMetricNotice(`Для метрики "${METRIC_CONFIG[metric]?.label ?? metric}" нет значений.`);
    return;
  }

  registry.forEach((element) => {
    if (!isHeatmapTarget(element)) return;
    const value = metricsMap.get(element.id);
    paintElement(element, value == null ? null : getGradientColor(value, range));
  });

  updateLegend(metric, range);
  legendContainer.style.display = 'flex';
  setLoadStatus('');
}

function paintElement(element, color) {
  const registry = viewer?.get('elementRegistry');
  const graphics = registry?.getGraphics(element) || element.gfx;
  const selector = '.djs-visual rect, .djs-visual circle, .djs-visual path, .djs-visual polygon';
  const shapes = graphics?.querySelectorAll(selector)
    || document.querySelectorAll(`[data-element-id="${cssEscape(element.id)}"] ${selector}`);

  shapes.forEach((shape) => {
    const hasMetricColor = typeof color === 'string' && color.trim() !== '';
    shape.style.fill = hasMetricColor ? color : NO_DATA_FILL;
    shape.style.stroke = hasMetricColor ? HEATMAP_STROKE : NO_DATA_STROKE;
    shape.style.strokeWidth = '2px';
  });
}

function cssEscape(value) {
  if (window.CSS?.escape) return CSS.escape(value);
  return String(value).replace(/"/g, '\\"');
}

function isHeatmapTarget(element) {
  return element.type?.includes('Task')
    || element.type?.includes('Activity')
    || element.type?.includes('SubProcess');
}

function getMetricRange(type) {
  const values = metricsData
    .map((item) => item.metrics[type])
    .filter((value) => Number.isFinite(value));

  if (!values.length) {
    return null;
  }

  const min = Math.min(...values);
  const max = Math.max(...values);
  if (min === max) {
    return { min: Math.min(0, min), max: max <= 0 ? 1 : max };
  }
  return { min, max };
}

function getGradientColor(value, range) {
  const { min, max } = range;
  const pct = clamp((value - min) / (max - min), 0, 1);
  return `hsl(${120 * (1 - pct)}, 85%, 55%)`;
}

function updateLegend(type, range) {
  const unit = METRIC_CONFIG[type].unit;
  document.getElementById('legend-start').textContent = `${formatMetricValue(range.min)} ${unit}`;
  document.getElementById('legend-end').textContent = `${formatMetricValue(range.max)} ${unit}`;
}

function formatMetricValue(value) {
  return Number.isInteger(value) ? String(value) : value.toFixed(2);
}

function formatTooltipMetric(value, unit) {
  if (value == null || !Number.isFinite(value)) {
    return 'нет значения';
  }
  return `${formatMetricValue(value)}${unit ? ` ${unit}` : ''}`;
}

function setupTooltips() {
  if (tooltipsReady) return;
  const bus = viewer.get('eventBus');

  bus.on('element.hover', (event) => {
    const data = metricsData.find((metric) => metric.elementId === event.element.id);
    const name = event.element.businessObject?.name || event.element.id;
    tooltip.innerHTML = data
      ? `<strong>${escapeHtml(name)}</strong><br>Время: ${formatTooltipMetric(data.metrics.executionTime, 'сек')}<br>Стоимость: ${formatTooltipMetric(data.metrics.cost, '')}<br>Загрузка: ${formatTooltipMetric(data.metrics.resourceUtilization, '%')}`
      : `<strong>${escapeHtml(name)}</strong><br><em>Нет данных</em>`;
    tooltip.style.display = 'block';
  });

  bus.on('element.out', () => {
    tooltip.style.display = 'none';
  });

  bus.on('element.move', (event) => {
    if (tooltip.style.display === 'block') {
      tooltip.style.left = `${event.originalEvent.pageX + 14}px`;
      tooltip.style.top = `${event.originalEvent.pageY + 14}px`;
    }
  });

  tooltipsReady = true;
}

function setLoadStatus(message, isError = false) {
  if (!canvasContainer) return;

  let state = canvasContainer.querySelector('.empty-state');
  if (!message) {
    state?.remove();
    return;
  }

  if (!state) {
    state = document.createElement('div');
    state.className = 'empty-state';
    canvasContainer.appendChild(state);
  }

  state.classList.toggle('is-error', isError);
  state.innerHTML = `<h2>${isError ? 'Ошибка тепловой карты' : 'Тепловая карта'}</h2><p>${escapeHtml(message)}</p>`;
}

function setMetricNotice(message) {
  if (!toolbar) return;

  let notice = toolbar.querySelector('.metric-notice');
  if (!message) {
    notice?.remove();
    return;
  }

  if (!notice) {
    notice = document.createElement('div');
    notice.className = 'metric-notice';
    toolbar.appendChild(notice);
  }

  notice.textContent = message;
}

function clamp(value, min, max) {
  if (!Number.isFinite(value)) return min;
  return Math.min(Math.max(value, min), max);
}

function escapeHtml(value) {
  return String(value)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#039;');
}
