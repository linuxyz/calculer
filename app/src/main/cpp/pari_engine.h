#pragma once

#include <string>
#include <vector>

struct PariEvalResult {
    bool ok = false;
    bool interrupted = false;
    long history_index = 0;
    std::string output;
    std::string error;
    std::string type_name;
    std::string raw;
    std::string pretty;
    std::string approx;
    double elapsed_ms = 0.0;
    int matrix_rows = 0;
    int matrix_cols = 0;
    std::vector<std::string> matrix_cells;
    std::vector<std::string> plot_svgs;
    std::string tex;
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

    void set_precision(long digits);
    void set_parisize_max(long bytes);
    void set_data_dir(const std::string& path);
    long precision() const;
    long history_index();
    bool stack_clean() const;
    unsigned long stack_watermark() const;

private:
    struct Impl;
    Impl* impl_;
};
