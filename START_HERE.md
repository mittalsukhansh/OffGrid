# Start here

OffGrid is an Android app, written in Java, that passes messages between nearby phones without
internet or a mobile network. [CONTRIBUTIONS.md](CONTRIBUTIONS.md) lists the team, who did what
and where the code came from.

## What to open

| To see | Open |
| --- | --- |
| Who did what | [CONTRIBUTIONS.md](CONTRIBUTIONS.md) |
| The Android app | [README.md](README.md), [ARCHITECTURE.md](ARCHITECTURE.md), [TESTING.md](TESTING.md) |
| The desktop simulator | [simulator/README.md](simulator/README.md) |
| Java concepts used in the simulator | [simulator/JAVA_CONCEPTS.md](simulator/JAVA_CONCEPTS.md) |
| Load test and comparison results | [simulator/results/](simulator/results/) |

## The simulator

Testing a mesh needs many phones in different places. The simulator runs the app's own relay code
on up to 2,000 simulated phones on one computer.

It needs a JDK (tested with JDK 25 on Windows) and no Android tools. From this folder:

```powershell
.\simulator\run-demo.cmd
```

Then follow the [demo script](simulator/README.md#demo-script-about-two-minutes).

The simulator's results show how the relay logic behaves in simulation. They do not show how real
phones or radios behave. The resend and flooding delivery methods exist only in the simulator.
