#include "pari_engine.h"

#include <pari/pari.h>

#include <atomic>
#include <condition_variable>
#include <csignal>
#include <cstring>
#include <mutex>
#include <pthread.h>
#include <string>
#include <thread>
#include <vector>

namespace {

constexpr size_t kParisize = 32 * 1024 * 1024;
constexpr ulong kMaxprime = 500000;

void append_text(std::string& dest, const char* text) {
    if (text != nullptr) {
        dest.append(text);
    }
}

}  // namespace

struct PariEngine::Impl {
    std::mutex mu;
    std::condition_variable cv;
    std::thread worker;
    pthread_t worker_tid{};
    std::atomic<bool> running{false};
    std::atomic<bool> stop_requested{false};
    std::atomic<bool> interrupt_requested{false};
    std::atomic<bool> evaluating{false};

    enum class Job { None, Eval, Reset, Quit };
    Job job = Job::None;
    std::string pending_expr;
    PariEvalResult pending_result;
    bool job_done = false;
    bool initialized = false;
    std::string version_text = "PARI/GP";

    std::string captured;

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

    void install_callbacks() {
        pariOut = &capture_out;
        pariErr = &capture_out;
        cb_pari_quit = &Impl::on_quit;
        cb_pari_sigint = &Impl::on_sigint;
        cb_pari_is_interactive = nullptr;
        os_signal(SIGINT, &Impl::on_signal);
    }

    void init_pari() {
        pari_init_opts(kParisize, kMaxprime, INIT_DFTm);
        install_callbacks();
        initialized = true;
        GEN v = pari_version();
        if (typ(v) == t_VEC && lg(v) >= 4) {
            version_text = "PARI/GP " + std::to_string(itos(gel(v, 1))) + "." +
                           std::to_string(itos(gel(v, 2))) + "." +
                           std::to_string(itos(gel(v, 3)));
        } else {
            char* s = GENtostr(v);
            if (s != nullptr) {
                version_text = std::string("PARI/GP ") + s;
                pari_free(s);
            }
        }
    }

    void close_pari() {
        if (!initialized) {
            return;
        }
        pari_close_opts(INIT_DFTm);
        initialized = false;
    }

    PariEvalResult eval_on_worker(const std::string& expr) {
        PariEvalResult result;
        captured.clear();
        interrupt_requested.store(false);
        PARI_SIGINT_pending = 0;
        evaluating.store(true);

        if (expr.empty()) {
            result.ok = true;
            result.history_index = static_cast<long>(pari_nb_hist());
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
                                 result.error.find("user interrupt") != std::string::npos;
            result.output = captured;
            result.history_index = static_cast<long>(pari_nb_hist());
            set_avma(pari_mainstack->top);
        } pari_TRY {
            GEN z = gp_read_str(expr.c_str());
            pari_add_hist(z, 0, 0);
            result.history_index = static_cast<long>(pari_nb_hist());
            if (z != gnil) {
                char* s = GENtostr(z);
                if (s != nullptr) {
                    if (!captured.empty() && captured.back() != '\n') {
                        captured.push_back('\n');
                    }
                    captured.append("%");
                    captured.append(std::to_string(result.history_index));
                    captured.append(" = ");
                    captured.append(s);
                    pari_free(s);
                }
            }
            result.ok = true;
            result.output = captured;
            set_avma(pari_mainstack->top);
        } pari_ENDCATCH;

        evaluating.store(false);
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
    impl_->interrupt_requested.store(true);
    if (impl_->worker.joinable() && impl_->evaluating.load()) {
        pthread_kill(impl_->worker.native_handle(), SIGINT);
    }
}

void PariEngine::reset() {
    start();
    impl_->submit(Impl::Job::Reset, "");
}

std::string PariEngine::version() const {
    return impl_->version_text;
}
