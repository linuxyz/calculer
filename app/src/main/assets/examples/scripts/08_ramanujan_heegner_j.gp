\\ 08_ramanujan_heegner_j.gp
\\ Heegner number 163 and Ramanujan's almost-integer exp(Pi*sqrt(163)).
\\ For tau = (1 + I*sqrt(t))/2 one has j(tau) = -exp(Pi*sqrt(t)) + 744 - 196884*exp(-Pi*sqrt(t)) + ...
\\ so exp(Pi*sqrt(t)) + Re(j(tau)) - 744 is about -196884*exp(-Pi*sqrt(t)).
\\ The plot is kept last. ploth returns the bounding box [xmin, xmax, ymin, ymax].

\\ Class number 1: j((1 + sqrt(-163))/2) is the integer -640320^3.
j163 = ellj((1 + I*sqrt(163))/2);
[j163, -640320^3]

exp(Pi*sqrt(163))

\\ Nearest integer -j(tau) + 744, the difference, and the leading modular correction.
near = -j163 + 744;
[near, exp(Pi*sqrt(163)) - near, -196884*exp(-Pi*sqrt(163))]

\\ log10 of the absolute difference at t = 19, 43, 67, 163.
vector(4, k, my(t = [19, 43, 67, 163][k]); log(abs(exp(Pi*sqrt(t)) + real(ellj((1 + I*sqrt(t))/2)) - 744))/log(10))

ploth(t = 10, 170, log(abs(exp(Pi*sqrt(t)) + real(ellj((1 + I*sqrt(t))/2)) - 744))/log(10))
