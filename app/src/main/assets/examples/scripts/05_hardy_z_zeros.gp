\\ 05_hardy_z_zeros.gp
\\ Hardy Z function on the critical line, and the first nontrivial zeros of zeta.
\\ Z(t) is real, and Z(t) = 0 exactly at the ordinates gamma where zeta(1/2 + I*gamma) = 0.
\\ The plot is kept last. ploth returns the bounding box [xmin, xmax, ymin, ymax].

Z(t) = real(exp(I*arg(gamma(1/4 + I*t/2))) * exp(-I*t/2*log(Pi)) * zeta(1/2 + I*t));

\\ Z(0) = zeta(1/2).
Z(0)

\\ First zero, located by the sign change of Z between 13 and 15.
solve(t = 13, 15, Z(t))

\\ Ordinates of the first 10 nontrivial zeros, all below height 50.
gz = lfunzeros(1, 50)

\\ Z vanishes at each of those ordinates.
vector(#gz, k, Z(gz[k]))

ploth(t = 0, 50, Z(t))
