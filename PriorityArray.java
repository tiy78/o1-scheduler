import java.util.ArrayDeque;
import java.util.Deque;

/**
 * One side of the O(1) scheduler's active/expired pair.
 *
 * Wraps:
 *   - a 64-bit {@code long} bitmap  (bit i set  ↔  bucket i non-empty)
 *   - 64 FIFO {@link ArrayDeque} queues, one per priority level
 *
 * All operations are O(1):
 *   enqueue  → addLast + bitwise OR     = O(1)
 *   dequeue  → Long.numberOfTrailingZeros (= hardware BSF/TZCNT) + pollFirst + maybe AND = O(1)
 *   isEmpty  → bitmap == 0              = O(1)
 *
 * Each queue entry is a {@link JobSlot} pairing a {@link Job} with
 * its remaining timeslice.
 */
public class PriorityArray {

    // ----------------------------------------------------------------
    // Inner record — holds a job together with its remaining timeslice
    // ----------------------------------------------------------------
    public record JobSlot(Job job, int timesliceRemaining) {}

    // ----------------------------------------------------------------
    // State
    // ----------------------------------------------------------------
    private static final int NUM_PRIORITIES = 64;

    private long bitmap = 0L;

    @SuppressWarnings("unchecked")
    private final Deque<JobSlot>[] queues = new ArrayDeque[NUM_PRIORITIES];

    public PriorityArray() {
        for (int i = 0; i < NUM_PRIORITIES; i++) {
            queues[i] = new ArrayDeque<>();
        }
    }

    // ----------------------------------------------------------------
    // O(1) enqueue
    // ----------------------------------------------------------------
    public void enqueue(Job job, int timesliceRemaining) {
        int p = job.priority;
        queues[p].addLast(new JobSlot(job, timesliceRemaining));
        bitmap |= (1L << p);          // set bit p
    }

    // ----------------------------------------------------------------
    // O(1) dequeue — returns the highest-priority (lowest index) task
    //
    // Long.numberOfTrailingZeros(bitmap) maps directly to the x86
    // TZCNT / BSF instruction — a single clock-cycle operation.
    // ----------------------------------------------------------------
    public JobSlot dequeue() {
        if (bitmap == 0L) return null;

        int p = Long.numberOfTrailingZeros(bitmap);   // lowest set bit index
        JobSlot slot = queues[p].pollFirst();          // O(1) for ArrayDeque

        if (queues[p].isEmpty()) {
            bitmap &= ~(1L << p);                     // clear bit p
        }
        return slot;
    }

    // ----------------------------------------------------------------
    // O(1) empty check
    // ----------------------------------------------------------------
    public boolean isEmpty() {
        return bitmap == 0L;
    }
}