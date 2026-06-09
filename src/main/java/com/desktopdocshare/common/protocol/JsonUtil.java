package com.desktopdocshare.common.protocol;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.Map;

/**
 * JSON 序列化工具 — 封装 Gson
 */
public class JsonUtil {
    private static final Gson GSON = new GsonBuilder()
            .serializeNulls()
            .create();

    private static final Type MAP_TYPE = new TypeToken<Map<String, Object>>(){}.getType();

    public static String toJson(Object obj) {
        return GSON.toJson(obj);
    }

    public static <T> T fromJson(String json, Class<T> clazz) {
        return GSON.fromJson(json, clazz);
    }

    public static <T> T fromJson(String json, Type type) {
        return GSON.fromJson(json, type);
    }

    public static Map<String, Object> toMap(String json) {
        return GSON.fromJson(json, MAP_TYPE);
    }

    public static Gson gson() {
        return GSON;
    }
}
