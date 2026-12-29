package com.red_escuela.backend.shared.storage;

import java.util.regex.Pattern;

public final class OfferingImagePaths {

    public static final String DIRECTORY = "offering-images";

    private static final String PUBLIC_PREFIX = "/public/offering-images/";
    private static final Pattern FILE_NAME = Pattern.compile("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}\\.(jpg|png)");

    private OfferingImagePaths() {
    }

    public static String publicUrlOf(String storedPath) {
        return storedPath == null ? null : PUBLIC_PREFIX + storedPath.substring(storedPath.lastIndexOf('/') + 1);
    }

    public static boolean isFileName(String fileName) {
        return FILE_NAME.matcher(fileName).matches();
    }
}
