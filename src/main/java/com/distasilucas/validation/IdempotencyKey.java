package com.distasilucas.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import static com.distasilucas.constants.Constants.IDEMPOTENCY_KEY_INVALID;
import static com.distasilucas.constants.Constants.IDEMPOTENCY_KEY_MAX_LENGTH;
import static com.distasilucas.constants.Constants.IDEMPOTENCY_KEY_NOT_BLANK;
import static com.distasilucas.constants.Constants.IDEMPOTENCY_KEY_REQUIRED;
import static com.distasilucas.constants.Constants.IDEMPOTENCY_KEY_SIZE;

@Target({ElementType.PARAMETER, ElementType.ANNOTATION_TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Constraint(validatedBy = {})
@NotNull(message = IDEMPOTENCY_KEY_REQUIRED)
@Pattern(regexp = "\\s*\\S.*", message = IDEMPOTENCY_KEY_NOT_BLANK)
@Size(max = IDEMPOTENCY_KEY_MAX_LENGTH, message = IDEMPOTENCY_KEY_SIZE)
public @interface IdempotencyKey {

    String message() default IDEMPOTENCY_KEY_INVALID;

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
