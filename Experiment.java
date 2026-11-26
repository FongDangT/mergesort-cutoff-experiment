import java.io.*;
import java.util.*;

/**
 * Chạy thí nghiệm tìm CUTOFF tốt nhất.
 * Dùng:  java -cp out Experiment [thư_mục_data] [file_csv_kết_quả]
 */
public class Experiment {
    static final int[] SIZES   = {100_000, 500_000, 1_000_000, 2_000_000};
    static final int   NARRAYS = 5;    // số mảng (seed) khác nhau cho mỗi N
    static final int   REPS    = 3;    // số lần đo lặp lại trên mỗi mảng
    static final int   WARMUP  = 20;   // số lần sort bỏ đi trước khi đo
    static final int[] CUTOFFS = buildCutoffs();

    static int[] buildCutoffs() {
        List<Integer> l = new ArrayList<>();
        for (int c = 1; c <= 30; c++) l.add(c);
        for (int c : new int[]{35, 40, 50, 64, 100, 150, 200, 300}) l.add(c);
        return l.stream().mapToInt(Integer::intValue).toArray();
    }

    // ---------- dữ liệu ----------
    static File dataFile(String dir, int n, int seed) {
        return new File(dir, "random_" + n + "_seed" + seed + ".bin");
    }

    static void generateIfMissing(String dir) throws IOException {
        new File(dir).mkdirs();
        for (int n : SIZES)
            for (int s = 1; s <= NARRAYS; s++) {
                File f = dataFile(dir, n, s);
                if (f.exists()) continue;
                Random r = new Random(s * 1_000_003L + n);
                try (DataOutputStream out = new DataOutputStream(
                        new BufferedOutputStream(new FileOutputStream(f)))) {
                    out.writeInt(n);
                    for (int i = 0; i < n; i++) out.writeInt(r.nextInt());
                }
            }
    }

    static int[] load(File f) throws IOException {
        try (DataInputStream in = new DataInputStream(
                new BufferedInputStream(new FileInputStream(f)))) {
            int n = in.readInt();
            int[] a = new int[n];
            for (int i = 0; i < n; i++) a[i] = in.readInt();
            return a;
        }
    }

    static boolean isSorted(int[] a) {
        for (int i = 1; i < a.length; i++) if (a[i] < a[i - 1]) return false;
        return true;
    }

    // ---------- kiểm tra tính đúng đắn ----------
    static void selfTest() {
        Random r = new Random(42);
        int[] cs = {1, 2, 7, 10, 50};
        for (int c : cs) {
            MergeSortCutoff.CUTOFF = c;
            for (int n : new int[]{0, 1, 2, 3, 10, 11, 100, 1000, 12345}) {
                for (int bound : new int[]{Integer.MAX_VALUE, 5}) {   // 5 => nhiều phần tử trùng
                    int[] a = new int[n];
                    for (int i = 0; i < n; i++) a[i] = bound == 5 ? r.nextInt(5) : r.nextInt();
                    int[] expected = a.clone();
                    Arrays.sort(expected);   // CHỈ dùng để kiểm tra, không dùng trong đo
                    MergeSortCutoff.sort(a);
                    if (!Arrays.equals(a, expected))
                        throw new AssertionError("Sai: cutoff=" + c + " n=" + n);
                }
            }
        }
        System.out.println("Self-test OK");
    }

    // ---------- main ----------
    public static void main(String[] args) throws Exception {
        String dir = args.length > 0 ? args[0] : "data";
        String csvPath = args.length > 1 ? args[1] : "results/results.csv";
        new File(csvPath).getParentFile().mkdirs();

        selfTest();
        generateIfMissing(dir);

        // Warm-up cho JIT: sort mảng 1M phần tử với nhiều cutoff
        int[] w = load(dataFile(dir, 1_000_000, 1));
        for (int i = 0; i < WARMUP; i++) {
            MergeSortCutoff.CUTOFF = CUTOFFS[i % CUTOFFS.length];
            MergeSortCutoff.sort(w.clone());
        }

        try (PrintWriter csv = new PrintWriter(new FileWriter(csvPath))) {
            csv.println("N,seed,rep,cutoff,time_ms");
            for (int n : SIZES) {
                for (int s = 1; s <= NARRAYS; s++) {
                    int[] original = load(dataFile(dir, n, s));
                    for (int rep = 0; rep < REPS; rep++) {
                        // đảo thứ tự cutoff mỗi lượt để tránh thiên lệch do thứ tự chạy
                        List<Integer> order = new ArrayList<>();
                        for (int c : CUTOFFS) order.add(c);
                        Collections.shuffle(order, new Random(n + 31L * s + 7919L * rep));
                        for (int c : order) {
                            int[] copy = original.clone();      // copy KHÔNG tính vào thời gian
                            MergeSortCutoff.CUTOFF = c;
                            System.gc();
                            long t0 = System.nanoTime();
                            MergeSortCutoff.sort(copy);
                            long t1 = System.nanoTime();
                            if (!isSorted(copy)) throw new AssertionError("Không sắp xếp đúng!");
                            csv.println(n + "," + s + "," + rep + "," + c + "," + (t1 - t0) / 1e6);
                        }
                    }
                    csv.flush();
                    System.out.println("Xong N=" + n + " seed=" + s);
                }
            }
        }
        System.out.println("Kết quả ghi vào " + csvPath);
    }
}
