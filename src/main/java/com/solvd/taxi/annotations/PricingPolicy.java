package com.solvd.taxi.annotations;

import java.lang.annotation.*;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface PricingPolicy {
    String value() default "standard";
}
