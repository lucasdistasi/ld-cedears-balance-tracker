package com.distasilucas.util;

import com.distasilucas.exception.ApiException;
import jakarta.ws.rs.core.Response;
import lombok.NoArgsConstructor;

import java.util.Arrays;
import java.util.stream.Collectors;

@NoArgsConstructor(access = lombok.AccessLevel.PRIVATE)
public final class EnumParser {

    public static <T extends Enum<T>> T parse(String value, Class<T> enumClass) {
        try {
            return Enum.valueOf(enumClass, value);
        } catch (IllegalArgumentException _) {
            var allowed = Arrays.stream(enumClass.getEnumConstants())
                    .map(Enum::name)
                    .collect(Collectors.joining(", "));

            throw new ApiException(
                    "Invalid value '%s'. Allowed values: [%s]".formatted(value, allowed),
                    "Invalid request parameter",
                    Response.Status.BAD_REQUEST
            );
        }
    }
}