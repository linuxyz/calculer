#include "pari_engine.h"

#include <pari/pari.h>

#include <atomic>
#include <chrono>
#include <condition_variable>
#include <csignal>
#include <cstring>
#include <mutex>
#include <pthread.h>
#include <string>
#include <thread>
#include <vector>

namespace {

constexpr size_t kDefaultParisize = 64 * 1024 * 1024;
constexpr ulong kMaxprime = 500000;
constexpr long kDefaultPrecision = 38;

void append_text(std::string& dest, const char* text) {
    if (text != nullptr) {
        dest.append(text);
    }
}

std::string gen_to_string(GEN z) {
    if (z == nullptr) {
        return "";
    }
    char* s = GENtostr(z);
    if (s == nullptr) {
        return "";
    }
    std::string out(s);
    pari_free(s);
    return out;
}

constexpr size_t kMaxTexChars = 2000;

bool is_plain_number(GEN z) {
    if (z == nullptr) {
        return false;
    }
    const long t = typ(z);
    return t == t_INT || t == t_REAL;
}

bool is_plain_numeric_tree(GEN z) {
    if (z == nullptr) {
        return false;
    }
    const long t = typ(z);
    if (t == t_INT || t == t_REAL) {
        return true;
    }
    if (t == t_COMPLEX) {
        return is_plain_numeric_tree(gel(z, 1)) && is_plain_numeric_tree(gel(z, 2));
    }
    if (t == t_VECSMALL) {
        return true;
    }
    if (t == t_VEC || t == t_COL) {
        const long n = lg(z);
        for (long i = 1; i < n; ++i) {
            if (!is_plain_numeric_tree(gel(z, i))) {
                return false;
            }
        }
        return n > 1;
    }
    return false;
}

bool is_exact_imaginary(GEN z) {
    if (z == nullptr || typ(z) != t_COMPLEX) {
        return false;
    }
    GEN re = gel(z, 1);
    GEN im = gel(z, 2);
    if (!is_plain_number(im) || gequal0(im)) {
        return false;
    }
    return gequal0(re);
}

bool tex_eligible(GEN z, const PariEvalResult& result) {
    if (z == nullptr || z == gnil) {
        return false;
    }
    if (!result.plot_svgs.empty()) {
        return false;
    }
    if (result.raw.size() > kMaxTexChars) {
        return false;
    }
    const long t = typ(z);
    switch (t) {
        case t_INT:
        case t_REAL:
        case t_MAT:
        case t_STR:
        case t_VECSMALL:
        case t_LIST:
        case t_CLOSURE:
        case t_ERROR:
        case t_QFB:
        case t_FFELT:
        case t_INTMOD:
            return false;
        case t_FRAC:
        case t_POL:
        case t_RFRAC:
        case t_SER:
        case t_POLMOD:
        case t_QUAD:
        case t_PADIC:
        case t_INFINITY:
            return true;
        case t_COMPLEX:
            return !is_plain_numeric_tree(z) || is_exact_imaginary(z);
        case t_VEC:
        case t_COL:
            return !is_plain_numeric_tree(z);
        default:
            return false;
    }
}

std::string gen_to_tex(GEN z) {
    if (z == nullptr) {
        return "";
    }
    char* s = GENtoTeXstr(z);
    if (s == nullptr) {
        return "";
    }
    std::string out(s);
    pari_free(s);
    while (!out.empty() && (out.back() == '\n' || out.back() == '\r' || out.back() == ' ')) {
        out.pop_back();
    }
    return out;
}

const char* pari_type_name(long t) {
    switch (t) {
        case t_INT: return "t_INT";
        case t_REAL: return "t_REAL";
        case t_INTMOD: return "t_INTMOD";
        case t_FRAC: return "t_FRAC";
        case t_FFELT: return "t_FFELT";
        case t_COMPLEX: return "t_COMPLEX";
        case t_PADIC: return "t_PADIC";
        case t_QUAD: return "t_QUAD";
        case t_POLMOD: return "t_POLMOD";
        case t_POL: return "t_POL";
        case t_SER: return "t_SER";
        case t_RFRAC: return "t_RFRAC";
        case t_QFB: return "t_QFB";
        case t_VEC: return "t_VEC";
        case t_COL: return "t_COL";
        case t_MAT: return "t_MAT";
        case t_LIST: return "t_LIST";
        case t_STR: return "t_STR";
        case t_VECSMALL: return "t_VECSMALL";
        case t_CLOSURE: return "t_CLOSURE";
        case t_ERROR: return "t_ERROR";
        case t_INFINITY: return "t_INFINITY";
        default: return "t_GEN";
    }
}

std::vector<std::string> split_statements(const std::string& expr) {
    std::vector<std::string> parts;
    std::string current;
    int depth = 0;
    bool in_string = false;
    for (size_t i = 0; i < expr.size(); ++i) {
        char c = expr[i];
        if (c == '"' && (i == 0 || expr[i - 1] != '\\')) {
            in_string = !in_string;
            current.push_back(c);
            continue;
        }
        if (!in_string) {
            if (c == '\\' && i + 1 < expr.size() && expr[i + 1] == '\\') {
                while (i < expr.size() && expr[i] != '\n') {
                    ++i;
                }
                if (i < expr.size()) {
                    current.push_back('\n');
                }
                continue;
            }
            if (c == '(' || c == '[' || c == '{') {
                depth += 1;
            } else if (c == ')' || c == ']' || c == '}') {
                depth -= 1;
            } else if ((c == ';' || c == '\n') && depth == 0) {
                if (!current.empty()) {
                    parts.push_back(current);
                    current.clear();
                }
                continue;
            }
        }
        current.push_back(c);
    }
    if (!current.empty()) {
        parts.push_back(current);
    }
    std::vector<std::string> cleaned;
    for (auto& part : parts) {
        size_t begin = 0;
        while (begin < part.size() && (part[begin] == ' ' || part[begin] == '\t' || part[begin] == '\r')) {
            ++begin;
        }
        size_t end = part.size();
        while (end > begin && (part[end - 1] == ' ' || part[end - 1] == '\t' || part[end - 1] == '\r')) {
            --end;
        }
        if (end > begin) {
            cleaned.push_back(part.substr(begin, end - begin));
        }
    }
    return cleaned;
}

void fill_matrix(GEN z, PariEvalResult& result) {
    long t = typ(z);
    if (t == t_MAT) {
        long cols = lg(z) - 1;
        long rows = cols > 0 ? nbrows(z) : 0;
        result.matrix_rows = static_cast<int>(rows);
        result.matrix_cols = static_cast<int>(cols);
        result.matrix_cells.reserve(static_cast<size_t>(rows * cols));
        for (long i = 1; i <= rows; ++i) {
            for (long j = 1; j <= cols; ++j) {
                result.matrix_cells.push_back(gen_to_string(gcoeff(z, i, j)));
            }
        }
        return;
    }
    if (t == t_COL) {
        long rows = lg(z) - 1;
        result.matrix_rows = static_cast<int>(rows);
        result.matrix_cols = 1;
        for (long i = 1; i <= rows; ++i) {
            result.matrix_cells.push_back(gen_to_string(gel(z, i)));
        }
    }
}

std::string approx_string(GEN z) {
    pari_CATCH(CATCH_ALL) {
        return gen_to_string(z);
    } pari_TRY {
        GEN copy = gcopy(z);
        GEN converted = gmul(copy, real_1(ndec2prec(getrealprecision())));
        return gen_to_string(converted);
    } pari_ENDCATCH;
    return gen_to_string(z);
}

}  // namespace

struct PariEngine::Impl {
    std::mutex mu;
    std::condition_variable cv;
    std::thread worker;
    pthread_t worker_tid{};
    std::atomic<bool> running{false};
    std::atomic<bool> initialized_atomic{false};
    std::atomic<bool> stop_requested{false};
    std::atomic<bool> interrupt_requested{false};
    std::atomic<bool> evaluating{false};
    std::atomic<bool> stack_clean{true};
    std::atomic<unsigned long> stack_watermark{0};

    enum class Job { None, Eval, Reset, Configure, History, Quit };
    Job job = Job::None;
    std::string pending_expr;
    PariEvalResult pending_result;
    bool job_done = false;
    bool initialized = false;
    std::string version_text = "PARI/GP";

    long requested_precision = kDefaultPrecision;
    size_t requested_parisize = kDefaultParisize;
    std::string requested_datadir;
    long current_precision = kDefaultPrecision;

    std::string captured;
    std::vector<std::string> captured_plots;

    static Impl* instance;

    static void out_putch(char c) {
        if (instance != nullptr) {
            instance->captured.push_back(c);
        }
    }
    static void out_puts(const char* s) {
        if (instance != nullptr) {
            append_text(instance->captured, s);
        }
    }
    static void out_flush() {}

    PariOUT capture_out{out_putch, out_puts, out_flush};

    static void on_quit(long) {
        // Never let GP `quit` terminate the Android process.
    }

    static void on_sigint() {
        pari_err(e_MISC, "user interrupt");
    }

    static void on_signal(int sig) {
        if (instance != nullptr && instance->evaluating.load()) {
            pari_sighandler(sig);
            return;
        }
        if (instance != nullptr) {
            instance->interrupt_requested.store(true);
        }
    }

    static void capture_draw(PARI_plot* T, GEN w, GEN x, GEN y) {
        if (instance == nullptr) {
            return;
        }
        // rect2svg allocates on the PARI stack (str_init use_stack=1).
        char* svg = rect2svg(w, x, y, T);
        if (svg != nullptr) {
            instance->remember_svg(svg);
        }
    }

    static void calculer_get_plot(PARI_plot* T) {
        T->width = 960;
        T->height = 640;
        T->fheight = 14;
        T->fwidth = 7;
        T->hunit = 4;
        T->vunit = 4;
        T->dwidth = 0;
        T->dheight = 0;
        T->draw = &Impl::capture_draw;
    }

    static bool looks_like_svg(const std::string& text) {
        if (text.find("<svg") == std::string::npos || text.find("</svg>") == std::string::npos) {
            return false;
        }
        return text.find("<polyline") != std::string::npos ||
               text.find("<line") != std::string::npos ||
               text.find("<rect") != std::string::npos ||
               text.find("<circle") != std::string::npos ||
               text.find("<ellipse") != std::string::npos ||
               text.find("<text") != std::string::npos;
    }

    void remember_svg(const std::string& svg) {
        if (!looks_like_svg(svg)) {
            return;
        }
        for (const auto& existing : captured_plots) {
            if (existing == svg) {
                return;
            }
        }
        captured_plots.push_back(svg);
    }

    void harvest_rectwindows() {
        constexpr long kNumRect = 18;
        for (long n = 0; n < kNumRect; ++n) {
            pari_sp av = avma;
            pari_CATCH(CATCH_ALL) {
                set_avma(av);
            } pari_TRY {
                GEN svg = plotexport(strtoGENstr("svg"), stoi(n), 0);
                remember_svg(gen_to_string(svg));
                plotkill(n);
                set_avma(av);
            } pari_ENDCATCH;
        }
    }

    void install_callbacks() {
        pariOut = &capture_out;
        pariErr = &capture_out;
        cb_pari_quit = &Impl::on_quit;
        cb_pari_sigint = &Impl::on_sigint;
        cb_pari_is_interactive = nullptr;
        os_signal(SIGINT, &Impl::on_signal);
        pari_set_plot_engine(&Impl::calculer_get_plot);
    }

    void apply_defaults() {
        std::string prec = std::to_string(requested_precision);
        sd_realprecision(prec.c_str(), d_SILENT);
        current_precision = requested_precision;
        sd_output("0", d_SILENT);  // raw format, matches expected_gp
        if (!requested_datadir.empty()) {
            sd_datadir(requested_datadir.c_str(), d_SILENT);
        }
    }

    void init_pari() {
        pari_init_opts(requested_parisize, kMaxprime, INIT_DFTm);
        install_callbacks();
        apply_defaults();
        initialized = true;
        initialized_atomic.store(true);
        GEN v = pari_version();
        if (typ(v) == t_VEC && lg(v) >= 4) {
            version_text = "PARI/GP " + std::to_string(itos(gel(v, 1))) + "." +
                           std::to_string(itos(gel(v, 2))) + "." +
                           std::to_string(itos(gel(v, 3)));
        } else {
            version_text = "PARI/GP " + gen_to_string(v);
        }
    }

    void close_pari() {
        if (!initialized) {
            return;
        }
        pari_close_opts(INIT_DFTm);
        initialized = false;
        initialized_atomic.store(false);
    }

    void mark_stack(pari_sp av) {
        const bool clean = avma == av && avma <= pari_mainstack->top && avma >= pari_mainstack->bot;
        stack_clean.store(clean);
        stack_watermark.store(static_cast<unsigned long>(pari_mainstack->top - avma));
    }

    void restore_stack(pari_sp av) {
        set_avma(av);
        mark_stack(av);
    }

    bool interrupt_pending() const {
        return interrupt_requested.load(std::memory_order_acquire) || PARI_SIGINT_pending;
    }

    PariEvalResult interrupted_result(const std::string& captured_text) {
        PariEvalResult result;
        result.ok = false;
        result.interrupted = true;
        result.error = "Interrupted";
        result.output = captured_text;
        result.history_index = static_cast<long>(pari_nb_hist());
        return result;
    }

    PariEvalResult eval_on_worker(const std::string& expr) {
        PariEvalResult result;
        const auto statements = split_statements(expr);
        captured.clear();
        captured_plots.clear();
        evaluating.store(true, std::memory_order_release);
        if (interrupt_requested.load(std::memory_order_acquire)) {
            PARI_SIGINT_pending = SIGINT;
        }
        auto started = std::chrono::steady_clock::now();
        pari_sp av = avma;

        auto finish_timing = [&]() {
            auto ended = std::chrono::steady_clock::now();
            result.elapsed_ms = std::chrono::duration<double, std::milli>(ended - started).count();
        };

        if (interrupt_pending()) {
            result = interrupted_result(captured);
            restore_stack(av);
            finish_timing();
            evaluating.store(false, std::memory_order_release);
            interrupt_requested.store(false, std::memory_order_release);
            PARI_SIGINT_pending = 0;
            return result;
        }

        if (expr.empty()) {
            result.ok = true;
            result.history_index = static_cast<long>(pari_nb_hist());
            restore_stack(av);
            finish_timing();
            evaluating.store(false, std::memory_order_release);
            return result;
        }

        pari_CATCH(CATCH_ALL) {
            GEN err = pari_err_last();
            char* msg = pari_err2str(err);
            result.ok = false;
            result.error = msg != nullptr ? msg : "PARI error";
            if (msg != nullptr) {
                pari_free(msg);
            }
            result.interrupted = interrupt_requested.load() ||
                                 PARI_SIGINT_pending ||
                                 result.error.find("user interrupt") != std::string::npos ||
                                 result.error.find("interrupt") != std::string::npos;
            if (result.interrupted) {
                result.error = "Interrupted";
            }
            result.output = captured;
            result.plot_svgs = captured_plots;
            result.history_index = static_cast<long>(pari_nb_hist());
            restore_stack(av);
        } pari_TRY {
            GEN z = gnil;
            if (statements.empty()) {
                z = gp_read_str(expr.c_str());
            } else {
                for (const auto& statement : statements) {
                    if (interrupt_pending()) {
                        pari_err(e_MISC, "user interrupt");
                    }
                    z = gp_read_str(statement.c_str());
                }
            }
            pari_add_hist(z, 0, 0);
            result.history_index = static_cast<long>(pari_nb_hist());
            if (z != gnil) {
                sd_output("0", d_SILENT);
                result.raw = gen_to_string(z);
                result.type_name = pari_type_name(typ(z));
                fill_matrix(z, result);
                result.approx = approx_string(z);
                sd_output("1", d_SILENT);
                result.pretty = gen_to_string(z);
                sd_output("0", d_SILENT);
                if (!captured.empty() && captured.back() != '\n') {
                    captured.push_back('\n');
                }
                captured.append("%");
                captured.append(std::to_string(result.history_index));
                captured.append(" = ");
                captured.append(result.raw);
            }
            if (looks_like_svg(result.raw)) {
                remember_svg(result.raw);
            }
            harvest_rectwindows();
            result.ok = true;
            result.output = captured;
            result.plot_svgs = captured_plots;
            if (z != gnil && tex_eligible(z, result)) {
                result.tex = gen_to_tex(z);
                if (result.tex.size() > kMaxTexChars) {
                    result.tex.clear();
                }
            }
            restore_stack(av);
        } pari_ENDCATCH;

        finish_timing();
        evaluating.store(false, std::memory_order_release);
        interrupt_requested.store(false, std::memory_order_release);
        PARI_SIGINT_pending = 0;
        return result;
    }

    void worker_main() {
        worker_tid = pthread_self();
        sigset_t set;
        sigemptyset(&set);
        sigaddset(&set, SIGINT);
        pthread_sigmask(SIG_UNBLOCK, &set, nullptr);

        instance = this;
        init_pari();

        std::unique_lock<std::mutex> lock(mu);
        running.store(true);
        cv.notify_all();

        while (!stop_requested.load()) {
            cv.wait(lock, [&] { return job != Job::None || stop_requested.load(); });
            if (stop_requested.load() && job == Job::None) {
                break;
            }
            Job current = job;
            std::string expr = pending_expr;
            lock.unlock();

            PariEvalResult result;
            if (current == Job::Eval) {
                result = eval_on_worker(expr);
            } else if (current == Job::Reset) {
                close_pari();
                init_pari();
                result.ok = true;
                result.output = "PARI/GP session reset";
            } else if (current == Job::Configure) {
                if (initialized) {
                    apply_defaults();
                }
                result.ok = true;
            } else if (current == Job::History) {
                result.ok = true;
                result.history_index = initialized ? static_cast<long>(pari_nb_hist()) : 0;
            }

            lock.lock();
            pending_result = result;
            job = Job::None;
            job_done = true;
            cv.notify_all();
            if (current == Job::Quit) {
                break;
            }
        }

        close_pari();
        instance = nullptr;
        running.store(false);
        cv.notify_all();
    }

    PariEvalResult submit(Job request, const std::string& expr) {
        std::unique_lock<std::mutex> lock(mu);
        cv.wait(lock, [&] { return running.load() && job == Job::None; });
        job = request;
        pending_expr = expr;
        job_done = false;
        cv.notify_all();
        cv.wait(lock, [&] { return job_done; });
        return pending_result;
    }
};

PariEngine::Impl* PariEngine::Impl::instance = nullptr;

PariEngine::PariEngine() : impl_(new Impl) {}

PariEngine::~PariEngine() {
    stop();
    delete impl_;
}

void PariEngine::start() {
    std::unique_lock<std::mutex> lock(impl_->mu);
    if (impl_->worker.joinable()) {
        return;
    }
    impl_->stop_requested.store(false);
    impl_->worker = std::thread([this] { impl_->worker_main(); });
    impl_->cv.wait(lock, [&] { return impl_->running.load(); });
}

void PariEngine::stop() {
    {
        std::lock_guard<std::mutex> lock(impl_->mu);
        if (!impl_->worker.joinable()) {
            return;
        }
        impl_->stop_requested.store(true);
        impl_->cv.notify_all();
    }
    interrupt();
    impl_->worker.join();
}

PariEvalResult PariEngine::evaluate(const std::string& expr) {
    start();
    return impl_->submit(Impl::Job::Eval, expr);
}

void PariEngine::interrupt() {
    impl_->interrupt_requested.store(true, std::memory_order_release);
    if (impl_->initialized_atomic.load(std::memory_order_acquire)) {
        PARI_SIGINT_pending = SIGINT;
    }
    if (impl_->worker.joinable() && impl_->evaluating.load(std::memory_order_acquire)) {
        pthread_kill(impl_->worker.native_handle(), SIGINT);
    }
}

bool PariEngine::stack_clean() const {
    return impl_->stack_clean.load();
}

unsigned long PariEngine::stack_watermark() const {
    return impl_->stack_watermark.load();
}

void PariEngine::reset() {
    start();
    impl_->submit(Impl::Job::Reset, "");
}

std::string PariEngine::version() const {
    return impl_->version_text;
}

void PariEngine::set_precision(long digits) {
    start();
    {
        std::lock_guard<std::mutex> lock(impl_->mu);
        impl_->requested_precision = digits < 16 ? 16 : digits;
    }
    impl_->submit(Impl::Job::Configure, "");
}

void PariEngine::set_parisize_max(long bytes) {
    start();
    bool needs_reset = false;
    {
        std::lock_guard<std::mutex> lock(impl_->mu);
        size_t next = bytes > 0 ? static_cast<size_t>(bytes) : kDefaultParisize;
        needs_reset = next != impl_->requested_parisize;
        impl_->requested_parisize = next;
    }
    if (needs_reset) {
        reset();
    }
}

void PariEngine::set_data_dir(const std::string& path) {
    start();
    {
        std::lock_guard<std::mutex> lock(impl_->mu);
        impl_->requested_datadir = path;
    }
    impl_->submit(Impl::Job::Configure, "");
}

long PariEngine::precision() const {
    return impl_->current_precision;
}

long PariEngine::history_index() {
    start();
    return impl_->submit(Impl::Job::History, "").history_index;
}
