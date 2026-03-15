import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;

/**
 * Represents a schedulable job.
 *
 * Mirrors the Python Job class from the article, extended with a
 * {@code priority} field (0 = highest, 63 = lowest).
 */
public class Job {

    public final String jobId;
    public int executionTime;        // remaining execution time (mutated by scheduler)
    public final String color;
    public final int priority;       // 0 (highest) – 63 (lowest)
    public int arrivingTime;         // mutated when a sub-job re-arrives after I/O

    // I/O requests stored as [start, end] pairs, ordered by start time
    public final Deque<int[]> ioRequests;

    // ----------------------------------------------------------------
    // Constructor
    // ----------------------------------------------------------------
    public Job(String jobId, int executionTime, String color, int priority, int arrivingTime,
               List<int[]> ioRequests) {

        if (executionTime <= 0)
            throw new IllegalArgumentException("executionTime must be positive");
        if (arrivingTime < 0)
            throw new IllegalArgumentException("arrivingTime must be non-negative");
        if (priority < 0 || priority > 63)
            throw new IllegalArgumentException("priority must be between 0 and 63");

        this.jobId        = jobId;
        this.executionTime = executionTime;
        this.color        = color;
        this.priority     = priority;
        this.arrivingTime = arrivingTime;

        // Validate and sort I/O requests
        List<int[]> sorted = new ArrayList<>(ioRequests);
        sorted.sort(Comparator.comparingInt(r -> r[0]));

        for (int[] r : sorted) {
            if (r[0] < arrivingTime)
                throw new IllegalArgumentException("I/O lower bound before arrivingTime");
            if (r[1] > arrivingTime + executionTime)
                throw new IllegalArgumentException("I/O upper bound past job end");
            if (r[0] >= r[1])
                throw new IllegalArgumentException("Invalid I/O interval: [" + r[0] + ", " + r[1] + ")");
        }
        for (int i = 0; i < sorted.size() - 1; i++) {
            int[] a = sorted.get(i), b = sorted.get(i + 1);
            if (a[1] > b[0])
                throw new IllegalArgumentException("Overlapping I/O requests");
        }

        this.ioRequests = new ArrayDeque<>();
        for (int[] r : sorted) this.ioRequests.addLast(r);
    }

    /** Convenience constructor — no I/O requests. */
    public Job(String jobId, int executionTime, String color, int priority, int arrivingTime) {
        this(jobId, executionTime, color, priority, arrivingTime, List.of());
    }

    /**
     * Simulates the job running for {@code deltaT} seconds.
     * Uses Thread.sleep to mimic the Python time.sleep calls.
     */
    public void run(int deltaT) {
        System.out.printf("  Start  job %s (priority=%d) at %s%n", jobId, priority, LocalDateTime.now());
        try {
            Thread.sleep(deltaT * 1000L);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        System.out.printf("  Finish job %s at %s%n", jobId, LocalDateTime.now());
    }
}