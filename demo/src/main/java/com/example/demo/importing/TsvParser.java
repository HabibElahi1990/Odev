package com.example.demo.importing;

import lombok.experimental.UtilityClass;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.GZIPInputStream;

@UtilityClass
public class TsvParser {

    public static final String NULL_VALUE = "\\N";

    public static Integer parseInteger(String value) {
        if (value == null || NULL_VALUE.equals(value) || value.isBlank()) {
            return null;
        }
        return Integer.parseInt(value);
    }

    public static double parseDouble(String value) {
        if (value == null || NULL_VALUE.equals(value) || value.isBlank()) {
            return 0.0;
        }
        return Double.parseDouble(value);
    }

    public static int parseInt(String value) {
        if (value == null || NULL_VALUE.equals(value) || value.isBlank()) {
            return 0;
        }
        return Integer.parseInt(value);
    }

    public static boolean parseBoolean(String value) {
        return "1".equals(value);
    }

    public static String nullIfMissing(String value) {
        if (value == null || NULL_VALUE.equals(value) || value.isBlank()) {
            return null;
        }
        return value;
    }

    public static String[] splitArray(String value) {
        if (value == null || NULL_VALUE.equals(value) || value.isBlank()) {
            return new String[0];
        }
        return value.split(",");
    }

    public static BufferedReader openTsv(Path path) throws IOException {
        InputStream inputStream = Files.newInputStream(path);
        if (path.toString().endsWith(".gz")) {
            inputStream = new GZIPInputStream(inputStream);
        }
        return new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8));
    }

    public static BufferedReader openTsv(InputStream inputStream, boolean gzip) throws IOException {
        InputStream stream = gzip ? new GZIPInputStream(inputStream) : inputStream;
        return new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
    }
}
