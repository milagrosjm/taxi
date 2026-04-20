package com.solvd.taxi.util;

import com.solvd.taxi.annotations.Logger;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

public class ReflectionUtils {

    public static List<MethodInfo> logAnnotatedMethods(Object obj) {
        List<MethodInfo> result = new ArrayList<>();

        Class<?> clazz = obj.getClass();

        for (Method method : clazz.getDeclaredMethods()) {

            if (method.isAnnotationPresent(Logger.class)) {
                try {
                    method.setAccessible(true);

                    Logger annotation = method.getAnnotation(Logger.class);

                    System.out.println("Method: " + method.getName());
                    System.out.println("Logg level: " + annotation.value());
                    System.out.println("Executing logic for: " + method.getName());

                    result.add(new MethodInfo(
                            method.getName(),
                            annotation.value()
                    ));

                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }

        return result;
    }
}
