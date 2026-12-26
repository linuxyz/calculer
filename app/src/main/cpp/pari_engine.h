#pragma once

#include <string>

struct PariEvalResult {
    bool ok = false;
    bool interrupted = false;
    long history_index = 0;
    std::string output;
    std::string error;
};

// Android-independent PARI/GP session. All PARI calls run on one worker thread.
class PariEngine {
public:
    PariEngine();
    ~PariEngine();

    PariEngine(const PariEngine&) = delete;
    PariEngine& operator=(const PariEngine&) = delete;

    void start();
    void stop();
    PariEvalResult evaluate(const std::string& expr);
    void interrupt();
    void reset();
    std::string version() const;

private:
    struct Impl;
    Impl* impl_;
};
