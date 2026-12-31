# FRC cookbook: shooter

A lesson and working code that teach FRC students to tune a flywheel shooter, first in simulation and then on a real robot. It comes from FRC Team 2635, the Lake Monsters, and other teams are welcome to copy and change it.

Part of the [FRC cookbook](https://github.com/2635Lakemonsters/frc-cookbook), where you'll find all the recipes and the order to do them in.

It follows the arm and elevator recipes in the same cookbook, and covers what a shooter needs: velocity control, a follower motor, kS, and recovering after a shot. It is about tuning, not design.

## Who it is for

Students who already know Java, Commands v2, Phoenix 6 and hand-tuned PID. It doesn't teach those basics.

## Where to start

| You want to | Read |
| --- | --- |
| Learn the ideas, in simulation | [The recipe](docs/SHOOTER_RECIPE.md), with its [worksheet](docs/WORKSHEET.md) |
| Bring up a real shooter | [The competition checklist](docs/COMPETITION_CHECKLIST.md) |
| Rebuild the project from scratch | [The build guide](docs/BUILD_GUIDE.md) |

## What you need

- WPILib 2027 beta (2027.1-1), which includes Java 25
- Phoenix 6 27.0.0 beta

This is beta software. The code won't build with WPILib 2026 or run on a roboRIO. No robot and no Phoenix Pro license are needed for the simulation.

## Run it

1. Open the folder in WPILib's VS Code.
2. Press Ctrl+Shift+P and choose **WPILib: Simulate Robot Code**.
3. Follow [Start the simulator](docs/SHOOTER_RECIPE.md#start-the-simulator) in the recipe.

**The shooter won't spin at first.** Every gain starts at 0 on purpose, and finding them is the lesson. Mentors can find the answers at the end of the build guide. Students: work them out before you look.

## Before you use it on a robot

- Enter your own numbers in [ShooterConstants.java](src/main/java/first/robot/constants/ShooterConstants.java).
- The checklist has not been run on a real robot. Check each step against your own mechanism, and keep people clear of the wheels and the ball's path.

## License

[MIT](LICENSE). The project started from a WPILib template, and [WPILib's license](WPILib-License.md) covers that code.
