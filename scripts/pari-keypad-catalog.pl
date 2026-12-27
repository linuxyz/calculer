use strict;
use warnings;

my ($root) = @ARGV;
my %sections = (
    fx => [qw(transcendental conversions combinatorics operators)],
    nt => [qw(number_theoretical quadratic znstar number_fields number_fields_galois number_fields_relative elliptic_curves hyperelliptic_curves modular_forms modular_symbols operators)],
    algebra => [qw(polynomials sums symbolic_operators l_functions hypergeometric_motives algebras)],
    matrix => [qw(linear_algebra)],
    plot => [qw(graphic)],
    help => [map { m{/([^/]+)\z} } grep { -d $_ } glob "$root/src/functions/*"],
);
my %entries;
for my $category (keys %sections) {
    for my $section (@{$sections{$category}}) {
        for my $path (glob "$root/src/functions/$section/*") {
            next unless -f $path;
            open my $file, '<', $path or die "$path: $!";
            local $/;
            my $record = <$file>;
            my ($name) = $record =~ /^Function: ([A-Za-z][A-Za-z0-9_]*)\s*$/m;
            my ($help) = $record =~ /^Help: ([^\r\n]+(?:\r?\n[ \t]+[^\r\n]+)*)/m;
            next unless defined $name && defined $help;
            next if $category ne 'help' && $section eq 'operators' && $name !~ /\A(?:gcd|lcm)\z/;
            next if $category eq 'help' && $record =~ /^Class:\s*(?:gp2c|internal)\b/m;
            $help =~ s/\s+/ /g;
            my $token = $help =~ /^\Q$name\E=/ ? $name : "$name(";
            $help =~ s/^\Q$name\E(?:=\Q$name\E)?(?:\(.*?\))?:\s*// unless $category eq 'help';
            $help =~ s/\t/ /g;
            $entries{$category}{$name} = [$token, $help];
        }
    }
    die "No manual entries for $category\n" unless keys %{$entries{$category}};
}
for my $category (sort keys %entries) {
    for my $name (sort { lc($a) cmp lc($b) || $a cmp $b } keys %{$entries{$category}}) {
        print join("\t", $category, $name, @{$entries{$category}{$name}}), "\n";
    }
}