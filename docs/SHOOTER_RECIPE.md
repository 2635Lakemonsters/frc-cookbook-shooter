# Recipe: tune a shooter

You already know how to configure a Talon FX, run it at a speed with `VelocityVoltage`, and tune PID by hand. This recipe shows where the numbers come from, so you can calculate most of them before the robot exists.

This recipe is about **tuning** a shooter, not designing one. The mechanism is taken as it is.

**This is how you learn to tune a shooter, not how you tune one on the day.** The recipe is slow on purpose: you predict, break things, and measure them again to see why each number is what it is.

Tuning a real robot is much shorter. You calculate what you can, check directions, measure a few values and tune the feedback, without the predictions and what-if experiments. That is the [competition checklist](COMPETITION_CHECKLIST.md). The safety checks stay.

Here you work in simulation first, and the last step moves to a real robot.

The steps match the arm and elevator recipes. If you've done one, watch for what's different: **you control speed, not position, and there is no gravity to hold.**

**The shooter:** two Kraken X60 motors on one shaft, with no gearing. The shaft carries two 101.6 mm wheels that both touch the ball, for flywheel effect. The ball rolls between the wheels and a fixed hood. The motors face opposite ways, one at each end. All of this is in [`ShooterConstants.java`](../src/main/java/first/robot/constants/ShooterConstants.java).

For each experiment, **write down your prediction before you run it.** A wrong prediction is where you learn something. Record them, and your calculated values, on the [worksheet](WORKSHEET.md).

## Start the simulator

1. In VS Code, press Ctrl+Shift+P, choose **WPILib: Simulate Robot Code**, and accept **Sim GUI**.
2. Drag **Keyboard 0** from System Joysticks onto **Joystick[0]**.
3. **Find the numbers.** Make the small **NetworkTables** window bigger and scroll down. Open `Telemetry > Shooter` for what the robot reports, and `Tunables > Shooter` for values you can change while it runs.
4. **Make a plot.** Choose **Plot > New Plot Window**, click **Add plot**, and drag `Goal (rps)` and `Velocity (rps)` onto it from the NetworkTables window. Add a second plot for `Volts`.
5. In Robot State, choose **Teleoperated**, then **Enable**.
6. Click an empty part of the simulator window, then tap **X** (40 rps), **C** (60 rps), **Z** (coast) or **V** (feed a ball).

**Checkpoint:** a yellow box in the Joysticks window flashes when you press a key, and `Goal (rps)` changes. **The shooter won't spin yet.** Every gain starts at 0, and you're about to find them.

Changed tunables are lost when you restart. When you like a value, copy it into `ShooterConstants.java`.

## Step 1: Choose your conventions

Make these decisions once, and use them everywhere:

| Decision | Here |
| --- | --- |
| Units | Wheel rotations per second (rps), volts |
| Positive direction | The way that throws the ball out. Positive voltage turns the wheels that way |
| Current | Amps for each motor |

With no gearing, one motor turn is one wheel turn, so the Talon's own sensor needs no ratio.

**Two motors, one shaft.** They can't turn at different speeds, so only one of them should decide anything. The **leader** runs the control loop. The **follower** copies its voltage:

```java
follower.setControl(new Follower(LEADER_ID, MotorAlignmentValue.Opposed));
```

`Opposed` is there because the motors face opposite ways. If it were wrong, they would push against each other, with a lot of current and no motion.

**The sign of current doesn't show direction.** Positive means the motor is pushing the wheels along. Negative means it's holding them back. So when all is well, both motors read about the same, even though they face opposite ways.

Coast mode lets the wheels spin down by themselves.

## Step 2: Calculate kV and kA

A shooter's model has two terms:

```
volts = kV * velocity + kA * acceleration
```

- **kV** keeps the wheels turning at a steady speed.
- **kA** speeds them up.

A spinning motor generates a voltage of its own that opposes the battery. kV is mostly the price of overcoming it. That is why a shooter needs voltage just to stay at speed, even with no friction.

**1. Calculate kV.** At 12 V, a Kraken X60 without FOC turns freely at 6065 RPM. That's the **top speed**.

```
kV = 12 / top speed        (top speed in wheel rotations per second)
```

**2. What is the motor like inside?** You need two values that the data sheet doesn't list. You can work them out from the ones it does:

| Kraken X60 at 12 V, without FOC | |
| --- | --- |
| Stall torque | 7.157 N·m |
| Stall current | 374.4 A |

- **R, the resistance:** `R = 12 / stall current`. At stall the motor isn't turning, so it generates no voltage of its own. Resistance is the only thing limiting the current.
- **Kt, the torque per amp:** `Kt = stall torque / stall current`

**3. How much torque does each volt give?** Each volt pushes `1 / R` amps through a motor that is holding still, and each amp makes `Kt` of torque. There are two motors:

```
torque per volt = 2 * gearing * Kt / R
```

**4. Add up the moment of inertia.** The **moment of inertia** says how hard something is to spin up. It's to turning what mass is to moving in a straight line. CAD can give you the total for everything that spins, or the value for each part so you can add them up. Here are the parts, in g·mm². Multiply by 1e-9 to get kg·m². The code takes only the total, as `SHOOTER_INERTIA`.

| Part | How many | Moment of inertia, each |
| --- | --- | --- |
| Shooter wheel | 2 | 299,352 g·mm² |
| Pulley | 4 | 1,652 g·mm² |
| Shaft | 1 | 2,112.606 g·mm² |

The spinning parts inside the motors have inertia too. We found no published figure, so leave it out for now. [Step 7](#step-7-move-to-the-real-robot) measures it.

**5. Calculate kA.**

```
kA = inertia * 2π / torque per volt
```

The 2π is there because the physics works in radians and Phoenix works in rotations.

<details>
<summary>Why does my data sheet have slightly different numbers?</summary>

The values here are the ones built into this version of WPILib (`DCMotor.getKrakenX60`), which credits CTRE's motor testing. The simulator uses them too. Other sources differ by about 1%, which doesn't matter.

**FOC does matter.** With FOC the motor's figures are different. Use the figures for the mode your robot runs in. This project runs without FOC, because FOC needs a Phoenix Pro license on the real robot.

</details>

Put your answers in `KV` and `KA` in `ShooterConstants.java`, then run **WPILib: Test Robot Code**. `MyGainsTest` says if each is too high or too low. It skips any gain that is still 0.

## Step 3: Check the directions, then measure kV and kS

### Check the directions

Do this before using any feedback. If a direction is wrong, feedback drives the wheels harder the wrong way.

Start the simulator again, choose **Utility** in Robot State and enable. The robot code now sends `Tunables > Shooter > Test volts`, with no feedforward and no PID. It is limited to the range -1 V to 8 V.

| Test volts | The wheels should | Both currents should |
| --- | --- | --- |
| Your kV × 20 | Turn forward, at about 20 rps | Rise, then fall to almost 0 |
| -0.5 | Turn slowly backward | Stay small |
| 0 | Coast to a stop | Read 0 |

In the simulator, forward means `Velocity (rps)` is positive. It can't catch a wrong `LEADER_CLOCKWISE_IS_FORWARD`, because it uses the same constant, so on the real robot watch the wheels. It does catch a wrong follower setting.

If a row is wrong, stop and fix it. Two motors fighting show up as **current that stays high while nothing turns.**

### Measure kV and kS

A real shooter also has friction. **kS** is the voltage it takes just to overcome it, about the same at every speed. That adds a term to the model:

```
volts = kS + kV * velocity + kA * acceleration
```

Set the test volts to 3, wait for the speed to settle, and write it down. Do the same at 6. Then:

```
kV = (6 - 3) / (speed2 - speed1)
kS = 3 - kV * speed1
```

Using two speeds separates kS from kV: friction costs the same voltage at both, and kV's share grows with speed.

The simulation has no friction, so kS should come out near 0, and kV within 2% of your calculation. If it doesn't, check these:

- Is the free speed in turns per **second**?
- Did you wait for the speed to settle?
- Is `Sim friction (V)` at 0?

### Practice on a shooter with friction

1. Set `Sim friction (V)` to 0.3.
2. Measure again at 3 V and 6 V, and calculate kV and kS.
3. Has kV changed? Does kS match the friction you added?
4. Set the friction back to 0.

## Step 4: Spin up on feedforward alone

**Checkpoint:** put your kV and kA in `ShooterConstants.java` and restart the simulator. Then check `Tunables > Shooter`:

| Tunable | Value |
| --- | --- |
| `kV`, `kA` | Yours |
| `kS`, `kP` | 0 |
| `Test volts` | 0 |
| `Sim friction (V)` | 0 |

Choose **Teleoperated** and press **C**. The wheels reach 60 rps and stay there, with no feedback at all.

### What kA tells you

Give a motor a step in voltage, and the speed rises quickly at first, then levels off. It covers about 63% of the change in

```
time constant = kA / kV
```

Calculate this shooter's time constant from your kA and kV. It is very short.

Each time constant covers 63% of what's left, so 37% remains. Starting 40 rps short, you're 15 short after one, 5.5 after two and 2 after three. So the model expects to be within 2 rps after about three time constants.

The target isn't a point. Like the circle around a bullseye, it has a size: anything from 38 to 42 rps counts. Engineers often call a response settled after five time constants, when under 1% is left, but what counts here is being inside the tolerance, which can come much sooner.

The simulator takes about 0.13 s, which is longer. The model assumes the motor gets whatever current the voltage asks for, but `STATOR_CURRENT_LIMIT` holds it back. **A big change in speed is limited by current. A small one follows the model.**

`VelocityVoltage` uses kA only if the request says what acceleration it wants. Here the goal jumps and then stays put, so kA does nothing in this code. You need it for step 6, and to predict how fast the shooter can respond.

The simulator's plot is too coarse to time something this short, so kA is calculated here and checked on the real robot.

## Step 5: Add a little feedback

```
volts = kV * goal + kS + kP * (goal - speed)
```

Feedforward supplies the voltage you expect to need. kP fixes what is left over. Its units are volts per rps of error.

### Experiment: make PID do all the work

Set `kV` to 0 and turn up `kP`:

| kP | Goal 40 rps settles at | Goal 60 rps settles at |
| --- | --- | --- |
| 0.1 | 18 rps | 27 rps |
| 0.4 | 31 rps | 46 rps |
| 1.5 | 37 rps | 56 rps |

kP can only make voltage from error, so there is always error. **On a velocity loop, kV does most of the work.** Put it back.

### Experiment: a model that is wrong

Predict each row, then try it with `kP` at 0 and at 0.4. These are simulated results. Read `Velocity (rps)` after it settles.

| What's wrong | kP | At 40 rps | At 60 rps |
| --- | --- | --- | --- |
| `Sim friction (V)` = 0.3, kS = 0 | 0 | 2.6 low | 2.6 low |
| `Sim friction (V)` = 0.3, kS = 0 | 0.4 | 0.6 low | 0.6 low |
| kV 10% too low | 0 | 4 low | 6 low |
| kV 10% too low | 0.4 | 0.9 low | 1.4 low |

Read the pattern, because it tells you which gain to fix:

- **The same error at every speed:** kS.
- **An error that grows with speed:** kV.

Feedback shrinks both, but doesn't remove them. Check one row against `voltage error = (kV + kP) * speed error`. Then set the friction to 0 and `kV` back.

### Experiment: shoot a ball

Getting a ball moving takes energy out of the wheels, so their speed dips. This is what kP is really for.

Press **C**, wait until `At speed` is true, then press **V**. Read `Last dip (rps)` and `Last recovery (s)`. Recovery is the time from leaving the tolerance of 2 rps to getting back inside it. Take times from `Last recovery`, not from the plot, which is too coarse for them.

| kP at 60 rps | Dip | Recovery |
| --- | --- | --- |
| 0 | 9.7 rps | 0.07 s |
| 0.1 | 7 rps | 0.045 s |
| 0.2 | 5.3 rps | 0.035 s |
| 0.4 | 3.5 rps | 0.03 s |
| 0.8 | 2.4 rps | under 0.01 s |
| 1.5 | Never settles: the speed hunts about 2.5 rps either side | |

Your numbers may differ a little from run to run, especially the small ones.

More kP means a smaller dip, until the loop starts chasing itself. In simulation that happens between 1.2 and 1.5. It happens because the controller acts on a speed that is a few milliseconds old, and this shooter changes a lot in a few milliseconds.

**A way to choose:** start at 0.1 and double it until the speed hunts or `Volts` turns jagged, then go back to about half.

**Don't judge by speed alone.** The wheels are too heavy to follow voltage that jumps up and down, so the speed can look nearly right while the motors are being slammed. Each mismatch between the applied voltage and the motor's own voltage drives current through `R`, which is tiny, and that current makes heat. A free-running shooter that is properly tuned draws little current and stays cool. Watch `Volts` and `Leader current (A)` too: both should be calm while the speed holds.

The simulated ball is an estimate. A real one squashes and slips, so a real dip can be quite different. Compare yours with a log and with video.

### What about kI and kD?

Leave both at 0. kD on a velocity loop reacts to acceleration, which mostly means reacting to noise. kI would slowly cover up a wrong kV or kS, and keeps pushing while a ball goes through, so the speed overshoots afterward. Fix the feedforward instead.

### When to shoot

`atSpeed()` is true when the speed has been within 2 rps of the goal for 0.1 s. A feeder should wait for it. Without the wait, a shot taken during a dip or on the way up falls short.

## Step 6: Let LQR choose kP

So far you have chosen kP by trying values. This step calculates it from your model.

### The model as a sentence

To predict what the shooter does next, you need one number: how fast it is turning. That number is called the **state**. **State-space** just means writing a model as "how does the state change?" Solve the step 2 equation for acceleration:

```
acceleration = -(kV/kA) * velocity + (1/kA) * volts
```

With this shooter's numbers, `kV/kA` is about 37 and `1/kA` is about 310:

- With no voltage, a motor turning at 1 rps slows at 37 rps every second. The motor itself acts as a brake. (That is with the motor driven at 0 V. Coasting disconnects it.)
- Each volt speeds it up by about 310 rps every second.

Textbooks write this as `ẋ = Ax + Bu`: `x` is the state (speed), `ẋ` is how fast it changes (acceleration), `u` is the input (volts), `A` is -37 and `B` is 310. An arm has two numbers in its state, so there A and B are grids of numbers. Here each is just one.

### LQR: a way to choose kP

LQR stands for "linear-quadratic regulator". The idea is to keep score. At every moment there are penalty points for being off speed, and for using voltage. You choose what counts as "too much" of each:

```java
LQR_VELOCITY_ERROR = 2.0; // rps
LQR_VOLTS = 6.0;          // V, half the battery
```

LQR uses `A` and `B` to find the kP with the lowest total score. It also has to be told how often the controller sees a new measurement. The code uses 5 ms, and prints the answer when it starts: **kP = 0.55**. That sits comfortably inside the range you found by hand.

### Experiment: what does the answer depend on?

Predict which of these changes kP most. To try them, change the constant, or the `0.005` near the end of the constructor in [`Shooter.java`](../src/main/java/first/robot/subsystems/Shooter.java), and restart.

| Change | kP |
| --- | --- |
| None | 0.55 |
| Halve `LQR_VELOCITY_ERROR` | 0.57 |
| Halve `LQR_VOLTS` | 0.49 |
| Loop time 1 ms | 1.8 |
| Loop time 20 ms | 0.11 |

**For a shooter this light, timing matters far more than your preferences.** In 5 ms, one volt changes the speed by about 1.4 rps. A kP much above 0.6 would overshoot the target within a single step, so LQR won't ask for it however much you care about error.

That also means LQR is only as good as the loop time you give it. Try kP = 1.8 in the simulator and see. Put your values back when you're done.

## Step 7: Move to the real robot

This part has not been tested on hardware. The simulation leaves out most friction, the inertia inside the motors, sensor noise and vibration, and its ball is an estimate.

**Before enabling**

- Check every value in `ShooterConstants.java`, including both CAN IDs.
- Guard the wheels, and keep everyone out of the ball's path and away from the shaft.
- Put your calculated kV and kA in `ShooterConstants.java`. Leave the other gains at 0 for now.
- Have no balls near the shooter.

The [competition checklist](COMPETITION_CHECKLIST.md) has these steps in a form you can tick off, with a pass test for each.

**Then, in this order**

1. **Follower.** Enable in Utility mode with 1 V. The shaft must turn, and both currents must fall to nearly nothing. If it doesn't turn, **disable at once**: the motors are fighting.
2. **Direction.** The wheels must turn the way that throws the ball out. If not, flip `LEADER_CLOCKWISE_IS_FORWARD`. The follower follows along. The simulation can't catch this mistake, because it uses the same constant.
3. **kV and kS**, with two voltages, as in step 3. Expect kV to be close to your calculation, and kS to be more than 0. If kV is more than about 10% out, check the units, the sensor ratio and whether something is rubbing.
4. **Motor inertia.** Step the test volts from 3 to 5, and log the speed with Phoenix's signal logger, which records far faster than the dashboard. Time how long the speed takes to cover 63% of the change, counting from when it starts to move. Then:

   ```
   kA = time constant * kV
   inertia = kA * torque per volt / 2π
   ```

   What's left over after `SHOOTER_INERTIA` is the two rotors, plus any error in the other figures. Put half of it in `ROTOR_INERTIA`. The result is rough, because the time is so short. WPILib's SysId tool is a more thorough way to measure kA.
5. **Feedforward only.** In Teleoperated, ask for 40 rps and 60 rps. It should be close.
6. **kP**, as in step 5. Then run balls through, and log the dip and recovery.
7. **Shots.** Only now work out which speed scores from each distance.

Write down the predicted and measured value for each gain. The differences tell you what your model is missing.

## What goes wrong

| What you see | Likely cause |
| --- | --- |
| Current is high and nothing turns | Follower alignment is wrong, or something is jammed. Disable |
| Runs at full voltage the wrong way | Sensor and motor direction disagree. Disable |
| Doesn't spin at all | kV and kP are both 0, or wrong CAN ID |
| Off by the same amount at every speed | kS |
| Off by more at higher speeds | kV |
| Speed hunts, or `Volts` is jagged | kP too high |
| Dips a lot and recovers slowly | kP too low. If `Volts` or current is already at its limit, more kP won't help |
| Never reports `At speed` | The error is bigger than the tolerance. Fix the feedforward |
| First shot good, the next ones short | Feeding before `At speed` returns |

## Check yourself

1. A wheel is swapped for a heavier one. Which of kV and kA change?
2. With feedforward only, the shooter is 1 rps low at 40 rps and 1.5 rps low at 60 rps. Which gain do you look at first?
3. Why does kA do nothing while the goal stays the same?
4. Your kP is already at the point where the voltage hits 12 V during every dip. Will doubling it help?

<details>
<summary>Answers</summary>

1. Only kA. kV depends on the motor and gearing. kP may need another look, because the dip and recovery change.
2. kV, because the error grows with speed.
3. It multiplies the acceleration the request asks for, which is 0.
4. No. The motor is already getting everything the battery has.

</details>
