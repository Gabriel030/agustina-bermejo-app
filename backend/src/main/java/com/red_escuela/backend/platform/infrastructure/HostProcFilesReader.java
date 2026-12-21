package com.red_escuela.backend.platform.infrastructure;

import com.red_escuela.backend.platform.domain.CpuTicks;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

@Component
public class HostProcFilesReader {

    private static final Logger log = LoggerFactory.getLogger(HostProcFilesReader.class);
    private static final String CPU_PREFIX = "cpu ";
    private static final int CPU_FIELDS_COUNTED = 8;
    private static final int IDLE_FIELD = 3;
    private static final int IOWAIT_FIELD = 4;
    private static final long KIBIBYTE = 1024L;

    public record MemoryBytes(long total, long available) {
    }

    private final Path procRoot;

    public HostProcFilesReader(@Value("${app.platform.panel-client.proc-path:/proc}") String procPath) {
        this.procRoot = Path.of(procPath);
    }

    public Optional<CpuTicks> readCpuTicks() {
        return readLines("stat").flatMap(HostProcFilesReader::parseCpuTicks);
    }

    public Optional<Double> readLoadAverageOneMinute() {
        return readFirstToken("loadavg").flatMap(HostProcFilesReader::parseDouble);
    }

    public Optional<Long> readUptimeSeconds() {
        return readFirstToken("uptime").flatMap(HostProcFilesReader::parseDouble).map(Double::longValue);
    }

    public Optional<MemoryBytes> readMemory() {
        List<String> lines = readLines("meminfo").orElse(List.of());
        Optional<Long> total = kibibytesOf(lines, "MemTotal:");
        Optional<Long> available = kibibytesOf(lines, "MemAvailable:");
        if (total.isEmpty() || available.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new MemoryBytes(total.get() * KIBIBYTE, available.get() * KIBIBYTE));
    }

    private Optional<List<String>> readLines(String fileName) {
        try {
            return Optional.of(Files.readAllLines(procRoot.resolve(fileName)));
        } catch (IOException | RuntimeException failure) {
            log.debug("No se pudo leer {}: {}", fileName, failure.getClass().getSimpleName());
            return Optional.empty();
        }
    }

    private Optional<String> readFirstToken(String fileName) {
        return readLines(fileName)
                .filter(lines -> !lines.isEmpty())
                .map(lines -> lines.get(0).trim().split("\\s+")[0]);
    }

    private static Optional<CpuTicks> parseCpuTicks(List<String> lines) {
        Optional<String> cpuLine = lines.stream().filter(line -> line.startsWith(CPU_PREFIX)).findFirst();
        if (cpuLine.isEmpty()) {
            return Optional.empty();
        }
        String[] fields = cpuLine.get().substring(CPU_PREFIX.length()).trim().split("\\s+");
        if (fields.length < CPU_FIELDS_COUNTED) {
            return Optional.empty();
        }
        try {
            long total = 0;
            for (int index = 0; index < CPU_FIELDS_COUNTED; index++) {
                total += Long.parseLong(fields[index]);
            }
            long idle = Long.parseLong(fields[IDLE_FIELD]) + Long.parseLong(fields[IOWAIT_FIELD]);
            return Optional.of(new CpuTicks(total, idle));
        } catch (NumberFormatException malformed) {
            return Optional.empty();
        }
    }

    private static Optional<Long> kibibytesOf(List<String> lines, String label) {
        return lines.stream()
                .filter(line -> line.startsWith(label))
                .findFirst()
                .map(line -> line.substring(label.length()).trim().split("\\s+")[0])
                .flatMap(HostProcFilesReader::parseLong);
    }

    private static Optional<Double> parseDouble(String token) {
        try {
            return Optional.of(Double.parseDouble(token));
        } catch (NumberFormatException malformed) {
            return Optional.empty();
        }
    }

    private static Optional<Long> parseLong(String token) {
        try {
            return Optional.of(Long.parseLong(token));
        } catch (NumberFormatException malformed) {
            return Optional.empty();
        }
    }
}
