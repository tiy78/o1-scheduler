import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;

/**
 * Constant-Time (O(1)) Scheduler
 * ================================
 * Implements the classic Linux O(1) scheduler design:
 *
 *   - 64 priority levels        (0 = highest, 63 = lowest)
 *   - Priority bitmap           – a 64-bit long; bit i is SET when bucket i is non-empty
 *   - Bucket queues             – one ArrayDeque per priority level
 *   - Long.numberOfTrailingZeros – maps to the x86 TZCNT/BSF instruction, O(1)
 *   - Active / expired arrays   – tasks move to "expired" when their timeslice runs out;
 *                                 arrays are swapped (O(1) reference swap) when active drains
 *
 * Every scheduling decision is O(1):
 *   enqueue   → addLast + set bit        = O(1)
 *   dequeue   → TZCNT + pollFirst + maybe clear bit = O(1)
 *   find next → Long.numberOfTrailingZeros(bitmap)  = O(1)
 *
 * Extends {@link Plotter} for Gantt chart output (ASCII / ANSI terminal).
 * Mirrors the Python ConstantTimeScheduler from the article.
 */
public class ConstantTimeScheduler extends Plotter {

    // ----------------------------------------------------------------
    // Constants
    // ----------------------------------------------------------------
    private static final int TIME_INTERRUPT   = 1;   // scheduler tick (seconds)
    private static final int DEFAULT_TIMESLICE = 5;  // ticks per job before move to expired

    // ----------------------------------------------------------------
    // State
    // ----------------------------------------------------------------
    private final int timeslice;
    private PriorityArray active  = new PriorityArray();
    private PriorityArray expired = new PriorityArray();

    /** Jobs that have not yet arrived (sorted descending by arrivingTime). */
    private final List<Job> incomingJobs = new ArrayList<>();

    // ----------------------------------------------------------------
    // Constructor
    // ----------------------------------------------------------------
    public ConstantTimeScheduler() {
        this(DEFAULT_TIMESLICE);
    }

    public ConstantTimeScheduler(int timeslice) {
        this.timeslice = timeslice;
    }

    // ----------------------------------------------------------------
    // Internal helpers
    // ----------------------------------------------------------------

    /**
     * Admits jobs whose arrivingTime <= current time {@code t}
     * into the active priority array.
     */
    private void admitArrivingJobs() {
        Iterator<Job> it = incomingJobs.iterator();
        while (it.hasNext()) {
            Job job = it.next();
            if (job.arrivingTime <= t) {
                active.enqueue(job, timeslice);
                System.out.printf("[t=%d] Job %s admitted at priority %d%n",
                                  t, job.jobId, job.priority);
                it.remove();
            }
        }
    }

    /**
     * O(1) pointer swap — no copying, just reference reassignment.
     */
    private void swapArrays() {
        System.out.printf("[t=%d] Active drained — swapping active ↔ expired%n", t);
        PriorityArray tmp = active;
        active  = expired;
        expired = tmp;
    }

    /**
     * One scheduler tick:
     *  1. Admit newly arrived jobs.
     *  2. If active is empty, swap with expired (or idle if both empty).
     *  3. Dequeue the highest-priority task — O(1).
     *  4. Run it for min(TIME_INTERRUPT, executionTime, timesliceRemaining).
     *  5. Re-enqueue: active if timeslice remains, expired if expired, drop if done.
     */
    private void tick() {
        admitArrivingJobs();

        if (active.isEmpty()) {
            if (!expired.isEmpty()) {
                swapArrays();
            } else {
                // Truly idle
                updatePlot(TIME_INTERRUPT, "white", true);
                t += TIME_INTERRUPT;
                return;
            }
        }

        PriorityArray.JobSlot slot = active.dequeue();   // O(1)
        Job job = slot.job();
        int timesliceRemaining = slot.timesliceRemaining();

        int runFor = Math.min(TIME_INTERRUPT,
                    Math.min(job.executionTime, timesliceRemaining));

        job.run(runFor);
        updatePlot(runFor, job.color, false);

        t                  += runFor;
        job.executionTime  -= runFor;
        timesliceRemaining -= runFor;

        if (job.executionTime <= 0) {
            System.out.printf("[t=%d] Job %s completed%n", t, job.jobId);

        } else if (timesliceRemaining <= 0) {
            System.out.printf("[t=%d] Job %s timeslice expired → expired array%n",
                              t, job.jobId);
            expired.enqueue(job, timeslice);

        } else {
            // Timeslice still has time left — stays in active
            active.enqueue(job, timesliceRemaining);
        }
    }

    // ----------------------------------------------------------------
    // Public API
    // ----------------------------------------------------------------

    /**
     * Simulate scheduling the provided list of jobs.
     *
     * @param jobs list of {@link Job} objects; each must have a priority 0–63.
     */
    public void runJobs(List<Job> jobs) {
        t = 0;
        incomingJobs.clear();
        incomingJobs.addAll(jobs);
        // Sort descending by arrivingTime so we can iterate cheaply
        incomingJobs.sort(Comparator.comparingInt((Job j) -> j.arrivingTime).reversed());

        while (!incomingJobs.isEmpty() || !active.isEmpty() || !expired.isEmpty()) {
            tick();
        }

        plotScheduling();
    }

    // ----------------------------------------------------------------
    // Entry point — mirrors the article's __main__ blocks
    // ----------------------------------------------------------------
    public static void main(String[] args) {
        ConstantTimeScheduler scheduler = new ConstantTimeScheduler(5);

        // Same three jobs used throughout the article, now with priorities:
        //   Job A: low priority (10), long  — 30 s
        //   Job B: high priority (1), short —  5 s
        //   Job C: high priority (1), short —  5 s
        Job jobA = new Job("A", 30, "red",   10, 0);
        Job jobB = new Job("B",  5, "blue",   1, 5);
        Job jobC = new Job("C",  5, "green",  1, 5);

        scheduler.runJobs(List.of(jobA, jobB, jobC));
    }
}