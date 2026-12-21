package com.red_escuela.backend.platform.infrastructure;

import com.red_escuela.backend.platform.domain.CpuTicks;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class HostProcFilesReaderTest {

    @TempDir
    Path proc;

    private HostProcFilesReader reader() {
        return new HostProcFilesReader(proc.toString());
    }

    @Test
    void givenProcStat_whenCpuTicksAreRead_thenTotalAndIdleIncludeIowait() throws IOException {
        Files.writeString(proc.resolve("stat"), "cpu  100 10 50 800 40 5 5 0 0 0\ncpu0 50 5 25 400 20 2 3 0 0 0\nintr 1 2 3\n");

        assertThat(reader().readCpuTicks()).hasValue(new CpuTicks(1010, 840));
    }

    @Test
    void givenLoadavgAndUptime_whenRead_thenFirstFieldsAreReturned() throws IOException {
        Files.writeString(proc.resolve("loadavg"), "0.72 0.50 0.31 1/432 9876\n");
        Files.writeString(proc.resolve("uptime"), "1209600.55 4000000.12\n");

        assertThat(reader().readLoadAverageOneMinute()).hasValue(0.72);
        assertThat(reader().readUptimeSeconds()).hasValue(1209600L);
    }

    @Test
    void givenMeminfo_whenRead_thenKibibytesAreConvertedToBytes() throws IOException {
        Files.writeString(proc.resolve("meminfo"), "MemTotal:       16777216 kB\nMemFree:         1000 kB\nMemAvailable:    9437184 kB\n");

        HostProcFilesReader.MemoryBytes memory = reader().readMemory().orElseThrow();

        assertThat(memory.total()).isEqualTo(17179869184L);
        assertThat(memory.available()).isEqualTo(9663676416L);
    }

    @Test
    void givenMissingOrMalformedFiles_whenRead_thenEveryFieldIsEmptyAndNothingIsThrown() throws IOException {
        Files.writeString(proc.resolve("stat"), "cpu  a b c\n");
        Files.writeString(proc.resolve("meminfo"), "MemTotal: 100 kB\n");

        assertThat(reader().readCpuTicks()).isEmpty();
        assertThat(reader().readLoadAverageOneMinute()).isEmpty();
        assertThat(reader().readUptimeSeconds()).isEmpty();
        assertThat(reader().readMemory()).isEmpty();
    }
}
