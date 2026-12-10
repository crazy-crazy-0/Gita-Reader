#!/usr/bin/env python3
"""Split an Odia translation job into ~N-char batches with stable keys."""
import json, os, sys, re

J = "/scratch/work/data/_translate/jobs.json"
jobs = json.load(open(J))


def make(job, maxchars=11000):
    rows = jobs[job]
    if job == "chapters":
        items = [(f"CH{r['n']}", r["meaning"] + "\n\n" + r["summary"]) for r in rows]
    else:
        items = [(f"{r['c']}.{r['v']}", r["t"]) for r in rows]

    d = f"/scratch/work/data/_translate/{job}"
    os.makedirs(d, exist_ok=True)
    batches, cur, size = [], [], 0
    for key, txt in items:
        block = f"[{key}] {txt}"
        if cur and size + len(block) > maxchars:
            batches.append(cur)
            cur, size = [], 0
        cur.append(block)
        size += len(block) + 2
    if cur:
        batches.append(cur)
    for i, b in enumerate(batches):
        open(f"{d}/{i:03d}.in.txt", "w").write("\n\n".join(b))
    print(f"{job}: {len(batches)} batches, sizes: "
          f"{[os.path.getsize(f'{d}/{i:03d}.in.txt') for i in range(len(batches))]}")
    return len(batches)


if __name__ == "__main__":
    make(sys.argv[1], int(sys.argv[2]) if len(sys.argv) > 2 else 11000)
