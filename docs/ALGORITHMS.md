# FlatSync — Algorithms & Calculation Engines

All algorithms documented below are verified directly against the implemented Java classes under `flatsync-backend/src/main/java/com/flatsync/`.

---

## 1. Individual Flatmate Compatibility Matching

**Source files:**
- `flatmate/constants/CompatibilityConstants.java`
- `flatmate/serviceimpl/CompatibilityServiceImpl.java`

### Factors & Weights (Total = 100)

| Factor | Weight | Full Match (`1.0×`) | Partial Match | Differs (`0×`) |
| --- | :---: | --- | --- | --- |
| Location | **25** | Same city + overlapping preferred locality (or either has no localities specified) | Same city, different localities (`0.6×` → 15 pts) | Different cities |
| Budget | **20** | Overlapping `[min, max]` range (uses `monthlyRent` when intent is `HAS_FLAT`) | Gap ≤ 25% of higher bound: `max(4, round(20 × (1 − ratio × 2.5)))` | Gap > 25% |
| Food | **10** | Same `FoodPreference` | `OTHER` with any; `VEGETARIAN` ↔ `EGGETARIAN`/`VEGAN`; `NON_VEGETARIAN` ↔ `EGGETARIAN` (`0.6×` → 6 pts) | Other mismatches |
| Cleanliness | **10** | Same `CleanlinessLevel` | Either is `MODERATE` (`0.6×` → 6 pts) | Opposing extremes |
| Sleep schedule | **10** | Same `SleepSchedule` or either is `FLEXIBLE` | — | Opposite routines |
| Move-in | **10** | Either `flexibleMoveIn`, or `|dateA − dateB| ≤ 14` days | `15–45` days apart (`0.6×` → 6 pts) | `> 45` days apart |
| Smoking | **5** | Same `SmokingHabit` | Either is `OCCASIONALLY` (`0.5×` → 3 pts) | Opposite habits |
| Drinking | **5** | Same `DrinkingHabit` | Either is `OCCASIONALLY` (`0.6×` → 3 pts) | Opposite habits |
| Pets | **5** | Same `PetPreference` or either is `FLEXIBLE` | — | Opposing comfort |

### Missing Preference Handling & Normalization

- Any factor where either user has no data is marked `UNKNOWN` and **excluded from both numerator and denominator**.
- At least `MIN_FACTORS_FOR_SCORE = 3` known factors are required; otherwise `sufficientData = false` and `score = null`.
- Normalized formula:

```text
score = clamp(0, 100, round((earnedWeight × 100.0) / applicableWeight))
```

### Example Calculation

Suppose a pair compares 4 known factors (total `applicableWeight = 55`):
- Location (25): same city, overlapping locality → `25`
- Budget (20): overlapping range → `20`
- Food (10): `VEGETARIAN` vs `EGGETARIAN` → `round(10 × 0.6) = 6`
- Remaining 6 factors missing → excluded

```text
score = round((25 + 20 + 6) × 100 / 55) = round(5100 / 55) = 93%
```

---

## 2. Group Compatibility Matching

**Source files:**
- `groupcompatibility/constants/GroupCompatibilityConstants.java`
- `groupcompatibility/calculator/GroupCompatibilityCalculator.java`

Group compatibility evaluates **7 household lifestyle factors** (intentionally excluding location and budget to prevent double-counting per household member):

| Factor | Weight | Partial Credit Rule |
| --- | :---: | --- |
| Cleanliness | **20%** | `MODERATE` with another level → `0.6` |
| Food | **15%** | Same compatible rules as individual matching → `0.6` |
| Smoking | **15%** | `OCCASIONALLY` → `0.5` |
| Sleep schedule | **15%** | Exact match or `FLEXIBLE` → `1.0` |
| Guests | **15%** | `OCCASIONALLY` → `0.6` |
| Drinking | **10%** | `OCCASIONALLY` → `0.6` |
| Pets | **10%** | Exact match or `FLEXIBLE` → `1.0` |

### Formula

```text
Group Compatibility = (0.70 × Average Individual Compatibility) + (0.30 × Minimum Individual Compatibility)
```

Weights are configurable via `app.group-compatibility.average-weight` and `app.group-compatibility.minimum-weight` and validated at startup to sum strictly to `1.00`.

### Why the Minimum-Score Term Matters

If two members match a candidate at 90% and 85% while a third member strongly conflicts at 65%, a pure average (80%) masks potential friction. Weighting the minimum at 30% surfaces real group tension while still letting strong overall harmony carry the primary weight (70%):

```text
Individual scores: 90%, 85%, 65%
Average = (90 + 85 + 65) / 3 = 80.0%
Minimum = 65.0%

Group Compatibility = (0.70 × 80.0) + (0.30 × 65.0) = 56.0 + 19.5 = 75.5%
```

### Factor Classification & Privacy Guarantees

- Unrounded per-factor averages strictly determine classifications:
  - `≥ 80%` → `COMPATIBLE` ("Compatible")
  - `50%–79.99%` → `PARTIALLY_COMPATIBLE` ("Partially compatible")
  - `< 50%` → `DIFFERENT` ("Different")
  - Missing → `UNAVAILABLE` ("Not enough information")
- **Privacy**: The API never reveals which member produced the minimum score, never returns raw individual enum values or scores, and suppresses exact per-factor percentages when only `1` household member is compared.

---

## 3. Debt Simplification

**Source file:** `balance/calculator/DebtSimplificationCalculator.java`

Uses a **greedy two-priority-queue algorithm** operating strictly in integer **paise** (`long`) with deterministic UUID tie-breaking:

1. Convert every member's net balance (`BigDecimal`, scale 2) into exact integer paise.
2. Partition into two max-heaps:
   - `creditors`: members with `paise > 0`
   - `debtors`: members with `paise < 0` (stored as absolute owed amount)
   - Tie-breaking: descending `paise`, then ascending `userId.toString()` for deterministic output.
3. While both heaps are non-empty:
   - Poll largest creditor `c` and largest debtor `d`.
   - Emit suggested transfer `(d → c, min(c.paise, d.paise))`.
   - Subtract transferred amount from both; re-insert whichever still has a remaining positive balance.

### Complexity & Optimality Note

- **Time complexity**: `O(n log n)` where `n` is the number of members with non-zero balances (each step settles at least one participant, so at most `n − 1` transfers are emitted).
- **Space complexity**: `O(n)` for the two priority queues and output list.
- This greedy strategy is **not** claimed to be globally NP-hard-optimal for minimum possible transaction count; it trades exhaustive subset partitioning for predictable, deterministic `O(n log n)` performance and at most `n − 1` transfers.

---

## 4. Expense Splitting & Zero-Sum Integer Paise Arithmetic

**Source files:**
- `expense/calculator/EqualSplitCalculator.java`
- `expense/calculator/ExactSplitCalculator.java`
- `expense/calculator/PercentageSplitCalculator.java`

All monetary calculations reject values with more than 2 decimal places and operate strictly in integer **paise** to eliminate floating-point drift:

1. **Equal split**:
   - `base = totalPaise / n`, `remainder = totalPaise % n`.
   - The first `remainder` participants (in stable participant order) receive `base + 1` paise; the rest receive `base`.
   - Example: `₹100.00 / 3` → `[₹33.34, ₹33.33, ₹33.33]` (sum = `₹100.00` exactly).
2. **Exact split**:
   - Validates every share is `≥ 0` with at most 2 decimal places.
   - Requires `sum(sharePaise) == totalPaise` exactly; otherwise throws `SPLIT_SUM_MISMATCH` with the exact discrepancy.
3. **Percentage split (Largest-Remainder Method)**:
   - Validates each percentage is in `[0, 100]` and total equals exactly `100%`.
   - Computes exact paise `floor` and fractional `remainder` per participant using `BigDecimal` (scale 10, `HALF_UP`).
   - Distributes leftover paise (`totalPaise − sum(floor)`) one paisa each in descending order of fractional remainder (stable index tie-breaker).
   - Preserves original participant ordering and guarantees exact sum equal to `totalAmount`.

Every posted expense and confirmed settlement creates an immutable double-entry batch in `household_ledger_entries` whose entries **strictly sum to `0.00`**. Edits and deletions create compensating reversal transactions rather than mutating historical rows.

---

## 5. Task Rotation (Round Robin & Recurrence)

**Source file:** `taskrotation/calculator/RoundRobinRotationCalculator.java`

### Round Robin Cursor Formula

```text
safeIndex = Math.floorMod(cursor, eligibleMembers.size())
nextCursor = (Math.floorMod(currentCursor, totalEligibleMembers) + 1) % totalEligibleMembers
```

Using `Math.floorMod` prevents negative or out-of-bounds indices when members join or depart.

### Recurrence & Month-End Clamping

- Supports `DAILY`, `WEEKLY` (sorted ISO weekday set `1–7`), `MONTHLY` (clamps `targetDayOfMonth` — e.g., `31st` becomes Feb `28/29` and returns to Mar `31`), and `CUSTOM` (interval in `DAYS` or `WEEKS`).
- Timezone-aware evaluation via `ZoneId` (defaults to `Asia/Kolkata` when unspecified or invalid).
- **Duplicate prevention**: Database unique constraint `uq_ht_schedule_occurrence (schedule_id, scheduled_occurrence_at)` guarantees concurrent scheduler runs never materialize duplicate task occurrences.
- **Member departure**: Leaving/removed members are dropped from active rotation pools and their open tasks are safely reassigned or moved to unassigned state.
