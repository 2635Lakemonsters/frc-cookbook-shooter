# Shooter checklist: competition robot

Use this to bring up a real shooter. The [recipe](SHOOTER_RECIPE.md) teaches the ideas, and each step here links to the part that explains it. Both use the same code.

**Rule:** don't start a step until the one before it passes. This checklist has not been run on a real robot yet, so adjust the pass values to suit yours.

**A shooter can hurt people.** Guard the wheels and shaft, keep everyone out of the ball's path whenever the robot is enabled, and wait for the wheels to stop before anyone reaches in.

Robot: ______________  Date: ______________  Who: ______________

## 1. Enter the real numbers

Everything goes in `ShooterConstants.java`. [Why these matter](SHOOTER_RECIPE.md#step-2-calculate-kv-and-ka)

| Value | Ours | Where to get it |
| --- | --- | --- |
| Motor type, how many, and FOC or not | | See the notes below |
| Leader and follower CAN IDs | | Tuner |
| Do the motors face opposite ways? | | Look |
| Gearing (motor turns per wheel turn) | | Count teeth |
| Total inertia of everything that spins, without the motor rotors | | CAD, or add up the parts |
| Wheel diameter, ball mass (simulation only) | | Calipers and scale |

- **FOC:** it needs a Phoenix Pro license, which we don't have, so the code turns it off. If that changes, change `getKrakenX60` to `getKrakenX60Foc`, and set `withEnableFOC(true)` in both places in `Shooter.java`.
- **Gearing other than 1:1:** also set `config.Feedback.SensorToMechanismRatio` in `Shooter.java` to `GEARING`, so speeds are wheel speeds.

- [ ] **Pass:** two people checked every number separately.

## 2. Calculate the gains and try them in simulation

- [ ] Calculate kV and kA. [How](SHOOTER_RECIPE.md#step-2-calculate-kv-and-ka)
- [ ] Run **Test Robot Code**. `MyGainsTest` passes.
- [ ] Run the simulator, ask for each speed and feed a ball.
- [ ] **Pass:** it reaches every speed, and `Volts` stays under about 10 while holding it.

## 3. Before first power

- [ ] Both Krakens have firmware from the same year as the robot code's Phoenix 6, and both CAN IDs are right.
- [ ] The shaft turns freely by hand. Set screws and pulleys are tight.
- [ ] Guards are on. No balls are in or near the shooter.
- [ ] `KV` and `KA` are your calculated values. `KS` and `KP` are 0.
- [ ] One person does nothing but watch, ready to disable.

## 4. Check the follower and direction

[Why](SHOOTER_RECIPE.md#step-7-move-to-the-real-robot)

- [ ] Enable in **Utility** mode with `Test volts` at 1.
- [ ] **The shaft turns, and both currents drop to nearly nothing.** If it doesn't turn, disable at once: the motors are fighting. Check `FOLLOWER_OPPOSES_LEADER` and both IDs. (Current's sign shows pushing or holding back, not direction, so the two should look alike.)
- [ ] The wheels turn the way that throws the ball **out**. If not, flip `LEADER_CLOCKWISE_IS_FORWARD` and redeploy.
- [ ] `Velocity (rps)` is positive.
- [ ] **Pass:** all three.

## 5. Measure kV and kS

[Why](SHOOTER_RECIPE.md#step-3-check-the-directions-then-measure-kv-and-ks)

- [ ] In Utility mode, speed at 3 V: ______ rps. At 6 V: ______ rps.
- [ ] `kV = 3 / (speed2 - speed1)`, `kS = 3 - kV * speed1`
- [ ] **Pass:** kV is within about 10% of your calculation, and kS is small and not negative. If not, find out why before going on.
- [ ] Put kV and kS in `ShooterConstants.java`, and redeploy.

## 6. Feedforward only

- [ ] In Teleoperated, ask for each speed you'll shoot at.
- [ ] **Pass:** each is within about 2 rps.

## 7. Add feedback

[Why](SHOOTER_RECIPE.md#step-5-add-a-little-feedback)

- [ ] Start with kP = 0.1. Double it until the speed hunts, the shooter sounds rough or `Volts` turns jagged, then go back to about half.
- [ ] Leave kI and kD at 0.
- [ ] Hold the fastest speed for a minute with no balls. A good speed trace isn't enough: voltage that jumps up and down heats the motors while the speed looks fine.
- [ ] **Pass:** `At speed` comes on within a second at every speed, and stays on. `Volts` is steady, both currents are small, and the motors stay cool.

## 8. Shoot

- [ ] Feed balls one at a time. Log `Last dip (rps)` and `Last recovery (s)`.
- [ ] Feed them as fast as the robot will in a match, only while `At speed` is true.
- [ ] **Pass:** ten shots in a row from one spot group as tightly as you need, also with a battery that isn't fresh.

If the dips are much bigger than in simulation, check how long the ball really touches the wheels on video, and update `BALL_CONTACT_TIME`.

**Then** find the speed for each distance. Do that last, because changing the gains changes the shots.

## 9. Record it

- [ ] Final values are in `ShooterConstants.java`, not only in Tuner. The code overwrites Tuner's gains.
- [ ] Restart the robot and check every speed once more.
- [ ] Commit the code.

| Gain | Calculated | Final |
| --- | --- | --- |
| kV | | |
| kA | | |
| kS | not calculated | |
| kP | not calculated | |

Optional: measure the motor inertia from a spin-up, to improve kA and the simulation. [How](SHOOTER_RECIPE.md#step-7-move-to-the-real-robot)

## In the pit

| Symptom | Check first |
| --- | --- |
| Current high, wheels not turning | **Disable.** A jammed ball, or a motor fighting the other |
| One motor's current is near zero and the other's is high | Follower not following: CAN ID or wiring |
| Shots now fall short, `At speed` still on | Worn wheels, hood moved, or different balls. Not a gain |
| Speed low at every goal | More friction: bearings, a rubbing wheel |
| Takes longer to recover than it used to | Weak battery, or a motor not helping. Compare the two currents |
| Motors hot after spinning with no balls | `Volts` and current: kP too high, or something rubbing |
| New rattle or speed hunting | Loose wheel, pulley or set screw. Fix it before retuning |
| Doesn't spin | Wrong CAN ID, breaker, or the follower never got its request after a reboot: restart the robot code |

**If the mechanism changed,** don't tune around it:

- **Wheels or shaft parts:** update `SHOOTER_INERTIA`, recalculate kA, then check kP with balls.
- **Gearing or motors:** go back to step 1.
- **Motor removed or replaced:** redo step 4.
- **Bearings or anything rubbing:** measure kS again (step 5).
