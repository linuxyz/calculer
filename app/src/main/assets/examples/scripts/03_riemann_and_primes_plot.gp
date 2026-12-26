\\ 03_riemann_and_primes_plot.gp
\\ Zeta values, critical zeros, and prime counts.
\\ ploth returns the bounding box [xmin, xmax, ymin, ymax].

zeta(2)
zeta(3)
zeta(-1)

\\ Ordinates of the first zeros on the critical line.
lfunzeros(1, 30)

\\ pi(x) for x = 10, 100, ..., 10^5.
vector(5, k, primepi(10^k))

\\ Prime counting compared with x / log(x).
x = 10^6; [primepi(x), x / log(x), primepi(x) / (x / log(x)) * 1.0]

\\ Primes up to 50.
primes(15)

\\ Plot of sin(x)/x, kept last. ploth returns the bounding box.
\\ On this Linux desktop, gp may print an X11 font warning on stderr; the box is still returned.
ploth(x = -20, 20, sin(x) / x)
