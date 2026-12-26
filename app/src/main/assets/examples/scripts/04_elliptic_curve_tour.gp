\\ 04_elliptic_curve_tour.gp
\\ A short tour of elliptic curves over Q and their reductions.
\\ The label "11a1" is read from the elldata database.

\\ y^2 + y = x^3 - x^2, curve 11a1.
E = ellinit("11a1");
[E.disc, E.j, ellglobalred(E)[1]]

\\ Torsion subgroup: order, invariant factors, generators.
elltors(E)

\\ Reduction at a good prime: trace of Frobenius and point count.
p = 10007;
[ellap(E, p), ellcard(E, p), p + 1 - ellap(E, p)]

\\ Curve with full rational 2-torsion: y^2 = x^3 - x.
E2 = ellinit([0, 0, 0, -1, 0]);
elltors(E2)

\\ A cubic number field.
nf = nfinit(x^3 - 2);
[nf.disc, nf.zk]

\\ L-function of zeta, and of the curve 11a1 at s = 1.
lfun(1, 2)
lfun(E, 1)
