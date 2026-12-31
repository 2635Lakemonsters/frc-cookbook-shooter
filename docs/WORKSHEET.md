# Worksheet: tune a shooter

Fill this in as you work through [the recipe](SHOOTER_RECIPE.md), so your numbers are in one place. Write each prediction **before** you run it. Include units. Write results to three significant figures, but keep all the digits in your calculator for the next step.

Name: ______________________    Date: ______________

## Given

| Quantity | Value |
| --- | --- |
| Motors | 2 Kraken X60, on one shaft |
| Gearing | 1 : 1 |
| Shooter wheels | 2, each 299,352 g·mm² |
| Pulleys | 4, each 1,652 g·mm² |
| Shaft | 1, 2,112.606 g·mm² |
| Stall torque (12 V, no FOC), each motor | 7.157 N·m |
| Stall current, each motor | 374.4 A |
| Free speed | 6065 RPM |
| Stator current limit, each motor | 60 A |

## Calculate

In **Your calculation**, write the formula with your numbers in it. In **Result**, write what you get, with its unit.

| Quantity | Your calculation | Result |
| --- | --- | --- |
| Top speed (rps) | | |
| **kV** = 12 / top speed | | |
| R = 12 / stall current | | |
| Kt = stall torque / stall current | | |
| Torque per volt, two motors | | |
| Moment of inertia (kg·m²) | | |
| **kA** = inertia × 2π / torque per volt | | |
| Time constant = kA / kV | | |

## Measure

**kS** is the voltage that only overcomes friction.

| Quantity | No friction | `Sim friction (V)` = 0.3 |
| --- | --- | --- |
| Speed with 3 V | | |
| Speed with 6 V | | |
| kV = 3 / (speed2 − speed1) | | |
| kS = 3 − kV × speed1 | | |

## Experiments

| Step | Experiment | Predicted | Actual |
| --- | --- | --- | --- |
| 5 | No kV, kP = 0.4: speed it settles at, goal 60 | | |
| 5 | Friction 0.3, kP = 0: error at 40 and at 60 | | |
| 5 | Friction 0.3, kP = 0.4: error at 40 and at 60 | | |
| 5 | kV 10% low, kP = 0: error at 40 and at 60 | | |
| 5 | kV 10% low, kP = 0.4: error at 40 and at 60 | | |
| 5 | Ball at 60, kP = 0: dip and recovery | | |
| 5 | Ball at 60, kP = 0.4: dip and recovery | | |
| 6 | Which change moves LQR's kP most? | | |

## Feedback gain

| | kP | What you noticed |
| --- | --- | --- |
| Speed starts to hunt | | |
| Tuned by hand | | |
| LQR | | |

## Final values for `ShooterConstants.java`

| KV | KA | KS | KP |
| --- | --- | --- | --- |
| | | | |
