package api.service.analytics;

import api.model.analytics.Event;
import java.util.Locale;
import java.util.Map;

public final class ObservedMetricsSupport {

    private ObservedMetricsSupport() {
    }

    public static Double parseDouble(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    public static Double resolveObservedWorkDuration(Event event, Double fallbackDuration) {
        if (fallbackDuration == null) {
            return null;
        }
        return resolveObservedWorkDuration(event, fallbackDuration.doubleValue());
    }

    public static Double resolveObservedWorkDuration(Event event, double fallbackDuration) {
        Double explicitDuration = parseDouble(event.getAttributes().get("duration"));
        if (explicitDuration != null) {
            return explicitDuration;
        }
        Double idle = parseDouble(event.getAttributes().get("idleForSec"));
        if (idle != null) {
            return Math.max(0.0, fallbackDuration - idle);
        }
        return fallbackDuration;
    }

    public static Double resolveWaitingDuration(Event event, Double leadDuration, Double observedWorkDuration) {
        Double idle = parseDouble(event.getAttributes().get("idleForSec"));
        if (idle != null) {
            return Math.max(0.0, idle);
        }
        if (leadDuration != null && observedWorkDuration != null) {
            return Math.max(0.0, leadDuration - observedWorkDuration);
        }
        return null;
    }

    public static String resolveEffectiveResource(
            Event event,
            String activityKey,
            String activityId,
            Map<String, String> resourceHints,
            Map<String, String> resourceAssignments
    ) {
        return firstNonBlank(
                event.getResourceName(),
                event.getResourceId(),
                resourceHints.get(activityKey),
                activityId == null ? null : resourceAssignments.get(activityId)
        );
    }

    public static Double resolveObservedVariableCost(
            String activityId,
            String effectiveResource,
            Double observedWorkDuration,
            Map<String, Double> resourceCostPerHour,
            Map<String, String> activityResourceAssignments
    ) {
        if (observedWorkDuration == null || effectiveResource == null) {
            return null;
        }

        Double costRate = resourceCostPerHour.get(effectiveResource);
        if (costRate == null && activityId != null) {
            String assignedResource = activityResourceAssignments.get(activityId);
            if (assignedResource != null) {
                costRate = resourceCostPerHour.get(assignedResource);
            }
        }
        if (costRate == null) {
            return null;
        }
        return observedWorkDuration * costRate / 3600.0;
    }

    public static String canonicalElementId(String activityId) {
        if (activityId == null || activityId.isBlank()) {
            return null;
        }
        String normalized = activityId.trim();
        int idMarker = normalized.indexOf("id:");
        if (idMarker >= 0) {
            String candidate = normalized.substring(idMarker + 3).trim();
            int end = candidate.indexOf(' ');
            normalized = end >= 0 ? candidate.substring(0, end) : candidate;
        }
        int separator = normalized.lastIndexOf('.');
        return separator >= 0 ? normalized.substring(separator + 1) : normalized;
    }

    public static String upper(String value) {
        return value == null ? "" : value.toUpperCase(Locale.ROOT);
    }

    public static String firstNonBlank(String... values) {
        if (values == null) {
            return null;
        }
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return null;
    }
}
