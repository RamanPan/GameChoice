package ru.coursework.gameselector.client.python;

import com.fasterxml.jackson.core.*;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.json.JsonMapper;
import java.io.*;
import java.nio.charset.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.coursework.gameselector.config.python.PythonProperties;
import ru.coursework.gameselector.exception.SelectionEngineException;
import ru.coursework.gameselector.exception.SelectionEngineException.Reason;

/**
 * Запускает Python с ограничением числа процессов и выделяет по три задачи на процесс для параллельной
 * работы с потоками ввода и вывода.
 */
public final class PythonSelectionEngine implements SelectionEngine, AutoCloseable {
    private static final Logger LOG = LoggerFactory.getLogger(PythonSelectionEngine.class);
    private final PythonProperties config;
    private final ObjectMapper json =
            JsonMapper.builder()
                    .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                    .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                    .enable(DeserializationFeature.FAIL_ON_NUMBERS_FOR_ENUMS)
                    .disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT)
                    .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
                    .disable(MapperFeature.ALLOW_COERCION_OF_SCALARS)
                    .build();
    private final Semaphore slots;
    private final ExecutorService workers;
    private final Set<Process> active = ConcurrentHashMap.newKeySet();
    private final Map<Process, Set<ProcessHandle>> observedChildren = new ConcurrentHashMap<>();
    private final AtomicBoolean closed = new AtomicBoolean();

    public PythonSelectionEngine(PythonProperties config) {
        this.config = config;
        slots = new Semaphore(config.maxProcesses());
        workers =
                new ThreadPoolExecutor(
                        3 * config.maxProcesses(),
                        3 * config.maxProcesses(),
                        0,
                        TimeUnit.MILLISECONDS,
                        new ArrayBlockingQueue<>(3 * config.maxProcesses()),
                        task -> {
                            Thread thread = new Thread(task, "python-engine-pipe");
                            thread.setDaemon(true);
                            return thread;
                        },
                        new ThreadPoolExecutor.AbortPolicy());
    }

    /**
     * Передаёт запрос процессу Python в формате JSON и сверяет ответ с исходными данными. Если все места
     * заняты, сразу отклоняет запрос. Параллельное чтение обоих выходных потоков позволяет процессу писать
     * данные во время передачи запроса.
     *
     * @param request подготовленные данные подбора
     * @return проверенный ответ расчётного модуля
     * @throws SelectionEngineException при недоступности процесса, превышении лимитов или некорректном ответе
     */
    @Override
    public EngineResult calculate(EngineRequest request) {
        if (closed.get()) {
            throw new SelectionEngineException(Reason.CLOSED);
        }
        if (!slots.tryAcquire()) {
            throw new SelectionEngineException(Reason.BUSY);
        }
        Process process = null;
        List<Future<?>> tasks = new ArrayList<>();
        long deadline = System.nanoTime() + config.timeout().toNanos();
        try {
            ByteArrayOutputStream input = new ByteArrayOutputStream();
            json.writeValue(new LimitedOutput(input, config.maxStdinBytes()), request);
            process = new ProcessBuilder(config.executable(), config.script()).start();
            active.add(process);
            observedChildren.put(process, ConcurrentHashMap.newKeySet());
            if (closed.get()) {
                throw new SelectionEngineException(Reason.CLOSED);
            }
            Process child = process;
            Future<byte[]> stdout = workers.submit(() -> read(child.getInputStream(), config.maxStdoutBytes()));
            tasks.add(stdout);
            Future<byte[]> stderr = workers.submit(() -> read(child.getErrorStream(), config.maxStderrBytes()));
            tasks.add(stderr);
            tasks.add(
                    workers.submit(() -> {
                        try (OutputStream stream = child.getOutputStream()) {
                            input.writeTo(stream);
                        }
                        return null;
                    }));
            while (!child.waitFor(10, TimeUnit.MILLISECONDS)) {
                child.descendants().forEach(observedChildren.get(child)::add);
                remaining(deadline);
                for (Future<?> task : tasks) {
                    if (task.isDone()) {
                        task.get();
                    }
                }
            }
            byte[] output = stdout.get(remaining(deadline), TimeUnit.NANOSECONDS);
            byte[] diagnostic = stderr.get(remaining(deadline), TimeUnit.NANOSECONDS);
            tasks.get(2).get(remaining(deadline), TimeUnit.NANOSECONDS);
            // Never log child-controlled content: it may echo private stdin. Length is useful diagnostic metadata.
            if (diagnostic.length > 0) {
                LOG.warn("Python engine stderr bytes={}, exit={}", diagnostic.length, child.exitValue());
            }
            if (child.exitValue() != 0) {
                throw new SelectionEngineException(Reason.PROCESS);
            }
            String text =
                    StandardCharsets.UTF_8
                            .newDecoder()
                            .onMalformedInput(CodingErrorAction.REPORT)
                            .onUnmappableCharacter(CodingErrorAction.REPORT)
                            .decode(java.nio.ByteBuffer.wrap(output))
                            .toString();
            JsonNode tree = json.readTree(text);
            if (tree == null
                    || !tree.isObject()
                    || !tree.has("status")
                    || !tree.has("ranking")
                    || !tree.has("selectedGameId")
                    || !tree.has("excludedCount")
                    || !tree.has("error")) {
                throw new SelectionEngineException(Reason.OUTPUT);
            }
            EngineResult result = json.treeToValue(tree, EngineResult.class);
            EngineResultValidator.validate(request, result);
            return result;
        } catch (SelectionEngineException error) {
            throw error;
        } catch (TimeoutException error) {
            LOG.warn("Python engine timeout");
            throw new SelectionEngineException(Reason.TIMEOUT);
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new SelectionEngineException(Reason.PROCESS);
        } catch (Exception error) {
            LOG.warn("Python integration failure type={}", error.getClass().getSimpleName());
            throw new SelectionEngineException(process == null ? Reason.INPUT : Reason.OUTPUT);
        } finally {
            if (process != null) {
                stop(process);
                active.remove(process);
                observedChildren.remove(process);
            }
            tasks.forEach(task -> task.cancel(true));
            slots.release();
        }
    }

    private static long remaining(long deadline) throws TimeoutException {
        long left = deadline - System.nanoTime();
        if (left <= 0) {
            throw new TimeoutException();
        }
        return left;
    }

    private static byte[] read(InputStream stream, int limit) throws IOException {
        try (stream;
                ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int count;
            while ((count = stream.read(buffer)) != -1) {
                if (output.size() + count > limit) {
                    throw new IOException("Python pipe limit exceeded");
                }
                output.write(buffer, 0, count);
            }
            return output.toByteArray();
        }
    }

    private void stop(Process process) {
        observedChildren
                .getOrDefault(process, Set.of())
                .forEach(child -> {
                    if (child.isAlive()) {
                        child.destroyForcibly();
                    }
                });
        process.descendants()
                .forEach(child -> {
                    if (child.isAlive()) {
                        child.destroyForcibly();
                    }
                });
        if (process.isAlive()) {
            process.destroyForcibly();
        }
        try {
            process.getOutputStream().close();
        } catch (IOException ignored) {
        }
        try {
            process.getInputStream().close();
        } catch (IOException ignored) {
        }
        try {
            process.getErrorStream().close();
        } catch (IOException ignored) {
        }
        try {
            process.waitFor(500, TimeUnit.MILLISECONDS);
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public void close() {
        closed.set(true);
        active.forEach(this::stop);
        workers.shutdownNow();
        try {
            workers.awaitTermination(1, TimeUnit.SECONDS);
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
        }
    }

    /** Ограничивает объём запроса при сериализации до передачи данных процессу Python. */
    private static class LimitedOutput extends OutputStream {
        private final OutputStream target;
        private final int limit;
        private int size;

        LimitedOutput(OutputStream target, int limit) {
            this.target = target;
            this.limit = limit;
        }

        @Override
        public void write(int value) throws IOException {
            if (++size > limit) {
                throw new IOException("Python stdin limit exceeded");
            }
            target.write(value);
        }

        @Override
        public void write(byte[] bytes, int offset, int length) throws IOException {
            if (length > limit - size) {
                throw new IOException("Python stdin limit exceeded");
            }
            size += length;
            target.write(bytes, offset, length);
        }
    }
}
