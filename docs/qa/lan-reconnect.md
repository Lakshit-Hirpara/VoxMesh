# LAN reconnect check

Use two Android devices on one Wi-Fi network with peer traffic allowed. Disable cellular data and disconnect the router's internet uplink. Use test identities and synthetic messages.

1. Start VoxMesh on both devices. Confirm each peer is listed once.
2. Send A-01 from A to B and B-01 in reply. Check the sender and number of copies on each receiver.
3. Turn off Wi-Fi on B, then reconnect B to the same network. Record how long discovery takes and whether stale entries remain.
4. Send A-02 after rediscovery. Expect one copy on B and no replay of A-01.

Record Android versions, network isolation settings and the first failing step. Keep device identifiers out of shared reports.

Repeat after swapping the sender and receiver to distinguish device-specific behavior from a network-wide failure.
