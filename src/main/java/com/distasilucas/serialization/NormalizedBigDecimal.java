package com.distasilucas.serialization;

import com.fasterxml.jackson.annotation.JacksonAnnotationsInside;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import tools.jackson.databind.annotation.JsonSerialize;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.FIELD, ElementType.METHOD, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@JacksonAnnotationsInside
@JsonSerialize(using = NormalizedBigDecimalSerializer.class)
@Schema(type = SchemaType.STRING, description = "Normalized decimal string")
public @interface NormalizedBigDecimal {
}
