#!/usr/bin/env python3
"""Offline elasticity calibration (log-log demand model).

Estimates demand elasticity epsilon per (issuer, tenor, rating) segment from
historical (price, quantity) observations via ln Q = alpha + epsilon ln P.

Outputs versioned ElasticityModel parameters consumed by the online Java
engine. The online engine only *evaluates* the versioned parameters, so it
stays fully deterministic; calibration itself is offline.
"""
import csv
import json
import math
import sys
from pathlib import Path

try:
    import numpy as np  # type: ignore
    HAVE_NUMPY = True
except Exception:  # pragma: no cover - fallback path
    np = None
    HAVE_NUMPY = False


def ols(x, y):
    n = len(x)
    sx = sum(x); sy = sum(y); sxx = sum(v * v for v in x); sxy = sum(a * b for a, b in zip(x, y))
    denom = n * sxx - sx * sx
    if abs(denom) < 1e-12:
        return 0.0, 0.0
    slope = (n * sxy - sx * sy) / denom
    intercept = (sy - slope * sx) / n
    return intercept, slope


def calibrate(rows):
    segments = {}
    for r in rows:
        key = (r.get("issuer", ""), r.get("tenor", ""), r.get("rating", ""))
        segments.setdefault(key, []).append(r)
    models = {}
    for key, seg in segments.items():
        x = [math.log(max(r["price"], 1e-9)) for r in seg]
        y = [math.log(max(r["qty"], 1e-9)) for r in seg]
        if len(x) < 3:
            models[repr(key)] = {"version": 1, "epsilon": -2.0}
            continue
        if HAVE_NUMPY:
            X = np.vstack([np.ones(len(x)), np.array(x)]).T
            beta, *_ = np.linalg.lstsq(X, np.array(y), rcond=None)
            slope = float(beta[1])
        else:
            _, slope = ols(x, y)
        models[repr(key)] = {"version": 1, "epsilon": round(slope, 6)}
    return models


def main():
    rows = []
    if len(sys.argv) > 1:
        with open(sys.argv[1], newline="") as f:
            for r in csv.DictReader(f):
                r["price"] = float(r["price"])
                r["qty"] = float(r["qty"])
                rows.append(r)
    else:
        # Deterministic synthetic baseline: runnable without any external data.
        rows = [
            {"issuer": "GOV", "tenor": "2Y", "rating": "AAA", "price": 99.0, "qty": 100.0},
            {"issuer": "GOV", "tenor": "2Y", "rating": "AAA", "price": 100.0, "qty": 95.0},
            {"issuer": "GOV", "tenor": "2Y", "rating": "AAA", "price": 101.0, "qty": 90.0},
        ]
    print(json.dumps(calibrate(rows), indent=2))


if __name__ == "__main__":
    main()
