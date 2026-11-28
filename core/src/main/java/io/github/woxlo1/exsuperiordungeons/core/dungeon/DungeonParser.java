package io.github.woxlo1.exsuperiordungeons.core.dungeon;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** Parses untrusted dungeon YAML into an immutable definition, collecting actionable errors. */
public final class DungeonParser {

    private static final Pattern SAFE_NAME = Pattern.compile("[a-z0-9_-]+");
    private static final Set<String> SPAWN_KEYS = Set.of("x", "y", "z", "yaw", "pitch");
    private static final Set<String> ABSOLUTE_MARKERS = Set.of("world", "absolute", "world-name");
    private static final Set<String> PARTY_KEYS = Set.of("min-size", "max-size");
    private static final Set<String> RUN_KEYS = Set.of("lives", "time-limit-seconds");

    private DungeonParser() {
    }

    /**
     * @param file display name of the source file, used in every error
     * @param root flattened YAML values as a map
     * @return either one valid definition or a non-empty error list
     */
    public static DungeonParseResult parse(String file, Map<String, Object> root) {
        List<ValidationError> errors = new ArrayList<>();
        if (root == null) {
            errors.add(new ValidationError(file, "<root>", ValidationCode.MISSING_KEY));
            return DungeonParseResult.failure(errors);
        }

        Integer schema = integer(root, "schema-version", file, errors);
        if (schema != null && schema != DungeonDefinition.CURRENT_SCHEMA_VERSION) {
            errors.add(new ValidationError(file, "schema-version", ValidationCode.UNSUPPORTED_SCHEMA));
        }
        String id = name(root, "id", file, errors, ValidationCode.INVALID_ID);
        String template = name(root, "template", file, errors, ValidationCode.INVALID_TEMPLATE);
        String displayName = text(root, "display-name", file, errors);
        RelativeSpawn spawn = spawn(root, file, errors);
        PartyLimits party = partyLimits(root, file, errors);
        RunLimits run = runLimits(root, file, errors);

        if (!errors.isEmpty()) {
            return DungeonParseResult.failure(errors);
        }
        return DungeonParseResult.success(
                new DungeonDefinition(schema, id, displayName, template, spawn, party, run));
    }

    private static RelativeSpawn spawn(Map<String, Object> root, String file, List<ValidationError> errors) {
        Object value = root.get("spawn");
        if (!(value instanceof Map)) {
            errors.add(new ValidationError(file, "spawn", ValidationCode.MISSING_KEY));
            return new RelativeSpawn(0, 0, 0, 0, 0);
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> map = (Map<String, Object>) value;
        for (String key : ABSOLUTE_MARKERS) {
            if (map.containsKey(key)) {
                errors.add(new ValidationError(file, "spawn." + key, ValidationCode.ABSOLUTE_COORDINATES));
            }
        }
        for (String key : map.keySet()) {
            if (!SPAWN_KEYS.contains(key) && !ABSOLUTE_MARKERS.contains(key)) {
                errors.add(new ValidationError(file, "spawn." + key, ValidationCode.UNKNOWN_KEY));
            }
        }
        Number x = number(map, "x", "spawn.x", file, errors);
        Number y = number(map, "y", "spawn.y", file, errors);
        Number z = number(map, "z", "spawn.z", file, errors);
        Number yaw = number(map, "yaw", "spawn.yaw", file, errors);
        Number pitch = number(map, "pitch", "spawn.pitch", file, errors);
        if (x == null || y == null || z == null || yaw == null || pitch == null) {
            return new RelativeSpawn(0, 0, 0, 0, 0);
        }
        try {
            return new RelativeSpawn(x.doubleValue(), y.doubleValue(), z.doubleValue(),
                    yaw.floatValue(), pitch.floatValue());
        } catch (IllegalArgumentException e) {
            errors.add(new ValidationError(file, "spawn", ValidationCode.INVALID_NUMBER));
            return new RelativeSpawn(0, 0, 0, 0, 0);
        }
    }

    private static PartyLimits partyLimits(Map<String, Object> root, String file,
            List<ValidationError> errors) {
        Object value = root.get("party");
        if (value == null) {
            return PartyLimits.unlimited();
        }
        if (!(value instanceof Map)) {
            errors.add(new ValidationError(file, "party", ValidationCode.INVALID_PARTY_LIMITS));
            return PartyLimits.unlimited();
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> map = (Map<String, Object>) value;
        for (String key : map.keySet()) {
            if (!PARTY_KEYS.contains(key)) {
                errors.add(new ValidationError(file, "party." + key, ValidationCode.UNKNOWN_KEY));
            }
        }
        Integer min = optionalPositiveInt(map, "min-size", 1, "party.min-size", file,
                errors, ValidationCode.INVALID_PARTY_LIMITS);
        Integer max = optionalPositiveInt(map, "max-size", PartyLimits.UNLIMITED, "party.max-size",
                file, errors, ValidationCode.INVALID_PARTY_LIMITS);
        if (min == null || max == null) {
            return PartyLimits.unlimited();
        }
        try {
            return new PartyLimits(min, max);
        } catch (IllegalArgumentException e) {
            errors.add(new ValidationError(file, "party.max-size", ValidationCode.INVALID_PARTY_LIMITS));
            return PartyLimits.unlimited();
        }
    }

    private static RunLimits runLimits(Map<String, Object> root, String file,
            List<ValidationError> errors) {
        Object value = root.get("run");
        if (value == null) {
            return RunLimits.defaults();
        }
        if (!(value instanceof Map)) {
            errors.add(new ValidationError(file, "run", ValidationCode.INVALID_RUN_LIMITS));
            return RunLimits.defaults();
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> map = (Map<String, Object>) value;
        for (String key : map.keySet()) {
            if (!RUN_KEYS.contains(key)) {
                errors.add(new ValidationError(file, "run." + key, ValidationCode.UNKNOWN_KEY));
            }
        }
        Integer lives = optionalPositiveInt(map, "lives", RunLimits.DEFAULT_LIVES, "run.lives",
                file, errors, ValidationCode.INVALID_RUN_LIMITS);
        Long seconds = optionalPositiveLong(map, "time-limit-seconds",
                RunLimits.DEFAULT_TIME_LIMIT.getSeconds(), "run.time-limit-seconds", file,
                errors, ValidationCode.INVALID_RUN_LIMITS);
        if (lives == null || seconds == null) {
            return RunLimits.defaults();
        }
        try {
            return new RunLimits(lives, Duration.ofSeconds(seconds));
        } catch (IllegalArgumentException | ArithmeticException e) {
            errors.add(new ValidationError(file, "run", ValidationCode.INVALID_RUN_LIMITS));
            return RunLimits.defaults();
        }
    }

    private static Integer optionalPositiveInt(Map<String, Object> map, String key, int fallback,
            String path, String file, List<ValidationError> errors, ValidationCode code) {
        Object value = map.get(key);
        if (value == null) {
            return fallback;
        }
        if (!(value instanceof Number) || ((Number) value).intValue() < 1
                || ((Number) value).doubleValue() != ((Number) value).intValue()) {
            errors.add(new ValidationError(file, path, code));
            return null;
        }
        return ((Number) value).intValue();
    }

    private static Long optionalPositiveLong(Map<String, Object> map, String key, long fallback,
            String path, String file, List<ValidationError> errors, ValidationCode code) {
        Object value = map.get(key);
        if (value == null) {
            return fallback;
        }
        if (!(value instanceof Number) || ((Number) value).longValue() < 1) {
            errors.add(new ValidationError(file, path, code));
            return null;
        }
        return ((Number) value).longValue();
    }

    private static Integer integer(Map<String, Object> map, String key, String file,
            List<ValidationError> errors) {
        Object value = map.get(key);
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        errors.add(new ValidationError(file, key, value == null
                ? ValidationCode.MISSING_KEY : ValidationCode.INVALID_NUMBER));
        return null;
    }

    private static Number number(Map<String, Object> map, String key, String path, String file,
            List<ValidationError> errors) {
        Object value = map.get(key);
        if (value instanceof Number) {
            return (Number) value;
        }
        errors.add(new ValidationError(file, path, value == null
                ? ValidationCode.MISSING_KEY : ValidationCode.INVALID_NUMBER));
        return null;
    }

    private static String name(Map<String, Object> map, String key, String file,
            List<ValidationError> errors, ValidationCode invalidCode) {
        String value = text(map, key, file, errors);
        if (value != null && !SAFE_NAME.matcher(value).matches()) {
            errors.add(new ValidationError(file, key, invalidCode));
            return null;
        }
        return value;
    }

    private static String text(Map<String, Object> map, String key, String file,
            List<ValidationError> errors) {
        Object value = map.get(key);
        if (!(value instanceof String) || ((String) value).isBlank()) {
            errors.add(new ValidationError(file, key, value == null
                    ? ValidationCode.MISSING_KEY : ValidationCode.EMPTY_VALUE));
            return null;
        }
        return (String) value;
    }
}
