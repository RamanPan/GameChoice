package ru.coursework.gameselector.selection;

import static org.assertj.core.api.Assertions.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.*;
import java.time.Duration;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import ru.coursework.gameselector.client.python.EngineRequest;
import ru.coursework.gameselector.client.python.EngineResult;
import ru.coursework.gameselector.client.python.PythonSelectionEngine;
import ru.coursework.gameselector.config.python.PythonProperties;
import ru.coursework.gameselector.exception.SelectionEngineException;

class PythonSelectionEngineTest {
    @TempDir Path temp;
    private String executable;

    @BeforeEach
    void python() throws Exception {
        executable = System.getenv().getOrDefault("PYTHON_EXECUTABLE", "python");
        try {
            Process process = new ProcessBuilder(executable, "--version").start();
            Assumptions.assumeTrue(
                    process.waitFor(2, java.util.concurrent.TimeUnit.SECONDS) && process.exitValue() == 0,
                    "Python unavailable");
        } catch (java.io.IOException error) {
            Assumptions.abort("Python unavailable");
        }
    }

    EngineRequest request() throws Exception {
        return new ObjectMapper()
                .readValue(Path.of("python/examples/selection_request.json").toFile(), EngineRequest.class);
    }

    PythonSelectionEngine engine(Path script, Duration timeout, int output) {
        return new PythonSelectionEngine(
                new PythonProperties(executable, script.toString(), timeout, 1048576, output, 8192, 1));
    }

    Path script(String source) throws Exception {
        return Files.writeString(temp.resolve("fake.py"), source);
    }

    @Test
    void realPythonMatchesManualExample() throws Exception {
        try (var engine = engine(Path.of("python/selection_engine.py"), Duration.ofSeconds(5), 4194304)) {
            var result = engine.calculate(request());
            assertThat(result.selectedGameId()).isEqualTo(103L);
            assertThat(result.ranking()).extracting(EngineResult.Item::gameId).containsExactly(103L, 101L, 102L);
            assertThat(result.ranking().getFirst().maxDeviation()).isEqualTo(.5);
            assertThat(result.ranking().getFirst().sumDeviation()).isEqualTo(.75);
        }
    }

    @Test
    void timeoutKillsSleepingProcess() throws Exception {
        try (var engine = engine(script("import time\ntime.sleep(10)\n"), Duration.ofMillis(150), 1000)) {
            assertThatThrownBy(() -> engine.calculate(request()))
                    .isInstanceOfSatisfying(
                            SelectionEngineException.class,
                            error -> assertThat(error.reason()).isEqualTo(SelectionEngineException.Reason.TIMEOUT));
        }
    }

    @Test
    @Timeout(12)
    void timeoutAtFiveSecondsTerminatesPidAndAdapterCanBeReused() throws Exception {
        Path pidFile = temp.resolve("timeout-pid.txt");
        String literal = new ObjectMapper().writeValueAsString(pidFile.toString());
        Path fake =
                script(
                        "import os,time\nfrom pathlib import Path\nPath("
                                + literal
                                + ").write_text(str(os.getpid()))\ntime.sleep(30)\n");
        try (var adapter = engine(fake, Duration.ofSeconds(5), 4194304)) {
            var input = request();
            long started = System.nanoTime();
            assertThatThrownBy(() -> adapter.calculate(input))
                    .isInstanceOfSatisfying(
                            SelectionEngineException.class,
                            error -> assertThat(error.reason()).isEqualTo(SelectionEngineException.Reason.TIMEOUT));
            assertThat(Duration.ofNanos(System.nanoTime() - started)).isLessThan(Duration.ofSeconds(9));
            assertThat(Files.exists(pidFile)).as("child really started before timeout").isTrue();
            long pid = Long.parseLong(Files.readString(pidFile));
            assertThat(ProcessHandle.of(pid).map(ProcessHandle::isAlive).orElse(false)).isFalse();
            Files.writeString(
                    fake,
                    "import sys,json\nsys.path.insert(0,'python')\nfrom selection_engine import select_games\nprint(json.dumps(select_games(json.load(sys.stdin))))\n");
            assertThat(adapter.calculate(input).selectedGameId()).isEqualTo(103L);
        }
    }

    @Test
    @org.junit.jupiter.api.extension.ExtendWith(org.springframework.boot.test.system.OutputCaptureExtension.class)
    void childStderrIsNotLeakedToLogsOrClient(org.springframework.boot.test.system.CapturedOutput output)
            throws Exception {
        String marker = "PRIVATE_CHILD_DIAGNOSTIC_42";
        fails("import sys\nsys.stdin.buffer.read()\nsys.stderr.write('" + marker + "')\nsys.exit(2)\n", 1000);
        assertThat(output.getAll()).doesNotContain(marker);
    }

    @Test
    void nonzeroExitWithStderrIsControlled() throws Exception {
        fails("import sys\nsys.stdin.buffer.read()\nsys.stderr.write('private diagnostic')\nsys.exit(2)\n", 1000);
    }

    @Test
    void invalidJsonIsControlled() throws Exception {
        fails("import sys\nsys.stdin.buffer.read()\nprint('invalid')\n", 1000);
    }

    @Test
    void missingStatusAndRankingAreRejected() throws Exception {
        fails("import sys\nsys.stdin.buffer.read()\nprint('{}')\n", 1000);
    }

    @Test
    void oversizedOutputCannotDeadlock() throws Exception {
        fails("import sys\nsys.stdout.write('x'*1000000)\nsys.stdout.flush()\nsys.stdin.buffer.read()\n", 1000);
    }

    @Test
    void oversizedStderrCannotDeadlock() throws Exception {
        fails("import sys\nsys.stderr.write('x'*1000000)\nsys.stderr.flush()\nsys.stdin.buffer.read()\n", 1000);
    }

    void fails(String source, int output) throws Exception {
        try (var engine = engine(script(source), Duration.ofSeconds(2), output)) {
            assertThatThrownBy(() -> engine.calculate(request()))
                    .isInstanceOf(SelectionEngineException.class)
                    .hasMessageNotContaining("private diagnostic");
        }
    }

    @Test
    void rejectsTimeoutAboveFiveSeconds() {
        assertThatThrownBy(() -> engine(Path.of("python/selection_engine.py"), Duration.ofSeconds(6), 1000))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsInconsistentResultsFromOtherwiseRealEngine() throws Exception {
        String prefix =
                "import sys,json\nsys.path.insert(0,'python')\nfrom selection_engine import select_games\nr=select_games(json.load(sys.stdin))\n";
        for (String mutation :
                java.util.List.of(
                        "r['selectedGameId']=999",
                        "r['ranking'].reverse()",
                        "r['ranking'][0]['sumDeviation']=99",
                        "r['ranking'][0]['maxDeviation']=float('nan')",
                        "r['ranking'][0]['gameId']=999",
                        "r['ranking'].pop()",
                        "r['excludedCount']=-1",
                        "r['ranking'][0]['gameId']=103.5",
                        "r['unknown']=1",
                        "r['ranking'][0]['maxDeviation']=float('inf')",
                        "r['ranking'][0]['gameId']=r['ranking'][1]['gameId']")) {
            fails(prefix + mutation + "\nprint(json.dumps(r))\n", 4194304);
        }
    }

    @Test
    void closedAdapterRejectsCalls() throws Exception {
        var adapter = engine(Path.of("python/selection_engine.py"), Duration.ofSeconds(5), 4194304);
        adapter.close();
        assertThatThrownBy(() -> adapter.calculate(request())).isInstanceOf(SelectionEngineException.class);
    }

    @Test
    void emptyCandidatesRemainNoAlternatives() throws Exception {
        var original = request();
        var empty = new EngineRequest(1, original.scenarioId(), original.criterionGoals(), java.util.List.of(), 2);
        try (var adapter = engine(Path.of("python/selection_engine.py"), Duration.ofSeconds(5), 4194304)) {
            assertThat(adapter.calculate(empty).status()).isEqualTo(EngineResult.Status.NO_ALTERNATIVES);
        }
    }

    @Test
    void stdinLimitRejectsBeforeLaunch() throws Exception {
        try (var adapter =
                new PythonSelectionEngine(
                        new PythonProperties(
                                executable, "python/selection_engine.py", Duration.ofSeconds(5), 10, 1000, 1000, 1))) {
            assertThatThrownBy(() -> adapter.calculate(request()))
                    .isInstanceOfSatisfying(
                            SelectionEngineException.class,
                            error -> assertThat(error.reason()).isEqualTo(SelectionEngineException.Reason.INPUT));
        }
    }

    @Test
    void admissionIsBoundedAndCloseKillsActiveChild() throws Exception {
        Path pidFile = temp.resolve("pid.txt");
        String literal = new ObjectMapper().writeValueAsString(pidFile.toString());
        Path fake =
                script(
                        "import os,time\nfrom pathlib import Path\nPath("
                                + literal
                                + ").write_text(str(os.getpid()))\ntime.sleep(10)\n");
        var input = request();
        try (var executor = java.util.concurrent.Executors.newSingleThreadExecutor();
                var adapter = engine(fake, Duration.ofSeconds(5), 1000)) {
            var call = executor.submit(() -> adapter.calculate(input));
            long deadline = System.nanoTime() + Duration.ofSeconds(3).toNanos();
            while (!Files.exists(pidFile) && System.nanoTime() < deadline) {
                Thread.sleep(10);
            }
            assertThat(Files.exists(pidFile)).isTrue();
            long pid = Long.parseLong(Files.readString(pidFile));
            assertThatThrownBy(() -> adapter.calculate(input))
                    .isInstanceOfSatisfying(
                            SelectionEngineException.class,
                            error -> assertThat(error.reason()).isEqualTo(SelectionEngineException.Reason.BUSY));
            adapter.close();
            assertThatThrownBy(() -> call.get(2, java.util.concurrent.TimeUnit.SECONDS))
                    .isInstanceOf(java.util.concurrent.ExecutionException.class);
            assertThat(ProcessHandle.of(pid).map(ProcessHandle::isAlive).orElse(false)).isFalse();
        }
    }
}
