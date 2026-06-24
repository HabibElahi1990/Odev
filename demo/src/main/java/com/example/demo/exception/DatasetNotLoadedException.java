package com.example.demo.exception;

public class DatasetNotLoadedException extends RuntimeException {
    public DatasetNotLoadedException() {
        super("IMDb dataset is not loaded. Call POST /api/import first.");
    }
}
