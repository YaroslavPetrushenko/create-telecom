# Create: Telecom — original concept

> English summary of the original design brief.

Create: Telecom is a tech/telecom layer for Create on Minecraft 1.21.1. The goal
is to build a provider company whose infrastructure actually depends on Create
rotation and stress.

Core pillars:

- **Provider economy:** own a company, create mobile tariffs paid with vanilla
  items, hold revenue in the terminal cash desk, hire managers and staff.
- **Phones and SIM:** SIM binds a phone number, provider, tariff and expiry; phones
  send and receive messages through the network, while ordinary chat is disabled.
- **Kinetic servers:** capacity depends on numeric level, real RPM and applied
  stress. Overload leads to a timed fault that needs a manual restart.
- **Towers:** a transceiver sets coverage radius using level, RPM, terrain height,
  antenna, amplifier and network generation 2G–6G. The main tower connects data
  cables from the provider's servers; other towers are joined by fibre or wireless
  backhaul. The transceiver sits directly on a Create shaft; no dedicated mast block.
- **Cables and fibre:** data cables/switches for server backhaul; fibre, passive
  splitters and poles for long-distance and home connections.
- **Home internet:** router ends a fibre line, broadcasts Wi-Fi, and home computers
  create traffic through downloads.
- **No household tariffs:** home internet works through fibre/Wi-Fi after staff
  connect the router; only mobile tariffs are sold.

The complete implementation status is in [PROGRESS.md](PROGRESS.md); remaining
tasks are in [TODO.md](TODO.md).
