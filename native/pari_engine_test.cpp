#include "pari_engine.h"

#include <chrono>
#include <cstdlib>
#include <iostream>
#include <string>
#include <thread>

namespace {

int g_failures = 0;

void expect(bool cond, const std::string& message) {
    if (!cond) {
        std::cerr << "FAIL: " << message << std::endl;
        ++g_failures;
    } else {
        std::cout << "PASS: " << message << std::endl;
    }
}

bool contains(const std::string& haystack, const std::string& needle) {
    return haystack.find(needle) != std::string::npos;
}

}  // namespace

int main() {
    PariEngine engine;
    engine.start();

    expect(contains(engine.version(), "2.19.1") || contains(engine.version(), "2.19"),
           "PARI version is 2.19.x: " + engine.version());

    expect(engine.history_index() == 0, "fresh session history index is 0");

    PariEvalResult add = engine.evaluate("2 + 2");
    expect(add.ok, "2 + 2 succeeds");
    expect(contains(add.output, "4"), "2 + 2 prints 4, got: " + add.output);
    expect(add.history_index == 1, "first result is %1");
    expect(engine.history_index() == 1, "history index is 1 after first success");

    PariEvalResult failed = engine.evaluate("1/0");
    expect(!failed.ok, "1/0 fails");
    expect(engine.history_index() == 1, "failed evaluation does not advance history");

    PariEvalResult factor = engine.evaluate("factor(2^64 + 1)");
    expect(factor.ok, "factor(2^64 + 1) succeeds");
    expect(contains(factor.output, "274177") && contains(factor.output, "67280421310721"),
           "factorization contains known factors, got: " + factor.output);
    expect(factor.type_name == "t_MAT", "factor returns t_MAT, got: " + factor.type_name);
    expect(factor.matrix_rows == 2 && factor.matrix_cols == 2, "factor matrix is 2x2");
    expect(factor.tex.empty(), "factor matrix must not emit TeX, got: " + factor.tex);

    expect(add.tex.empty(), "plain integer 2+2 must not emit TeX, got: " + add.tex);

    PariEvalResult real = engine.evaluate("Pi");
    expect(real.ok && real.type_name == "t_REAL", "Pi is t_REAL, got: " + real.type_name);
    expect(real.tex.empty(), "plain real Pi must not emit TeX, got: " + real.tex);

    PariEvalResult frac = engine.evaluate("1/3 + 1/7");
    expect(frac.ok && frac.type_name == "t_FRAC", "1/3+1/7 is t_FRAC, got: " + frac.type_name);
    expect(contains(frac.tex, "\\frac{10}{21}"), "PARI 2.19.1 fraction TeX uses \\frac, got: " + frac.tex);

    PariEvalResult bernoulli = engine.evaluate("bernfrac(10)");
    expect(bernoulli.ok && contains(bernoulli.tex, "\\frac{5}{66}"),
           "bernfrac(10) TeX is \\frac{5}{66}, got: " + bernoulli.tex);

    PariEvalResult poly = engine.evaluate("(x+1)^4");
    expect(poly.ok && poly.type_name == "t_POL", "(x+1)^4 is t_POL, got: " + poly.type_name);
    expect(contains(poly.tex, "x^4") && contains(poly.tex, "\\*"),
           "polynomial TeX keeps powers and \\*, got: " + poly.tex);

    PariEvalResult rfrac = engine.evaluate("(x+1)^4/(x^2-1)");
    expect(rfrac.ok && rfrac.type_name == "t_RFRAC", "rational function is t_RFRAC, got: " + rfrac.type_name);
    expect(contains(rfrac.tex, "\\frac{"), "rational TeX uses \\frac, got: " + rfrac.tex);

    PariEvalResult series = engine.evaluate("sin(x) + O(x^7)");
    expect(series.ok && series.type_name == "t_SER", "series is t_SER, got: " + series.type_name);
    expect(contains(series.tex, "O(x^7)") && contains(series.tex, "\\frac{1}{6}"),
           "series TeX includes O() and fractions, got: " + series.tex);

    PariEvalResult matrix = engine.evaluate("[1, 2; 3, 4]");
    expect(matrix.ok && matrix.type_name == "t_MAT", "matrix is t_MAT");
    expect(matrix.tex.empty(), "plain matrix must not emit TeX, got: " + matrix.tex);

    PariEvalResult numeric_vec = engine.evaluate("[1, 2, 3]");
    expect(numeric_vec.ok && numeric_vec.tex.empty(),
           "plain numeric vector stays text, got: " + numeric_vec.tex);

    PariEvalResult symbolic_vec = engine.evaluate("[1/2, 1/3, x]");
    expect(symbolic_vec.ok && contains(symbolic_vec.tex, "\\frac{1}{2}"),
           "symbolic vector emits TeX, got: " + symbolic_vec.tex);

    PariEvalResult imag = engine.evaluate("I");
    expect(imag.ok && imag.tex == "I", "exact I emits TeX, got: " + imag.tex);

    PariEvalResult numeric_complex = engine.evaluate("1+I");
    expect(numeric_complex.ok && numeric_complex.tex.empty(),
           "plain numeric complex stays text, got: " + numeric_complex.tex);

    PariEvalResult plot_bounds = engine.evaluate("ploth(x=-3,3,sin(x)/x)");
    expect(plot_bounds.ok && plot_bounds.tex.empty(),
           "plot output must not emit TeX, got: " + plot_bounds.tex);

    PariEvalResult seq = engine.evaluate("E = 2; E + 3");
    expect(seq.ok && contains(seq.raw, "5"), "sequence evaluation uses last value, got: " + seq.raw);

    PariEvalResult hist = engine.evaluate("%1 + 1");
    expect(hist.ok, "%1 + 1 succeeds");
    expect(contains(hist.output, "5"), "%1 + 1 prints 5, got: " + hist.output);

    PariEvalResult div0 = engine.evaluate("1/0");
    expect(!div0.ok, "1/0 is an error");
    expect(!div0.error.empty(), "1/0 reports an error message");

    PariEvalResult recovered = engine.evaluate("3*7");
    expect(recovered.ok, "evaluation recovers after 1/0");
    expect(contains(recovered.output, "21"), "3*7 prints 21, got: " + recovered.output);

    PariEvalResult quit = engine.evaluate("quit");
    expect(quit.ok || !quit.error.empty(), "quit does not crash the process");
    PariEvalResult after_quit = engine.evaluate("1+1");
    expect(after_quit.ok && contains(after_quit.output, "2"),
           "engine still works after quit, got: " + after_quit.output);

    std::thread stopper([&engine] {
        std::this_thread::sleep_for(std::chrono::milliseconds(150));
        engine.interrupt();
    });
    auto interrupt_started = std::chrono::steady_clock::now();
    PariEvalResult loop = engine.evaluate("for(i=1,10^9,)");
    stopper.join();
    auto interrupt_ms = std::chrono::duration_cast<std::chrono::milliseconds>(
                            std::chrono::steady_clock::now() - interrupt_started)
                            .count();
    expect(loop.interrupted || !loop.ok, "long computation can be interrupted");
    expect(loop.interrupted, "interrupted flag is set for for(i=1,10^9,)");
    expect(contains(loop.error, "Interrupt") || contains(loop.error, "interrupt"),
           "interrupt reports Interrupted, got: " + loop.error);
    expect(interrupt_ms < 15000, "interrupt returns promptly, elapsed_ms=" + std::to_string(interrupt_ms));

    PariEvalResult after_interrupt = engine.evaluate("2+2");
    expect(after_interrupt.ok && contains(after_interrupt.output, "4"),
           "engine recovers after interrupt with 2+2, got: " + after_interrupt.output);
    expect(engine.stack_clean(), "PARI stack is clean after interrupt recovery");

    PariEvalResult assigned = engine.evaluate("E = 2");
    expect(assigned.ok, "assignment E = 2 succeeds");
    PariEvalResult reused = engine.evaluate("E + 3");
    expect(reused.ok && contains(reused.raw, "5"),
           "user variable E survives across evaluations, got: " + reused.raw);

    engine.reset();
    PariEvalResult after_reset = engine.evaluate("2+2");
    expect(after_reset.ok && contains(after_reset.output, "4"),
           "engine works after reset");
    expect(after_reset.history_index == 1, "reset clears history");
    expect(engine.history_index() == 1, "history index is 1 after reset and 2+2");

    PariEvalResult plot = engine.evaluate("ploth(x=-3,3,sin(x)/x)");
    expect(plot.ok, "ploth(x=-3,3,sin(x)/x) succeeds: " + plot.error);
    expect(!plot.plot_svgs.empty(), "ploth produces at least one SVG payload");
    if (!plot.plot_svgs.empty()) {
        const std::string& svg = plot.plot_svgs.front();
        expect(contains(svg, "<svg") && contains(svg, "</svg>"), "ploth SVG has svg root");
        expect(contains(svg, "<polyline") || contains(svg, "<line"),
               "ploth SVG contains curve geometry");
    }
    expect(contains(plot.raw, "-3") && contains(plot.raw, "3"),
           "ploth still returns the bounding box, got: " + plot.raw);

    PariEvalResult param = engine.evaluate("ploth(t=0,2*Pi,[cos(3*t),sin(2*t)],\"Parametric\")");
    expect(param.ok, "parametric ploth succeeds: " + param.error);
    expect(!param.plot_svgs.empty() && contains(param.plot_svgs.front(), "<svg"),
           "parametric ploth produces SVG");

    unsigned long first_watermark = engine.stack_watermark();
    bool stress_ok = true;
    bool stress_stack_clean = true;
    for (int i = 0; i < 220; ++i) {
        PariEvalResult step;
        switch (i % 5) {
            case 0:
                step = engine.evaluate("[1, 2; 3, 4]^2");
                stress_ok = stress_ok && step.ok && step.matrix_rows == 2;
                break;
            case 1:
                step = engine.evaluate("this is not valid gp ((");
                stress_ok = stress_ok && !step.ok;
                break;
            case 2:
                step = engine.evaluate("ploth(x=0,1,x^2)");
                stress_ok = stress_ok && step.ok && !step.plot_svgs.empty();
                break;
            case 3:
                step = engine.evaluate("1/0");
                stress_ok = stress_ok && !step.ok;
                break;
            default:
                step = engine.evaluate("mathilbert(8)");
                stress_ok = stress_ok && step.ok;
                break;
        }
        stress_stack_clean = stress_stack_clean && engine.stack_clean();
    }
    expect(stress_ok, "220 mixed evaluations including matrices, errors, and ploth succeed");
    expect(stress_stack_clean, "PARI stack pointer returns cleanly after repeated evaluations");
    expect(engine.stack_watermark() <= first_watermark + 4096,
           "PARI stack watermark does not leak across repeated evaluations");

    PariEvalResult after_stress = engine.evaluate("2+2");
    expect(after_stress.ok && contains(after_stress.output, "4"),
           "engine still evaluates after memory stress");

    engine.stop();
    if (g_failures != 0) {
        std::cerr << g_failures << " native test(s) failed" << std::endl;
        return 1;
    }
    std::cout << "All native PARI engine tests passed" << std::endl;
    return 0;
}
