package com.smartflow.io;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

/** Central place for the folders SmartFlow reads from and writes to. */
public final class AppPaths {

    private static final File BASE = new File(System.getProperty("user.dir"));

    public static final File DATA_DIR = new File(BASE, "data");
    public static final File LOG_DIR = new File(BASE, "logs");
    public static final File SCENARIO_DIR = new File(BASE, "scenarios");
    public static final File EXPORT_DIR = new File(BASE, "exports");
    public static final File HISTORY_FILE = new File(DATA_DIR, "run-history.dat");

    private AppPaths() {
    }

    /** Creates the working folders if they do not exist yet. */
    public static void ensureFolders() throws IOException {
        Files.createDirectories(DATA_DIR.toPath());
        Files.createDirectories(LOG_DIR.toPath());
        Files.createDirectories(SCENARIO_DIR.toPath());
        Files.createDirectories(EXPORT_DIR.toPath());
    }
}
