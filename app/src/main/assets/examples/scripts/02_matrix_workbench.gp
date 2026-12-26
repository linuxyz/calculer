\\ 02_matrix_workbench.gp
\\ Small exact linear algebra over Q, then Smith normal form over Z.

A = [2, 1, 0; 1, 2, 1; 0, 1, 2]
matdet(A)
A^-1
charpoly(A)

\\ Solve A x = b.
b = [1, 0, 1]~
x = matsolve(A, b)
A * x

\\ Rank and kernel of a singular matrix.
B = [1, 2, 3; 2, 4, 6; 1, 1, 1]
matrank(B)
matker(B)

\\ Smith normal form of an integer matrix: diagonal elementary divisors.
S = [2, 4, 4; -6, 6, 12; 10, -4, -16]
matsnf(S)
