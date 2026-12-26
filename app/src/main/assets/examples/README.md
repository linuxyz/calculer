# PARI/GP Examples & Help asset pack

Single source of truth for the Calculer PARI/GP Android app. Copy this directory to:

```
app/src/main/assets/examples/
```

Verified with PARI/GP **2.17.2**, `gp -q -f --default output=0`, default real precision **38**.

## Layout

| File | Role |
|---|---|
| `manifest.json` | Catalog: categories, trilingual labels, files, scripts, version |
| `schema.json` | JSON Schema for a category file |
| `01_basic_calculator.json` … `07_elliptic_lfunctions.json` | Runnable examples and `?` help snippets |
| `scripts/*.gp` | Multi-step documents for New / Open / Save |

`build_verify.py` and `emit_pack.py` are generation helpers. They do not need to ship inside the APK.

## How the app should load it

1. Read `assets/examples/manifest.json`.
2. For each category, read the listed JSON file.
3. The `?` button and the contextual `? function` chip look up entries whose `function` or `related_functions` matches the identifier under the cursor. Show `signature`, `title[lang]`, `description[lang]`, and `code`.
4. **Fill in / run** inserts `code` into the input or document. Language is one of `zh`, `en`, `fr`. GP identifiers stay unchanged.
5. Document Manager:
   - New document starts blank, unless Settings names a default file.
   - Open can list `scripts/*.gp` as built-in templates, copied into app storage before editing.
   - Save writes the user's document, not the asset.

## Output format

`expected_gp` is **raw** GP output (`default(output, 0)`), which is valid GP input syntax. Pretty printing, the interactive default, breaks matrices across lines and adds spaces. Acceptance tests should compare raw output, or parse both sides as GP objects.

Example raw matrix: `[1,2;3,4]`.

## Acceptance tests

For each example, start a **fresh** GP session, evaluate `code`, and check `validation.mode`:

- `exact`: stdout equals `expected_gp` after trimming the final newline.
- `numeric_tol`: same textual result is expected from the same PARI version and precision. If the device formats reals differently, compare numeric leaves with absolute tolerance `validation.tol`.
- `bbox`: `ploth` returns `[xmin, xmax, ymin, ymax]`. Compare with `expected_bbox` within `tol`. Also check that a plot was produced. The bounding box is not a pixel comparison: plot rendering still needs a visual check (axes, curve, zoom/fit).
- `non_empty`: reserved; unused in this pack.

`verified_with_gp` is true only when this pack was actually executed with `gp`.

### History

`basic-history` is three separate inputs:

```
2+3
%*10
%1+%2
```

Expected printed lines: `5`, `50`, `55`. Run them in order in a fresh session. Do not join them with semicolons: `%` is not updated between semicolon-separated statements on one line, and the third expression fails with "history is empty". `%n` is relative to the current session, so earlier results shift the indices.

## Caveats

- `ellinit("11a1")` needs PARI's `elldata` database. If the Android build omits it, use the coefficient form `ellinit([0, -1, 1, -10, -20])` only after checking it is the same curve; the stored expected value is for the label `11a1`.
- On this desktop, `ploth` tries the X11 driver and may print `cannot open 7x13 font` on stderr. The bounding box is still printed on stdout, and the process exits 0. In one session, a later result can be printed twice after `ploth`. Verify plot examples in a fresh process. Android drawing will not use X11.
- `sin(x)` where `x` is a polynomial variable becomes a power series. The derivative example therefore uses a polynomial.
- `intnum(x=0, +oo, exp(-x^2))` overflows; the bounded integral `intnum(x=0, 1, 4/(1+x^2))` is the one included.
- There are 51 examples, a little above the 35–42 sketch, so each requested function keeps its own help entry.
