# Build guide: recreate this project from scratch

This is for a mentor walking a student through the project, or a student working alone. Keep the finished project open in a second window as the answer key. The [recipe](SHOOTER_RECIPE.md) explains the control ideas; this guide covers building the code.

Every stage ends with a checkpoint. Don't go on until it passes.

**Versions used:** WPILib 2027.1-1 beta, Phoenix 6 27.0.0-beta-1, Java 25 (included with WPILib), Commands v2. This is beta software, so names and menus may change before the season.

> **How the original was made:** by copying the structure of the arm recipe and changing what a shooter needs: velocity control, a follower, the model and the simulation.

## Stage 1: Create the empty project

1. Install WPILib 2027, and open the VS Code that comes with it.
2. Press Ctrl+Shift+P and choose **WPILib: Create a new project**.
3. Choose **Template**, then **Java**, then **Command v2 Robot**.
4. Pick a folder, name the project `frc-cookbook-shooter`, enter your team number, and generate it.
5. Open the project when VS Code offers.

**Checkpoint:** `vendordeps` contains `CommandsV2.json`, and your code is in `src/main/java/first/robot`.

## Stage 2: Add Phoenix 6

1. Connect to the internet.
2. Click the WPILib logo in the bar at the left of VS Code to open the Dependency Manager.
3. Find **CTRE-Phoenix (v6)** and click **Install**. Choose the regular version, not the replay one.
4. Run **WPILib: Build Robot Code**.

**Checkpoint:** `vendordeps` has a file starting with `Phoenix6-`, and the build ends with `BUILD SUCCESSFUL`.

## Stage 3: Run the empty robot

Run **WPILib: Simulate Robot Code** and accept **Sim GUI**.

**Checkpoint:** the simulator window opens and the time in the Timing window is counting. Close it before you change code.

## Stage 4: Clear out the example code

1. Delete the `commands` folder, `subsystems/ExampleSubsystem.java` and `Constants.java`.
2. Replace `Robot.java` with this:

```java
package first.robot;

import org.wpilib.command2.CommandScheduler;
import org.wpilib.framework.TimedRobot;

public class Robot extends TimedRobot {
  @Override
  public void robotPeriodic() {
    CommandScheduler.getInstance().run();
  }
}
```

**Checkpoint:** it builds.

## Stage 5: Describe the mechanism

Create `constants/ShooterConstants.java` and `constants/DriverConstants.java`.

Before typing any numbers, agree on units and which way is positive. Write the answers in the comment at the top of the file.

**Ask the student:** where would each number come from on a real robot?

**Checkpoint:** it builds.

## Stage 6: Calculate the model

1. Copy `subsystems/ShooterModel.java` from the finished project. It is the answer key for the gains, so students shouldn't study it yet.
2. Leave every gain in `ShooterConstants.java` at 0.
3. Create `src/test/java/first/robot/subsystems/ShooterModelTest.java`. You'll need to make the folders.
4. Run **WPILib: Test Robot Code**.

**Checkpoint:** all three tests pass. They compare the model with WPILib's own flywheel physics, before a motor controller is involved.

## Stage 7: Write the subsystem

Create `subsystems/Shooter.java`. Build it in this order:

1. The two `TalonFX`s and their configuration: direction, coast mode, current limits.
2. The follower request.
3. `setSpeed()`, `setVolts()` and `stop()`.
4. The status signals, `measure()` and `periodic()` with their telemetry.
5. The tunable gains and `readGains()`.
6. The commands `spinUp()`, `coast()` and `applyTestVolts()`.

This is the code that would run on the robot. It contains nothing about simulation.

**Ask the student:** why does only one motor get the gains? (They share a shaft. Two loops would disagree and push against each other.)

**Checkpoint:** it builds.

## Stage 8: Write the simulated shooter

Create `subsystems/ShooterSimulation.java`. The heart of it is `update()`, which goes around a loop:

1. Ask both simulated Talons what voltage they are applying, and average them.
2. Give that voltage to WPILib's `FlywheelSim`, which works out the motion.
3. Tell both Talons how far and how fast the shaft turned.

Averaging is what makes a wrong follower alignment show up: the two voltages cancel, and nothing turns.

Two things the physics class doesn't do are added here. A **ball** takes speed from the wheels over 30 ms. A **coasting** motor draws no current, so it must not brake.

**Checkpoint:** it builds.

## Stage 9: Connect everything

Fill in `Robot.java`: create the shooter, call `measure()` every 5 ms, bind the buttons, and create the simulation only when `isSimulation()` is true.

Then add `ShooterBench.java`, `ShooterTest.java` and `MyGainsTest.java` to the test folder. `ShooterBench` is mostly plumbing, so copying it is fine.

**Checkpoint:** run the tests. Seven pass. The two in `MyGainsTest` are skipped, because the gains are still 0.

## Stage 10: Run it

Run **WPILib: Simulate Robot Code**. The terminal should show:

```
LQR suggests: kP = 0.55 V/rps
```

Messages like `Default simulationPeriodic() method... Override me!` are harmless.

Follow **Start the simulator** in the [recipe](SHOOTER_RECIPE.md).

**Checkpoint:** in Utility mode, setting `Test volts` to 3 spins the shooter. In Teleoperated, X and C change `Goal (rps)` but nothing turns, because every gain is still 0. Now start the recipe at step 1.

## Mentor notes: the answers

The recipe leaves these for the student to find. `MyGainsTest` accepts anything within 10%.

| Gain | Measured in simulation | Calculated |
| --- | --- | --- |
| R | | `12 / 374.4 = 0.0321 Ω` |
| Kt | | `7.157 / 374.4 = 0.0191 N·m/A` |
| Torque per volt | | `2 * 0.0191 / 0.0321 = 1.19 N·m/V` |
| Moment of inertia | | `6.07e-4 kg·m²` |
| kV | 3 V gives 25.4 rps and 6 V gives 50.8, so `3 / 25.4 = 0.118` | `12 / 101.1 = 0.1187` (0.1181 in the code, which allows for the motor's no-load current) |
| kA | | `6.07e-4 * 2π / 1.19 = 0.0032` |
| Time constant | | `0.0032 / 0.118 = 0.027 s` |

With `Sim friction (V)` at 0.3, the speeds are 22.9 and 48.3 rps, which gives kV 0.118 and kS 0.30.

A good kP in simulation is between 0.4 and 0.8.

**Our 2026 shooter** used kV 0.115 and kP 0.4, with no kS or kA, at a 60 A stator and supply limit. That is close to what this recipe arrives at.

## Where the simulation is guessing

| Value | Used | Why it's uncertain |
| --- | --- | --- |
| `ROTOR_INERTIA` | 0 | No published figure found. The real shooter will be somewhat slower to respond |
| `BALL_CONTACT_TIME` | 0.03 s | Not measured. A shorter contact gives a bigger dip |
| `BALL_MASS` | 0.215 kg | The middle of the game manual's 0.203 to 0.227 kg |
| `COAST_DRAG` | 0.05 V | Not measured. Sets how long the wheels take to stop |

The ball model assumes it rolls along the hood, gets going before it leaves and doesn't squash.

## If you get stuck

| Problem | Try |
| --- | --- |
| Build can't delete or replace a file | Close the simulator and build again |
| Phoenix can't be found | Connect to the internet and build again |
| Code from an older season won't compile | 2027 renamed the packages: `edu.wpi.first...` is now `org.wpilib...` |
| Keys do nothing, and no yellow box flashes | Check that Keyboard 0 is on Joystick[0], the robot is enabled in Teleoperated, and the simulator window is selected |
| X and C do nothing, but Utility mode works | Expected until kV is set |
| `Last dip` stays 0 | The shooter must be `At speed` before you press V |
