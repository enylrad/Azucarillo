# 0002. The server cannot read the data

Date: 2026-12-02 · Status: accepted

## Context

A parent wants to see from their phone whether an injection was done. The two phones can be anywhere, so something in
between has to hold the data, and it is health data of a child.

## Decision

- The phones share through Firestore, and the child's phone seals each document with AES-256-GCM before sending it. The
  family key travels only in the QR code the parent scans (`FamilyCrypto`, `PairingCode`).
- Each phone signs in anonymously. There are no accounts.
- The child's phone is the only one that writes. A parent's phone keeps a copy and only looks.
- The access rules of Firestore are a second defense: without the code, a stranger does not even get the sealed
  documents (`firebase/firestore.rules`).

## Discarded alternatives

- **Trusting the access rules alone.** Whoever runs the server, or gets into it, could read everything.
- **A server that warns about a missed injection.** It would need to read the data or to hold the key. The parent's phone
  works it out instead, with an alarm after each meal.

## Consequences

- The server still sees what is not sealed: how many phones follow the child and the name each one gave, when data is
  sent, and which months have any.
- Nothing can be calculated or searched on the server.
- A lost or leaked key has one remedy, "New code": a new family, and every parent scans again.
- The warning of a missed injection depends on Android waking up the parent's phone.
- The sealed documents use the format of the backups, so a newer version has to keep reading the old ones.
