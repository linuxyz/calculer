\\ 01_fermat_and_mersenne.gp
\\ Fermat numbers F_n = 2^(2^n) + 1 and Mersenne numbers M_p = 2^p - 1.
\\ Run line by line, or load the whole file from the Document Manager.

\\ F0 .. F4 are prime.
vector(5, n, isprime(2^(2^(n-1)) + 1))

\\ Euler (1732): F5 = 641 * 6700417.
factor(2^32 + 1)

\\ F6 is composite as well.
factor(2^64 + 1)

\\ Mersenne primes with prime exponent.
select(p -> isprime(2^p - 1), primes(12))

\\ 2^67 - 1 is composite (Mersenne's list claimed it was prime).
factor(2^67 - 1)

\\ Largest known Mersenne exponent is not needed here; 2^127 - 1 is prime.
isprime(2^127 - 1)

\\ A perfect number from a Mersenne prime: 2^(p-1) * (2^p - 1).
p = 7; 2^(p-1) * (2^p - 1)
