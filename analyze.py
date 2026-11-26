"""Thống kê + vẽ đồ thị từ results/results.csv
Dùng: python analyze.py results/results.csv  (cần pandas, matplotlib, scipy)
"""
import sys, os
import pandas as pd
import matplotlib.pyplot as plt
from scipy import stats

path = sys.argv[1] if len(sys.argv) > 1 else "results/results.csv"
outdir = os.path.dirname(path) or "."
df = pd.read_csv(path)

# ---- 1. Bảng thống kê: mean, median, std, 95% CI cho mỗi (N, cutoff) ----
g = df.groupby(["N", "cutoff"])["time_ms"]
summary = g.agg(mean="mean", median="median", std="std", count="count").reset_index()
summary["ci95"] = summary.apply(
    lambda r: stats.t.ppf(0.975, r["count"] - 1) * r["std"] / r["count"] ** 0.5, axis=1)
summary.to_csv(os.path.join(outdir, "summary.csv"), index=False)

# Bảng pivot: hàng = cutoff, cột = N (trung vị, ít nhạy outlier hơn)
pivot = summary.pivot(index="cutoff", columns="N", values="median").round(2)
pivot.to_csv(os.path.join(outdir, "pivot_median.csv"))
print("Thời gian trung vị (ms):\n", pivot, "\n")

# ---- 2. CUTOFF tốt nhất cho mỗi N + so sánh với 7 và 10 ----
print("CUTOFF tốt nhất theo từng N:")
for n, sub in summary.groupby("N"):
    best = sub.loc[sub["median"].idxmin()]
    line = f"N={n:>9}: best cutoff={int(best['cutoff']):>3}, median={best['median']:.2f} ms"
    for ref in (7, 10):
        t_ref = sub.loc[sub.cutoff == ref, "median"].iloc[0]
        line += f" | vs {ref}: {100 * (t_ref - best['median']) / t_ref:+.1f}% nhanh hơn"
    print(line)

# ---- 3. Kiểm định t-test (Welch) giữa cutoff tốt nhất và 7 / 10 ----
print("\nWelch t-test (cutoff tốt nhất vs 7 / 10):")
for n, sub in summary.groupby("N"):
    best_c = int(sub.loc[sub["median"].idxmin(), "cutoff"])
    a = df[(df.N == n) & (df.cutoff == best_c)]["time_ms"]
    for ref in (7, 10):
        if ref == best_c: continue
        b = df[(df.N == n) & (df.cutoff == ref)]["time_ms"]
        t, p = stats.ttest_ind(a, b, equal_var=False)
        print(f"N={n:>9}: {best_c} vs {ref}: p-value={p:.4f}"
              f" ({'khác biệt có ý nghĩa' if p < 0.05 else 'chưa đủ bằng chứng khác biệt'})")

# ---- 4. Đồ thị ----
fig, ax = plt.subplots(figsize=(8, 5))
for n, sub in summary.groupby("N"):
    ax.errorbar(sub["cutoff"], sub["mean"], yerr=sub["ci95"], marker="o", ms=3, capsize=2, label=f"N={n:,}")
ax.axvline(7, ls="--", c="gray", lw=0.8); ax.axvline(10, ls=":", c="gray", lw=0.8)
ax.set_xlabel("CUTOFF"); ax.set_ylabel("Thời gian trung bình (ms)")
ax.set_title("Thời gian mergesort theo CUTOFF (error bar = CI 95%)")
ax.legend(); ax.grid(alpha=0.3)
fig.tight_layout(); fig.savefig(os.path.join(outdir, "time_vs_cutoff.png"), dpi=150)

# Đồ thị chuẩn hóa: thời gian / thời gian tại cutoff = 1 (hoặc min của từng N)
fig, ax = plt.subplots(figsize=(8, 5))
for n, sub in summary.groupby("N"):
    ax.plot(sub["cutoff"], sub["median"] / sub["median"].min(), marker="o", ms=3, label=f"N={n:,}")
ax.set_xlabel("CUTOFF"); ax.set_ylabel("Thời gian trung vị / thời gian tốt nhất")
ax.set_title("Thời gian chuẩn hóa (1.0 = tốt nhất của từng N)")
ax.legend(); ax.grid(alpha=0.3)
fig.tight_layout(); fig.savefig(os.path.join(outdir, "normalized.png"), dpi=150)

# Zoom vùng 1..30 để nhìn rõ điểm tối ưu
fig, ax = plt.subplots(figsize=(8, 5))
for n, sub in summary[summary.cutoff <= 30].groupby("N"):
    ax.plot(sub["cutoff"], sub["median"] / sub["median"].min(), marker="o", ms=3, label=f"N={n:,}")
ax.set_xlabel("CUTOFF (1–30)"); ax.set_ylabel("Thời gian chuẩn hóa")
ax.legend(); ax.grid(alpha=0.3)
fig.tight_layout(); fig.savefig(os.path.join(outdir, "zoom_1_30.png"), dpi=150)
print("\nĐã lưu summary.csv, pivot_median.csv và các đồ thị trong", outdir)
