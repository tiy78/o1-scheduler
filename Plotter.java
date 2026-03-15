import java.util.ArrayList;
import java.util.List;

/**
 * Base class that records the Gantt chart and prints it to stdout.
 *
 * Mirrors the Python Plotter class from the article.
 * Because Java does not have matplotlib, this renders an ASCII
 * timeline to the console instead of a graphical window.
 *
 * Each tick is one character wide.  Colors are printed as ANSI
 * escape codes so the chart is readable in any modern terminal.
 */
public class Plotter {

    // ----------------------------------------------------------------
    // State
    // ----------------------------------------------------------------
    protected int t = 0;

    // Each entry records one segment: [startTime, endTime, color, idle]
    private final List<int[]>    segTimes  = new ArrayList<>();
    private final List<String>   segColors = new ArrayList<>();
    private final List<Boolean>  segIdle   = new ArrayList<>();

    // ----------------------------------------------------------------
    // ANSI color map (matches common matplotlib color names)
    // ----------------------------------------------------------------
    private static String ansi(String color) {
        return switch (color.toLowerCase()) {
            case "red"    -> "\u001B[41m";   // red background
            case "blue"   -> "\u001B[44m";   // blue background
            case "green"  -> "\u001B[42m";   // green background
            case "yellow" -> "\u001B[43m";
            case "cyan"   -> "\u001B[46m";
            case "magenta"-> "\u001B[45m";
            default       -> "\u001B[47m";   // white / idle
        };
    }
    private static final String RESET = "\u001B[0m";

    // ----------------------------------------------------------------
    // Called by the scheduler after each tick (mirrors _update_plot)
    // ----------------------------------------------------------------
    protected void updatePlot(int deltaT, String color, boolean idle) {
        segTimes .add(new int[]{t, t + deltaT});
        segColors.add(color);
        segIdle  .add(idle);
    }

    // ----------------------------------------------------------------
    // Called at the end of a run (mirrors _plot_scheduling)
    // ----------------------------------------------------------------
    protected void plotScheduling() {
        System.out.println("\n── Gantt chart ─────────────────────────────────────────────");

        // Top ruler
        System.out.print("t: ");
        for (int i = 0; i <= t; i += 5) System.out.printf("%-5d", i);
        System.out.println();

        // Timeline bar
        System.out.print("   ");
        for (int[] span : segTimes) {
            String col = segColors.get(segTimes.indexOf(span));
            boolean idle = segIdle.get(segTimes.indexOf(span));
            int len = span[1] - span[0];
            String block = idle ? " ".repeat(len) : "█".repeat(len);
            System.out.print(ansi(col) + block + RESET);
        }
        System.out.println();

        // Per-segment legend
        System.out.println();
        System.out.println("Segments:");
        for (int i = 0; i < segTimes.size(); i++) {
            int[] span = segTimes.get(i);
            String col  = segColors.get(i);
            boolean idle = segIdle.get(i);
            System.out.printf("  [%3d – %3d]  %s%s%s  %s%n",
                span[0], span[1],
                ansi(col), "  " + RESET,
                RESET,
                idle ? "(idle)" : col);
        }
        System.out.println("────────────────────────────────────────────────────────────\n");
    }
}