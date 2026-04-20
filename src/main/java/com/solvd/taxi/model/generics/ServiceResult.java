package com.solvd.taxi.model.generics;

public record ServiceResult<T>(T data, String message) {}
