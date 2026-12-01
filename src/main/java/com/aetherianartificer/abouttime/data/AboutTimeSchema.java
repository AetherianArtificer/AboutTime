package com.aetherianartificer.abouttime.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.Arrays;

public final class AboutTimeSchema {
    private AboutTimeSchema() {}

    public static void validate(JsonObject obj, String... acceptedSchemas) {
        if (obj == null || !obj.has("schema")) return;
        JsonElement el = obj.get("schema");
        if (el == null || !el.isJsonPrimitive()) {
            throw new IllegalArgumentException("schema field must be a string");
        }
        String declared = el.getAsString();
        for (String ok : acceptedSchemas) {
            if (ok.equals(declared)) return;
        }
        throw new IllegalArgumentException("Unsupported schema '" + declared
                + "' (expected one of " + Arrays.toString(acceptedSchemas) + ")");
    }
}
