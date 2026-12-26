\\ 06_prime_race_li.gp
\\ Prime counting race: pi(x), Gauss's logarithmic integral Li(x), and x/log(x).
\\ Li(x) = pv integral from 0 to x of dt/log(t) = Re(-eint1(-log(x))).
\\ The plot is kept last. ploth returns the bounding box [xmin, xmax, ymin, ymax].

Li(x) = real(-eint1(-log(x)));

\\ [pi(x), Li(x), x/log(x)] at x = 10^2, 10^3, 10^4, 10^5, 10^6.
vector(5, k, my(x = 10^(k+1)); [primepi(x), Li(x), x/log(x)])

\\ Errors Li(x) - pi(x) and pi(x) - x/log(x) at x = 100, 1000, 2000.
vector(3, k, my(x = [100, 1000, 2000][k]); [Li(x) - primepi(x), primepi(x) - x/log(x)])

ploth(x = 20, 2000, [Li(x) - primepi(floor(x)), primepi(floor(x)) - x/log(x)])
