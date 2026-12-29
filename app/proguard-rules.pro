# Scramble release rules.
#
# Room, kotlinx-serialization and Compose all ship consumer ProGuard/R8 rules with
# their artifacts, so project-specific keeps are normally unnecessary. Anything added
# here must name the exact class or member it protects and why — a blanket rule is a
# bug waiting to hide a regression.
