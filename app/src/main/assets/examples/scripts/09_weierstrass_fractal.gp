\\ 09_weierstrass_fractal.gp
\\ Weierstrass function W(x) = sum_{n=0}^{10} (1/2)^n cos(7^n Pi x), continuous and nowhere differentiable.
\\ Difference quotients at steps h = 7^(-k) grow like (7/2)^k.
\\ The plot is kept last. ploth returns the bounding box [xmin, xmax, ymin, ymax].

W(x) = sum(n = 0, 10, 0.5^n * cos(7^n * Pi * x));

\\ W(0) = sum_{n=0}^{10} 2^(-n) and W(1) = -W(0).
[W(0), W(1), sum(n = 0, 10, 2.0^(-n))]

\\ Difference quotients (W(h) - W(0))/h for h = 7^(-k), k = 1..6.
vector(6, k, my(h = 7.0^(-k)); [k, (W(h) - W(0))/h])

\\ Ratios of successive slopes, approaching 7/2.
vector(5, k, my(h1 = 7.0^(-k), h2 = 7.0^(-(k+1))); ((W(h2) - W(0))/h2) / ((W(h1) - W(0))/h1))

ploth(x = -1, 1, W(x))
