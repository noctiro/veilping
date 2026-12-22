# VeilPing

A lightweight Bukkit plugin that limits latency disclosure in the Minecraft player list while preserving vanilla ping bars by default.

## Motivation

The vanilla Minecraft player list displays five signal levels and an unknown state. The server sends each player's numerical latency, so modified clients can track changes even when the bar count stays constant. This creates a potential **geographic privacy side channel**.

**Delay-based IP geolocation** uses network delays between a host and reference points at known locations to estimate the host's geographic position. [Gueye et al.][geolocation] describe how to turn delay measurements into geographic distance constraints. [Trammell and Kühlewind][latency-privacy] examine what periodic round-trip time measurements can reveal about a remote host.

An observer who recognizes the same player across servers can correlate measurements from different locations. This may reveal the player's approximate location even when their IP address is hidden from other players.

Accuracy depends on network topology, routing, measurement quality, and server locations. Minecraft's application-layer latency measurements can differ from raw network round-trip times. Neither study quantifies geolocation accuracy in Minecraft.

VeilPing applies [**data minimization**][minimization] by disclosing only the original signal level or replacing latency with a constant value independent of the actual measurement.

## How it works

VeilPing uses PacketEvents to rewrite latency values in outgoing player list packets. The server's measurements remain unchanged.

### Latency mapping

The `quantized` and `randomized` modes preserve the original signal level.

| Actual latency (ms) | Vanilla bars | `quantized` (ms) | `randomized` (ms) |
|---|---:|---:|---:|
| Negative (unknown) | Unknown | -1 | -1 |
| 0–149 | 5 | 0 | 0–149 |
| 150–299 | 4 | 150 | 150–299 |
| 300–599 | 3 | 300 | 300–599 |
| 600–999 | 2 | 600 | 600–999 |
| 1000 or more | 1 | 1000 | 1000–1999 |

The highest latency range is unbounded. The 1999 ms ceiling applies only to `randomized` output.

For a filtered entry, let $x$ be the original latency, $B(x)$ the vanilla signal level (including the unknown state), and $Y(x)$ the value sent to the client. For the two modes above,

$$
B(Y(x)) = B(x)
$$

Within either mode, inputs in the same range produce identical output distributions.

$$
B(x_1) = B(x_2) \implies \forall y,\quad \Pr[Y(x_1) = y] = \Pr[Y(x_2) = y]
$$

In `constant` mode, $Y(x) = c$ for every filtered entry, including unknown latency. The configured value $c$ alone determines the displayed signal level.

### Repeated observations

For a constant measurement perturbed by independent and identically distributed (i.i.d.) zero-mean noise with finite variance, the sample mean converges to the original value by the law of large numbers.

While latency stays within a known range, the average in `randomized` mode converges to the **midpoint of the sampling interval**. In `quantized` mode, every observation yields the lower bound. Both disclose the same range. In `constant` mode, even transitions between ranges leave the field unchanged.

## Privacy model

Assume other players can inspect every packet they receive. VeilPing protects only the latency field in outgoing player list packets.

### Limitations

- In `quantized` and `randomized` modes, players can observe signal levels and when they change.
- Commands, placeholders, scoreboards, and other plugins may expose exact latency.
- Server operators retain access to the original measurements.
- Network intermediaries and other observers can still measure packet timing.

[RFC 9065][rfc9065] describes how combining transport metadata across sources can reveal private information. VeilPing does not guarantee anonymity or prevent all forms of geographic inference.

## Features

VeilPing uses no scheduled tasks, per-player caches, or additional packets.

Expected filtering time is $O(1)$ per entry and $O(n)$ per packet with $n$ entries. The filter uses $O(1)$ persistent storage. These bounds exclude packet decoding, encoding, and network I/O.

## Requirements

- A Bukkit-compatible server running Minecraft 1.8.8 or later.
- [PacketEvents](https://modrinth.com/plugin/packetevents) 2.x for Spigot, with a build that supports your Minecraft version.
- A Java runtime supported by both the server and PacketEvents.

## Installation

1. Install [PacketEvents](https://modrinth.com/plugin/packetevents).
2. Place the VeilPing JAR in the `plugins` directory.
3. Restart the server.

No client-side modifications are required.

## Configuration

On first start, VeilPing creates `plugins/VeilPing/config.yml` with these defaults.

```yaml
mode: randomized
constant-value: 50
show-exact-self: true
```

| Mode | Replacement rule | Example for 187 ms |
|---|---|---:|
| `quantized` | Lower bound of the vanilla range | 150 ms |
| `randomized` | Fresh uniform sample from the range for each update | 236 ms (one possible value) |
| `constant` | The configured `constant-value` | 50 ms |

- **`constant-value`** sets the latency in milliseconds for `constant` mode. It accepts a signed 32-bit integer, such as `0`, `100`, or `-1` for unknown latency.
- **`show-exact-self`** applies to all three modes. When enabled, players receive their own exact latency if both UUIDs are present and match. Set it to `false` to filter all entries.

Restart the server after editing the file. Missing settings use the defaults above. VeilPing logs a warning for invalid settings and applies these fallbacks.

| Invalid setting | Fallback |
|---|---|
| Unrecognized `mode` | `constant`, using `constant-value` to hide the original signal level |
| Invalid `constant-value` in constant mode | `50` ms |
| Non-boolean `show-exact-self`, such as `"false"` | `false` |

If VeilPing cannot read or parse the file, it logs an error and uses `mode: constant`, `constant-value: 50`, and `show-exact-self: false`.

## Building

Build with JDK 21. VeilPing compiles against the Spigot 1.8.8 API and PacketEvents 2.12.0.

```sh
./gradlew build
```

On Windows, run `gradlew.bat build`. The plugin JAR is written to `build/libs/` and targets Java 8 bytecode.

## References

- Gueye et al. (2006). [Constraint-Based Geolocation of Internet Hosts][geolocation].
- Trammell & Kühlewind (2018). [Revisiting the Privacy Implications of Two-Way Internet Latency Data][latency-privacy]. [Open access copy][latency-archive].
- Antignac et al. (2017). [Data Minimisation: A Language-Based Approach][minimization]. [Extended version][minimization-long].
- Fairhurst & Perkins (2021). [RFC 9065 — Considerations around Transport Header Confidentiality, Network Operations, and the Evolution of Internet Transport Protocols][rfc9065].

[geolocation]: https://doi.org/10.1109/TNET.2006.886332
[latency-privacy]: https://doi.org/10.1007/978-3-319-76481-8_6
[latency-archive]: https://doi.org/10.3929/ethz-b-000309559
[minimization]: https://doi.org/10.1007/978-3-319-58469-0_30
[minimization-long]: https://arxiv.org/abs/1611.05642
[rfc9065]: https://www.rfc-editor.org/rfc/rfc9065.html

## License

VeilPing is licensed under the [GNU General Public License](LICENSE), version 3 or (at your option) any later version (`GPL-3.0-or-later`).
