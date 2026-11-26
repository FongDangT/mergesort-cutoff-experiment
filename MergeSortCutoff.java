/**
 * Mergesort top-down cải tiến: đảo vai trò giữa mảng a và aux ở mỗi mức đệ quy
 * nên KHÔNG cần copy a -> aux trong merge. Có tham số CUTOFF dùng insertion sort.
 *
 * Bất biến: khi gọi sort(src, dst, lo, hi), cả src và dst đều chứa
 * dữ liệu GỐC của đoạn [lo..hi]; kết thúc, dst[lo..hi] đã được sắp xếp.
 */
public class MergeSortCutoff {
    public static int CUTOFF = 7;   // CUTOFF = 1 nghĩa là không dùng insertion sort

    public static void sort(int[] a) {
        int[] aux = a.clone();          // aux và a cùng chứa dữ liệu gốc
        sort(aux, a, 0, a.length - 1);  // kết quả cuối cùng nằm trong a
    }

    private static void sort(int[] src, int[] dst, int lo, int hi) {
        if (hi - lo + 1 <= CUTOFF) {
            insertion(dst, lo, hi);
            return;
        }
        int mid = lo + (hi - lo) / 2;
        sort(dst, src, lo, mid);        // đảo vai trò: nửa trái đã sắp xếp nằm trong src
        sort(dst, src, mid + 1, hi);    // nửa phải đã sắp xếp nằm trong src
        merge(src, dst, lo, mid, hi);   // trộn từ src vào dst
    }

    private static void merge(int[] src, int[] dst, int lo, int mid, int hi) {
        int i = lo, j = mid + 1;
        for (int k = lo; k <= hi; k++) {
            if (i > mid)                 dst[k] = src[j++];
            else if (j > hi)             dst[k] = src[i++];
            else if (src[j] < src[i])    dst[k] = src[j++];
            else                         dst[k] = src[i++];
        }
    }

    private static void insertion(int[] a, int lo, int hi) {
        for (int i = lo + 1; i <= hi; i++) {
            int x = a[i];
            int j = i - 1;
            while (j >= lo && a[j] > x) {
                a[j + 1] = a[j];
                j--;
            }
            a[j + 1] = x;
        }
    }
}
