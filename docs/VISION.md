# Purpose

Azucarillo is an Android app for children with type 1 diabetes. It tells the child, very
visually, **where the next insulin injection goes**, following the paper rotation templates the
family's diabetes team gave them:

- **Two templates.** The abdomen template has two lobes with 7 points each (left and right of the
  navel). The thigh template has 7 points and is used once per leg, **and the same template is
  used for the arms**.
- **Three zones, each with its own rotation:** tummy, arms and legs. The child picks the zone; only
  that zone moves on when an injection is marked.
- **Order:** 1 left, 1 right, 2 left, 2 right… 7 right, then back to 1 left. Points turned off in
  the settings are skipped automatically.
- **The rotation only moves** when "Done, I've injected!" is pressed, and that can be undone for a
  few seconds.
- **Five injections a day,** one per meal (breakfast, morning snack, lunch, afternoon snack,
  dinner), each with an optional reminder at a configurable time.
- **Body view "as you see yourself in a mirror":** the child's left is on the left of the screen,
  with big LEFT/RIGHT labels.
- **Control:** a body map and history of where and when each injection was done, colored by how
  recently each point was used.
- **Blood sugar checks:** a second rotation, apart from the injections, says which finger to prick:
  index left, index right, then the middle, ring and little fingers and the thumb. It follows the
  same rules (fingers can be turned off, marking can be undone) but neither rotation moves the
  other, and a check counts for no meal. It records the finger and the time, never the reading, and
  has its own map and history, apart from Control.

What shapes every feature is in [CLAUDE.md](../CLAUDE.md#constraints-that-shape-every-feature).
