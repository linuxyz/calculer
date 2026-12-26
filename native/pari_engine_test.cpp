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

    PariEvalResult add = engine.evaluate("2 + 2");
    expect(add.ok, "2 + 2 succeeds");
    expect(contains(add.output, "4"), "2 + 2 prints 4, got: " + add.output);
    expect(add.history_index == 1, "first result is %1");

    PariEvalResult factor = engine.evaluate("factor(2^64 + 1)");
    expect(factor.ok, "factor(2^64 + 1) succeeds");
    expect(contains(factor.output, "274177") && contains(factor.output, "67280421310721"),
           "factorization contains known factors, got: " + factor.output);
    expect(factor.type_name == "t_MAT", "factor returns t_MAT, got: " + factor.type_name);
    expect(factor.matrix_rows == 2 && factor.matrix_cols == 2, "factor matrix is 2x2");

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
        std::this_thread::sleep_for(std::chrono::milliseconds(200));
        engine.interrupt();
    });
    PariEvalResult loop = engine.evaluate("for(i=1,10^12,)");
    stopper.join();
    expect(!loop.ok || loop.interrupted, "long computation can be interrupted");

    PariEvalResult after_interrupt = engine.evaluate("8+1");
    expect(after_interrupt.ok && contains(after_interrupt.output, "9"),
           "engine recovers after interrupt, got: " + after_interrupt.output);

    engine.reset();
    PariEvalResult after_reset = engine.evaluate("2+2");
    expect(after_reset.ok && contains(after_reset.output, "4"),
           "engine works after reset");
    expect(after_reset.history_index == 1, "reset clears history");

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

    engine.stop();
    if (g_failures != 0) {
        std::cerr << g_failures << " native test(s) failed" << std::endl;
        return 1;
    }
    std::cout << "All native PARI engine tests passed" << std::endl;
    return 0;
}
