# VeilPing

VeilPing masks exact ping values in Minecraft's player list to reduce the risk of latency-based geolocation attacks.

## Motivation

Minecraft's player list shows four bars for both 187 ms and 236 ms. A modified client can distinguish the two because the server sends each player's latency in milliseconds.

**Delay-based IP geolocation** uses network delays to estimate a host's location. [Gueye et al.][geolocation] derive distance constraints from measurements at known locations and combine them to narrow down the possible region. [Trammell and Kühlewind][latency-privacy] examine the privacy implications of repeated round-trip time measurements and show how the choice of measurement sites affects accuracy.

Minecraft's application-layer latency estimates present a potential **geographic privacy side channel**. An observer who recognizes a player across servers at known locations could compare those estimates to infer the player's approximate region without knowing their IP address.

VeilPing applies [**data minimization**][minimization] by disclosing only the signal level needed to draw the bars. Servers can also use a constant value to hide the original signal level.

## Requirements

The same VeilPing JAR works on all supported platforms. Use the latest [PacketEvents 2.x release](https://modrinth.com/plugin/packetevents/versions) compatible with your platform and Minecraft version.

| Platform | PacketEvents build | Install directory | Configuration directory |
|---|---|---|---|
| Bukkit 1.8.8+, Spigot, Paper, Purpur, Folia | Spigot | `plugins/` | `plugins/VeilPing/` |
| Fabric dedicated server (Minecraft 1.21+, Loader 0.15.11+) | Fabric 2.9.0+ | `mods/` | `config/veilping/` |
| [Sponge](https://docs.spongepowered.org/stable/en/server/quickstart.html) (Minecraft 1.21+, SpongeAPI 12+) | Sponge 2.9.0+ | `plugins/` | `config/veilping/` |
| BungeeCord, Waterfall | BungeeCord | `plugins/` | `plugins/VeilPing/` |
| Velocity | Velocity | `plugins/` | `plugins/veilping/` |

## Installation

On a proxy network, install VeilPing only on public-facing proxies. Direct connections to backend servers bypass the filter.

1. Copy the VeilPing and PacketEvents JARs to your platform's install directory.
2. Disable other features that change ping values in the player list, such as [TAB's `ping-spoof`](https://github.com/NEZNAMY/TAB/wiki/Feature-guide%3A-Ping-Spoof).
3. Restart the server or proxy.

No client-side modifications are required.

## Configuration

On first start, VeilPing creates `config.properties` with these defaults.

```properties
mode=randomized
constant-value=50
show-exact-self=true
```

| Mode | Value sent for each filtered entry | Example for 187 ms |
|---|---|---:|
| `quantized` | Lower bound of the vanilla range, or `-1` for unknown latency | 150 ms |
| `randomized` | Uniform draw from the [sampling interval](#latency-mapping) on each update | 236 ms (one possible value) |
| `constant` | The configured `constant-value` | 50 ms |

- **`constant-value`** sets the latency in `constant` mode. It accepts a signed 32-bit integer in milliseconds, such as `0`, `100`, or `-1` for unknown latency.
- **`show-exact-self`** applies to all three modes. When enabled, players receive their own exact latency if both UUIDs are present and match. Set it to `false` to filter every entry.

Configuration changes take effect the next time the server or proxy starts.

## How it works

VeilPing uses PacketEvents to rewrite the latency field in outgoing player list packets. It sends no extra packets, schedules no tasks, and keeps no per-player cache.

Mapping $n$ entries takes $O(n)$ expected time, or $O(1)$ per entry. The filter uses $O(1)$ persistent storage.

### Latency mapping

Minecraft groups latency into five signal levels and an unknown state.

| Actual latency (ms) | Vanilla bars | `quantized` (ms) | `randomized` (ms) |
|---|---:|---:|---:|
| Negative (unknown) | Unknown | -1 | -1 |
| 0–149 | 5 | 0 | 0–149 |
| 150–299 | 4 | 150 | 150–299 |
| 300–599 | 3 | 300 | 300–599 |
| 600–999 | 2 | 600 | 600–999 |
| 1000 or more | 1 | 1000 | 1000–1999 |

The one-bar range is unbounded. The 1999 ms ceiling applies only to `randomized` output.

## Privacy model

Assume other players can inspect every packet they receive. For a filtered entry, let $x$ be the measured latency, $B(x)$ the vanilla signal level (including the unknown state), and $Y(x)$ the transmitted value.

For each level $b$, let $S_b$ be the set of integers shown in the `randomized` column for that level. For unknown latency, this set contains only $-1$. The `quantized` mode returns $\min S_{B(x)}$, while `randomized` draws uniformly from $S_{B(x)}$.

Every value in $S_{B(x)}$ produces the same signal level as $x$. Both modes therefore satisfy

$$
B(Y(x)) = B(x).
$$

Within either mode, the output distribution depends on $x$ only through $B(x)$.

$$
B(x_1) = B(x_2) \implies \forall y,\quad \Pr[Y(x_1) = y] = \Pr[Y(x_2) = y].
$$

In `constant` mode, $Y(x) = c$ for every input, including unknown latency. The configured value $c$ alone determines the displayed signal level.

### Repeated observations

Suppose a server reports $x + \varepsilon_i$ for a fixed latency $x$, where the noise terms are independent and identically distributed with zero mean and finite variance. By the strong law of large numbers, the sample mean converges almost surely to $x$.

In `randomized` mode, let the signal level $b$ stay fixed and model successive outputs $Y_i$ as independent uniform draws from $S_b$. With $L = \min S_b$ and $U = \max S_b$, the same law gives

$$
\frac{1}{n}\sum_{i=1}^{n} Y_i \xrightarrow{\text{a.s.}} \frac{L+U}{2}.
$$

For example, whether the measured latency stays at 187 ms or varies within 150–299 ms, the average in `randomized` mode converges to **224.5 ms**. For the same inputs, `quantized` always sends **150 ms**.

### Limitations

- Both `quantized` and `randomized` reveal the signal level at each update, including changes between ranges.
- Server operators retain the original measurements. Commands, placeholders, scoreboards, and other plugins may expose them.
- VeilPing changes only the player list latency field. Network observers can still analyze packet timing, as discussed in [RFC 9065][rfc9065].

## Building

Run the Gradle wrapper with JDK 21.

```sh
./gradlew build
```

On Windows, run `gradlew.bat build`. The build produces a single JAR in `build/libs/` targeting Java 8 bytecode for all supported platforms.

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
