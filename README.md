# VeilPing

[![Latest release](https://img.shields.io/github/v/release/noctiro/veilping)](https://github.com/noctiro/veilping/releases/latest)
[![GitHub downloads](https://img.shields.io/github/downloads/noctiro/veilping/total?label=GitHub%20downloads)](https://github.com/noctiro/veilping/releases)
[![License: GPL-3.0-or-later](https://img.shields.io/badge/license-GPL--3.0--or--later-blue)](LICENSE)

[![Download on Modrinth](https://img.shields.io/badge/Modrinth-15803D?logo=modrinth&logoColor=white)](https://modrinth.com/plugin/veilping) <!-- [![Modrinth downloads](https://img.shields.io/modrinth/dt/veilping?label=Modrinth&color=15803D&logo=modrinth&logoColor=white)](https://modrinth.com/plugin/veilping) -->
[![Hangar downloads](https://img.shields.io/hangar/dt/veilping?label=Hangar&color=2563EB&logo=data%3Aimage%2Fsvg%2Bxml%3Bbase64%2CPHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCI%2BPHBhdGggZmlsbD0id2hpdGUiIGQ9Ik0xIDEwIDIzIDEgMTUgMjMgMTAgMTQgMjAgNCA4IDEyWiIvPjwvc3ZnPg%3D%3D)](https://hangar.papermc.io/noctiro/veilping)
[![SpigotMC downloads](https://img.shields.io/spiget/downloads/141817?label=SpigotMC&color=B45309&logo=spigotmc&logoColor=white)](https://www.spigotmc.org/resources/veilping.141817/)
[![Download on GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-24292F?logo=github&logoColor=white)](https://github.com/noctiro/veilping/releases/latest)

VeilPing masks exact ping values in Minecraft's player list to reduce the risk of latency-based geolocation attacks. By default, it preserves vanilla ping bars and sends each player's exact ping only to that player.

## Motivation

Minecraft's player list shows four bars for both 187 ms and 236 ms. A modified client can distinguish the two because the server sends each player's latency in milliseconds.

**Delay-based IP geolocation** uses network delays to estimate a host's location. [Gueye et al.][geolocation] derive distance constraints from measurements at known locations and combine them to narrow down the possible region. [Trammell and Kühlewind][latency-privacy] examine the privacy implications of repeated round-trip time measurements and show how the choice of measurement sites affects accuracy.

Minecraft's application-layer latency estimates present a potential **geographic privacy side channel**. An observer who recognizes a player across servers at known locations could compare those estimates to infer the player's approximate region without knowing their IP address.

VeilPing applies [**data minimization**][minimization] by disclosing only the signal level needed to draw the bars. Servers can also use a constant value to hide the original signal level.

## Requirements

Use the latest [PacketEvents 2.x](https://modrinth.com/plugin/packetevents/versions) release compatible with your platform and Minecraft version.

| Platform | VeilPing JAR suffix | PacketEvents build |
|---|---|---|
| Bukkit 1.8.8+, Spigot, Paper, Purpur, Folia | `-plugin.jar` | Spigot |
| BungeeCord, Waterfall | `-plugin.jar` | BungeeCord |
| Velocity | `-plugin.jar` | Velocity |
| Fabric dedicated server<br>Minecraft 1.21+, Fabric Loader 0.15.11+, Java 21+ | `-fabric.jar` | Fabric 2.9.0+ |
| [Sponge](https://docs.spongepowered.org/stable/en/server/quickstart.html)<br>Minecraft 1.21+, SpongeAPI 12+ | `-sponge.jar` | Sponge 2.9.0+ |

## Installation

On a proxy network, install VeilPing only on public-facing proxies. Direct connections to backend servers bypass the filter.

1. Download the [VeilPing](https://github.com/noctiro/veilping/releases) and PacketEvents builds listed for your platform.
2. Place both JARs in `mods/` on Fabric or `plugins/` on all other platforms.
3. Disable other features that change ping values in the player list, such as [TAB's `ping-spoof`](https://github.com/NEZNAMY/TAB/wiki/Feature-guide%3A-Ping-Spoof).
4. Restart the server or proxy.

No client-side modifications are required.

## Configuration

| Platform | Configuration file |
|---|---|
| Bukkit-based servers, BungeeCord, Waterfall | `plugins/VeilPing/config.properties` |
| Velocity | `plugins/veilping/config.properties` |
| Fabric, Sponge | `config/veilping/config.properties` |

VeilPing creates the file on first start with these defaults.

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

On Windows, run `gradlew.bat build`. Gradle writes three JARs to `build/libs/` with the suffixes `-plugin.jar`, `-fabric.jar`, and `-sponge.jar`. All three target Java 8 bytecode.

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
