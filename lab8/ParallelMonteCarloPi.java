import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

public class ParallelMonteCarloPi {

    // Загальна кількість "кидків" (можеш зменшити для тесту, наприклад до
    // 10_000_000)
    private static final long TOTAL_ITERATIONS = 1_000_000_000L;

    public static void main(String[] args) {
        if (args.length != 1) {
            System.err.println("Usage: java ParallelMonteCarloPi <threads>");
            System.exit(1);
        }

        int threadsCount;
        try {
            threadsCount = Integer.parseInt(args[0]);
        } catch (NumberFormatException error) {
            System.err.println("Кількість потоків повинна бути цілим числом.");
            return;
        }

        if (threadsCount <= 0) {
            System.err.println("Кількість потоків повинна бути додатною.");
            return;
        }

        Worker[] workers = new Worker[threadsCount];
        Thread[] threads = new Thread[threadsCount];

        long baseIterationsPerThread = TOTAL_ITERATIONS / threadsCount;
        long remaining = TOTAL_ITERATIONS % threadsCount;

        // Створення потоків з приблизно однаковою кількістю ітерацій
        for (int i = 0; i < threadsCount; i++) {
            long iterationsForThisThread = baseIterationsPerThread + (i < remaining ? 1 : 0);
            workers[i] = new Worker(iterationsForThisThread);
            threads[i] = new Thread(workers[i], "Worker-" + i);
        }

        long startTime = System.nanoTime();

        // Запускаємо всі потоки
        for (Thread thread : threads) {
            thread.start();
        }

        // Чекаємо, поки всі потоки завершать роботу (join = блокування / синхронізація)
        for (Thread thread : threads) {
            try {
                thread.join();
            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();
                System.err.println("Потік було перервано: " + thread.getName());
            }
        }

        long endTime = System.nanoTime();
        double durationMs = (endTime - startTime) / 1_000_000.0;

        long totalInCircle = 0;
        for (Worker worker : workers) {
            totalInCircle += worker.getPointsInCircle();
        }

        // Частка точок у колі ≈ PI/4 → PI ≈ 4 * ratio
        double piApprox = 4.0 * totalInCircle / TOTAL_ITERATIONS;

        // Форматований вивід, щоб був схожий на приклад із завдання
        System.out.printf(Locale.US, "PI is %.5f%n", piApprox);
        System.out.printf("THREADS %d%n", threadsCount);
        System.out.printf("ITERATIONS %,d%n", TOTAL_ITERATIONS);
        System.out.printf(Locale.US, "TIME %.2fms%n", durationMs);
    }

    /**
     * Окремий робітник, який виконує свою частину Monte Carlo-ітерацій.
     */
    private static class Worker implements Runnable {
        private final long iterations;
        private long pointsInCircle;

        public Worker(long iterations) {
            this.iterations = iterations;
        }

        @Override
        public void run() {
            ThreadLocalRandom random = ThreadLocalRandom.current();
            long inside = 0;

            for (long i = 0; i < iterations; i++) {
                double x = random.nextDouble(0.0, 1.0);
                double y = random.nextDouble(0.0, 1.0);
                if (x * x + y * y <= 1.0) {
                    inside++;
                }
            }

            // запис у поле потоку завершено перед join, додаткової синхронізації не
            // потрібно
            this.pointsInCircle = inside;
        }

        public long getPointsInCircle() {
            return pointsInCircle;
        }
    }
}