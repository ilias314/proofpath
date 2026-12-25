package app.proofpath.ai;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/** Builds the JSON schema of an answer type: records, lists and strings, which is all the flows use. */
final class JsonSchemas {

    private JsonSchemas() {
    }

    static Map<String, Object> of(Type type) {
        if (type == String.class) {
            return Map.of("type", List.of("string", "null"));
        }
        if (type instanceof ParameterizedType generic && generic.getRawType() == List.class) {
            return Map.of("type", "array", "items", of(generic.getActualTypeArguments()[0]));
        }
        if (type instanceof Class<?> record && record.isRecord()) {
            var properties = new LinkedHashMap<String, Object>();
            Stream.of(record.getRecordComponents())
                    .forEach(part -> properties.put(part.getName(), of(part.getGenericType())));
            return Map.of(
                    "type", "object",
                    "properties", properties,
                    "required", Stream.of(record.getRecordComponents()).map(RecordComponent::getName).toList(),
                    "additionalProperties", false);
        }
        throw new IllegalArgumentException("No JSON schema for " + type);
    }
}
